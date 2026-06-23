package com.corelite.fraud.rule;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class VelocityCheckRule implements FraudRule {

    private final StringRedisTemplate redisTemplate;
    private static final int VELOCITY_THRESHOLD = 5;
    private static final int WINDOW_SECONDS = 60;

    public VelocityCheckRule(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String getRuleName() {
        return "VELOCITY_CHECK";
    }

    @Override
    public FraudEvaluation evaluate(Map<String, Object> event) {
        String accountId = (String) event.get("accountId");
        String key = "fraud:velocity:" + accountId;

        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            redisTemplate.expire(key, WINDOW_SECONDS, TimeUnit.SECONDS);
        }

        if (count != null && count > VELOCITY_THRESHOLD) {
            return FraudEvaluation.flag(getRuleName(),
                    "Velocity anomaly: " + count + " transactions within " + WINDOW_SECONDS + "s", 0.8);
        }

        return FraudEvaluation.pass(getRuleName());
    }
}
