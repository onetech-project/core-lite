package com.corelite.fraud.rule;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class GeoAnomalyRule implements FraudRule {

    private final StringRedisTemplate redisTemplate;
    private static final int GEO_WINDOW_SECONDS = 600;

    public GeoAnomalyRule(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String getRuleName() {
        return "GEO_ANOMALY";
    }

    @Override
    public FraudEvaluation evaluate(Map<String, Object> event) {
        String accountId = (String) event.get("accountId");
        String currentIp = (String) event.getOrDefault("ipAddress", "unknown");

        String lastIp = redisTemplate.opsForValue().get("fraud:lastip:" + accountId);

        if (lastIp != null && !lastIp.equals(currentIp)) {
            redisTemplate.opsForValue().set("fraud:lastip:" + accountId, currentIp, GEO_WINDOW_SECONDS, TimeUnit.SECONDS);
            return FraudEvaluation.flag(getRuleName(),
                    "Geo anomaly: IP changed from " + lastIp + " to " + currentIp + " within " + (GEO_WINDOW_SECONDS / 60) + "min", 0.9);
        }

        redisTemplate.opsForValue().set("fraud:lastip:" + accountId, currentIp, GEO_WINDOW_SECONDS, TimeUnit.SECONDS);
        return FraudEvaluation.pass(getRuleName());
    }
}
