package com.arktall.identity.session.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record OpenSessionRequest(@NotBlank @Email String email, @NotBlank String password) {
}
