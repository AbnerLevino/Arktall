package com.arktall.admission.web;

import com.arktall.admission.AdmissionAccess;
import com.arktall.admission.AdmissionClosingService;
import com.arktall.admission.AdmissionDocumentService;
import com.arktall.admission.AdmissionExportService;
import com.arktall.admission.AdmissionFileService;
import com.arktall.admission.AdmissionFormService;
import com.arktall.admission.AdmissionService;
import com.arktall.admission.AdmissionStatus;
import com.arktall.admission.RecordView;
import com.arktall.admission.web.dto.CommentRequest;
import com.arktall.admission.web.dto.DetailResponse;
import com.arktall.admission.web.dto.GenerateRequest;
import com.arktall.admission.web.dto.OptionalCommentRequest;
import com.arktall.admission.web.dto.StartRequest;
import com.arktall.admission.web.dto.StartedResponse;
import com.arktall.admission.web.dto.ReturnMessageResponse;
import com.arktall.admission.AdmissionReturnService;
import com.arktall.admission.AdmissionStepService;
import com.arktall.admission.web.dto.ExamResultRequest;
import com.arktall.admission.web.dto.ScheduleExamRequest;
import com.arktall.admission.web.dto.GroupResponse;
import com.arktall.admission.web.dto.GroupStartedResponse;
import com.arktall.admission.web.dto.StartGroupRequest;
import com.arktall.admission.web.dto.SummaryResponse;
import com.arktall.membership.MembershipRole;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.RequireRole;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** Admissões do lado da empresa: RH (ADMIN/HR) e gestor (MANAGER, só leitura do próprio departamento). */
@RestController
@RequestMapping("/api/companies/{companyId}/admissions")
public class AdmissionController {

    private final AdmissionService admissionService;
    private final AdmissionAccess access;
    private final AdmissionViews views;
    private final AdmissionFormService formService;
    private final AdmissionFileService fileService;
    private final AdmissionReturnService returnService;
    private final AdmissionStepService steps;
    private final AdmissionDocumentService documentService;
    private final AdmissionClosingService closingService;
    private final AdmissionExportService exportService;

    public AdmissionController(AdmissionService admissionService, AdmissionAccess access, AdmissionViews views,
                               AdmissionFormService formService, AdmissionFileService fileService,
                               AdmissionReturnService returnService, AdmissionStepService steps,
                               AdmissionDocumentService documentService, AdmissionClosingService closingService,
                               AdmissionExportService exportService) {
        this.closingService = closingService;
        this.exportService = exportService;
        this.documentService = documentService;
        this.fileService = fileService;
        this.returnService = returnService;
        this.steps = steps;
        this.admissionService = admissionService;
        this.access = access;
        this.views = views;
        this.formService = formService;
    }

    @PostMapping
    public ResponseEntity<StartedResponse> start(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @Valid @RequestBody StartRequest request) {
        AdmissionService.Started started = admissionService.start(context, request.toCommand());
        return ResponseEntity.status(HttpStatus.CREATED).body(new StartedResponse(
                views.detail(started.admission(), AdmissionViews.Audience.HR), started.inviteLink(),
                started.inviteExpiresAt()));
    }

