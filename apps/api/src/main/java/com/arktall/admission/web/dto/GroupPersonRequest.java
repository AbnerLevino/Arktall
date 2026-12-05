package com.arktall.admission.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Uma pessoa da turma; {@code startDate} vazio = a data da turma. */
public record GroupPersonRequest(@NotBlank @Size(max = 150) String name,
                                 @NotBlank @Email @Size(max = 254) String email,
                                 LocalDate startDate) {
}
