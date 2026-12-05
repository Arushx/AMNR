package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PriceTargetTest {

  private static final LocalDate DAY = LocalDate.of(2026, 8, 4);

  private static PricePoint day(double high, double low, double close) {
    return new PricePoint(DAY, close, high, low, close, 1000);
  }

  private static PricePoint ohlc(double open, double high, double low, double close) {
    return new PricePoint(DAY, open, high, low, close, 1000);
  }

  private static PriceTarget fromBelow(double price) {
    return new PriceTarget("AAPL", price, AlertCondition.FROM_BELOW);
  }

  private static PriceTarget fromAbove(double price) {
    return new PriceTarget("AAPL", price, AlertCondition.FROM_ABOVE);
  }

  @Test
  void keepsTheChosenPriceAndDirection() {
    PriceTarget target = new PriceTarget("aapl", 170, AlertCondition.FROM_ABOVE);

    assertEquals("AAPL", target.getSymbol());
    assertEquals(170, target.getTargetPrice());
    assertEquals(AlertCondition.FROM_ABOVE, target.getCondition());
  }

  @Test
  void nonPositiveTargetIsRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new PriceTarget("AAPL", 0, AlertCondition.FROM_BELOW));
  }

  @Test
  void missingConditionIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> new PriceTarget("AAPL", 170, null));
  }

  // isHitBy: did the day's range reach the target in the chosen direction?

  @Test
  void fromBelowIsHitWhenHighReachesIt() {
    assertTrue(fromBelow(170).isHitBy(day(170, 165, 166)));
  }

  @Test
  void fromBelowIsNotHitWhenHighFallsShort() {
    assertFalse(fromBelow(170).isHitBy(day(169.99, 165, 166)));
  }

  @Test
  void fromBelowIgnoresTheLow() {
    assertFalse(fromBelow(170).isHitBy(day(169, 140, 145)));
  }

  @Test
  void fromAboveIsHitWhenLowReachesIt() {
    assertTrue(fromAbove(150).isHitBy(day(158, 150, 155)));
  }

  @Test
  void fromAboveIsNotHitWhenLowStaysAbove() {
    assertFalse(fromAbove(150).isHitBy(day(175, 150.01, 170)));
  }

  // checkHit: did the price cross the target today, coming from yesterday's close?

  @Test
  void fromBelowCrossedDuringTheDayIsIntradayHit() {
    TargetHit hit = fromBelow(170).checkHit(ohlc(160, 166, 159, 165), ohlc(165, 171, 164, 168));

    assertNotNull(hit);
    assertEquals(HitType.INTRADAY, hit.getType());
    assertEquals(DAY, hit.getDate());
    assertEquals(170, hit.getTargetPrice());
    assertEquals(165, hit.getPreviousClose());
    assertEquals(165, hit.getOpen());
  }

  @Test
  void fromBelowJumpedOvernightIsGapHit() {
    TargetHit hit = fromBelow(170).checkHit(ohlc(160, 166, 159, 165), ohlc(172, 175, 171, 174));

    assertNotNull(hit);
    assertEquals(HitType.GAP, hit.getType());
    assertEquals(172, hit.getOpen());
  }

  @Test
  void fromBelowTouchedExactlyIsHit() {
    assertNotNull(fromBelow(170).checkHit(ohlc(160, 166, 159, 165), ohlc(165, 170, 164, 168)));
  }

  @Test
  void fromBelowNotReachedIsNotHit() {
    assertNull(fromBelow(170).checkHit(ohlc(160, 166, 159, 165), ohlc(165, 169.99, 164, 168)));
  }

  @Test
  void fromBelowAlreadyAboveYesterdayIsNotHitAgain() {
    assertNull(fromBelow(170).checkHit(ohlc(168, 173, 167, 172), ohlc(172, 175, 171, 174)));
  }

  @Test
  void fromBelowClosedExactlyOnItYesterdayIsNotHitAgain() {
    assertNull(fromBelow(170).checkHit(ohlc(168, 171, 167, 170), ohlc(170, 172, 169, 171)));
  }

  @Test
  void fromBelowIgnoresPriceFallingToTarget() {
    assertNull(fromBelow(170).checkHit(ohlc(175, 176, 172, 173), ohlc(173, 174, 168, 169)));
  }

  @Test
  void fromAboveCrossedDuringTheDayIsIntradayHit() {
    TargetHit hit = fromAbove(150).checkHit(ohlc(158, 159, 154, 155), ohlc(155, 156, 149, 152));

    assertNotNull(hit);
    assertEquals(HitType.INTRADAY, hit.getType());
  }

  @Test
  void fromAboveDroppedOvernightIsGapHit() {
    TargetHit hit = fromAbove(150).checkHit(ohlc(158, 159, 154, 155), ohlc(148, 149, 145, 146));

    assertNotNull(hit);
    assertEquals(HitType.GAP, hit.getType());
  }

  @Test
  void fromAboveAlreadyBelowYesterdayIsNotHitAgain() {
    assertNull(fromAbove(150).checkHit(ohlc(150, 151, 147, 148), ohlc(148, 149, 145, 146)));
  }

  @Test
  void fromAboveNotReachedIsNotHit() {
    assertNull(fromAbove(150).checkHit(ohlc(158, 159, 154, 155), ohlc(155, 156, 150.01, 152)));
  }

  @Test
  void fromAboveIgnoresPriceRisingToTarget() {
    assertNull(fromAbove(150).checkHit(ohlc(145, 148, 144, 147), ohlc(147, 152, 146, 151)));
  }
}
