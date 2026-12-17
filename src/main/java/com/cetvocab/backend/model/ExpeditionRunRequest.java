package com.cetvocab.backend.model;

import java.util.List;

public record ExpeditionRunRequest(
        String clientRunId,
        int cleared,
        boolean victory,
        int hpRemaining,
        int questions,
        int firstTryCorrect,
        int maxCombo,
        List<ExpeditionAnswerRequest> wordResults
) {}
