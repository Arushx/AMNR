package use_case.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import entity.backtesting.AfterHoursStrategy;
import entity.backtesting.MomentumStrategy;
import entity.backtesting.PairTradingStrategy;
import entity.backtesting.RandomStrategy;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Checks every factory: what it asks for, what it creates, and the wrong number of histories. */
class StrategyFactoriesTest {

  private static PriceHistory history(String symbol) {
    return new PriceHistory(
        symbol,
        List.of(
            new PricePoint(LocalDate.of(2026, 11, 2), 10, 10, 10, 10, 100),
            new PricePoint(LocalDate.of(2026, 11, 3), 11, 11, 11, 11, 100)));
  }

  private static void assertDescribed(StrategyFactory factory) {
    assertFalse(factory.getId().isBlank());
    assertFalse(factory.getName().isBlank());
    assertFalse(factory.getDescription().isBlank());
  }

  @Test
  void pairTradingNeedsATradedAndAReferenceStock() {
    final PairTradingStrategyFactory factory = new PairTradingStrategyFactory();

    assertDescribed(factory);
    assertEquals(List.of("Traded stock", "Reference stock"), factory.getStockLabels());
    assertTrue(
        factory.create(List.of(history("KO"), history("PEP"))) instanceof PairTradingStrategy);
    assertThrows(IllegalArgumentException.class, () -> factory.create(List.of(history("KO"))));
  }

  @Test
  void afterHoursNeedsOneStock() {
    final AfterHoursStrategyFactory factory = new AfterHoursStrategyFactory();

    assertDescribed(factory);
    assertEquals(List.of("Stock"), factory.getStockLabels());
    assertTrue(factory.create(List.of(history("KO"))) instanceof AfterHoursStrategy);
    assertThrows(IllegalArgumentException.class, () -> factory.create(List.of()));
  }

  @Test
  void momentumNeedsOneStock() {
    final MomentumStrategyFactory factory = new MomentumStrategyFactory();

    assertDescribed(factory);
    assertEquals(List.of("Stock"), factory.getStockLabels());
    assertTrue(factory.create(List.of(history("KO"))) instanceof MomentumStrategy);
    assertThrows(
        IllegalArgumentException.class,
        () -> factory.create(List.of(history("KO"), history("PEP"))));
  }

  @Test
  void randomNeedsOneStock() {
    final RandomStrategyFactory factory = new RandomStrategyFactory(new Random(1));

    assertDescribed(factory);
    assertEquals(List.of("Stock"), factory.getStockLabels());
    assertTrue(factory.create(List.of(history("KO"))) instanceof RandomStrategy);
    assertThrows(IllegalArgumentException.class, () -> factory.create(null));
  }

  @Test
  void idsAreDistinct() {
    final List<String> ids =
        List.of(
            PairTradingStrategyFactory.ID, AfterHoursStrategyFactory.ID,
            MomentumStrategyFactory.ID, RandomStrategyFactory.ID);

    assertEquals(4, ids.stream().distinct().count());
  }
}
