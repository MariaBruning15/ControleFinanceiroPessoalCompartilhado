package com.ifpr.backend.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

/**
 * Injeta no controller o UUID do usuário dono do token JWT da requisição.
 *
 * Substitui o antigo cabeçalho "X-Usuario-Id", que qualquer cliente podia forjar
 * (OWASP A01 – Broken Access Control / A07 – Identification and Authentication Failures).
 * Agora a identidade vem do claim "sub" de um token assinado pelo servidor.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@AuthenticationPrincipal(expression = "T(java.util.UUID).fromString(subject)")
public @interface UsuarioAutenticado {
}
