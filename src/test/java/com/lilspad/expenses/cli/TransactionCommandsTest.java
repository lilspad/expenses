package com.lilspad.expenses.cli;

import com.lilspad.expenses.model.Transaction;
import com.lilspad.expenses.repository.TransactionRepository.MerchantTotal;
import com.lilspad.expenses.service.ImportService;
import com.lilspad.expenses.service.TransactionService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TransactionCommandsTest {

  private final TransactionService transactionService = mock(TransactionService.class);
  private final ImportService importService = mock(ImportService.class);
  private final TransactionCommands commands = new TransactionCommands(transactionService, importService);

  @Test
  void add_parsesInputsAndCallsService() {
    Transaction t = new Transaction(LocalDate.of(2026, 11, 22), new BigDecimal("-12.50"), "Tesco");
    when(transactionService.add(any(), any(), any())).thenReturn(t);

    String out = commands.add("2026-11-22", new BigDecimal("-12.50"), "Tesco");

    assertThat(out).contains("Tesco");
    verify(transactionService).add(LocalDate.of(2026, 11, 22), new BigDecimal("-12.50"), "Tesco");
  }

  @Test
  void list_whenEmpty_saysSo() {
    when(transactionService.listAll()).thenReturn(List.of());
    assertThat(commands.list()).isEqualTo("No transactions.");
  }

  @Test
  void list_printsEachTransactionOnItsOwnLine() {
    Transaction a = new Transaction(LocalDate.of(2026, 11, 22), new BigDecimal("-12.50"), "Tesco");
    Transaction b = new Transaction(LocalDate.of(2026, 11, 23), new BigDecimal("-3.20"), "Pret");
    when(transactionService.listAll()).thenReturn(List.of(a, b));

    String out = commands.list();

    assertThat(out.lines()).hasSize(2);
    assertThat(out).contains("Tesco").contains("Pret");
  }

  @Test
  void importCsv_reportsHowManyWereImported() throws IOException {
    when(importService.importCsv(Path.of("data/statement.csv"))).thenReturn(3);

    assertThat(commands.importCsv("data/statement.csv")).isEqualTo("Imported 3 transactions");
  }

  @Test
  void importCsv_wrapsIOException() throws IOException {
    when(importService.importCsv(any())).thenThrow(new IOException("missing.csv"));

    assertThatThrownBy(() -> commands.importCsv("missing.csv"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("missing.csv");
  }

  @Test
  void clear_deletesAllTransactions() {
    assertThat(commands.clear()).isEqualTo("Deleted all transactions.");
    verify(transactionService).deleteAll();
  }

  @Test
  void listByMerchant_whenEmpty_saysSo() {
    when(transactionService.listByMerchantTotals()).thenReturn(List.of());
    assertThat(commands.listByMerchant()).isEqualTo("No transactions.");
  }

  @Test
  void listByMerchant_printsOneLinePerMerchantInServiceOrder() {
    when(transactionService.listByMerchantTotals()).thenReturn(List.of(
        merchantTotal("Tesco", "-30.00"),
        merchantTotal("Lidl", "-15.00")));

    assertThat(commands.listByMerchant()).isEqualTo("Tesco: -30.00\nLidl: -15.00");
  }

  private static MerchantTotal merchantTotal(String merchant, String total) {
    return new MerchantTotal() {
      public String getMerchant() { return merchant; }
      public BigDecimal getTotal() { return new BigDecimal(total); }
    };
  }
}
