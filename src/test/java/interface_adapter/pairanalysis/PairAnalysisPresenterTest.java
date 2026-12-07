package interface_adapter.pairanalysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import use_case.pairanalysis.PairAnalysisOutputData;
import use_case.pairanalysis.PairAnalysisUnknownSymbolOutputData;

class PairAnalysisPresenterTest {

  private PairAnalysisViewModel viewModel;
  private PairAnalysisPresenter presenter;
  private List<PropertyChangeEvent> events;

  @BeforeEach
  void setUp() {
    viewModel = new PairAnalysisViewModel();
    presenter = new PairAnalysisPresenter(viewModel);
    events = new ArrayList<>();
    viewModel.addPropertyChangeListener(events::add);
  }

  private static PairAnalysisOutputData koPep(double correlation) {
    return new PairAnalysisOutputData(
        "KO", "Coca-Cola Co", "PEP", "PepsiCo Inc", correlation, 99,
        List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
  }

  @Test
  void successFormatsResultAndAlertsView() {
    presenter.prepareSuccessView(koPep(0.873149));

    assertEquals("KO (Coca-Cola Co) & PEP (PepsiCo Inc)", viewModel.getPairText());
    assertEquals("0.8731", viewModel.getCorrelationText());
    assertEquals(
        "Based on 99 daily returns on trading days both stocks share",
        viewModel.getDetailText());
    assertNull(viewModel.getError());
    assertNull(viewModel.getFirstSymbolError());
    assertNull(viewModel.getSecondSymbolError());

    assertEquals(1, events.size());
    assertEquals(ViewModel.STATE_PROPERTY, events.get(0).getPropertyName());
    assertSame(viewModel, events.get(0).getNewValue());
  }

  @Test
  void negativeCorrelationKeepsSign() {
    presenter.prepareSuccessView(koPep(-0.5));

    assertEquals("-0.5000", viewModel.getCorrelationText());
  }

  @Test
  void missingNameShowsTickerOnly() {
    presenter.prepareSuccessView(
        new PairAnalysisOutputData(
            "KO", "", "PEP", "PepsiCo Inc", 0.5, 9,
            List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

    assertEquals("KO & PEP (PepsiCo Inc)", viewModel.getPairText());
  }

  @Test
  void unknownSymbolMarksOnlyThatField() {
    presenter.prepareSuccessView(koPep(0.9));

    presenter.prepareUnknownSymbolView(
        new PairAnalysisUnknownSymbolOutputData("KO", "ZZZZ", false, true));

    assertNull(viewModel.getFirstSymbolError());
    assertEquals("No stock with symbol \"ZZZZ\"", viewModel.getSecondSymbolError());
    assertNull(viewModel.getError());
    assertEquals("", viewModel.getCorrelationText());
    assertEquals("", viewModel.getPairText());
    assertEquals(2, events.size());
  }

  @Test
  void bothUnknownMarksBothFields() {
    presenter.prepareUnknownSymbolView(
        new PairAnalysisUnknownSymbolOutputData("AAAA", "BBBB", true, true));

    assertEquals("No stock with symbol \"AAAA\"", viewModel.getFirstSymbolError());
    assertEquals("No stock with symbol \"BBBB\"", viewModel.getSecondSymbolError());
  }

  @Test
  void suggestionsAreListedForTheUnknownField() {
    presenter.prepareUnknownSymbolView(
        new PairAnalysisUnknownSymbolOutputData(
            "BIG OIL", "KO", true, false,
            List.of("XOM", "CVX"), List.of("Exxon Mobil Corporation", "Chevron Corporation"),
            List.of(), List.of()));

    assertEquals(
        "No stock with symbol \"BIG OIL\". Pick one from the list.",
        viewModel.getFirstSymbolError());
    assertEquals(
        List.of("XOM  Exxon Mobil Corporation", "CVX  Chevron Corporation"),
        viewModel.getFirstSuggestionLabels());
    assertEquals(List.of("XOM", "CVX"), viewModel.getFirstSuggestionSymbols());
    assertEquals(List.of(), viewModel.getSecondSuggestionLabels());
  }

  @Test
  void successClearsSuggestions() {
    presenter.prepareUnknownSymbolView(
        new PairAnalysisUnknownSymbolOutputData(
            "BIG OIL", "KO", true, false,
            List.of("XOM"), List.of("Exxon Mobil Corporation"), List.of(), List.of()));

    presenter.prepareSuccessView(koPep(0.9));

    assertEquals(List.of(), viewModel.getFirstSuggestionLabels());
  }

  @Test
  void failureShowsErrorAndClearsResultAndFieldErrors() {
    presenter.prepareUnknownSymbolView(
        new PairAnalysisUnknownSymbolOutputData("ZZZZ", "KO", true, false));

    presenter.prepareFailView("Could not get price history for IBM");

    assertEquals("Could not get price history for IBM", viewModel.getError());
    assertNull(viewModel.getFirstSymbolError());
    assertEquals("", viewModel.getCorrelationText());
    assertEquals("", viewModel.getDetailText());
  }

  @Test
  void successClearsEarlierErrors() {
    presenter.prepareUnknownSymbolView(
        new PairAnalysisUnknownSymbolOutputData("ZZZZ", "KO", true, false));
    presenter.prepareFailView("Enter two ticker symbols.");

    presenter.prepareSuccessView(koPep(0.9));

    assertNull(viewModel.getError());
    assertNull(viewModel.getFirstSymbolError());
  }

  @Test
  void sameErrorTwiceStillAlertsView() {
    presenter.prepareFailView("Enter two ticker symbols.");
    presenter.prepareFailView("Enter two ticker symbols.");

    assertEquals(2, events.size());
  }

  private static PairAnalysisOutputData koPepWithCharts() {
    return new PairAnalysisOutputData(
        "KO",
        "Coca-Cola Co",
        "PEP",
        "PepsiCo Inc",
        0.9,
        1,
        List.of(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3)),
        List.of(100.0, 110.0),
        List.of(100.0, 105.0),
        List.of(-1.0, 1.0),
        List.of(0.1),
        List.of(0.05));
  }

  @Test
  void successCopiesChartSeriesAndFormatsChartLabels() {
    presenter.prepareSuccessView(koPepWithCharts());

    assertEquals("━ KO", viewModel.getFirstLegendText());
    assertEquals("┅ PEP", viewModel.getSecondLegendText());
    assertEquals("→ KO return    ↑ PEP return", viewModel.getReturnsAxesText());
    assertEquals(
        List.of("02 NOV 2026", "03 NOV 2026"),
        viewModel.getChartDateLabels());
    assertEquals(List.of(100.0, 110.0), viewModel.getFirstNormalized());
    assertEquals(List.of(100.0, 105.0), viewModel.getSecondNormalized());
    assertEquals(List.of(-1.0, 1.0), viewModel.getSpreadScores());
    assertEquals(List.of(0.1), viewModel.getFirstReturns());
    assertEquals(List.of(0.05), viewModel.getSecondReturns());
  }

  @Test
  void failureClearsCharts() {
    presenter.prepareSuccessView(koPepWithCharts());

    presenter.prepareFailView("Network down");

    assertChartsEmpty();
  }

  @Test
  void unknownSymbolClearsCharts() {
    presenter.prepareSuccessView(koPepWithCharts());

    presenter.prepareUnknownSymbolView(
        new PairAnalysisUnknownSymbolOutputData("KO", "ZZZZ", false, true));

    assertChartsEmpty();
  }

  private void assertChartsEmpty() {
    assertEquals("", viewModel.getFirstLegendText());
    assertEquals("", viewModel.getSecondLegendText());
    assertEquals("", viewModel.getReturnsAxesText());
    assertTrue(viewModel.getChartDateLabels().isEmpty());
    assertTrue(viewModel.getFirstNormalized().isEmpty());
    assertTrue(viewModel.getSecondNormalized().isEmpty());
    assertTrue(viewModel.getSpreadScores().isEmpty());
    assertTrue(viewModel.getFirstReturns().isEmpty());
    assertTrue(viewModel.getSecondReturns().isEmpty());
  }
}
