package entity.backtesting;

import java.util.List;

/**
 * How a strategy did: its trades, compounded return and win rate, next to simply buying the stock
 * on the first day and selling on the last (buy and hold). Instances are immutable.
 *
 * <p>The total return compounds the trades, as if everything were reinvested in each one: two
 * trades of +10% give +21%.
 */
public class BacktestResult {

  private final List<Trade> trades;
  private final double startPrice;
  private final double endPrice;

  /**
   * Creates a result.
   *
   * @param trades the strategy's round trips, oldest first
   * @param startPrice the stock's close on the first day, where buy and hold buys
   * @param endPrice the stock's close on the last day, where buy and hold sells
   * @throws IllegalArgumentException if the trades are null, a price is not positive, or a trade
   *     starts before the previous one ended
   */
  public BacktestResult(List<Trade> trades, double startPrice, double endPrice) {
    if (trades == null) {
      throw new IllegalArgumentException("trades must not be null");
    }
    if (startPrice <= 0 || endPrice <= 0) {
      throw new IllegalArgumentException("prices must be positive");
    }
    for (int i = 1; i < trades.size(); i++) {
      if (trades.get(i).getEntryDate().isBefore(trades.get(i - 1).getExitDate())) {
        throw new IllegalArgumentException("trades must be in order and not overlap");
      }
    }
    this.trades = List.copyOf(trades);
    this.startPrice = startPrice;
    this.endPrice = endPrice;
  }

  /**
   * Returns the strategy's round trips, oldest first.
   *
   * @return an unmodifiable list of trades
   */
  public List<Trade> getTrades() {
    return trades;
  }

  /**
   * Returns the strategy's compounded return, e.g. 0.21 for +21%.
   *
   * @return the product of (1 + each trade's return), minus 1; 0 if there were no trades
   */
  public double getTotalReturn() {
    double growth = 1;
    for (Trade trade : trades) {
      growth *= 1 + trade.getReturn();
    }
    return growth - 1;
  }

  /**
   * Returns the return from buying on the first day and selling on the last.
   *
   * @return the end price divided by the start price, minus 1
   */
  public double getBuyAndHoldReturn() {
    return endPrice / startPrice - 1;
  }

  public int getTradeCount() {
    return trades.size();
  }

  /**
   * Returns how many trades made money.
   *
   * @return the number of winning trades
   */
  public int getWinningTradeCount() {
    int wins = 0;
    for (Trade trade : trades) {
      if (trade.isWin()) {
        wins++;
      }
    }
    return wins;
  }

  /**
   * Returns the share of trades that made money, e.g. 0.6 for 60%.
   *
   * @return winning trades divided by all trades; 0 if there were no trades
   */
  public double getWinRate() {
    if (trades.isEmpty()) {
      return 0;
    }
    return (double) getWinningTradeCount() / trades.size();
  }
}
