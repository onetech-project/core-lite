package com.corelite.fraud.rule;

import java.util.Map;

public interface FraudRule {
    String getRuleName();
    FraudEvaluation evaluate(Map<String, Object> transactionEvent);
}
