package com.corelite.account.strategy;

import com.corelite.account.model.Account;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service("savingsStrategy")
public class SavingsAccountStrategy implements AccountTypeStrategy {

    private static final BigDecimal INTEREST_RATE = new BigDecimal("0.02");

    @Override
    public BigDecimal calculateInterest(Account account) {
        return account.getBalance().multiply(INTEREST_RATE);
    }

    @Override
    public boolean isTransactionAllowed(Account account, BigDecimal amount) {
        return account.getBalance().compareTo(amount) >= 0;
    }
}
