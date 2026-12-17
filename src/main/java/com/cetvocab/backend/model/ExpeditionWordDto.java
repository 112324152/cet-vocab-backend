package com.cetvocab.backend.model;

import java.util.List;

public record ExpeditionWordDto(
        Long id,
        String text,
        String phonetic,
        List<String> meanings,
        String example,
        String level,
        String source
) {}
