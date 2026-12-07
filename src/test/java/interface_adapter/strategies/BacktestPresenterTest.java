package interface_adapter.strategies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.ViewModel;
import java.beans.PropertyChangeEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.backtest.BacktestOutputData;
import use_case.backtest.BacktestUnknownSymbolOutputData;

class BacktestPresenterTest {

  private StrategiesViewModel viewModel;
  private BacktestPresenter presenter;
  private List<PropertyChangeEvent> events;

  @BeforeEach
  void setUp() {
    viewModel = new StrategiesViewModel();
    presenter = new BacktestPresenter(viewModel);
    events = new ArrayList<>();
    viewModel.addPropertyChangeListener(events::add);
  }

  private static BacktestOutputData result(
      List<String> tickers, List<String> names, double totalReturn, double buyAndHold,
      int trades, int wins) {
    return new BacktestOutputData(
        "pair_trading", "Pair trading", tickers, names,
        LocalDate.of(2026, 7, 7), LocalDate.of(2026, 11, 27), 100,
        totalReturn, buyAndHold, trades, wins, trades == 0 ? 0 : (double) wins / trades);
  }

  private static BacktestOutputData koPep() {
    return result(
        List.of("KO", "PEP"), List.of("Coca-Cola Co", "PepsiCo Inc"), 0.045, 0.3, 12, 7);
  }

  @Test
  void successFormatsTheResultAndAlertsTheView() {
    presenter.prepareSuccessView(koPep());

    assertEquals(
        "Pair trading · KO (Coca-Cola Co) vs PEP (PepsiCo Inc)", viewModel.getState().getResultTitle());
    assertEquals("07 JUL 2026 – 27 NOV 2026 · 100 trading days", viewModel.getState().getPeriodText());
    assertEquals("+4.50%", viewModel.getState().getTotalReturnText());
    assertEquals("Buy & hold +30.00%", viewModel.getState().getBuyAndHoldText());
    assertEquals("-25.50 pts", viewModel.getState().getVersusBuyAndHoldText());
    assertEquals("12", viewModel.getState().getTradesText());
    assertEquals("58%", viewModel.getState().getWinRateText());
    assertEquals("7 of 12 trades in profit", viewModel.getState().getWinDetailText());
    assertNull(viewModel.getState().getError());
    assertTrue(viewModel.getState().getStockErrors().isEmpty());
    assertTrue(viewModel.getState().hasResult());

    assertEquals(1, events.size());
    assertEquals(ViewModel.STATE_PROPERTY, events.get(0).getPropertyName());
    assertSame(viewModel, events.get(0).getNewValue());
  }

  @Test
  void successStoresANewStateAndLeavesTheOldOneUnchanged() {
    presenter.prepareFailView("no data for KO");
    final StrategiesState failed = viewModel.getState();

    presenter.prepareSuccessView(koPep());

    assertNotSame(failed, viewModel.getState());
    assertEquals("no data for KO", failed.getError());
    assertEquals("", failed.getResultTitle());
    assertNull(viewModel.getState().getError());
  }

  @Test
  void resultKeepsTheChosenStrategyAndTypedTickers() {
    final StrategiesState chosen = new StrategiesState();
    chosen.setSelectedStrategyId("pair_trading");
    chosen.setStockLabels(List.of("Traded stock", "Reference stock"));
    chosen.setTickers(List.of("ko", "pep"));
    viewModel.setState(chosen);

    presenter.prepareSuccessView(koPep());

    assertEquals("pair_trading", viewModel.getState().getSelectedStrategyId());
    assertEquals(List.of("Traded stock", "Reference stock"), viewModel.getState().getStockLabels());
    assertEquals(List.of("ko", "pep"), viewModel.getState().getTickers());
  }

  @Test
  void singleStockTitleHasNoVersus() {
    presenter.prepareSuccessView(
        result(List.of("KO"), List.of("Coca-Cola Co"), -0.1, -0.2, 3, 1));

    assertEquals("Pair trading · KO (Coca-Cola Co)", viewModel.getState().getResultTitle());
    assertEquals("-10.00%", viewModel.getState().getTotalReturnText());
    assertEquals("+10.00 pts", viewModel.getState().getVersusBuyAndHoldText());
  }

  @Test
  void missingNameShowsTickerOnly() {
    presenter.prepareSuccessView(result(List.of("KO"), List.of(""), 0, 0, 1, 0));

    assertEquals("Pair trading · KO", viewModel.getState().getResultTitle());
  }

  @Test
  void noTradesShowsNoWinRate() {
    presenter.prepareSuccessView(result(List.of("KO"), List.of("Coca-Cola Co"), 0, 0.3, 0, 0));

    assertEquals("+0.00%", viewModel.getState().getTotalReturnText());
    assertEquals("0", viewModel.getState().getTradesText());
    assertEquals(StrategiesViewModel.NO_VALUE, viewModel.getState().getWinRateText());
    assertEquals("No trades", viewModel.getState().getWinDetailText());
  }

  @Test
  void unknownSymbolMarksOnlyThatFieldAndClearsTheResult() {
    presenter.prepareSuccessView(koPep());

    presenter.prepareUnknownSymbolView(
        new BacktestUnknownSymbolOutputData(List.of("KO", "ZZZZ"), List.of(false, true)));

    assertEquals(List.of("", "No stock with symbol \"ZZZZ\""), viewModel.getState().getStockErrors());
    assertNull(viewModel.getState().getError());
    assertEquals("", viewModel.getState().getTotalReturnText());
    assertEquals("", viewModel.getState().getResultTitle());
    assertFalse(viewModel.getState().hasResult());
    assertEquals(2, events.size());
  }

  @Test
  void suggestionsAreListedForTheUnknownField() {
    presenter.prepareUnknownSymbolView(
        new BacktestUnknownSymbolOutputData(
            List.of("KO", "SOFT DRINKS"),
            List.of(false, true),
            List.of(List.of(), List.of("PEP")),
            List.of(List.of(), List.of("PepsiCo Inc"))));

    assertEquals(
        "No stock with symbol \"SOFT DRINKS\". Pick one from the list.",
        viewModel.getState().getStockErrors().get(1));
    assertEquals(
        List.of(List.of(), List.of("PEP  PepsiCo Inc")), viewModel.getState().getSuggestionLabels());
    assertEquals(
        List.of(List.of(), List.of("PEP")), viewModel.getState().getSuggestionSymbols());

    presenter.prepareFailView("no data for KO");

    assertTrue(viewModel.getState().getSuggestionLabels().isEmpty());
  }

  @Test
  void failShowsTheErrorAndClearsTheResult() {
    presenter.prepareSuccessView(koPep());
    presenter.prepareUnknownSymbolView(
        new BacktestUnknownSymbolOutputData(List.of("KO", "ZZZZ"), List.of(false, true)));

    presenter.prepareFailView("no data for KO");

    assertEquals("no data for KO", viewModel.getState().getError());
    assertTrue(viewModel.getState().getStockErrors().isEmpty());
    assertEquals("", viewModel.getState().getTradesText());
    assertEquals("", viewModel.getState().getWinRateText());
    assertFalse(viewModel.getState().hasResult());
    assertEquals(3, events.size());
  }
}
