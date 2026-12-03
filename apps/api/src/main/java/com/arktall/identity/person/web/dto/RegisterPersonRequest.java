package com.arktall.identity.person.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterPersonRequest(
        @NotBlank @Email String email,
        @Size(max = 150) String name,
        @NotBlank @Size(min = 8, max = 72) String password) {
}
