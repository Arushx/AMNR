package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks every metric on short price series whose answers can be worked out by hand. Each series
 * has one close per calendar day starting on DAY0, so day i is DAY0.plusDays(i).
 */
class RiskMetricsTest {

  private static final LocalDate DAY0 = LocalDate.of(2026, 3, 2);
  private static final double TOLERANCE = 1e-9;

  private static PriceHistory closes(double... closes) {
    List<PricePoint> points = new ArrayList<>();
    for (int i = 0; i < closes.length; i++) {
      points.add(new PricePoint(DAY0.plusDays(i), closes[i], closes[i], closes[i], closes[i], 100));
    }
    return new PriceHistory("ACME", points);
  }

  /** Builds closes from 100 so that the daily returns are exactly the given percents. */
  private static PriceHistory fromReturns(double... percents) {
    double[] closes = new double[percents.length + 1];
    closes[0] = 100;
    for (int i = 0; i < percents.length; i++) {
      closes[i + 1] = closes[i] * (1 + percents[i] / 100);
    }
    return closes(closes);
  }

  // 21 days: up 10%, down to 99 (10% below the 110 peak), back above 110 on day 5, then rising.
  private static final PriceHistory DIP_THEN_RALLY =
      closes(100, 110, 99, 105, 108, 111, 112, 113, 114, 115, 116, 117, 118, 119, 120, 121, 122,
          123, 124, 125, 126);

  // 21 days: up 20% to a high of 120, down 10% to 108, then flat for 18 days.
  private static final PriceHistory DROP_THEN_FLAT =
      closes(100, 120, 108, 108, 108, 108, 108, 108, 108, 108, 108, 108, 108, 108, 108, 108, 108,
          108, 108, 108, 108);

  @Test
  void describesThePeriod() {
    RiskMetrics m = RiskMetrics.of(DIP_THEN_RALLY);

    assertEquals("ACME", m.getSymbol());
    assertEquals(DAY0, m.getStart());
    assertEquals(DAY0.plusDays(20), m.getEnd());
    assertEquals(21, m.getTradingDays());
  }

  @Test
  void maxDrawdownIsTheLargestFallFromAPeak() {
    RiskMetrics m = RiskMetrics.of(DIP_THEN_RALLY);

    // 110 -> 99 is (110 - 99) / 110 = 10%.
    assertEquals(10.0, m.getMaxDrawdownPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(1), m.getMaxDrawdownPeakDate());
    assertEquals(DAY0.plusDays(2), m.getMaxDrawdownTroughDate());
  }

  @Test
  void daysUnderwaterAreTheDaysBelowAnEarlierPeak() {
    // 99, 105 and 108 are below 110; 111 is a new peak.
    assertEquals(3, RiskMetrics.of(DIP_THEN_RALLY).getDaysUnderwater());
    // Every day after the 120 high closes at 108.
    assertEquals(19, RiskMetrics.of(DROP_THEN_FLAT).getDaysUnderwater());
  }

  @Test
  void currentDrawdownComparesTheLastCloseWithTheHigh() {
    RiskMetrics rally = RiskMetrics.of(DIP_THEN_RALLY);
    assertEquals(0.0, rally.getCurrentDrawdownPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(20), rally.getHighDate());

    RiskMetrics flat = RiskMetrics.of(DROP_THEN_FLAT);
    // (120 - 108) / 120 = 10%.
    assertEquals(10.0, flat.getCurrentDrawdownPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(1), flat.getHighDate());
  }

