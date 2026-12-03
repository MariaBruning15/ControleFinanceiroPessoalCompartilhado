package com.ifpr.backend.exception;

/** Falha em serviço externo (ex.: Gemini). A mensagem NÃO é exibida ao cliente; só vai para o log. */
public class ServicoIndisponivelException extends RuntimeException {
    public ServicoIndisponivelException(String message) {
        super(message);
    }

    public ServicoIndisponivelException(String message, Throwable cause) {
        super(message, cause);
    }
}
