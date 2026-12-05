package com.arktall.admission.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Turma (DEC-RH-101): nome, termos comuns e as pessoas (de 2 a 50). */
public record StartGroupRequest(@NotBlank @Size(max = 120) String name,
                                @NotNull @Valid GroupTermsRequest terms,
                                @NotNull @Size(min = 2, max = 50) List<@Valid GroupPersonRequest> people) {
}
