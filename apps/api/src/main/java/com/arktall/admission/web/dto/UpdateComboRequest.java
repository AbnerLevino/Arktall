package com.arktall.admission.web.dto;

import jakarta.validation.constraints.NotNull;

/** Política da empresa para o combo; nulos = padrão do combo. */
public record UpdateComboRequest(@NotNull Boolean enabled, Boolean medicalExam, Boolean signatures,
                                 Integer trialFirstDays, Integer trialSecondDays) {
}
