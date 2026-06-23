package com.corelite.account.controller;

import com.corelite.account.model.Account;
import com.corelite.account.service.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createAccount(@RequestBody Map<String, Object> request) {
        String accountNumber = (String) request.get("accountNumber");
        String accountType = (String) request.get("accountType");
        BigDecimal initialDeposit = new BigDecimal(request.get("initialDeposit").toString());

        Account account = accountService.createAccount(accountNumber, accountType, initialDeposit);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", account.getId(),
                "accountNumber", account.getAccountNumber(),
                "accountType", account.getAccountType(),
                "balance", account.getBalance(),
                "status", account.getStatus()
        ));
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<Map<String, Object>> getBalance(@PathVariable UUID id) {
        BigDecimal balance = accountService.getBalance(id);
        return ResponseEntity.ok(Map.of("balance", balance));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getAccount(@PathVariable UUID id) {
        return accountService.getAccount(id)
                .map(account -> {
                    Map<String, Object> body = Map.of(
                            "id", account.getId(),
                            "accountNumber", account.getAccountNumber(),
                            "accountType", account.getAccountType(),
                            "balance", account.getBalance(),
                            "status", account.getStatus(),
                            "createdAt", account.getCreatedAt().toString()
                    );
                    return ResponseEntity.ok(body);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
