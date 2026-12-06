package use_case.strategy;

import entity.PriceHistory;
import entity.backtesting.MomentumStrategy;
import entity.backtesting.TradingStrategy;
import java.util.List;

/** Creates {@link MomentumStrategy} with its default lookback. */
public class MomentumStrategyFactory implements StrategyFactory {

  /** The id of this strategy. */
  public static final String ID = "momentum";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public String getName() {
    return "Trend following";
  }

  @Override
  public String getDescription() {
    return "Holds the stock while its close is above the close "
        + MomentumStrategy.DEFAULT_LOOKBACK_DAYS + " trading days earlier.";
  }

  @Override
  public List<String> getStockLabels() {
    return List.of("Stock");
  }

  @Override
  public TradingStrategy create(List<PriceHistory> histories) {
    if (histories == null || histories.size() != 1) {
      throw new IllegalArgumentException("trend following needs one price history");
    }
    return new MomentumStrategy(histories.get(0));
  }
}
