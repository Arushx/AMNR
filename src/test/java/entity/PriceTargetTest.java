package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PriceTargetTest {

  private static final LocalDate DAY = LocalDate.of(2026, 8, 4);

  private static PricePoint day(double high, double low, double close) {
    return new PricePoint(DAY, close, high, low, close, 1000);
  }

  @Test
  void targetAboveStartPriceWatchesForRise() {
    PriceTarget target = new PriceTarget("aapl", 170, 160);

    assertEquals("AAPL", target.getSymbol());
    assertEquals(170, target.getTargetPrice());
    assertEquals(AlertCondition.ABOVE, target.getCondition());
  }

  @Test
  void targetBelowStartPriceWatchesForFall() {
    PriceTarget target = new PriceTarget("AAPL", 150, 160);

    assertEquals(AlertCondition.BELOW, target.getCondition());
  }

  @Test
  void targetEqualToStartPriceWatchesForRise() {
    PriceTarget target = new PriceTarget("AAPL", 160, 160);

    assertEquals(AlertCondition.ABOVE, target.getCondition());
  }

  @Test
  void risingTargetIsHitWhenHighReachesIt() {
    PriceTarget target = new PriceTarget("AAPL", 170, 160);

    assertTrue(target.isHitBy(day(170, 165, 166)));
  }

  @Test
  void risingTargetIsNotHitBelowIt() {
    PriceTarget target = new PriceTarget("AAPL", 170, 160);

    assertFalse(target.isHitBy(day(169.99, 165, 166)));
  }

  @Test
  void risingTargetIsNotHitByLowCrossingIt() {
    PriceTarget target = new PriceTarget("AAPL", 170, 160);

    assertFalse(target.isHitBy(day(169, 140, 145)));
  }

  @Test
  void fallingTargetIsHitWhenLowReachesIt() {
    PriceTarget target = new PriceTarget("AAPL", 150, 160);

    assertTrue(target.isHitBy(day(158, 150, 155)));
  }

  @Test
  void fallingTargetIsNotHitAboveIt() {
    PriceTarget target = new PriceTarget("AAPL", 150, 160);

    assertFalse(target.isHitBy(day(175, 150.01, 170)));
  }
}
