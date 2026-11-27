package org.ikigaidigital;

/**
 * A time deposit shared with existing callers. It stays in its original package with its original
 * public API: the package is part of the fully qualified name, so moving it would break them.
 */
public class TimeDeposit {
  private int id;
  private String planType;
  private Double balance;
  private int days;

  /** Creates a deposit of the given plan type, balance and age in days. */
  public TimeDeposit(int id, String planType, Double balance, int days) {
    this.id = id;
    this.planType = planType;
    this.balance = balance;
    this.days = days;
  }

  public int getId() {
    return id;
  }

  public String getPlanType() {
    return planType;
  }

  public Double getBalance() {
    return balance;
  }

  public int getDays() {
    return days;
  }

  public void setBalance(Double balance) {
    this.balance = balance;
  }
}
