package com.cetvocab.backend.model;

public class ExpeditionRunRow {

    private Long userId;
    private String clientRunId;
    private int cleared;
    private boolean victory;
    private int hpRemaining;
    private int questions;
    private int firstTryCorrect;
    private int wordsReviewed;
    private int maxCombo;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getClientRunId() { return clientRunId; }
    public void setClientRunId(String clientRunId) { this.clientRunId = clientRunId; }

    public int getCleared() { return cleared; }
    public void setCleared(int cleared) { this.cleared = cleared; }

    public boolean isVictory() { return victory; }
    public void setVictory(boolean victory) { this.victory = victory; }

    public int getHpRemaining() { return hpRemaining; }
    public void setHpRemaining(int hpRemaining) { this.hpRemaining = hpRemaining; }

    public int getQuestions() { return questions; }
    public void setQuestions(int questions) { this.questions = questions; }

    public int getFirstTryCorrect() { return firstTryCorrect; }
    public void setFirstTryCorrect(int firstTryCorrect) { this.firstTryCorrect = firstTryCorrect; }

    public int getWordsReviewed() { return wordsReviewed; }
    public void setWordsReviewed(int wordsReviewed) { this.wordsReviewed = wordsReviewed; }

    public int getMaxCombo() { return maxCombo; }
    public void setMaxCombo(int maxCombo) { this.maxCombo = maxCombo; }
}
