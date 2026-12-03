package com.ifpr.backend.controller;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.dto.AlterarSenhaRequestDTO;
import com.ifpr.backend.dto.AtualizarUsuarioRequestDTO;
import com.ifpr.backend.dto.UsuarioResponseDTO;
import com.ifpr.backend.model.Usuario;
import com.ifpr.backend.security.UsuarioAutenticado;
import com.ifpr.backend.service.UsuarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioResponseDTO> me(@UsuarioAutenticado UUID usuarioId) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId);
        return ResponseEntity.ok(new UsuarioResponseDTO(usuario));
    }

    @PutMapping("/me")
    public ResponseEntity<UsuarioResponseDTO> atualizarPerfil(@UsuarioAutenticado UUID usuarioId,
                                                             @Valid @RequestBody AtualizarUsuarioRequestDTO dto) {
        Usuario atualizado = usuarioService.atualizarPerfil(usuarioId, dto.getNome());
        return ResponseEntity.ok(new UsuarioResponseDTO(atualizado));
    }

    @PatchMapping("/me/password")
    public ResponseEntity<Map<String, String>> alterarSenha(@UsuarioAutenticado UUID usuarioId,
                                                            @Valid @RequestBody AlterarSenhaRequestDTO dto) {
        usuarioService.alterarSenha(usuarioId, dto.getCurrentPassword(), dto.getNewPassword());
        return ResponseEntity.ok(Map.of("message", "Senha alterada com sucesso."));
    }
}