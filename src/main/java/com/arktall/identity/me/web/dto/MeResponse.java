package com.arktall.identity.me.web.dto;

import java.util.List;

public record MeResponse(PersonInfo person, boolean platformAdmin, List<MyCompanyResponse> companies) {
}