    /** Turma (DEC-RH-101): várias pessoas com os mesmos termos, cada uma com a sua admissão. */
    @PostMapping("/groups")
    public ResponseEntity<GroupStartedResponse> startGroup(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @Valid @RequestBody StartGroupRequest request) {
        AdmissionService.GroupStarted started = admissionService.startGroup(context, request.name(),
                request.terms().toCommand(), request.people().stream()
                        .map(p -> new AdmissionService.GroupPerson(p.name(), p.email(), p.startDate())).toList());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GroupStartedResponse(
                started.group().getId(), started.group().getName(),
                started.admissions().stream().map(s -> new StartedResponse(
                        views.detail(s.admission(), AdmissionViews.Audience.HR), s.inviteLink(),
                        s.inviteExpiresAt())).toList()));
    }

    @GetMapping("/groups/{groupId}")
    public ResponseEntity<GroupResponse> group(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN, MembershipRole.MANAGER}) CompanyContext context,
            @PathVariable UUID groupId) {
        AdmissionService.GroupOverview overview = admissionService.group(context, groupId);
        AdmissionViews.Audience audience = audience(context);
        return ResponseEntity.ok(new GroupResponse(overview.group().getId(), overview.group().getName(),
                overview.group().getEmploymentType(), overview.group().getStartDate(),
                overview.admissions().stream().map(o -> views.summary(o, audience)).toList()));
    }

    @GetMapping
    public ResponseEntity<List<SummaryResponse>> list(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN, MembershipRole.MANAGER}) CompanyContext context,
            @RequestParam(required = false) AdmissionStatus status) {
        AdmissionViews.Audience audience = audience(context);
        return ResponseEntity.ok(admissionService.list(context, status).stream()
                .map(overview -> views.summary(overview, audience)).toList());
    }

    @GetMapping("/{admissionId}")
    public ResponseEntity<DetailResponse> detail(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN, MembershipRole.MANAGER}) CompanyContext context,
            @PathVariable UUID admissionId) {
        return ResponseEntity.ok(views.detail(access.forViewer(context, admissionId), audience(context)));
    }

    /** Gera um link de convite novo (o anterior deixa de valer). */
    @PostMapping("/{admissionId}/invite")
    public ResponseEntity<StartedResponse> reissueInvite(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId) {
        AdmissionService.Started started = admissionService.reissueInvite(context, admissionId);
        return ResponseEntity.ok(new StartedResponse(views.detail(started.admission(), AdmissionViews.Audience.HR),
                started.inviteLink(), started.inviteExpiresAt()));
    }

    @PostMapping("/{admissionId}/items/{itemId}/approve")
    public ResponseEntity<DetailResponse> approve(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @PathVariable UUID itemId) {
        admissionService.approveItem(context, admissionId, itemId);
        return hrDetail(context, admissionId);
    }

    @PostMapping("/{admissionId}/items/{itemId}/return")
    public ResponseEntity<DetailResponse> returnItem(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @PathVariable UUID itemId, @Valid @RequestBody CommentRequest request) {
        admissionService.returnItem(context, admissionId, itemId, request.text());
        return hrDetail(context, admissionId);
    }

    @PostMapping("/{admissionId}/items/{itemId}/waive")
    public ResponseEntity<DetailResponse> waive(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @PathVariable UUID itemId, @Valid @RequestBody CommentRequest request) {
        admissionService.waiveItem(context, admissionId, itemId, request.text());
        return hrDetail(context, admissionId);
    }

    /**
     * Gera os documentos da empresa a partir dos dados (contrato, termo de estágio, ficha de registro, termo de
     * equipamento). Sem {@code itemIds}: todos os pendentes; com {@code itemIds}: regera só esses (correção).
     */
    @PostMapping("/{admissionId}/documents/generate")
    public ResponseEntity<DetailResponse> generate(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @Valid @RequestBody(required = false) GenerateRequest request) {
        GenerateRequest r = request == null ? new GenerateRequest(null, null) : request;
        documentService.generate(context, admissionId, r.itemIds(), r.equipmentDescription());
        return hrDetail(context, admissionId);
    }

    /**
     * Pacote ao contador (ZIP): documentos aprovados + ficha em CSV, sem dados sensíveis salvo pedido explícito. Muda
     * o estado para WITH_ACCOUNTANT, por isso é POST (DEC-RH-71).
     */
    @PostMapping("/{admissionId}/export")
    public ResponseEntity<byte[]> export(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @RequestParam(defaultValue = "false") boolean includeSensitive) {
        AdmissionExportService.Export export = exportService.export(context, admissionId, includeSensitive);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(export.fileName(), StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(export.content());
    }

    /** O contador apontou problema: volta para a revisão. */
    @PostMapping("/{admissionId}/reopen")
    public ResponseEntity<DetailResponse> reopen(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @RequestBody(required = false) OptionalCommentRequest request) {
        closingService.reopen(context, admissionId, request == null ? null : request.text());
        return hrDetail(context, admissionId);
    }

    /** Conclui: colaborador ativo, contrato criado, eventos publicados — tudo na mesma transação. */
    @PostMapping("/{admissionId}/conclude")
    public ResponseEntity<DetailResponse> conclude(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId) {
        closingService.conclude(context, admissionId);
        return hrDetail(context, admissionId);
    }

    @PostMapping("/{admissionId}/cancel")
    public ResponseEntity<DetailResponse> cancel(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @Valid @RequestBody CommentRequest request) {
        closingService.cancel(context, admissionId, request.text());
        return hrDetail(context, admissionId);
    }

    /** Versão assinada de um documento gerado (contrato assinado fora), ligada ao gerado. */
    @PostMapping(value = "/{admissionId}/items/{itemId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DetailResponse> uploadSigned(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @PathVariable UUID itemId, @RequestParam("file") MultipartFile file)
            throws IOException {
        fileService.uploadSignedByHr(context, admissionId, itemId, file.getOriginalFilename(), file.getBytes());
        return hrDetail(context, admissionId);
    }

    /** Marca o item para devolver no próximo lote (DEC-RH-91); a pessoa só vê quando o lote for enviado. */
    @PutMapping("/{admissionId}/items/{itemId}/return-mark")
    public ResponseEntity<DetailResponse> markReturn(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @PathVariable UUID itemId, @Valid @RequestBody CommentRequest request) {
        returnService.mark(context, admissionId, itemId, request.text());
        return hrDetail(context, admissionId);
    }

    @DeleteMapping("/{admissionId}/items/{itemId}/return-mark")
    public ResponseEntity<DetailResponse> unmarkReturn(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @PathVariable UUID itemId) {
        returnService.unmark(context, admissionId, itemId);
        return hrDetail(context, admissionId);
    }

    /** Envia o lote de devoluções de uma vez (DEC-RH-110). */
    @PostMapping("/{admissionId}/return-batch")
    public ResponseEntity<DetailResponse> sendReturnBatch(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId) {
        returnService.sendBatch(context, admissionId);
        return hrDetail(context, admissionId);
    }

    /** A mensagem pronta do aviso de devolução: assunto, HTML com a marca da empresa e texto simples. */
    @GetMapping("/{admissionId}/return-message")
    public ResponseEntity<ReturnMessageResponse> returnMessage(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId) {
        AdmissionReturnService.Message m = returnService.message(context, admissionId);
        return ResponseEntity.ok(new ReturnMessageResponse(m.subject(), m.html(), m.text(), m.count()));
    }

    /** Agenda do exame admissional (clínica e data). */
    @PutMapping("/{admissionId}/medical-exam")
    public ResponseEntity<DetailResponse> scheduleExam(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @Valid @RequestBody ScheduleExamRequest request) {
        steps.schedule(context, admissionId, request.clinic(), request.scheduledAt());
        return hrDetail(context, admissionId);
    }

    /** Resultado do ASO: apto aprova o ASO; inapto trava as assinaturas (DEC-RH-111). */
    @PostMapping("/{admissionId}/medical-exam/result")
    public ResponseEntity<DetailResponse> examResult(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @Valid @RequestBody ExamResultRequest request) {
        steps.recordResult(context, admissionId, request.result(), request.notes());
        return hrDetail(context, admissionId);
    }

    /** Recibo do registro no eSocial: fecha a tarefa do registro (DEC-RH-111). */
    @PostMapping(value = "/{admissionId}/registration-receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DetailResponse> registrationReceipt(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId, @RequestParam("file") MultipartFile file) throws IOException {
        steps.receipt(context, admissionId, file.getOriginalFilename(), file.getBytes());
        return hrDetail(context, admissionId);
    }

    /** Ficha do admitido para o RH: CPF, conta e Pix mascarados, sem dados sensíveis. */
    @GetMapping("/{admissionId}/record")
    public ResponseEntity<RecordView> record(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId) {
        return ResponseEntity.ok(formService.recordForHr(context, admissionId));
    }

    /** Ficha completa com dados sensíveis: toda leitura fica na auditoria (VIEW_SENSITIVE). */
    @GetMapping("/{admissionId}/record/sensitive")
    public ResponseEntity<RecordView> sensitive(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID admissionId) {
        return ResponseEntity.ok(formService.sensitiveForHr(context, admissionId));
    }

    ResponseEntity<DetailResponse> hrDetail(CompanyContext context, UUID admissionId) {
        return ResponseEntity.ok(views.detail(access.forHr(context, admissionId), AdmissionViews.Audience.HR));
    }

    static AdmissionViews.Audience audience(CompanyContext context) {
        return AdmissionAccess.isHr(context) ? AdmissionViews.Audience.HR : AdmissionViews.Audience.MANAGER;
    }
}
