package interface_adapter.strategies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        "Pair trading · KO (Coca-Cola Co) vs PEP (PepsiCo Inc)", viewModel.getResultTitle());
    assertEquals("07 JUL 2026 – 27 NOV 2026 · 100 trading days", viewModel.getPeriodText());
    assertEquals("+4.50%", viewModel.getTotalReturnText());
    assertEquals("Buy & hold +30.00%", viewModel.getBuyAndHoldText());
    assertEquals("-25.50 pts", viewModel.getVersusBuyAndHoldText());
    assertEquals("12", viewModel.getTradesText());
    assertEquals("58%", viewModel.getWinRateText());
    assertEquals("7 of 12 trades in profit", viewModel.getWinDetailText());
    assertNull(viewModel.getError());
    assertTrue(viewModel.getStockErrors().isEmpty());

    assertEquals(1, events.size());
    assertEquals(StrategiesViewModel.VIEW_NAME, events.get(0).getPropertyName());
    assertSame(viewModel, events.get(0).getNewValue());
  }

  @Test
  void singleStockTitleHasNoVersus() {
    presenter.prepareSuccessView(
        result(List.of("KO"), List.of("Coca-Cola Co"), -0.1, -0.2, 3, 1));

    assertEquals("Pair trading · KO (Coca-Cola Co)", viewModel.getResultTitle());
    assertEquals("-10.00%", viewModel.getTotalReturnText());
    assertEquals("+10.00 pts", viewModel.getVersusBuyAndHoldText());
  }

  @Test
  void missingNameShowsTickerOnly() {
    presenter.prepareSuccessView(result(List.of("KO"), List.of(""), 0, 0, 1, 0));

    assertEquals("Pair trading · KO", viewModel.getResultTitle());
  }

  @Test
  void noTradesShowsNoWinRate() {
    presenter.prepareSuccessView(result(List.of("KO"), List.of("Coca-Cola Co"), 0, 0.3, 0, 0));

    assertEquals("+0.00%", viewModel.getTotalReturnText());
    assertEquals("0", viewModel.getTradesText());
    assertEquals(StrategiesViewModel.NO_VALUE, viewModel.getWinRateText());
    assertEquals("No trades", viewModel.getWinDetailText());
  }

  @Test
  void unknownSymbolMarksOnlyThatFieldAndClearsTheResult() {
    presenter.prepareSuccessView(koPep());

    presenter.prepareUnknownSymbolView(
        new BacktestUnknownSymbolOutputData(List.of("KO", "ZZZZ"), List.of(false, true)));

    assertEquals(List.of("", "No stock with symbol \"ZZZZ\""), viewModel.getStockErrors());
    assertNull(viewModel.getError());
    assertEquals("", viewModel.getTotalReturnText());
    assertEquals("", viewModel.getResultTitle());
    assertEquals(2, events.size());
  }

  @Test
  void failShowsTheErrorAndClearsTheResult() {
    presenter.prepareSuccessView(koPep());
    presenter.prepareUnknownSymbolView(
        new BacktestUnknownSymbolOutputData(List.of("KO", "ZZZZ"), List.of(false, true)));

    presenter.prepareFailView("no data for KO");

    assertEquals("no data for KO", viewModel.getError());
    assertTrue(viewModel.getStockErrors().isEmpty());
    assertEquals("", viewModel.getTradesText());
    assertEquals("", viewModel.getWinRateText());
    assertEquals(3, events.size());
  }
}
