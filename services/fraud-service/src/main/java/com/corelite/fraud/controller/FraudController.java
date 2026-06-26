package com.corelite.fraud.controller;

import com.corelite.fraud.model.FraudAlert;
import com.corelite.fraud.repository.FraudAlertRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/fraud")
public class FraudController {

    private final FraudAlertRepository fraudAlertRepository;

    public FraudController(FraudAlertRepository fraudAlertRepository) {
        this.fraudAlertRepository = fraudAlertRepository;
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<Map<String, Object>>> getAlerts(
            @RequestParam(required = false, defaultValue = "PENDING") String status) {
        List<FraudAlert> alerts = status.isEmpty()
                ? fraudAlertRepository.findAllByOrderByCreatedAtDesc()
                : fraudAlertRepository.findByStatusOrderByCreatedAtDesc(status);
        List<Map<String, Object>> body = alerts.stream()
                .map(a -> Map.<String, Object>of(
                        "id", a.getId(),
                        "transactionId", a.getTransactionId(),
                        "accountId", a.getAccountId(),
                        "ruleName", a.getRuleName(),
                        "reason", a.getReason(),
                        "score", a.getScore(),
                        "status", a.getStatus(),
                        "createdAt", a.getCreatedAt().toString()
                ))
                .toList();
        return ResponseEntity.ok(body);
    }

    @PatchMapping("/alerts/{id}")
    public ResponseEntity<?> updateAlertStatus(@PathVariable java.util.UUID id, @RequestBody Map<String, String> request) {
        FraudAlert alert = fraudAlertRepository.findById(id).orElse(null);
        if (alert == null) return ResponseEntity.notFound().build();
        alert.setStatus(request.get("status"));
        fraudAlertRepository.save(alert);
        return ResponseEntity.ok(Map.of("status", "updated"));
    }
}
