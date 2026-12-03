package com.arktall.admission.web.dto;

import java.util.List;

public record HomeResponse(int awaitingReview, int awaitingAdmittee, List<StartingSoon> startingSoon,
                           List<ArrivingInTeam> arrivingInMyTeam) {
}
