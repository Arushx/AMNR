package data_access;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import entity.AlertCondition;
import entity.PriceHistory;
import entity.PricePoint;
import entity.PriceTarget;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.PriceSimulation;

class InMemoryPriceSimulationDataAccessObjectTest {

  private static PriceSimulation simulation() {
    LocalDate day = LocalDate.of(2026, 8, 3);
    PriceHistory history =
        new PriceHistory(
            "AAPL",
            List.of(
                new PricePoint(day, 100, 101, 99, 100, 1000),
                new PricePoint(day.plusDays(1), 100, 102, 99, 101, 1000)));
    return new PriceSimulation(history, new PriceTarget("AAPL", 110, AlertCondition.FROM_BELOW));
  }

  @Test
  void isEmptyBeforeAnythingIsSaved() {
    assertNull(new InMemoryPriceSimulationDataAccessObject().get());
  }

  @Test
  void returnsTheSavedSimulation() {
    InMemoryPriceSimulationDataAccessObject dao = new InMemoryPriceSimulationDataAccessObject();
    PriceSimulation simulation = simulation();

    dao.save(simulation);

    assertSame(simulation, dao.get());
  }

  @Test
  void savingAgainReplacesTheEarlierSimulation() {
    InMemoryPriceSimulationDataAccessObject dao = new InMemoryPriceSimulationDataAccessObject();
    dao.save(simulation());
    PriceSimulation second = simulation();

    dao.save(second);

    assertSame(second, dao.get());
  }
}
