package com.corelite.fraud.rule;

public class FraudEvaluation {
    private final boolean flagged;
    private final String ruleName;
    private final String reason;
    private final double score;

    public FraudEvaluation(boolean flagged, String ruleName, String reason, double score) {
        this.flagged = flagged;
        this.ruleName = ruleName;
        this.reason = reason;
        this.score = score;
    }

    public boolean isFlagged() { return flagged; }
    public String getRuleName() { return ruleName; }
    public String getReason() { return reason; }
    public double getScore() { return score; }

    public static FraudEvaluation pass(String ruleName) {
        return new FraudEvaluation(false, ruleName, null, 0.0);
    }

    public static FraudEvaluation flag(String ruleName, String reason, double score) {
        return new FraudEvaluation(true, ruleName, reason, score);
    }
}
