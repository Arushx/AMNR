package interface_adapter.search_stock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.ViewManagerModel;
import interface_adapter.pairanalysis.PairAnalysisViewModel;
import java.beans.PropertyChangeEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.search_stock.SearchStockMatchesOutputData;
import use_case.search_stock.SearchStockOutputData;

class SearchStockPresenterTest {

  private static final LocalDate DAY = LocalDate.of(2026, 11, 13);

  private final SearchStockViewModel viewModel = new SearchStockViewModel();
  private final ViewManagerModel viewManagerModel = new ViewManagerModel();
  private final PairAnalysisViewModel pairAnalysisViewModel = new PairAnalysisViewModel();
  private final SearchStockPresenter presenter =
      new SearchStockPresenter(viewModel, viewManagerModel, pairAnalysisViewModel);
  private int notifications;
  private final List<PropertyChangeEvent> pairEvents = new ArrayList<>();
  private final List<PropertyChangeEvent> viewManagerEvents = new ArrayList<>();

  SearchStockPresenterTest() {
    viewModel.addPropertyChangeListener(event -> notifications++);
    pairAnalysisViewModel.addPropertyChangeListener(pairEvents::add);
    viewManagerModel.addPropertyChangeListener(viewManagerEvents::add);
  }

  private static SearchStockOutputData output(double price, double change, double percent) {
    return new SearchStockOutputData(
        "IBM", price, change, percent, DAY, List.of(DAY), List.of(price),
        false, 0, 0, 0);
  }

  private static SearchStockOutputData withRange(double rangePercent) {
    return new SearchStockOutputData(
        "IBM", 247.13, 2.46, 1.0054, DAY, List.of(DAY.minusDays(1), DAY), List.of(244.67, 247.13),
        true, rangePercent, 1247.13, 244.67);
  }

  @Test
  void successFormatsQuoteForDisplay() {
    presenter.prepareSuccessView(output(247.13, 2.46, 1.0054));

    SearchStockState state = viewModel.getState();
    assertEquals("IBM", state.getSymbol());
    assertEquals("$247.13", state.getPriceText());
    assertEquals("+2.46 (+1.01%)", state.getChangeText());
    assertEquals("As of Nov 13, 2026", state.getAsOfText());
    assertTrue(state.isUp());
    assertEquals(List.of("13 NOV 2026"), state.getChartDateLabels());
    assertEquals(List.of(247.13), state.getChartCloses());
    assertNull(state.getError());
    assertEquals(1, notifications);
  }

  @Test
  void fallingPriceShowsMinusAndIsNotUp() {
    presenter.prepareSuccessView(output(1240.5, -4.67, -0.3751));

    SearchStockState state = viewModel.getState();
    assertEquals("$1,240.50", state.getPriceText());
    assertEquals("-4.67 (-0.38%)", state.getChangeText());
    assertFalse(state.isUp());
  }

  @Test
  void failureSetsErrorAndNotifies() {
    presenter.prepareFailView("No quote found for that symbol");

    assertEquals("No quote found for that symbol", viewModel.getState().getError());
    assertEquals(1, notifications);
  }

  @Test
  void successAfterFailureClearsTheError() {
    presenter.prepareFailView("oops");
    presenter.prepareSuccessView(output(247.13, 2.46, 1.0054));

    assertNull(viewModel.getState().getError());
  }

  @Test
  void matchesBecomeLabelsAndSymbols() {
    presenter.prepareMatchesView(
        new SearchStockMatchesOutputData(
            "apple",
            List.of("AAPL", "XYZ"),
            List.of("Apple Inc", "Apple Something"),
            List.of("NASDAQ", "")));

    SearchStockState state = viewModel.getState();
    assertEquals(
        List.of("AAPL  Apple Inc  (NASDAQ)", "XYZ  Apple Something"), state.getMatchLabels());
    assertEquals(List.of("AAPL", "XYZ"), state.getMatchSymbols());
    assertEquals("", state.getPriceText());
    assertNull(state.getError());
    assertEquals(1, notifications);
  }

  @Test
  void showingAStockClearsOldMatches() {
    presenter.prepareMatchesView(
        new SearchStockMatchesOutputData(
            "apple", List.of("AAPL"), List.of("Apple Inc"), List.of("NASDAQ")));
    presenter.prepareSuccessView(output(247.13, 2.46, 1.0054));

    assertTrue(viewModel.getState().getMatchLabels().isEmpty());
  }

  @Test
  void rangeStatsAreFormattedForDisplay() {
    presenter.prepareSuccessView(withRange(1.0054));

    SearchStockState state = viewModel.getState();
    assertEquals("+1.01%", state.getRangeChangeText());
    assertEquals("$1,247.13", state.getHighText());
    assertEquals("$244.67", state.getLowText());
    assertTrue(state.isRangeUp());
  }

  @Test
  void fallingRangeIsNotUp() {
    presenter.prepareSuccessView(withRange(-3.5));

    SearchStockState state = viewModel.getState();
    assertEquals("-3.50%", state.getRangeChangeText());
    assertFalse(state.isRangeUp());
  }

  @Test
  void rangeWithoutStatsShowsDashes() {
    presenter.prepareSuccessView(output(247.13, 2.46, 1.0054));

    SearchStockState state = viewModel.getState();
    assertEquals("—", state.getRangeChangeText());
    assertEquals("—", state.getHighText());
    assertEquals("—", state.getLowText());
  }

  @Test
  void rangeDatesAreFormattedForTheChart() {
    presenter.prepareSuccessView(withRange(1.0));

    assertEquals(List.of("12 NOV 2026", "13 NOV 2026"), viewModel.getState().getChartDateLabels());
  }

  @Test
  void switchToPairAnalysisFillsStockAAndOpensThePairView() {
    presenter.switchToPairAnalysisView("IBM");

    assertEquals("IBM", pairAnalysisViewModel.getFirstTicker());
    assertEquals(1, pairEvents.size());
    assertEquals(
        PairAnalysisViewModel.FIRST_TICKER_PROPERTY, pairEvents.get(0).getPropertyName());
    assertEquals(PairAnalysisViewModel.VIEW_NAME, viewManagerModel.getActiveView());
    assertEquals(1, viewManagerEvents.size());
    assertEquals(0, notifications);
  }
}
