package use_case.strategy;

import entity.PriceHistory;
import entity.backtesting.RandomStrategy;
import entity.backtesting.TradingStrategy;
import java.util.List;
import java.util.Random;

/** Creates {@link RandomStrategy}, flipping coins with the generator it was given. */
public class RandomStrategyFactory implements StrategyFactory {

  /** The id of this strategy. */
  public static final String ID = "random";

  private final Random random;

  /**
   * Creates the factory.
   *
   * @param random flips the coins for every strategy this factory creates
   */
  public RandomStrategyFactory(Random random) {
    this.random = random;
  }

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public String getName() {
    return "Random";
  }

  @Override
  public String getDescription() {
    return "Flips a coin after every close to decide whether to hold: the baseline to beat.";
  }

  @Override
  public List<String> getStockLabels() {
    return List.of("Stock");
  }

  @Override
  public TradingStrategy create(List<PriceHistory> histories) {
    if (histories == null || histories.size() != 1) {
      throw new IllegalArgumentException("the random strategy needs one price history");
    }
    return new RandomStrategy(histories.get(0), random);
  }
}
