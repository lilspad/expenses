package com.lilspad.expenses.cli;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import com.lilspad.expenses.model.Transaction;
import com.lilspad.expenses.repository.TransactionRepository.MerchantTotal;
import com.lilspad.expenses.service.ImportService;
import com.lilspad.expenses.service.TransactionService;

@Component 
public class TransactionCommands {
  private final TransactionService transactions;
  private final ImportService importService;

  TransactionCommands(
    TransactionService transactions,
    ImportService importService
  ) {
    this.transactions = transactions;
    this.importService = importService;
  }

  @Command(name = "add", description = "Add a transaction")
  public String add(
    @Option String date,
    @Option BigDecimal amount,
    @Option String description
  ) {
    Transaction t = transactions.add(LocalDate.parse(date), amount, description);
    return "Added " + t;
  }

  @Command(name = "list", description = "List transactions")
  public String list() {
    List<Transaction> all = transactions.listAll();
    if (all.isEmpty()) {
      return "No transactions.";
    }

    StringBuilder sb = new StringBuilder();
    for (Transaction t : all) {
      sb.append(t).append("\n");
    }
    return sb.toString().strip();
  }

  @Command(name = "import", description = "Import transactions from a csv file")
  public String importCsv(
    @Option String file
  ) {
    try {
      int res = importService.importCsv(Path.of(file));
      return String.format("Imported %d transactions", res);
    } catch (IOException e) {
      throw new IllegalArgumentException(e.getMessage());
    }
  }

  @Command(name = "by-merchant", description = "List the transactions categorised by merchant")
  public String listByMerchant() {
    List<MerchantTotal> list = transactions.listByMerchantTotals();
    if (list.isEmpty()) {
      return "No transactions.";
    }

    StringBuilder sb = new StringBuilder();
    for (MerchantTotal m : list) {
      sb.append(m.getMerchant()).append(": ").append(m.getTotal()).append("\n");
    }
    return sb.toString().strip();
  }

  @Command(name = "clear-transactions", description = "Clear all transactions")
  public String clear() {
    transactions.deleteAll();
    return "Deleted all transactions.";
  }
}
