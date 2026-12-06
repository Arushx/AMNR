package use_case.explain_movement;

import java.time.Period;

/**
 * What the user asked from the stock screen: explain how this stock moved over its most recent
 * prices, e.g. the last month. The exact dates are worked out from the latest price.
 */
public class ExplainRecentMoveInputData {

  private final String symbol;
  private final Period range;

  /**
   * Creates the input.
   *
   * @param symbol the ticker symbol as typed, e.g. "nvda"
   * @param range how far back from the latest price, e.g. one month; null for the whole history
   */
  public ExplainRecentMoveInputData(String symbol, Period range) {
    this.symbol = symbol;
    this.range = range;
  }

  public String getSymbol() {
    return symbol;
  }

  /**
   * Returns how far back from the latest price to explain.
   *
   * @return the period, or null for the whole history
   */
  public Period getRange() {
    return range;
  }
}
