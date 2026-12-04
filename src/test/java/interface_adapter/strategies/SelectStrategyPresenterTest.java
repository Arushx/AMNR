package interface_adapter.strategies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.select_strategy.SelectStrategyOutputData;

class SelectStrategyPresenterTest {

  private StrategiesViewModel viewModel;
  private SelectStrategyPresenter presenter;
  private List<PropertyChangeEvent> events;

  @BeforeEach
  void setUp() {
    viewModel = new StrategiesViewModel();
    presenter = new SelectStrategyPresenter(viewModel);
    events = new ArrayList<>();
    viewModel.addPropertyChangeListener(events::add);
  }

  private static SelectStrategyOutputData pairTrading() {
    return new SelectStrategyOutputData(
        "pair_trading", "Pair trading", "Buys the traded stock when it is cheap.",
        List.of("Traded stock", "Reference stock"));
  }

  @Test
  void successShowsTheStrategyAndItsTickerFields() {
    presenter.prepareSuccessView(pairTrading());

    assertEquals("pair_trading", viewModel.getSelectedStrategyId());
    assertEquals("Pair trading", viewModel.getStrategyName());
    assertEquals("Buys the traded stock when it is cheap.", viewModel.getStrategyDescription());
    assertEquals(List.of("Traded stock", "Reference stock"), viewModel.getStockLabels());
    assertNull(viewModel.getError());

    assertEquals(1, events.size());
    assertEquals(StrategiesViewModel.VIEW_NAME, events.get(0).getPropertyName());
    assertSame(viewModel, events.get(0).getNewValue());
  }

  @Test
  void choosingAStrategyClearsTheOldResultAndErrors() {
    viewModel.setTotalReturnText("+4.50%");
    viewModel.setResultTitle("After-hours hold · KO");
    viewModel.setStockErrors(List.of("No stock with symbol \"KOO\""));
    viewModel.setError("Something failed");

    presenter.prepareSuccessView(pairTrading());

    assertEquals("", viewModel.getTotalReturnText());
    assertEquals("", viewModel.getResultTitle());
    assertTrue(viewModel.getStockErrors().isEmpty());
    assertNull(viewModel.getError());
  }

  @Test
  void failShowsTheErrorAndKeepsTheCurrentStrategy() {
    presenter.prepareSuccessView(pairTrading());

    presenter.prepareFailView("Choose a strategy to backtest.");

    assertEquals("Choose a strategy to backtest.", viewModel.getError());
    assertEquals("pair_trading", viewModel.getSelectedStrategyId());
    assertEquals(2, viewModel.getStockLabels().size());
    assertEquals(2, events.size());
  }
}
