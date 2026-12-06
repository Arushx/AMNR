package entity.backtesting;

import entity.PriceHistory;
import java.util.Random;

/**
 * A baseline with no rule at all: after each close it flips a fair coin to decide whether to hold
 * a share. Comparing other strategies with it shows whether their rules beat chance.
 *
 * <p>The coin is a {@link Random} passed in, so a seeded one gives the same trades every time.
 * Its flips are used the first time the trades are asked for, and those trades are kept.
 */
public class RandomStrategy extends CloseSignalStrategy {

  private final Random random;

  /**
   * Creates the strategy.
   *
   * @param history the traded stock's daily prices
   * @param random decides each day; should not be shared with other code while the trades are
   *     being worked out
   * @throws IllegalArgumentException if the history or the random generator is null
   */
  public RandomStrategy(PriceHistory history, Random random) {
    super(datesOf(history), closesOf(history));
    if (random == null) {
      throw new IllegalArgumentException("random must not be null");
    }
    this.random = random;
  }

  @Override
  protected boolean wantsPosition(int day, boolean holding) {
    return random.nextBoolean();
  }
}
