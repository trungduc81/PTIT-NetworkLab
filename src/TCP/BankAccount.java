package TCP;

import java.util.List;

public class BankAccount implements java.io.Serializable {
  private static final long serialVersionUID = 20210601L;

  public BankAccount() {}

  public BankAccount(
      int accountId,
      String accountHolder,
      double balance,
      List<Double> transactions,
      String balanceSummary) {
    this.accountId = accountId;
    this.accountHolder = accountHolder;
    this.balance = balance;
    this.transactions = transactions;
    this.balanceSummary = balanceSummary;
  }

  private int accountId;

  public int getAccountId() {
    return accountId;
  }

  public void setAccountId(int accountId) {
    this.accountId = accountId;
  }

  private String accountHolder;

  public String getAccountHolder() {
    return accountHolder;
  }

  public void setAccountHolder(String accountHolder) {
    this.accountHolder = accountHolder;
  }

  private double balance;

  public double getBalance() {
    return balance;
  }

  public void setBalance(double balance) {
    this.balance = balance;
  }

  private List<Double> transactions;

  public List<Double> getTransactions() {
    return transactions;
  }

  public void setTransactions(List<Double> transactions) {
    this.transactions = transactions;
  }

  private String balanceSummary;

  public String getBalanceSummary() {
    return balanceSummary;
  }

  public void setBalanceSummary(String balanceSummary) {
    this.balanceSummary = balanceSummary;
  }
}
