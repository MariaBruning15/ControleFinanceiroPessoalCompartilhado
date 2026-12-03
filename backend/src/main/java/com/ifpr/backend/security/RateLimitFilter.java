package com.ifpr.backend.security;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Rate limiting simples (janela fixa, em memória) para rotas sensíveis.
 *
 * Protege contra força bruta no login, abuso do cadastro/recuperação de senha
 * (que dispara e-mails) e consumo descontrolado da API paga do Gemini.
 *
 * Observações:
 *  - O contador vive na memória de UMA instância. Com várias instâncias do backend,
 *    use um limitador compartilhado (Redis/Bucket4j) ou o limite do API gateway.
 *  - A chave é o IP de origem (request.getRemoteAddr()). Atrás de proxy reverso, configure
 *    server.forward-headers-strategy=native para o container resolver o IP real; nunca leia
 *    X-Forwarded-For direto, pois o cliente pode forjá-lo.
 *
 * Esta classe NÃO é um @Component de propósito: ela é registrada somente dentro da cadeia
 * do Spring Security (evita que o Spring Boot a registre uma segunda vez no container).
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private record Regra(String nome, int limite, Duration janela, boolean porUsuario) {
    }

    private static final Regra LOGIN = new Regra("login", 10, Duration.ofMinutes(1), false);
    private static final Regra CADASTRO = new Regra("cadastro", 10, Duration.ofHours(1), false);
    private static final Regra ESQUECI_SENHA = new Regra("esqueci-senha", 5, Duration.ofMinutes(15), false);
    private static final Regra REDEFINIR_SENHA = new Regra("redefinir-senha", 10, Duration.ofMinutes(15), false);
    private static final Regra ANALISE_IA = new Regra("analise-ia", 10, Duration.ofMinutes(10), true);

    private static final class Janela {
        final long fimEmMillis;
        final AtomicInteger contador = new AtomicInteger();

        Janela(long fimEmMillis) {
            this.fimEmMillis = fimEmMillis;
        }
    }

    private static final long INTERVALO_LIMPEZA_MS = Duration.ofMinutes(5).toMillis();

    private final ConcurrentHashMap<String, Janela> janelas = new ConcurrentHashMap<>();
    private volatile long ultimaLimpeza = System.currentTimeMillis();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Regra regra = resolverRegra(request);
        if (regra == null) {
            chain.doFilter(request, response);
            return;
        }

        long agora = System.currentTimeMillis();
        limparExpiradas(agora);

        String chave = regra.nome() + ":" + identificarCliente(request, regra);
        Janela janela = janelas.compute(chave,
                (k, atual) -> (atual == null || agora >= atual.fimEmMillis)
                        ? new Janela(agora + regra.janela().toMillis())
                        : atual);

        if (janela.contador.incrementAndGet() > regra.limite()) {
            long segundos = Math.max(1, (janela.fimEmMillis - agora) / 1000 + 1);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(segundos));
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"status\":429,\"error\":\"Muitas Requisições\","
                    + "\"message\":\"Muitas tentativas. Aguarde alguns instantes e tente novamente.\"}");
            logger.warn("Rate limit excedido: regra=" + regra.nome() + " origem=" + request.getRemoteAddr());
            return;
        }

        chain.doFilter(request, response);
    }

    private Regra resolverRegra(HttpServletRequest request) {
        if (!"POST".equals(request.getMethod())) {
            return null;
        }
        String caminho = request.getRequestURI();
        if (caminho.length() > 1 && caminho.endsWith("/")) {
            caminho = caminho.substring(0, caminho.length() - 1);
        }
        return switch (caminho) {
            case "/auth/login" -> LOGIN;
            case "/auth/register" -> CADASTRO;
            case "/senha/esqueci-senha" -> ESQUECI_SENHA;
            case "/senha/redefinir" -> REDEFINIR_SENHA;
            default -> caminho.matches("/carteiras/[^/]+/relatorios/analise-ia") ? ANALISE_IA : null;
        };
    }

    private String identificarCliente(HttpServletRequest request, Regra regra) {
        if (regra.porUsuario()) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getName() != null) {
                return "u-" + auth.getName();
            }
        }
        return "ip-" + request.getRemoteAddr();
    }

    private void limparExpiradas(long agora) {
        if (agora - ultimaLimpeza < INTERVALO_LIMPEZA_MS) {
            return;
        }
        ultimaLimpeza = agora;
        janelas.entrySet().removeIf(e -> agora >= e.getValue().fimEmMillis);
    }
}
