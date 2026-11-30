package com.arktall.admission.admission;

import com.arktall.shared.authorization.MemberContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A admissão do lado do admitido ("Bem-vinda à Arktall"). Autorização pela posse da admissão (vínculo aberto do
 * próprio admitido — {@link MemberContext} + {@link AdmissionAccess#forAdmittee}), nunca por papel.
 */
@RestController
@RequestMapping("/api/companies/{companyId}/my-admission")
public class MyAdmissionController {

    private final AdmissionService admissionService;
    private final AdmissionAccess access;
    private final AdmissionViews views;

    public MyAdmissionController(AdmissionService admissionService, AdmissionAccess access, AdmissionViews views) {
        this.admissionService = admissionService;
        this.access = access;
        this.views = views;
    }

    @GetMapping
    public ResponseEntity<AdmissionViews.DetailResponse> mine(MemberContext context) {
        return ResponseEntity.ok(views.detail(access.forAdmittee(context), AdmissionViews.Audience.ADMITTEE));
    }

    @PostMapping("/submit")
    public ResponseEntity<AdmissionViews.DetailResponse> submit(MemberContext context) {
        return ResponseEntity.ok(views.detail(admissionService.submit(context), AdmissionViews.Audience.ADMITTEE));
    }
}
