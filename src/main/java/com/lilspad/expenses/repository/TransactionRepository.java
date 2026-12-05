package com.lilspad.expenses.repository;

import com.lilspad.expenses.model.Transaction;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

  public interface MerchantTotal {
    String getMerchant();
    BigDecimal getTotal();
  }

  @Query("""
    select t.merchant as merchant, sum(t.amount) as total
    from Transaction t
    group by t.merchant
    order by sum(t.amount)
  """)
  List<MerchantTotal> totalByMerchant();
}
