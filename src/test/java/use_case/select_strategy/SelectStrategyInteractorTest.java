package use_case.select_strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.strategy.MomentumStrategyFactory;
import use_case.strategy.PairTradingStrategyFactory;
import use_case.strategy.RandomStrategyFactory;

class SelectStrategyInteractorTest {

  private RecordingPresenter presenter;
  private SelectStrategyInteractor interactor;

  @BeforeEach
  void setUp() {
    presenter = new RecordingPresenter();
    interactor =
        new SelectStrategyInteractor(
            Map.of(
                PairTradingStrategyFactory.ID, new PairTradingStrategyFactory(),
                MomentumStrategyFactory.ID, new MomentumStrategyFactory(),
                RandomStrategyFactory.ID, new RandomStrategyFactory(new Random(1))),
            presenter);
  }

  @Test
  void reportsTheStrategysNameDescriptionAndStocks() {
    interactor.execute(new SelectStrategyInputData(PairTradingStrategyFactory.ID));

    final SelectStrategyOutputData output = presenter.output;
    assertNull(presenter.error);
    assertEquals(PairTradingStrategyFactory.ID, output.getStrategyId());
    assertEquals("Pair trading", output.getName());
    assertEquals(new PairTradingStrategyFactory().getDescription(), output.getDescription());
    assertEquals(List.of("Traded stock", "Reference stock"), output.getStockLabels());
  }

  @Test
  void singleStockStrategyAsksForOneStock() {
    interactor.execute(new SelectStrategyInputData(MomentumStrategyFactory.ID));

    assertEquals(List.of("Stock"), presenter.output.getStockLabels());
  }

  @Test
  void unknownStrategyFails() {
    interactor.execute(new SelectStrategyInputData("buy_everything"));

    assertEquals("Choose a strategy to backtest.", presenter.error);
    assertNull(presenter.output);
  }

  @Test
  void missingStrategyFails() {
    interactor.execute(new SelectStrategyInputData(null));

    assertEquals("Choose a strategy to backtest.", presenter.error);
  }

  /** Remembers what the interactor sent so tests can check it. */
  private static class RecordingPresenter implements SelectStrategyOutputBoundary {
    private SelectStrategyOutputData output;
    private String error;

    @Override
    public void prepareSuccessView(SelectStrategyOutputData outputData) {
      output = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      error = errorMessage;
    }
  }
}
