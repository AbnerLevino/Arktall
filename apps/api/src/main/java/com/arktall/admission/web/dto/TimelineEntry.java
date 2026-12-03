package com.arktall.admission.web.dto;

import java.time.Instant;
import java.util.Map;

public record TimelineEntry(String action, Instant at, String actorName, Map<String, Object> details) {
}
