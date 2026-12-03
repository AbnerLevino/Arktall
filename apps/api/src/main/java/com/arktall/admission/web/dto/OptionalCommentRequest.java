package com.arktall.admission.web.dto;

import jakarta.validation.constraints.Size;

public record OptionalCommentRequest(@Size(max = 1000) String text) {
}
