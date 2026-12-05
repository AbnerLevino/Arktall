package com.arktall.admission;

import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.core.document.Document;
import com.arktall.core.file.FileService;
import com.arktall.core.file.StoredFile;
import com.arktall.membership.record.EmployeeBankAccount;
import com.arktall.membership.record.EmployeeDependent;
import com.arktall.membership.record.EmployeeRecord;
import com.arktall.membership.record.EmployeeRecordService;
import com.arktall.membership.record.EmployeeSensitiveData;
import com.arktall.shared.authorization.CompanyContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Pacote ao contador, v1 (ADMISSAO-TECNICO §9): ZIP com os documentos aprovados (só a versão em vigor de cada item)
 * e planilhas CSV da ficha e dos dependentes. Sem dados sensíveis por padrão; com {@code includeSensitive}, a
 * leitura também fica na auditoria. A admissão vai para WITH_ACCOUNTANT.
 */
@Service
public class AdmissionExportService {

    private final AdmissionAccess access;
    private final AdmissionService admissionService;
    private final AdmissionClosingService closingService;
    private final AdmissionFileService admissionFiles;
    private final AdmissionRepository admissionRepository;
    private final EmployeeRecordService recordService;
    private final FileService fileService;
    private final AuditService auditService;

    private final AdmissionStepService steps;

    public AdmissionExportService(AdmissionAccess access, AdmissionService admissionService,
                                  AdmissionClosingService closingService, AdmissionFileService admissionFiles,
                                  AdmissionRepository admissionRepository, EmployeeRecordService recordService,
                                  FileService fileService, AuditService auditService, AdmissionStepService steps) {
        this.access = access;
        this.admissionService = admissionService;
        this.closingService = closingService;
        this.admissionFiles = admissionFiles;
        this.admissionRepository = admissionRepository;
        this.recordService = recordService;
        this.fileService = fileService;
        this.auditService = auditService;
        this.steps = steps;
    }

    @Transactional
    public Export export(CompanyContext hr, UUID admissionId, boolean includeSensitive) {
        Admission admission = access.forHr(hr, admissionId);
        AdmissionStateMachine.next(admission.getStatus(), AdmissionAction.EXPORT);
        closingService.requireAllRequiredResolved(admission);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        List<String> included = new ArrayList<>();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            Set<String> names = new HashSet<>();
            for (ItemView view : admissionService.details(admission).items()) {
                if (view.item().getStatus() != ItemStatus.APPROVED) {
                    continue;
                }
                Optional<Document> document = admissionFiles.latest(view.item().getId());
                if (document.isEmpty()) {
                    continue;
                }
                StoredFile file = fileService.find(admission.getCompanyId(), document.get().getFileId());
                String name = unique(names, "documentos/" + view.requirement().getCode().toLowerCase()
                        + "-" + file.getOriginalName());
                zip.putNextEntry(new ZipEntry(name));
                try (InputStream in = fileService.readInternal(file)) {
                    in.transferTo(zip);
                }
                zip.closeEntry();
                included.add(name);
            }
            EmployeeRecordService.Snapshot snapshot = recordService.snapshot(admission.getMembershipId());
            Optional<EmployeeSensitiveData> sensitive = includeSensitive
                    ? recordService.sensitive(admission.getMembershipId()) : Optional.empty();
            write(zip, "ficha.csv", fichaCsv(admission, snapshot, sensitive, includeSensitive));
            write(zip, "dependentes.csv", dependentsCsv(snapshot.dependents()));
            write(zip, "LEIA-ME.txt", readme(admission, included, includeSensitive));
        } catch (IOException ex) {
            throw new UncheckedIOException("Falha ao montar o pacote", ex);
        }
        byte[] zipBytes = bytes.toByteArray();

