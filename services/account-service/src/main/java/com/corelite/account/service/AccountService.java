package com.corelite.account.service;

import com.corelite.account.model.Account;
import com.corelite.account.repository.AccountRepository;
import com.corelite.account.strategy.AccountTypeStrategy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final Map<String, AccountTypeStrategy> strategies;
    private final StringRedisTemplate redisTemplate;

    public AccountService(AccountRepository accountRepository,
                          Map<String, AccountTypeStrategy> strategies,
                          StringRedisTemplate redisTemplate) {
        this.accountRepository = accountRepository;
        this.strategies = strategies;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public Account createAccount(String accountNumber, String accountType, BigDecimal initialDeposit) {
        Account account = new Account();
        account.setAccountNumber(accountNumber);
        account.setAccountType(accountType);
        account.setBalance(initialDeposit);
        account.setStatus("ACTIVE");
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public BigDecimal getBalance(UUID accountId) {
        String cacheKey = "balance:" + accountId;
        String cached = redisTemplate.opsForValue().get(cacheKey);

        if (cached != null) {
            return new BigDecimal(cached);
        }

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        redisTemplate.opsForValue().set(cacheKey, account.getBalance().toString(), 30, TimeUnit.SECONDS);
        return account.getBalance();
    }

    @Transactional
    public void debitAccount(UUID accountId, BigDecimal amount) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        AccountTypeStrategy strategy = strategies.get(account.getAccountType() + "Strategy");
        if (!strategy.isTransactionAllowed(account, amount)) {
            throw new RuntimeException("Transaction not allowed: insufficient funds");
        }

        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        redisTemplate.delete("balance:" + accountId);
    }

    @Transactional
    public void creditAccount(UUID accountId, BigDecimal amount) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        redisTemplate.delete("balance:" + accountId);
    }

    @Transactional(readOnly = true)
    public Optional<Account> getAccount(UUID accountId) {
        return accountRepository.findById(accountId);
    }
}
