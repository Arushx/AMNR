package interface_adapter.risk_report;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import use_case.risk_report.RiskReportOutputBoundary;
import use_case.risk_report.RiskReportOutputData;

/**
 * Turns the risk report output data into strings to display and updates the view model with them.
 *
 * <p>Percentages get one decimal and an explicit sign for returns ("+2.3%", "-4.1%"); dates look
 * like "Mar 3, 2026".
 */
public class RiskReportPresenter implements RiskReportOutputBoundary {

  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);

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
    viewModel.setTitleText(describe(out.getSymbol(), out.getCompanyName()));
    viewModel.setPeriodText(
        date(out.getStart()) + " to " + date(out.getEnd()) + " ("
            + count(out.getTradingDays(), "trading day") + ")");
    viewModel.setLevelText(levelText(out.getVolatilityLevel()));
    viewModel.setVolatilityText(percent(out.getAnnualizedVolatilityPercent()) + " a year");
    viewModel.setMaxDrawdownText(maxDrawdownText(out));
    viewModel.setCurrentDrawdownText(currentDrawdownText(out));
    viewModel.setDaysUnderwaterText(
        count(out.getDaysUnderwater(), "day") + " below an earlier high, out of "
            + count(out.getTradingDays(), "trading day"));
    viewModel.setUpStreakText(count(out.getLongestUpStreak(), "day") + " up in a row");
    viewModel.setDownStreakText(count(out.getLongestDownStreak(), "day") + " down in a row");
    viewModel.setBestDayText(signedPercent(out.getBestDayPercent()) + " on "
        + date(out.getBestDayDate()));
    viewModel.setWorstDayText(signedPercent(out.getWorstDayPercent()) + " on "
        + date(out.getWorstDayDate()));
    viewModel.setValueAtRiskText(valueAtRiskText(out.getValueAtRisk95Percent()));
    viewModel.setError(null);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    clearResult();
    viewModel.setError(errorMessage);
    viewModel.firePropertyChanged();
  }

  /** Clears the previous report so it isn't mistaken for the answer to a request that failed. */
  private void clearResult() {
    viewModel.setTitleText("");
    viewModel.setPeriodText("");
    viewModel.setLevelText("");
    viewModel.setVolatilityText("");
    viewModel.setMaxDrawdownText("");
    viewModel.setCurrentDrawdownText("");
    viewModel.setDaysUnderwaterText("");
    viewModel.setUpStreakText("");
    viewModel.setDownStreakText("");
    viewModel.setBestDayText("");
    viewModel.setWorstDayText("");
    viewModel.setValueAtRiskText("");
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

  /** E.g. "-10.0% (from the Mar 3, 2026 high to Mar 4, 2026)", or "None" without a drawdown. */
  private static String maxDrawdownText(RiskReportOutputData out) {
    if (out.getMaxDrawdownPeakDate() == null) {
      return "None: it never closed below an earlier high";
    }
    return signedPercent(-out.getMaxDrawdownPercent()) + " (from the "
        + date(out.getMaxDrawdownPeakDate()) + " high to " + date(out.getMaxDrawdownTroughDate())
        + ")";
  }

  /** E.g. "-5.0% below the Mar 3, 2026 high", or "At its high (Mar 30, 2026)". */
  private static String currentDrawdownText(RiskReportOutputData out) {
    if (out.getCurrentDrawdownPercent() <= 0) {
      return "At its high (" + date(out.getHighDate()) + ")";
    }
    return signedPercent(-out.getCurrentDrawdownPercent()) + " below the "
        + date(out.getHighDate()) + " high";
  }

  /** Puts the 5th-percentile daily return into words. */
  static String valueAtRiskText(double percent) {
    if (percent < 0) {
      return signedPercent(percent) + ": on 95% of days it fell less than "
          + percent(-percent);
    }
    return signedPercent(percent) + ": it fell on fewer than 5% of days";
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
