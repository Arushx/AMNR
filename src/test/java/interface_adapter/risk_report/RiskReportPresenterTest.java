package interface_adapter.risk_report;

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
import use_case.risk_report.RiskReportOutputData;

class RiskReportPresenterTest {

  private RiskReportViewModel viewModel;
  private RiskReportPresenter presenter;
  private List<PropertyChangeEvent> events;

  @BeforeEach
  void setUp() {
    viewModel = new RiskReportViewModel();
    presenter = new RiskReportPresenter(viewModel);
    events = new ArrayList<>();
    viewModel.addPropertyChangeListener(events::add);
  }

  /** A made-up report for "ACME" over Mar 2 to Mar 31, 2026, with a 3-day chart series. */
  private static RiskReportOutputData.Builder acme() {
    return RiskReportOutputData.builder()
        .stock("ACME", "Acme Corp")
        .period(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 31), 22)
        .volatility(45.678, "HIGH")
        .maxDrawdown(12.34, LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 12))
        .currentDrawdown(4.96, LocalDate.of(2026, 3, 20))
        .days(9, 4, 1)
        .extremeDays(6.25, LocalDate.of(2026, 3, 16), -7.04, LocalDate.of(2026, 3, 9))
        .valueAtRisk95(-3.14)
        .series(
            List.of(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 3), LocalDate.of(2026, 3, 4)),
            List.of(100.0, 110.0, 99.0),
            List.of(0.0, 0.0, 10.0));
  }

  @Test
  void successFillsEveryTileAndAlertsView() {
    presenter.prepareSuccessView(acme().build());

    assertEquals("ACME (Acme Corp)", viewModel.getTitleText());
    assertEquals("Showing ACME (Acme Corp)", viewModel.getStatusText());
    assertEquals("HIGH", viewModel.getLevelKey());
    assertEquals("High volatility", viewModel.getLevelText());
    assertEquals("45.7% a year", viewModel.getVolatilityText());
    assertEquals("Mar 2 to Mar 31", viewModel.getPeriodText());
    assertEquals("Mar 2, 2026 to Mar 31, 2026 (22 trading days)", viewModel.getPeriodDetail());
    assertEquals("-12.3%", viewModel.getMaxDrawdownText());
    assertEquals("Mar 5 high to Mar 12", viewModel.getMaxDrawdownDetail());
    assertEquals("-5.0%", viewModel.getCurrentDrawdownText());
    assertEquals("below the Mar 20 high", viewModel.getCurrentDrawdownDetail());
    assertEquals("9", viewModel.getDaysUnderwaterText());
    assertEquals("of 22 closed below an earlier high", viewModel.getDaysUnderwaterDetail());
    assertEquals("-3.1%", viewModel.getValueAtRiskText());
    assertEquals("on 95% of days it fell less than 3.1%", viewModel.getValueAtRiskDetail());
    assertEquals("+6.3%", viewModel.getBestDayText());
    assertEquals("Mar 16, 2026", viewModel.getBestDayDetail());
    assertEquals("-7.0%", viewModel.getWorstDayText());
    assertEquals("Mar 9, 2026", viewModel.getWorstDayDetail());
    assertEquals("4 days", viewModel.getUpStreakText());
    assertEquals("1 day", viewModel.getDownStreakText());
    assertEquals("in a row", viewModel.getStreakDetail());
    assertNull(viewModel.getError());

    assertEquals(1, events.size());
    assertEquals(ViewModel.STATE_PROPERTY, events.get(0).getPropertyName());
    assertSame(viewModel, events.get(0).getNewValue());
  }

  @Test
  void chartsGetFormattedDatesClosesAndNegativeDrawdowns() {
    presenter.prepareSuccessView(acme().build());

    assertEquals(List.of("02 MAR 2026", "03 MAR 2026", "04 MAR 2026"),
        viewModel.getChartDateLabels());
    assertEquals(List.of(100.0, 110.0, 99.0), viewModel.getCloses());
    assertEquals(List.of(0.0, 0.0, -10.0), viewModel.getDrawdowns());
  }

  @Test
  void noDrawdownAndAtTheHigh() {
    presenter.prepareSuccessView(
        acme().maxDrawdown(0, null, null).currentDrawdown(0, LocalDate.of(2026, 3, 31)).build());

    assertEquals("0.0%", viewModel.getMaxDrawdownText());
    assertEquals("never closed below an earlier high", viewModel.getMaxDrawdownDetail());
    assertEquals("0.0%", viewModel.getCurrentDrawdownText());
    assertEquals("at its high (Mar 31)", viewModel.getCurrentDrawdownDetail());
  }

  @Test
  void missingNameShowsTickerOnly() {
    presenter.prepareSuccessView(acme().stock("ACME", "").build());

    assertEquals("ACME", viewModel.getTitleText());
  }

  @Test
  void levelsInWords() {
    assertEquals("Low volatility", RiskReportPresenter.levelText("LOW"));
    assertEquals("Moderate volatility", RiskReportPresenter.levelText("MODERATE"));
    assertEquals("High volatility", RiskReportPresenter.levelText("HIGH"));
  }

  @Test
  void valueAtRiskThatIsNotALoss() {
    assertEquals("it fell on fewer than 5% of days", RiskReportPresenter.valueAtRiskDetail(0));
    assertEquals("it fell on fewer than 5% of days", RiskReportPresenter.valueAtRiskDetail(0.4));
  }

  @Test
  void signedPercentsNeverShowMinusZero() {
    assertEquals("+2.3%", RiskReportPresenter.signedPercent(2.34));
    assertEquals("-4.1%", RiskReportPresenter.signedPercent(-4.06));
    assertEquals("0.0%", RiskReportPresenter.signedPercent(-0.01));
    assertEquals("0.0%", RiskReportPresenter.signedPercent(0));
  }

  @Test
  void beforeAnyReportTilesShowDashes() {
    assertEquals(RiskReportViewModel.NO_VALUE, viewModel.getLevelText());
    assertEquals(RiskReportViewModel.NO_VALUE, viewModel.getMaxDrawdownText());
    assertEquals("", viewModel.getMaxDrawdownDetail());
    assertTrue(viewModel.getCloses().isEmpty());
  }

  @Test
  void failureClearsTheOldReportAndShowsTheError() {
    presenter.prepareSuccessView(acme().build());

    presenter.prepareFailView("No US stock or ETF has the ticker NOPE.");

    assertEquals("No US stock or ETF has the ticker NOPE.", viewModel.getError());
    assertEquals("", viewModel.getTitleText());
    assertEquals("", viewModel.getStatusText());
    assertEquals("", viewModel.getLevelKey());
    assertEquals(RiskReportViewModel.NO_VALUE, viewModel.getVolatilityText());
    assertEquals(RiskReportViewModel.NO_VALUE, viewModel.getValueAtRiskText());
    assertEquals("", viewModel.getValueAtRiskDetail());
    assertTrue(viewModel.getChartDateLabels().isEmpty());
    assertTrue(viewModel.getDrawdowns().isEmpty());
    assertEquals(2, events.size());
  }

  @Test
  void successClearsAnEarlierError() {
    presenter.prepareFailView("daily limit reached");

    presenter.prepareSuccessView(acme().build());

    assertNull(viewModel.getError());
    assertEquals("ACME (Acme Corp)", viewModel.getTitleText());
  }
}
