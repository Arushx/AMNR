package interface_adapter.risk_report;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.risk_report.RiskReportOutputBoundary;
import use_case.risk_report.RiskReportOutputData;

/**
 * Turns the risk report output data into text and chart data for the Risk subtab of Research.
 *
 * <p>Each tile gets a value ("-18.6%") and a detail line ("Aug 14 high to Sep 9"). Percentages get
 * one decimal and an explicit sign for returns ("+2.3%", "-4.1%"); dates look like "Mar 3, 2026",
 * and chart dates like "20 NOV 2026", as on the other tabs.
 */
public class RiskReportPresenter implements RiskReportOutputBoundary {

  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);
  private static final DateTimeFormatter SHORT_DATE =
      DateTimeFormatter.ofPattern("MMM d", Locale.US);
  private static final DateTimeFormatter CHART_DATE =
      DateTimeFormatter.ofPattern("dd MMM uuuu", Locale.US);

  private final RiskReportViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the display information goes
   */
  public RiskReportPresenter(RiskReportViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(RiskReportOutputData out) {
    final String title = describe(out.getSymbol(), out.getCompanyName());
    viewModel.setTitleText(title);
    viewModel.setStatusText("Showing " + title + " from the Watchlist tab");
    viewModel.setLevelKey(out.getVolatilityLevel());
    viewModel.setLevelText(levelText(out.getVolatilityLevel()));
    viewModel.setVolatilityText(percent(out.getAnnualizedVolatilityPercent()) + " a year");
    viewModel.setPeriodText(
        SHORT_DATE.format(out.getStart()) + " to " + SHORT_DATE.format(out.getEnd()));
    viewModel.setPeriodDetail(
        date(out.getStart()) + " to " + date(out.getEnd()) + " ("
            + count(out.getTradingDays(), "trading day") + ")");

    if (out.getMaxDrawdownPeakDate() == null) {
      viewModel.setMaxDrawdownText("0.0%");
      viewModel.setMaxDrawdownDetail("never closed below an earlier high");
    } else {
      viewModel.setMaxDrawdownText(signedPercent(-out.getMaxDrawdownPercent()));
      viewModel.setMaxDrawdownDetail(
          SHORT_DATE.format(out.getMaxDrawdownPeakDate()) + " high to "
              + SHORT_DATE.format(out.getMaxDrawdownTroughDate()));
    }
    if (out.getCurrentDrawdownPercent() <= 0) {
      viewModel.setCurrentDrawdownText("0.0%");
      viewModel.setCurrentDrawdownDetail("at its high (" + SHORT_DATE.format(out.getHighDate())
          + ")");
    } else {
      viewModel.setCurrentDrawdownText(signedPercent(-out.getCurrentDrawdownPercent()));
      viewModel.setCurrentDrawdownDetail(
          "below the " + SHORT_DATE.format(out.getHighDate()) + " high");
    }
    viewModel.setDaysUnderwaterText(String.valueOf(out.getDaysUnderwater()));
    viewModel.setDaysUnderwaterDetail(
        "of " + out.getTradingDays() + " closed below an earlier high");
    viewModel.setValueAtRiskText(signedPercent(out.getValueAtRisk95Percent()));
    viewModel.setValueAtRiskDetail(valueAtRiskDetail(out.getValueAtRisk95Percent()));
    viewModel.setBestDayText(signedPercent(out.getBestDayPercent()));
    viewModel.setBestDayDetail(date(out.getBestDayDate()));
    viewModel.setWorstDayText(signedPercent(out.getWorstDayPercent()));
    viewModel.setWorstDayDetail(date(out.getWorstDayDate()));
    viewModel.setUpStreakText(count(out.getLongestUpStreak(), "day"));
    viewModel.setDownStreakText(count(out.getLongestDownStreak(), "day"));
    viewModel.setStreakDetail("in a row");

    final List<String> labels = new ArrayList<>();
    for (LocalDate day : out.getDates()) {
      labels.add(CHART_DATE.format(day).toUpperCase(Locale.US));
    }
    final List<Double> drawdowns = new ArrayList<>();
    for (double drawdown : out.getDrawdowns()) {
      drawdowns.add(drawdown == 0 ? 0.0 : -drawdown);
    }
    viewModel.setCharts(labels, List.copyOf(out.getCloses()), drawdowns);
    viewModel.setError(null);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    clearResult();
    viewModel.setError(errorMessage);
    viewModel.firePropertyChanged();
  }

  /** Puts every tile back to "—" so an old report isn't mistaken for the answer. */
  private void clearResult() {
    final String none = RiskReportViewModel.NO_VALUE;
    viewModel.setTitleText("");
    viewModel.setStatusText("");
    viewModel.setLevelKey("");
    viewModel.setLevelText(none);
    viewModel.setVolatilityText(none);
    viewModel.setPeriodText(none);
    viewModel.setPeriodDetail("");
    viewModel.setMaxDrawdownText(none);
    viewModel.setMaxDrawdownDetail("");
    viewModel.setCurrentDrawdownText(none);
    viewModel.setCurrentDrawdownDetail("");
    viewModel.setDaysUnderwaterText(none);
    viewModel.setDaysUnderwaterDetail("");
    viewModel.setValueAtRiskText(none);
    viewModel.setValueAtRiskDetail("");
    viewModel.setBestDayText(none);
    viewModel.setBestDayDetail("");
    viewModel.setWorstDayText(none);
    viewModel.setWorstDayDetail("");
    viewModel.setUpStreakText(none);
    viewModel.setDownStreakText(none);
    viewModel.setStreakDetail("");
    viewModel.setCharts(List.of(), List.of(), List.of());
  }

  /** "LOW" becomes "Low volatility", and so on. */
  static String levelText(String level) {
    switch (level) {
      case "LOW":
        return "Low volatility";
      case "MODERATE":
        return "Moderate volatility";
      case "HIGH":
        return "High volatility";
      default:
        return level;
    }
  }

  /** Puts the 5th-percentile daily return into words. */
  static String valueAtRiskDetail(double percent) {
    if (percent < 0) {
      return "on 95% of days it fell less than " + percent(-percent);
    }
    return "it fell on fewer than 5% of days";
  }

  /** Formats one stock as "KO (Coca-Cola Co)", or just "KO" if the name is unknown. */
  private static String describe(String ticker, String name) {
    if (name == null || name.isBlank()) {
      return ticker;
    }
    return ticker + " (" + name + ")";
  }

  private static String date(LocalDate date) {
    return DATE.format(date);
  }

  private static String percent(double value) {
    return String.format(Locale.US, "%.1f%%", value);
  }

  /** "+2.3%" or "-4.1%"; zero (or a tiny value that rounds to it) is "0.0%". */
  static String signedPercent(double value) {
    final String rounded = String.format(Locale.US, "%.1f", value);
    if ("0.0".equals(rounded) || "-0.0".equals(rounded)) {
      return "0.0%";
    }
    return (value > 0 ? "+" : "") + rounded + "%";
  }

  private static String count(int n, String unit) {
    return n + " " + unit + (n == 1 ? "" : "s");
  }
}
