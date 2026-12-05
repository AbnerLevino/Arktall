package com.arktall.admission.web;

import com.arktall.admission.AdmissionAccess;
import com.arktall.admission.AdmissionFileService;
import com.arktall.admission.AdmissionStepService;
import com.arktall.admission.AdmissionFormService;
import com.arktall.admission.AdmissionService;
import com.arktall.admission.RecordView;
import com.arktall.admission.web.dto.DetailResponse;
import com.arktall.shared.authorization.MemberContext;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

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
    private final AdmissionFormService formService;
    private final AdmissionFileService fileService;
    private final AdmissionStepService steps;

    public MyAdmissionController(AdmissionService admissionService, AdmissionAccess access, AdmissionViews views,
                                 AdmissionFormService formService, AdmissionFileService fileService,
                                 AdmissionStepService steps) {
        this.fileService = fileService;
        this.steps = steps;
        this.admissionService = admissionService;
        this.access = access;
        this.views = views;
        this.formService = formService;
    }

    @GetMapping
    public ResponseEntity<DetailResponse> mine(MemberContext context) {
        return ResponseEntity.ok(views.detail(access.forAdmittee(context), AdmissionViews.Audience.ADMITTEE));
    }

    @PostMapping("/submit")
    public ResponseEntity<DetailResponse> submit(MemberContext context) {
        return ResponseEntity.ok(views.detail(admissionService.submit(context), AdmissionViews.Audience.ADMITTEE));
    }

    /** Salva o formulário de um item (salvamento automático por seção); o item passa a "enviado". */
    @PutMapping("/items/{itemId}/form")
    public ResponseEntity<DetailResponse> saveForm(MemberContext context, @PathVariable UUID itemId,
                                                                  @RequestBody JsonNode body) {
        formService.saveForm(context, itemId, body);
        return mine(context);
    }

    /** A própria ficha, para pré-preencher os formulários. */
    @GetMapping("/record")
    public ResponseEntity<RecordView> record(MemberContext context) {
        return ResponseEntity.ok(formService.ownRecord(context));
    }

    /** Envio de arquivo de um item (multipart, campo "file"). Tipo real e tamanho conferidos no servidor. */
    @PostMapping(value = "/items/{itemId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DetailResponse> upload(MemberContext context, @PathVariable UUID itemId,
                                                                @RequestParam("file") MultipartFile file)
            throws IOException {
        fileService.uploadByAdmittee(context, itemId, file.getOriginalFilename(), file.getBytes());
        return mine(context);
    }

    /** Aceite eletrônico simples (registra data, IP, navegador e o documento aceito). */
    @PostMapping("/items/{itemId}/acknowledge")
    public ResponseEntity<DetailResponse> acknowledge(MemberContext context,
                                                                     @PathVariable UUID itemId) {
        fileService.acknowledge(context, itemId);
        return mine(context);
    }

    /** Assinatura com aceite simples do documento gerado (fatia 5); travada sem ASO apto (NR-7). */
    @PostMapping("/items/{itemId}/sign")
    public ResponseEntity<DetailResponse> sign(MemberContext context, @PathVariable UUID itemId) {
        steps.sign(context, itemId);
        return mine(context);
    }
}
