package com.arktall.admission.web.dto;

import java.time.Instant;

public record StartedResponse(DetailResponse admission, String inviteLink,
                              Instant inviteExpiresAt) {
}
