package com.arktall.rh.shared.authorization;

import com.arktall.rh.membership.membership.MembershipRole;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Anotação de parâmetro, colocada junto de um {@link CompanyContext}, exigindo que o vínculo tenha um dos
 * papéis listados. Sem essa anotação, qualquer funcionário ativo da empresa passa.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    MembershipRole[] value();
}
