package use_case.strategy;

import entity.PriceHistory;
import entity.backtesting.AfterHoursStrategy;
import entity.backtesting.TradingStrategy;
import java.util.List;

/** Creates {@link AfterHoursStrategy}. */
public class AfterHoursStrategyFactory implements StrategyFactory {

  /** The id of this strategy. */
  public static final String ID = "after_hours";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public String getName() {
    return "After-hours hold";
  }

  @Override
  public String getDescription() {
    return "Buys at every close and sells at the next open, so it only holds the stock overnight.";
  }

  @Override
  public List<String> getStockLabels() {
    return List.of("Stock");
  }

  @Override
  public TradingStrategy create(List<PriceHistory> histories) {
    if (histories == null || histories.size() != 1) {
      throw new IllegalArgumentException("after-hours hold needs one price history");
    }
    return new AfterHoursStrategy(histories.get(0));
  }
}
