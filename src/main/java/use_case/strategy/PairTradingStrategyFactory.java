package use_case.strategy;

import entity.PriceHistory;
import entity.backtesting.PairTradingStrategy;
import entity.backtesting.TradingStrategy;
import entity.backtesting.analysis.Pair;
import java.util.List;

/** Creates {@link PairTradingStrategy} with its default lookback and z-scores. */
public class PairTradingStrategyFactory implements StrategyFactory {

  /** The id of this strategy. */
  public static final String ID = "pair_trading";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public String getName() {
    return "Pair trading";
  }

  @Override
  public String getDescription() {
    return "Buys the traded stock when it is unusually cheap compared with the reference stock"
        + " (spread z-score over " + PairTradingStrategy.DEFAULT_LOOKBACK_DAYS + " days below "
        + PairTradingStrategy.DEFAULT_ENTRY_SCORE + ") and sells once the gap closes (back to "
        + PairTradingStrategy.DEFAULT_EXIT_SCORE + ").";
  }

  @Override
  public List<String> getStockLabels() {
    return List.of("Traded stock", "Reference stock");
  }

  @Override
  public TradingStrategy create(List<PriceHistory> histories) {
    if (histories == null || histories.size() != 2) {
      throw new IllegalArgumentException("pair trading needs two price histories");
    }
    return new PairTradingStrategy(new Pair(histories.get(0), histories.get(1)));
  }
}
