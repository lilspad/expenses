package com.lilspad.expenses.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.lilspad.expenses.model.Transaction;
import com.lilspad.expenses.repository.TransactionRepository.MerchantTotal;

@DataJpaTest
class TransactionRepositoryTest {

  @Autowired
  TransactionRepository repo;

  @Test
  void entityPersistsAndGetsAnId() {
    Transaction saved = repo.save(
        new Transaction(LocalDate.of(2026, 11, 22), new BigDecimal("-9.99"), "Spotify"));
    assertThat(saved.getId()).isNotNull();
  }

  @Test
  void totalByMerchant_sumsPerMerchantOrderedByTotalAscending() {
    repo.save(new Transaction(LocalDate.of(2026, 11, 1), new BigDecimal("-10.00"), "Lidl"));
    repo.save(new Transaction(LocalDate.of(2026, 11, 2), new BigDecimal("-5.00"), "Lidl"));
    repo.save(new Transaction(LocalDate.of(2026, 11, 3), new BigDecimal("-9.99"), "Spotify"));
    repo.save(new Transaction(LocalDate.of(2026, 11, 4), new BigDecimal("-30.00"), "Tesco"));

    List<MerchantTotal> totals = repo.totalByMerchant();

    assertThat(totals).extracting(m -> m.getMerchant())
        .containsExactly("Tesco", "Lidl", "Spotify");
    assertThat(totals.get(0).getTotal()).isEqualByComparingTo("-30.00");
    assertThat(totals.get(1).getTotal()).isEqualByComparingTo("-15.00");
    assertThat(totals.get(2).getTotal()).isEqualByComparingTo("-9.99");
  }

  @Test
  void totalByMerchant_netsRefundsAgainstSpending() {
    repo.save(new Transaction(LocalDate.of(2026, 11, 1), new BigDecimal("-40.00"), "Amazon"));
    repo.save(new Transaction(LocalDate.of(2026, 11, 5), new BigDecimal("15.00"), "Amazon"));

    List<MerchantTotal> totals = repo.totalByMerchant();

    assertThat(totals).singleElement().satisfies(m -> {
      assertThat(m.getMerchant()).isEqualTo("Amazon");
      assertThat(m.getTotal()).isEqualByComparingTo("-25.00");
    });
  }

  @Test
  void totalByMerchant_whenEmpty_returnsEmptyList() {
    assertThat(repo.totalByMerchant()).isEmpty();
  }
}
