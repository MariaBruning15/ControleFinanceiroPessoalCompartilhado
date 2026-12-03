package com.ifpr.backend.security;

import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Emite os tokens de acesso (JWT HS256) após um login bem-sucedido. */
@Service
public class JwtService {

    public static final String ISSUER = "mercurio-backend";

    private final JwtEncoder encoder;
    private final long validadeSegundos;

    public JwtService(JwtEncoder encoder,
                      @Value("${app.security.jwt-ttl-minutes:60}") long validadeMinutos) {
        this.encoder = encoder;
        this.validadeSegundos = validadeMinutos * 60;
    }

    public String gerar(UUID usuarioId) {
        Instant agora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(usuarioId.toString())
                .issuedAt(agora)
                .expiresAt(agora.plusSeconds(validadeSegundos))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long getValidadeSegundos() {
        return validadeSegundos;
    }
}
