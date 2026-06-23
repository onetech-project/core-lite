package com.corelite.account.strategy;

import com.corelite.account.model.Account;
import java.math.BigDecimal;

public interface AccountTypeStrategy {
    BigDecimal calculateInterest(Account account);
    boolean isTransactionAllowed(Account account, BigDecimal amount);
}
