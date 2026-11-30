package interface_adapter.risk_report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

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

  /** A made-up report for "ACME" over Mar 2 to Mar 31, 2026. */
  private static RiskReportOutputData.Builder acme() {
    return RiskReportOutputData.builder()
        .stock("ACME", "Acme Corp")
        .period(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 31), 22)
        .volatility(45.678, "HIGH")
        .maxDrawdown(12.34, LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 12))
        .currentDrawdown(4.96, LocalDate.of(2026, 3, 20))
        .days(9, 4, 1)
        .extremeDays(6.25, LocalDate.of(2026, 3, 16), -7.04, LocalDate.of(2026, 3, 9))
        .valueAtRisk95(-3.14);
  }

  @Test
  void successFormatsEveryMetricAndAlertsView() {
    presenter.prepareSuccessView(acme().build());

    assertEquals("ACME (Acme Corp)", viewModel.getTitleText());
    assertEquals("Mar 2, 2026 to Mar 31, 2026 (22 trading days)", viewModel.getPeriodText());
    assertEquals("High volatility", viewModel.getLevelText());
    assertEquals("45.7% a year", viewModel.getVolatilityText());
    assertEquals("-12.3% (from the Mar 5, 2026 high to Mar 12, 2026)",
        viewModel.getMaxDrawdownText());
    assertEquals("-5.0% below the Mar 20, 2026 high", viewModel.getCurrentDrawdownText());
    assertEquals("9 days below an earlier high, out of 22 trading days",
        viewModel.getDaysUnderwaterText());
    assertEquals("4 days up in a row", viewModel.getUpStreakText());
    assertEquals("1 day down in a row", viewModel.getDownStreakText());
    assertEquals("+6.3% on Mar 16, 2026", viewModel.getBestDayText());
    assertEquals("-7.0% on Mar 9, 2026", viewModel.getWorstDayText());
    assertEquals("-3.1%: on 95% of days it fell less than 3.1%", viewModel.getValueAtRiskText());
    assertNull(viewModel.getError());

    assertEquals(1, events.size());
    assertEquals(RiskReportViewModel.VIEW_NAME, events.get(0).getPropertyName());
    assertSame(viewModel, events.get(0).getNewValue());
  }

  @Test
  void noDrawdownAndAtTheHigh() {
    presenter.prepareSuccessView(
        acme().maxDrawdown(0, null, null).currentDrawdown(0, LocalDate.of(2026, 3, 31)).build());

    assertEquals("None: it never closed below an earlier high", viewModel.getMaxDrawdownText());
    assertEquals("At its high (Mar 31, 2026)", viewModel.getCurrentDrawdownText());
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
    assertEquals("0.0%: it fell on fewer than 5% of days",
        RiskReportPresenter.valueAtRiskText(0));
    assertEquals("+0.4%: it fell on fewer than 5% of days",
        RiskReportPresenter.valueAtRiskText(0.4));
  }

  @Test
  void signedPercentsNeverShowMinusZero() {
    assertEquals("+2.3%", RiskReportPresenter.signedPercent(2.34));
    assertEquals("-4.1%", RiskReportPresenter.signedPercent(-4.06));
    assertEquals("0.0%", RiskReportPresenter.signedPercent(-0.01));
    assertEquals("0.0%", RiskReportPresenter.signedPercent(0));
  }

  @Test
  void failureClearsTheOldReportAndShowsTheError() {
    presenter.prepareSuccessView(acme().build());

    presenter.prepareFailView("No US stock or ETF has the ticker NOPE.");

    assertEquals("No US stock or ETF has the ticker NOPE.", viewModel.getError());
    assertEquals("", viewModel.getTitleText());
    assertEquals("", viewModel.getVolatilityText());
    assertEquals("", viewModel.getValueAtRiskText());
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