        Instant now = Instant.now();
        admission.apply(AdmissionAction.EXPORT, now);
        admissionRepository.save(admission);
        // O registro vira tarefa com o prazo da lei; o recibo a fecha (DEC-RH-111).
        steps.openRegistration(hr, admission);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("documents", included.size());
        details.put("includeSensitive", includeSensitive);
        details.put("sha256", sha256(zipBytes));
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.EXPORT, AdmissionService.ENTITY,
                admission.getId(), details);
        if (includeSensitive) {
            auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.VIEW_SENSITIVE,
                    AdmissionService.ENTITY, admission.getId(), Map.of("scope", "export"));
        }
        String fileName = "admissao-" + slug(admission.getInviteeName()) + "-" + LocalDate.now() + ".zip";
        return new Export(fileName, zipBytes);
    }

    private static String fichaCsv(Admission a, EmployeeRecordService.Snapshot s,
                                   Optional<EmployeeSensitiveData> sensitive, boolean includeSensitive) {
        EmployeeRecord r = s.record();
        EmployeeBankAccount b = s.bankAccount();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("nome", r == null ? null : r.getFullName());
        row.put("nome_social", r == null ? null : r.getSocialName());
        row.put("cpf", r == null ? null : r.getCpf());
        row.put("pis_nis", r == null ? null : r.getPisNis());
        row.put("nascimento", r == null ? null : r.getBirthDate());
        row.put("nacionalidade", r == null ? null : r.getNationality());
        row.put("naturalidade", r == null ? null : r.getBirthplace());
        row.put("estado_civil", r == null ? null : r.getMaritalStatus());
        row.put("escolaridade", r == null ? null : r.getEducationLevel());
        row.put("nome_mae", r == null ? null : r.getMotherName());
        row.put("cep", r == null ? null : r.getPostalCode());
        row.put("logradouro", r == null ? null : r.getStreet());
        row.put("numero", r == null ? null : r.getNumber());
        row.put("complemento", r == null ? null : r.getComplement());
        row.put("bairro", r == null ? null : r.getDistrict());
        row.put("cidade", r == null ? null : r.getCity());
        row.put("uf", r == null ? null : r.getState());
        row.put("telefone", r == null ? null : r.getPhone());
        row.put("email_pessoal", r == null ? null : r.getPersonalEmail());
        row.put("vale_transporte", r == null ? null : r.getTransportVoucherOptIn());
        row.put("tipo_contrato", a.getEmploymentType());
        row.put("cargo", a.getJobTitle());
        row.put("inicio", a.getStartDate());
        row.put("fim_previsto", a.getEndDate());
        row.put("salario", a.getSalaryAmount());
        row.put("jornada_semanal", a.getWeeklyHours());
        row.put("valor_contrato_pj", a.getContractValue());
        row.put("banco", b == null ? null : b.getBankCode());
        row.put("agencia", b == null ? null : b.getBranch());
        row.put("conta", b == null ? null : b.getAccountNumber());
        row.put("tipo_conta", b == null ? null : b.getAccountType());
        row.put("pix", b == null ? null : b.getPixKey());
        if (includeSensitive) {
            row.put("raca_cor", sensitive.map(EmployeeSensitiveData::getRaceColor).orElse(null));
            row.put("pcd", sensitive.map(EmployeeSensitiveData::getHasDisability).orElse(null));
            row.put("tipo_deficiencia", sensitive.map(EmployeeSensitiveData::getDisabilityType).orElse(null));
        }
        return csv(List.copyOf(row.keySet()), List.of(new ArrayList<>(row.values())));
    }

    private static String dependentsCsv(List<EmployeeDependent> dependents) {
        List<List<Object>> rows = dependents.stream().map(d -> List.<Object>of(d.getFullName(),
                String.valueOf(d.getBirthDate()), d.getCpf() == null ? "" : d.getCpf(), d.getRelationship(),
                d.isForIncomeTax(), d.isForFamilyAllowance())).toList();
        return csv(List.of("nome", "nascimento", "cpf", "parentesco", "dependente_ir", "salario_familia"), rows);
    }

    /** CSV para o Excel brasileiro: UTF-8 com BOM, separador ";", aspas em todo campo. */
    static String csv(List<String> header, List<List<Object>> rows) {
        StringBuilder out = new StringBuilder("﻿");
        out.append(String.join(";", header.stream().map(AdmissionExportService::quote).toList())).append("\r\n");
        for (List<Object> row : rows) {
            out.append(String.join(";", row.stream().map(v -> quote(v == null ? "" : v.toString())).toList()))
                    .append("\r\n");
        }
        return out.toString();
    }

    private static String quote(String value) {
        String safe = value;
        // proteção contra injeção de fórmula ao abrir no Excel
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private static String readme(Admission a, List<String> included, boolean includeSensitive) {
        return """
                Pacote de admissão gerado pelo Arktall em %s.
                Admitido(a): %s · Início: %s · Contrato: %s

                Documentos aprovados (%d):
                %s

                ficha.csv: ficha de registro e dados bancários%s.
                dependentes.csv: dependentes informados.
                Dados pessoais: use só para a contratação e guarde com segurança (LGPD).
                """.formatted(LocalDate.now(), a.getInviteeName(), a.getStartDate(), a.getEmploymentType(),
                included.size(), included.isEmpty() ? "-" : String.join("\n", included),
                includeSensitive ? ", com raça/cor e deficiência (dados sensíveis)" : ", sem dados sensíveis");
    }

    private static void write(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String unique(Set<String> names, String name) {
        String candidate = name;
        for (int i = 2; !names.add(candidate); i++) {
            int dot = name.lastIndexOf('.');
            candidate = dot < 0 ? name + "-" + i : name.substring(0, dot) + "-" + i + name.substring(dot);
        }
        return candidate;
    }

    private static String slug(String name) {
        String s = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase().replaceAll("[^a-z0-9]+", "-");
        return s.replaceAll("(^-|-$)", "");
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public record Export(String fileName, byte[] content) {
    }
}
