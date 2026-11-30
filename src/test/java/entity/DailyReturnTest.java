package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DailyReturnTest {

  @Test
  void keepsDateAndPercent() {
    DailyReturn r = new DailyReturn(LocalDate.of(2026, 3, 3), -2.5);

    assertEquals(LocalDate.of(2026, 3, 3), r.getDate());
    assertEquals(-2.5, r.getPercent());
  }

  @Test
  void rejectsMissingDateOrImpossiblePercent() {
    assertThrows(IllegalArgumentException.class, () -> new DailyReturn(null, 1));
    assertThrows(IllegalArgumentException.class,
        () -> new DailyReturn(LocalDate.of(2026, 3, 3), Double.NaN));
  }
}
