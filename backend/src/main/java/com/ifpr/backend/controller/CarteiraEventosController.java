package com.ifpr.backend.controller;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.ifpr.backend.security.UsuarioAutenticado;
import com.ifpr.backend.service.CarteiraEventosService;

@RestController
@RequestMapping("/carteiras/{walletId}/eventos")
public class CarteiraEventosController {

    private final CarteiraEventosService eventosService;

    public CarteiraEventosController(CarteiraEventosService eventosService) {
        this.eventosService = eventosService;
    }

    /**
     * Passo 1: o cliente (autenticado com Bearer) pede um ticket de uso único, válido por 30 s.
     * Só membros da carteira recebem ticket.
     */
    @PostMapping("/ticket")
    public Map<String, String> emitirTicket(@PathVariable UUID walletId,
                                            @UsuarioAutenticado UUID usuarioId) {
        return Map.of("ticket", eventosService.emitirTicket(walletId, usuarioId));
    }

    /**
     * Passo 2: canal SSE da carteira. O EventSource do navegador não permite cabeçalhos
     * personalizados, então a autenticação é feita pelo ticket da query string (uso único).
     * Antes, o id do usuário ia na URL e qualquer pessoa que o conhecesse podia assistir à carteira.
     */
    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter assinar(@PathVariable UUID walletId, @RequestParam String ticket) {
        return eventosService.inscreverComTicket(walletId, ticket);
    }
}
