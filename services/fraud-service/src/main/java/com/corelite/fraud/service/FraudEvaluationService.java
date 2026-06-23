package com.corelite.fraud.service;

import com.corelite.fraud.rule.FraudEvaluation;
import com.corelite.fraud.rule.FraudRule;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class FraudEvaluationService {

    private final List<FraudRule> rules;

    public FraudEvaluationService(List<FraudRule> rules) {
        this.rules = rules;
    }

    public FraudDecision evaluate(Map<String, Object> event) {
        FraudEvaluation firstFlag = rules.stream()
                .map(rule -> rule.evaluate(event))
                .filter(FraudEvaluation::isFlagged)
                .findFirst()
                .orElse(null);

        if (firstFlag != null) {
            return new FraudDecision("FLAGGED", firstFlag.getRuleName(), firstFlag.getReason(), firstFlag.getScore());
        }

        return new FraudDecision("APPROVED", null, null, 0.0);
    }

    public static class FraudDecision {
        private final String decision;
        private final String ruleName;
        private final String reason;
        private final double score;

        public FraudDecision(String decision, String ruleName, String reason, double score) {
            this.decision = decision;
            this.ruleName = ruleName;
            this.reason = reason;
            this.score = score;
        }

        public String getDecision() { return decision; }
        public String getRuleName() { return ruleName; }
        public String getReason() { return reason; }
        public double getScore() { return score; }
    }
}
