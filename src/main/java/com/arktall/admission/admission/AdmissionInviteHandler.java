package com.arktall.admission.admission;

import com.arktall.membership.invite.CompanyInvite;
import com.arktall.membership.invite.InviteAcceptedHandler;
import com.arktall.membership.invite.InvitePurpose;
import com.arktall.membership.membership.Membership;
import org.springframework.stereotype.Component;

/** Ponto de encaixe do convite (DEC-RH-67): no aceite, o vínculo CANDIDATE é ligado à admissão. */
@Component
public class AdmissionInviteHandler implements InviteAcceptedHandler {

    private final AdmissionService admissionService;

    public AdmissionInviteHandler(AdmissionService admissionService) {
        this.admissionService = admissionService;
    }

    @Override
    public InvitePurpose purpose() {
        return InvitePurpose.ADMISSION;
    }

    @Override
    public void onAccepted(CompanyInvite invite, Membership membership) {
        admissionService.linkAcceptedInvite(invite.getSubjectId(), membership);
    }
}
