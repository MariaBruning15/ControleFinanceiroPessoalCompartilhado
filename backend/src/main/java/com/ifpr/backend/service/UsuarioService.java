package com.ifpr.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.backend.exception.CredenciaisInvalidasException;
import com.ifpr.backend.exception.RegraNegocioException;
import com.ifpr.backend.exception.ResourceNotFoundException;
import com.ifpr.backend.exception.SenhaIncorretaException;
import com.ifpr.backend.model.Usuario;
import com.ifpr.backend.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    /** Hash de uma senha descartável: usado para gastar o mesmo tempo quando o e-mail não existe. */
    private final String hashFalso;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.hashFalso = passwordEncoder.encode("senha-descartavel-para-igualar-tempo");
    }

    @Transactional
    public Usuario cadastrar(Usuario usuario) {
        if (usuarioRepository.existsByEmail(usuario.getEmail())) {
            throw new RegraNegocioException("E-mail já cadastrado no sistema.");
        }
        usuario.setSenha(passwordEncoder.encode(usuario.getSenha()));
        return usuarioRepository.save(usuario);
    }

    /**
     * Valida e-mail/senha. Erro SEMPRE genérico (não revela se o e-mail existe) e com tempo
     * semelhante nos dois casos (evita enumeração de usuários por timing).
     */
    @Transactional
    public Usuario autenticar(String email, String senhaDigitada) {
        Usuario usuario = (email == null) ? null : usuarioRepository.findByEmail(email.trim()).orElse(null);

        String hash = (usuario != null) ? usuario.getSenha() : hashFalso;
        boolean senhaOk = verificarSenha(senhaDigitada, hash);

        if (usuario == null || !senhaOk) {
            throw new CredenciaisInvalidasException("E-mail ou senha inválidos.");
        }

        // Migração transparente: contas antigas (senha em texto puro) ganham hash BCrypt no 1º login.
        if (!ehHashBcrypt(usuario.getSenha())) {
            usuario.setSenha(passwordEncoder.encode(senhaDigitada));
            usuarioRepository.save(usuario);
        }
        return usuario;
    }

    public Usuario buscarPorId(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com o ID fornecido."));
    }

    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com o e-mail fornecido."));
    }

    @Transactional
    public Usuario atualizarPerfil(UUID usuarioId, String novoNome) {
        Usuario usuario = buscarPorId(usuarioId);
        usuario.setNome(novoNome);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public void alterarSenha(UUID usuarioId, String senhaAtual, String novaSenha) {
        Usuario usuario = buscarPorId(usuarioId);

        if (!verificarSenha(senhaAtual, usuario.getSenha())) {
            throw new SenhaIncorretaException("A senha atual está incorreta.");
        }

        usuario.setSenha(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(usuario);
    }

    // ---------- internos ----------

    private boolean ehHashBcrypt(String armazenada) {
        return armazenada != null && armazenada.startsWith("$2");
    }

    private boolean verificarSenha(String digitada, String armazenada) {
        if (digitada == null || armazenada == null) {
            return false;
        }
        if (ehHashBcrypt(armazenada)) {
            return passwordEncoder.matches(digitada, armazenada);
        }
        // Registro legado em texto puro (só até migrar no login). Comparação em tempo constante.
        return MessageDigest.isEqual(
                digitada.getBytes(StandardCharsets.UTF_8),
                armazenada.getBytes(StandardCharsets.UTF_8));
    }
}