  @Test
  void longestStreaksOfUpAndDownDays() {
    RiskMetrics rally = RiskMetrics.of(DIP_THEN_RALLY);
    // Returns: +, -, then 18 ups in a row (days 3 to 20).
    assertEquals(18, rally.getLongestUpStreak());
    assertEquals(1, rally.getLongestDownStreak());

    // +3 +3 -1 -1 -1 0 +1, then 0s: the flat day ends the down streak.
    RiskMetrics mixed =
        RiskMetrics.of(fromReturns(3, 3, -1, -1, -1, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
    assertEquals(2, mixed.getLongestUpStreak());
    assertEquals(3, mixed.getLongestDownStreak());
  }

  @Test
  void flatDaysEndStreaks() {
    // +1, 0, +1, 0, ... never two ups in a row.
    RiskMetrics m =
        RiskMetrics.of(fromReturns(1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0));
    assertEquals(1, m.getLongestUpStreak());
    assertEquals(0, m.getLongestDownStreak());
  }

  @Test
  void bestAndWorstDaysWithDates() {
    RiskMetrics m = RiskMetrics.of(DIP_THEN_RALLY);

    assertEquals(10.0, m.getBestDay().getPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(1), m.getBestDay().getDate());
    assertEquals(-10.0, m.getWorstDay().getPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(2), m.getWorstDay().getDate());
  }

  @Test
  void annualizedVolatilityFromKnownReturns() {
    // 20 returns alternating +1% and -1%: mean 0, sample variance 20 / 19.
    RiskMetrics m =
        RiskMetrics.of(fromReturns(1, -1, 1, -1, 1, -1, 1, -1, 1, -1, 1, -1, 1, -1, 1, -1, 1, -1,
            1, -1));
    double expected = Math.sqrt(20.0 / 19.0) * Math.sqrt(252);

    assertEquals(expected, m.getAnnualizedVolatilityPercent(), 1e-6);
    assertEquals(VolatilityLevel.LOW, m.getVolatilityLevel());
  }

  @Test
  void bigSwingsAreHighVolatility() {
    // Returns +20, -10, then 18 zeros: mean 0.5, squared deviations 380.25 + 110.25 + 18 * 0.25
    // = 495, sample variance 495 / 19, standard deviation about 5.104% a day, about 81% a year.
    RiskMetrics m = RiskMetrics.of(DROP_THEN_FLAT);

    assertEquals(Math.sqrt(495.0 / 19.0) * Math.sqrt(252), m.getAnnualizedVolatilityPercent(),
        1e-6);
    assertEquals(VolatilityLevel.HIGH, m.getVolatilityLevel());
  }

  @Test
  void valueAtRiskIsTheFifthWorstOf99Returns() {
    // 99 returns from -49% to +49%, in a mixed order. The 5 worst are -49 to -45, so the
    // 5th-worst (position ceil(0.05 * 99) = 5) is -45.
    double[] percents = new double[99];
    for (int i = 0; i < 99; i++) {
      percents[i] = (i * 37) % 99 - 49;
    }
    RiskMetrics m = RiskMetrics.of(fromReturns(percents));

    assertEquals(100, m.getTradingDays());
    assertEquals(-45.0, m.getValueAtRisk95Percent(), 1e-6);
  }

  @Test
  void valueAtRiskWithTwentyReturnsIsTheWorstDay() {
    // ceil(0.05 * 20) = 1, so it is the single worst return.
    assertEquals(-10.0, RiskMetrics.of(DIP_THEN_RALLY).getValueAtRisk95Percent(), TOLERANCE);
  }

  @Test
  void flatPricesHaveNoRisk() {
    double[] flat = new double[21];
    java.util.Arrays.fill(flat, 100);
    RiskMetrics m = RiskMetrics.of(closes(flat));

    assertEquals(0.0, m.getAnnualizedVolatilityPercent(), TOLERANCE);
    assertEquals(VolatilityLevel.LOW, m.getVolatilityLevel());
    assertEquals(0.0, m.getMaxDrawdownPercent(), TOLERANCE);
    assertNull(m.getMaxDrawdownPeakDate());
    assertNull(m.getMaxDrawdownTroughDate());
    assertEquals(0.0, m.getCurrentDrawdownPercent(), TOLERANCE);
    assertEquals(DAY0, m.getHighDate());
    assertEquals(0, m.getDaysUnderwater());
    assertEquals(0, m.getLongestUpStreak());
    assertEquals(0, m.getLongestDownStreak());
    assertEquals(0.0, m.getValueAtRisk95Percent(), TOLERANCE);
    assertEquals(DAY0.plusDays(1), m.getBestDay().getDate());
  }

  @Test
  void needsAtLeast21TradingDays() {
    double[] twenty = new double[20];
    java.util.Arrays.fill(twenty, 100);

    IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> RiskMetrics.of(closes(twenty)));
    assertEquals("need at least 21 trading days, got 20", e.getMessage());
  }

  @Test
  void chartSeriesHaveOneValuePerDay() {
    RiskMetrics m = RiskMetrics.of(DIP_THEN_RALLY);

    assertEquals(21, m.getDates().size());
    assertEquals(DAY0, m.getDates().get(0));
    assertEquals(DAY0.plusDays(20), m.getDates().get(20));
    assertEquals(List.of(100.0, 110.0, 99.0), m.getCloses().subList(0, 3));
    assertEquals(21, m.getDrawdownSeries().size());
  }

  @Test
  void drawdownSeriesIsTheFallBelowTheRunningPeak() {
    List<Double> series = RiskMetrics.of(DIP_THEN_RALLY).getDrawdownSeries();

    // 100 (first day), 110 (new high), 99 and 105 and 108 (below 110), 111 (new high).
    assertEquals(0.0, series.get(0), TOLERANCE);
    assertEquals(0.0, series.get(1), TOLERANCE);
    assertEquals(10.0, series.get(2), TOLERANCE);
    assertEquals((110.0 - 105.0) / 110.0 * 100, series.get(3), TOLERANCE);
    assertEquals((110.0 - 108.0) / 110.0 * 100, series.get(4), TOLERANCE);
    assertEquals(0.0, series.get(5), TOLERANCE);
    assertEquals(RiskMetrics.of(DIP_THEN_RALLY).getMaxDrawdownPercent(),
        series.stream().mapToDouble(Double::doubleValue).max().getAsDouble(), TOLERANCE);
  }

  @Test
  void chartSeriesCannotBeChanged() {
    RiskMetrics m = RiskMetrics.of(DIP_THEN_RALLY);

    assertThrows(UnsupportedOperationException.class, () -> m.getCloses().add(1.0));
    assertThrows(UnsupportedOperationException.class, () -> m.getDrawdownSeries().clear());
  }
}
