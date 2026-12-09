package com.investmenttracker.repository;

import com.investmenttracker.dto.response.TransactionSummaryResponse;
import com.investmenttracker.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {
    @Query("""
            SELECT new com.investmenttracker.dto.response.TransactionSummaryResponse(
             CAST(COALESCE(SUM(t.realizedProfitLoss), 0) AS BIGDECIMAL),
             COUNT(t)
             ) FROM Transaction t
             WHERE t.userId = :userId
""")
    TransactionSummaryResponse getTransactionSummary(@Param("userId") Long userId);
}
