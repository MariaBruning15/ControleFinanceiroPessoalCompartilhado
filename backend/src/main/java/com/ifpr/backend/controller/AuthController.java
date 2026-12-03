package com.ifpr.backend.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.dto.LoginRequestDTO;
import com.ifpr.backend.dto.LoginResponseDTO;
import com.ifpr.backend.dto.UsuarioRequestDTO;
import com.ifpr.backend.dto.UsuarioResponseDTO;
import com.ifpr.backend.exception.CredenciaisInvalidasException;
import com.ifpr.backend.model.Usuario;
import com.ifpr.backend.security.JwtService;
import com.ifpr.backend.service.UsuarioService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UsuarioService usuarioService;
    private final JwtService jwtService;

    public AuthController(UsuarioService usuarioService, JwtService jwtService) {
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioResponseDTO> registrar(@Valid @RequestBody UsuarioRequestDTO dto) {
        Usuario usuario = new Usuario(dto.getNome(), dto.getEmail(), dto.getSenha());
        Usuario salvo = usuarioService.cadastrar(usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(new UsuarioResponseDTO(salvo));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO dto,
                                                  HttpServletRequest request) {
        try {
            Usuario usuario = usuarioService.autenticar(dto.getEmail(), dto.getSenha());
            String token = jwtService.gerar(usuario.getId());
            log.info("Login realizado: usuario={}", usuario.getId());
            return ResponseEntity.ok(LoginResponseDTO.de(usuario, token, jwtService.getValidadeSegundos()));
        } catch (CredenciaisInvalidasException e) {
            // Registro de falhas (A09): permite detectar força bruta. Não grava e-mail nem senha.
            log.warn("Falha de login a partir de {}", request.getRemoteAddr());
            throw e;
        }
    }
}
