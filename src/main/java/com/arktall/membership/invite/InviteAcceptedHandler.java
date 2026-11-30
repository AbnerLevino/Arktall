package com.arktall.membership.invite;

import com.arktall.membership.membership.Membership;

/**
 * Ponto de encaixe para um módulo reagir ao aceite de um convite da sua finalidade, na mesma transação (ex.: a
 * admissão liga o vínculo CANDIDATE recém-criado à admissão). Inversão de dependência: o núcleo não conhece o
 * módulo; o módulo implementa esta interface.
 */
public interface InviteAcceptedHandler {

    InvitePurpose purpose();

    void onAccepted(CompanyInvite invite, Membership membership);
}
