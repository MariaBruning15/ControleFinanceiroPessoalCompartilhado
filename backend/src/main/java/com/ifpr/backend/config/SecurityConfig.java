package com.ifpr.backend.config;

import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.ifpr.backend.security.JwtService;
import com.ifpr.backend.security.RateLimitFilter;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Configuração central de segurança (OWASP Top 10).
 *
 *  A01 Broken Access Control ........ toda rota exige JWT, exceto as públicas listadas abaixo
 *  A02 Cryptographic Failures ....... BCrypt para senhas; JWT assinado com segredo vindo do ambiente
 *  A05 Security Misconfiguration .... CORS restrito, cabeçalhos HTTP de segurança, sem sessão
 *  A07 Authentication Failures ...... login com rate limit e mensagem genérica
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Cadeia exclusiva da documentação (Swagger UI / OpenAPI).
     * Fica separada porque o Swagger UI precisa carregar scripts e estilos próprios, o que a CSP
     * restritiva da API ("default-src 'none'") bloquearia. As rotas de dados continuam protegidas
     * pela cadeia principal abaixo. Em produção, considere desabilitar o Swagger ou protegê-lo.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain swaggerFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/swagger-ui.html", "/swagger-ui/**",
                             "/v3/api-docs", "/v3/api-docs/**")
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(f -> f.deny())
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; img-src 'self' data:; "
                  + "style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; "
                  + "frame-ancestors 'none'")))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CSRF: a API é stateless e autentica por cabeçalho Authorization (Bearer), que o
            // navegador NÃO anexa sozinho em requisições cross-site. Sem cookie de sessão não há
            // o que forjar, portanto a proteção CSRF não se aplica. Se um dia o token passar a
            // ir em cookie, reative o CSRF.
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h
                .contentTypeOptions(Customizer.withDefaults())               // X-Content-Type-Options: nosniff
                .frameOptions(f -> f.deny())                                 // X-Frame-Options: DENY
                .contentSecurityPolicy(csp -> csp
                    .policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                .referrerPolicy(r -> r.policy(ReferrerPolicy.NO_REFERRER))
                .httpStrictTransportSecurity(hsts -> hsts
                    .includeSubDomains(true).maxAgeInSeconds(31_536_000))    // só vale em HTTPS
                .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy",
                    "geolocation=(), microphone=(), camera=()"))
                .addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Resource-Policy", "same-site")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST,
                        "/auth/login", "/auth/register",
                        "/senha/esqueci-senha", "/senha/redefinir").permitAll()
                // Canal SSE: o EventSource não envia Authorization; a autenticação é feita
                // por ticket de uso único validado no service (ver SseTicketService).
                .requestMatchers(HttpMethod.GET, "/carteiras/*/eventos").permitAll()
                .requestMatchers("/error").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
            // Depois do filtro Bearer, para o limite da IA poder usar o usuário autenticado como chave.
            .addFilterAfter(new RateLimitFilter(), BearerTokenAuthenticationFilter.class);

        return http.build();
    }

    // ---------- CORS (única fonte de verdade; antes havia 3 configurações conflitantes) ----------

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:3000}") List<String> origensPermitidas) {

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origensPermitidas);               // lista explícita, nunca "*"
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setAllowCredentials(false);                         // não usamos cookies
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    // ---------- Senhas ----------

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    // ---------- JWT ----------

    @Bean
    public SecretKey jwtSecretKey(@Value("${app.security.jwt-secret:}") String segredo) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            // Falha na inicialização em vez de subir com um segredo fraco/ausente.
            throw new IllegalStateException(
                    "JWT_SECRET ausente ou curto demais. Defina a variável de ambiente JWT_SECRET "
                  + "com pelo menos 32 caracteres aleatórios (ex.: openssl rand -base64 48).");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // Valida expiração/nbf (padrão) e o emissor.
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(JwtService.ISSUER)));
        return decoder;
    }
}