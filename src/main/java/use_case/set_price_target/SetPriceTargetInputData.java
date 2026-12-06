package use_case.set_price_target;

import entity.AlertCondition;

/** The target the user chose: which stock, what price, and which way the price has to get there. */
public class SetPriceTargetInputData {

  private final String symbol;
  private final double targetPrice;
  private final AlertCondition condition;

  /**
   * Creates the input data.
   *
   * @param symbol the ticker of a stock the user has searched, e.g. "AAPL"
   * @param targetPrice the price to watch for; checked by the interactor, so the controller may
   *     pass {@link Double#NaN} when the user's text is not a number
   * @param condition which way the price has to reach the target
   */
  public SetPriceTargetInputData(String symbol, double targetPrice, AlertCondition condition) {
    this.symbol = symbol;
    this.targetPrice = targetPrice;
    this.condition = condition;
  }

  public String getSymbol() {
    return symbol;
  }

  public double getTargetPrice() {
    return targetPrice;
  }

  public AlertCondition getCondition() {
    return condition;
  }
}
