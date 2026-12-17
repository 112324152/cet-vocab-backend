package com.cetvocab.backend.model;

public record ExpeditionSummaryDto(
        long totalRuns,
        long victories,
        int bestCleared,
        long todayRuns,
        int currentStreak,
        int bestStreak,
        long totalQuestions,
        long firstTryCorrect,
        long wordsReviewed,
        int bestCombo
) {}
