package com.campuscarry.request.dto;

public record CategoryResponse(
        Integer id,
        String name,
        String slug,
        String description
) {
}
