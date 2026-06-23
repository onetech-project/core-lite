package com.corelite.account.strategy;

import com.corelite.account.model.Account;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service("currentStrategy")
public class CurrentAccountStrategy implements AccountTypeStrategy {

    private static final BigDecimal OVERDRAFT_LIMIT = new BigDecimal("5000000");

    @Override
    public BigDecimal calculateInterest(Account account) {
        return BigDecimal.ZERO;
    }

    @Override
    public boolean isTransactionAllowed(Account account, BigDecimal amount) {
        return account.getBalance().subtract(amount).compareTo(OVERDRAFT_LIMIT.negate()) >= 0;
    }
}
