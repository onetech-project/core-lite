package com.corelite.fraud.rule;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.Map;

@Component
public class AmountAnomalyRule implements FraudRule {

    private final StringRedisTemplate redisTemplate;
    private static final BigDecimal ANOMALY_MULTIPLIER = new BigDecimal("3");
    private static final double DEFAULT_AVG = 1000000.0;

    public AmountAnomalyRule(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String getRuleName() {
        return "AMOUNT_ANOMALY";
    }

    @Override
    public FraudEvaluation evaluate(Map<String, Object> event) {
        String accountId = (String) event.get("accountId");
        BigDecimal amount = new BigDecimal(event.get("amount").toString());

        String cachedAvg = redisTemplate.opsForValue().get("fraud:avg_amount:" + accountId);
        double avgAmount = cachedAvg != null ? Double.parseDouble(cachedAvg) : DEFAULT_AVG;

        if (amount.compareTo(BigDecimal.valueOf(avgAmount).multiply(ANOMALY_MULTIPLIER)) > 0) {
            return FraudEvaluation.flag(getRuleName(),
                    "Amount anomaly: " + amount + " exceeds 3x average (" + avgAmount + ")", 0.7);
        }

        return FraudEvaluation.pass(getRuleName());
    }
}
