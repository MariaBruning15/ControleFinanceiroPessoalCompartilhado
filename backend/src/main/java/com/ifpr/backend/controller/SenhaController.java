package com.ifpr.backend.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.dto.EsqueciSenhaRequestDTO;
import com.ifpr.backend.dto.RedefinirSenhaRequestDTO;
import com.ifpr.backend.service.EmailService;
import com.ifpr.backend.service.TokenRedefinicaoSenhaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/senha")
public class SenhaController {

    private static final Logger log = LoggerFactory.getLogger(SenhaController.class);

    private final TokenRedefinicaoSenhaService tokenService;
    private final EmailService emailService;

    public SenhaController(TokenRedefinicaoSenhaService tokenService, EmailService emailService) {
        this.tokenService = tokenService;
        this.emailService = emailService;
    }

    @PostMapping("/esqueci-senha")
    public ResponseEntity<String> solicitarRecuperacao(@Valid @RequestBody EsqueciSenhaRequestDTO dto) {
        // Resposta idêntica exista o e-mail ou não (anti-enumeração de usuários).
        tokenService.criarTokenRecuperacao(dto.getEmail()).ifPresent(token -> {
            try {
                emailService.enviarRecuperacaoSenha(dto.getEmail(), token);
            } catch (Exception e) {
                // Falha de SMTP não pode virar uma resposta diferente para o cliente.
                log.error("Falha ao enviar e-mail de recuperação de senha", e);
            }
        });
        return ResponseEntity.ok("Se o e-mail estiver cadastrado, você receberá as instruções.");
    }

    @PostMapping("/redefinir")
    public ResponseEntity<String> redefinirSenha(@Valid @RequestBody RedefinirSenhaRequestDTO dto) {
        tokenService.redefinirSenha(dto.getToken(), dto.getNovaSenha());
        return ResponseEntity.ok("Senha alterada com sucesso.");
    }
}
