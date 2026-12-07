package interface_adapter.strategies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.ViewModel;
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

  private static SelectStrategyOutputData momentum() {
    return new SelectStrategyOutputData(
        "momentum", "Trend following", "Holds while the stock is rising.", List.of("Stock"));
  }

  @Test
  void successShowsTheStrategyAndItsTickerFields() {
    presenter.prepareSuccessView(pairTrading());

    final StrategiesState state = viewModel.getState();
    assertEquals("pair_trading", state.getSelectedStrategyId());
    assertEquals("Pair trading", state.getStrategyName());
    assertEquals("Buys the traded stock when it is cheap.", state.getStrategyDescription());
    assertEquals(List.of("Traded stock", "Reference stock"), state.getStockLabels());
    assertEquals(List.of("", ""), state.getTickers());
    assertNull(state.getError());

    assertEquals(1, events.size());
    assertEquals(ViewModel.STATE_PROPERTY, events.get(0).getPropertyName());
    assertSame(viewModel, events.get(0).getNewValue());
  }

  @Test
  void choosingAStrategyClearsTheOldResultAndErrors() {
    final StrategiesState old = new StrategiesState();
    old.setResultTitle("After-hours hold · KO");
    old.setTotalReturnText("+4.50%");
    old.setStockErrors(List.of("No stock with symbol \"KOO\""));
    old.setError("Something failed");
    viewModel.setState(old);

    presenter.prepareSuccessView(pairTrading());

    final StrategiesState state = viewModel.getState();
    assertFalse(state.hasResult());
    assertEquals("", state.getTotalReturnText());
    assertTrue(state.getStockErrors().isEmpty());
    assertNull(state.getError());
  }

  @Test
  void choosingAStrategyKeepsTheTypedTickersFieldByField() {
    presenter.prepareSuccessView(pairTrading());
    final StrategiesState typed = viewModel.getState();
    typed.setTickers(List.of("KO", "PEP"));

    presenter.prepareSuccessView(momentum());
    assertEquals(List.of("KO"), viewModel.getState().getTickers());

    presenter.prepareSuccessView(pairTrading());
    assertEquals(List.of("KO", ""), viewModel.getState().getTickers());
  }

  @Test
  void failShowsTheErrorAndKeepsTheCurrentState() {
    presenter.prepareSuccessView(pairTrading());
    viewModel.getState().setResultTitle("Pair trading · KO vs PEP");

    presenter.prepareFailView("Choose a strategy to backtest.");

    final StrategiesState state = viewModel.getState();
    assertEquals("Choose a strategy to backtest.", state.getError());
    assertEquals("pair_trading", state.getSelectedStrategyId());
    assertEquals(2, state.getStockLabels().size());
    assertEquals("Pair trading · KO vs PEP", state.getResultTitle());
    assertEquals(2, events.size());
  }
}
