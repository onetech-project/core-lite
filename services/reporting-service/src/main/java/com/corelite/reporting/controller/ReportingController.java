package com.corelite.reporting.controller;

import com.corelite.reporting.service.ReportingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/reporting")
public class ReportingController {

    private final ReportingService reportingService;

    public ReportingController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/transactions/search")
    public ResponseEntity<?> searchTransactions(
            @RequestParam String accountId,
            @RequestParam(required = false) String receiverName) {
        return ResponseEntity.ok(reportingService.searchTransactions(accountId, receiverName));
    }

    @GetMapping("/spending/{accountId}")
    public ResponseEntity<Map<String, Object>> getSpendingByCategory(@PathVariable String accountId) {
        return ResponseEntity.ok(reportingService.getSpendingByCategory(accountId));
    }
}
