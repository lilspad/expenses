package com.lilspad.expenses.service;

import com.lilspad.expenses.model.Transaction;
import com.lilspad.expenses.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ImportServiceTest {

  private final TransactionRepository repository = mock(TransactionRepository.class);
  private final ImportService service = new ImportService(repository);

  @TempDir
  Path tempDir;

  private Path csv(String content) throws IOException {
    Path file = tempDir.resolve("import.csv");
    Files.writeString(file, content);
    return file;
  }

  @SuppressWarnings("unchecked")
  private List<Transaction> savedTransactions() {
    ArgumentCaptor<Iterable<Transaction>> captor = ArgumentCaptor.forClass(Iterable.class);
    verify(repository).saveAll(captor.capture());
    List<Transaction> saved = new ArrayList<>();
    captor.getValue().forEach(saved::add);
    return saved;
  }

  @Test
  void importCsv_parsesRowsAndSavesThem() throws IOException {
    Path file = csv("""
        Date,Description,Amount
        22/11/2026,Lidl,-12.50
        23/11/2026, Salary ,1500.00
        """);

    int count = service.importCsv(file);

    assertThat(count).isEqualTo(2);
    List<Transaction> saved = savedTransactions();
    assertThat(saved).hasSize(2);

    assertThat(saved.get(0).getDate()).isEqualTo(LocalDate.of(2026, 11, 22));
    assertThat(saved.get(0).getMerchant()).isEqualTo("Lidl");
    assertThat(saved.get(0).getAmount()).isEqualByComparingTo("-12.50");

    assertThat(saved.get(1).getDate()).isEqualTo(LocalDate.of(2026, 11, 23));
    assertThat(saved.get(1).getMerchant()).isEqualTo("Salary");
    assertThat(saved.get(1).getAmount()).isEqualByComparingTo("1500.00");
  }

  @Test
  void importCsv_acceptsAlternativeHeaderNamesInAnyOrder() throws IOException {
    Path file = csv("""
        Amount (GBP), Counter Party ,Transaction Date
        -3.20,Pret,01/12/2026
        """);

    int count = service.importCsv(file);

    assertThat(count).isEqualTo(1);
    Transaction t = savedTransactions().get(0);
    assertThat(t.getDate()).isEqualTo(LocalDate.of(2026, 12, 1));
    assertThat(t.getMerchant()).isEqualTo("Pret");
    assertThat(t.getAmount()).isEqualByComparingTo("-3.20");
  }

  @Test
  void importCsv_skipsBlankLines() throws IOException {
    Path file = csv("Date,Description,Amount\n\n22/11/2026,Lidl,-12.50\n\n");

    assertThat(service.importCsv(file)).isEqualTo(1);
    assertThat(savedTransactions()).hasSize(1);
  }

  @Test
  void importCsv_headerOnly_savesNothing() throws IOException {
    Path file = csv("Date,Description,Amount\n");

    assertThat(service.importCsv(file)).isZero();
    assertThat(savedTransactions()).isEmpty();
  }

  @Test
  void importCsv_missingRequiredColumn_throwsAndSavesNothing() throws IOException {
    Path file = csv("""
        Date,Description
        22/11/2026,Lidl
        """);

    assertThatThrownBy(() -> service.importCsv(file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("amount");
    verify(repository, never()).saveAll(any());
  }

  @Test
  void importCsv_badDate_throwsAndSavesNothing() throws IOException {
    Path file = csv("""
        Date,Description,Amount
        2026-11-22,Lidl,-12.50
        """);

    assertThatThrownBy(() -> service.importCsv(file))
        .isInstanceOf(java.time.format.DateTimeParseException.class);
    verify(repository, never()).saveAll(any());
  }
}
