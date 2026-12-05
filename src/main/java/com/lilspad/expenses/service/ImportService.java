package com.lilspad.expenses.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.lilspad.expenses.model.Transaction;
import com.lilspad.expenses.repository.TransactionRepository;

@Service 
public class ImportService {
  private final TransactionRepository transactions;

  ImportService(TransactionRepository transactions) {
    this.transactions = transactions;
  }

  private static final List<String> DATE_COLUMNS =
    List.of("date", "transaction date");

  private static final List<String> DESCRIPTION_COLUMNS =
    List.of("description", "transaction description", "counter party");

  private static final List<String> AMOUNT_COLUMNS =
    List.of("amount", "amount (gbp)");

  private Map<String, Integer> indexColumns(String header) {
    Map<String, Integer> columns = new HashMap<>();

    String[] names = header.split(",");
    for (int i = 0; i < names.length; i++) {
      columns.put(names[i].trim().toLowerCase(), i);
    }
    return columns;
  }

  private int requireColumns(Map<String, Integer> col, List<String> candidates) {
    for (String name : candidates) {
      Integer i = col.get(name);
      if (i != null) {
        return i;
      }
    }
    throw new IllegalArgumentException(
      "CSV has none of these columns: " + candidates
    );
  }

  public int importCsv(Path file) throws IOException {
    List<Transaction> rows = new ArrayList<>();
    try (BufferedReader reader = Files.newBufferedReader(file)) {
      String headerRow = reader.readLine();

      Map<String, Integer> columns = indexColumns(headerRow);
      int DATE = requireColumns(columns, DATE_COLUMNS);
      int DESCRIPTION = requireColumns(columns, DESCRIPTION_COLUMNS);
      int AMOUNT = requireColumns(columns, AMOUNT_COLUMNS);

      String line;
      while ((line = reader.readLine()) != null) {
        if (line.isEmpty()) {
          continue;
        }
        String[] cells = line.split(",");

        LocalDate date = LocalDate.parse(
          cells[DATE].trim(),
          DateTimeFormatter.ofPattern("dd/MM/yyyy")
        );
        String description = cells[DESCRIPTION].trim();
        BigDecimal amount = new BigDecimal(cells[AMOUNT].trim());

        rows.add(new Transaction(date, amount, description));
      }
    };
    transactions.saveAll(rows);
    return rows.size();
  }
}
