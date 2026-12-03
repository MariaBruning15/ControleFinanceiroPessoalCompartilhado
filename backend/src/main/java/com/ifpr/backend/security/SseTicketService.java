package com.ifpr.backend.security;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.ifpr.backend.exception.AcessoNegadoException;

/**
 * Tickets de uso único para abrir o canal SSE.
 *
 * O EventSource do navegador não consegue enviar o cabeçalho Authorization. Em vez de
 * colocar o JWT (ou o id do usuário) na URL, o cliente pede um ticket autenticado
 * (POST com Bearer) e usa esse ticket na URL do EventSource. O ticket vale 30 segundos,
 * serve para UMA conexão e UMA carteira, então vazar em log/histórico não traz risco real.
 */
@Service
public class SseTicketService {

    private static final Duration VALIDADE = Duration.ofSeconds(30);

    private record Ticket(UUID usuarioId, UUID carteiraId, Instant expiraEm) {
    }

    private final Map<String, Ticket> tickets = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String emitir(UUID usuarioId, UUID carteiraId) {
        limparExpirados();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String valor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tickets.put(valor, new Ticket(usuarioId, carteiraId, Instant.now().plus(VALIDADE)));
        return valor;
    }

    /** Consome o ticket (uso único) e devolve o usuário dono dele. */
    public UUID consumir(String valor, UUID carteiraId) {
        Ticket ticket = (valor == null) ? null : tickets.remove(valor);
        if (ticket == null
                || ticket.expiraEm().isBefore(Instant.now())
                || !ticket.carteiraId().equals(carteiraId)) {
            throw new AcessoNegadoException("Ticket de conexão inválido ou expirado.");
        }
        return ticket.usuarioId();
    }

    private void limparExpirados() {
        Instant agora = Instant.now();
        tickets.entrySet().removeIf(e -> e.getValue().expiraEm().isBefore(agora));
    }
}
