package com.ifpr.backend.dto;

import java.util.UUID;

import com.ifpr.backend.model.Usuario;

public record LoginResponseDTO(
        String token,
        String tipo,
        long expiraEmSegundos,
        UUID id,
        String nome,
        String email) {

    public static LoginResponseDTO de(Usuario usuario, String token, long expiraEmSegundos) {
        return new LoginResponseDTO(token, "Bearer", expiraEmSegundos,
                usuario.getId(), usuario.getNome(), usuario.getEmail());
    }
}
