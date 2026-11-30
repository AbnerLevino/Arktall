package com.arktall.admission.admission;

import com.arktall.membership.membership.MembershipRole;
import com.arktall.shared.authorization.CompanyContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Cards do Início sobre admissão (A10; ADMISSAO-TECNICO §5.3), no contrato de cards da casca (DEC-RH-60):
 * RH — "N admissões aguardando sua revisão" e "Fulana começa segunda — 2 pendências"; gestor — "Fulana começa no
 * seu time segunda-feira". Colaborador comum recebe a lista vazia.
 */
@RestController
@RequestMapping("/api/companies/{companyId}/home/admissions")
public class AdmissionHomeController {

    static final int SOON_DAYS = 7;
    static final int TEAM_DAYS = 14;

    private final AdmissionService admissionService;

    public AdmissionHomeController(AdmissionService admissionService) {
        this.admissionService = admissionService;
    }

    @GetMapping
    public ResponseEntity<HomeResponse> home(CompanyContext context) {
        LocalDate today = LocalDate.now();
        MembershipRole role = context.membership().getRole();
        if (role == MembershipRole.MEMBER) {
            return ResponseEntity.ok(new HomeResponse(0, 0, List.of(), List.of()));
        }
        List<AdmissionService.Overview> visible = admissionService.list(context, null);
        if (AdmissionAccess.isHr(context)) {
            int awaitingReview = (int) visible.stream()
                    .filter(o -> o.admission().getStatus() == AdmissionStatus.IN_REVIEW).count();
            int awaitingAdmittee = (int) visible.stream()
                    .filter(o -> o.admission().getStatus() == AdmissionStatus.AWAITING_ADMITTEE
                            || o.admission().getStatus() == AdmissionStatus.RETURNED).count();
            List<StartingSoon> soon = visible.stream()
                    .filter(o -> !o.admission().getStatus().isTerminal() && o.progress().pending() > 0)
                    .filter(o -> !o.admission().getStartDate().isBefore(today)
                            && !o.admission().getStartDate().isAfter(today.plusDays(SOON_DAYS)))
                    .sorted(Comparator.comparing(o -> o.admission().getStartDate()))
                    .map(o -> new StartingSoon(o.admission().getId(), o.admission().getInviteeName(),
                            o.admission().getStartDate(), o.progress().pending(), o.admission().getStatus()))
                    .toList();
            return ResponseEntity.ok(new HomeResponse(awaitingReview, awaitingAdmittee, soon, List.of()));
        }
        List<ArrivingInTeam> arriving = visible.stream()
                .filter(o -> o.admission().getStatus() != AdmissionStatus.CANCELLED)
                .filter(o -> !o.admission().getStartDate().isBefore(today)
                        && !o.admission().getStartDate().isAfter(today.plusDays(TEAM_DAYS)))
                .sorted(Comparator.comparing(o -> o.admission().getStartDate()))
                .map(o -> new ArrivingInTeam(o.admission().getId(), o.admission().getInviteeName(),
                        o.admission().getJobTitle(), o.admission().getStartDate(), o.admission().getDepartmentId(),
                        o.admission().getStatus() == AdmissionStatus.CONCLUDED))
                .toList();
        return ResponseEntity.ok(new HomeResponse(0, 0, List.of(), arriving));
    }

    public record HomeResponse(int awaitingReview, int awaitingAdmittee, List<StartingSoon> startingSoon,
                               List<ArrivingInTeam> arrivingInMyTeam) {
    }

    public record StartingSoon(UUID admissionId, String name, LocalDate startDate, int pendingItems,
                               AdmissionStatus status) {
    }

    public record ArrivingInTeam(UUID admissionId, String name, String jobTitle, LocalDate startDate,
                                 UUID departmentId, boolean ready) {
    }
}
