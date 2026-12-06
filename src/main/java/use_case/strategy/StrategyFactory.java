package use_case.strategy;

import entity.PriceHistory;
import entity.backtesting.TradingStrategy;
import java.util.List;

/**
 * Describes one trading strategy the user can backtest and creates it from price histories
 * (Factory pattern).
 *
 * <p>Each strategy says which stocks it needs through {@link #getStockLabels()}, so use cases can
 * handle any strategy the same way: ask for one ticker per label, fetch one history per ticker, and
 * pass them to {@link #create(List)} in the same order. Adding a strategy means adding a factory;
 * no use case changes.
 */
public interface StrategyFactory {

  /**
   * Returns the id the user's choice is sent as, e.g. "momentum".
   *
   * @return a unique, never blank id
   */
  String getId();

  /**
   * Returns the strategy's name, e.g. "Trend following".
   *
   * @return the name
   */
  String getName();

  /**
   * Returns a one-sentence explanation of the strategy's rule.
   *
   * @return the description
   */
  String getDescription();

  /**
   * Returns what each stock the strategy needs is for, in order, e.g. "Traded stock" and
   * "Reference stock". The first stock is always the one traded.
   *
   * @return one label per stock, at least one
   */
  List<String> getStockLabels();

  /**
   * Creates the strategy over the given stocks' prices.
   *
   * @param histories one price history per stock label, in the same order
   * @return the strategy, ready to report its trades
   * @throws IllegalArgumentException if the number of histories doesn't match the stock labels
   */
  TradingStrategy create(List<PriceHistory> histories);
}
