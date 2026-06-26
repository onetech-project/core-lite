package com.corelite.transaction.repository;

import com.corelite.transaction.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    Optional<Transaction> findByRefNumber(String refNumber);
    List<Transaction> findByAccountIdOrderByCreatedAtDesc(UUID accountId);

    @Query("SELECT t FROM Transaction t WHERE t.accountId = :accountId AND t.createdAt >= :since")
    List<Transaction> findRecentByAccountId(@Param("accountId") UUID accountId, @Param("since") java.time.OffsetDateTime since);

    @Query("SELECT t FROM Transaction t WHERE t.accountId = :accountId OR t.counterpartyAccountId = :accountId ORDER BY t.createdAt DESC")
    List<Transaction> findByAccountIdOrCounterpartyAccountIdOrderByCreatedAtDesc(@Param("accountId") UUID accountId);
}