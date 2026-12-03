package com.ifpr.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Entrada do login. Antes o controller recebia a entidade Usuario diretamente (mass assignment). */
public class LoginRequestDTO {

    @NotBlank(message = "O e-mail é obrigatório.")
    @Email(message = "Formato de e-mail inválido.")
    @Size(max = 150, message = "E-mail muito longo.")
    private String email;

    @NotBlank(message = "A senha é obrigatória.")
    @Size(max = 72, message = "Senha muito longa.")
    private String senha;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
}
