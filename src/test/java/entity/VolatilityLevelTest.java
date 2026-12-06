package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class VolatilityLevelTest {

  @Test
  void cutoffsAt20And40Percent() {
    assertEquals(VolatilityLevel.LOW, VolatilityLevel.of(0));
    assertEquals(VolatilityLevel.LOW, VolatilityLevel.of(19.99));
    assertEquals(VolatilityLevel.MODERATE, VolatilityLevel.of(20));
    assertEquals(VolatilityLevel.MODERATE, VolatilityLevel.of(39.99));
    assertEquals(VolatilityLevel.HIGH, VolatilityLevel.of(40));
    assertEquals(VolatilityLevel.HIGH, VolatilityLevel.of(120));
  }

  @Test
  void rejectsImpossibleValues() {
    assertThrows(IllegalArgumentException.class, () -> VolatilityLevel.of(-1));
    assertThrows(IllegalArgumentException.class, () -> VolatilityLevel.of(Double.NaN));
    assertThrows(IllegalArgumentException.class,
        () -> VolatilityLevel.of(Double.POSITIVE_INFINITY));
  }
}
