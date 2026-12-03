package com.ifpr.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.backend.exception.RegraNegocioException;
import com.ifpr.backend.model.TokenRedefinicaoSenha;
import com.ifpr.backend.model.Usuario;
import com.ifpr.backend.repository.TokenRedefinicaoSenhaRepository;
import com.ifpr.backend.repository.UsuarioRepository;

@Service
public class TokenRedefinicaoSenhaService {

    private static final String MSG_TOKEN_INVALIDO = "Link de redefinição inválido ou expirado. Solicite um novo.";
    private static final int VALIDADE_MINUTOS = 30;

    private final TokenRedefinicaoSenhaRepository tokenRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    public TokenRedefinicaoSenhaService(TokenRedefinicaoSenhaRepository tokenRepository,
                                        UsuarioRepository usuarioRepository,
                                        PasswordEncoder passwordEncoder) {
        this.tokenRepository = tokenRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Gera o token de recuperação. Devolve vazio quando o e-mail não existe, e o controller
     * responde igual nos dois casos (não permite descobrir quais e-mails estão cadastrados).
     * O banco guarda só o HASH do token: um vazamento da tabela não permite sequestrar contas.
     */
    @Transactional
    public Optional<String> criarTokenRecuperacao(String email) {
        return usuarioRepository.findByEmail(email).map(usuario -> {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String tokenBruto = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

            tokenRepository.save(new TokenRedefinicaoSenha(
                    usuario, hash(tokenBruto), LocalDateTime.now().plusMinutes(VALIDADE_MINUTOS)));
            return tokenBruto;
        });
    }

    @Transactional
    public void redefinirSenha(String tokenBruto, String novaSenha) {
        TokenRedefinicaoSenha tokenEntidade = tokenRepository.findByToken(hash(tokenBruto))
                .orElseThrow(() -> new RegraNegocioException(MSG_TOKEN_INVALIDO));

        // Mesma mensagem para inexistente / usado / expirado: não ajuda quem está adivinhando.
        if (tokenEntidade.isUtilizado() || tokenEntidade.isExpirado()) {
            throw new RegraNegocioException(MSG_TOKEN_INVALIDO);
        }

        Usuario usuario = tokenEntidade.getUsuario();
        usuario.setSenha(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(usuario);

        tokenEntidade.setUtilizado(true);
        tokenRepository.save(tokenEntidade);
    }

    private static String hash(String valor) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha256.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }
}
