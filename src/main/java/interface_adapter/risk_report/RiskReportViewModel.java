package interface_adapter.risk_report;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/**
 * Stores everything the Risk subtab of Research displays.
 *
 * <p>The fixed texts (tile titles, chart titles, status lines) are the constants below; the
 * results are written by the presenter, which then calls {@link #firePropertyChanged()}. The view
 * registers with {@link #addPropertyChangeListener} and redraws from the getters. It does no
 * formatting of its own. Each tile has a value (the big text) and a detail (the line under it);
 * both are {@link #NO_VALUE} / "" when there is no report.
 */
public class RiskReportViewModel {

  public static final String VIEW_NAME = "risk report";

  /** The label of this view's pill on the Research tab. */
  public static final String SUBTAB_TITLE = "Risk";
  public static final String TICKER_LABEL = "Stock";
  public static final String ANALYZE_BUTTON_LABEL = "ANALYZE RISK";
  /** Shown in a tile while there is no report. */
  public static final String NO_VALUE = "—";

  public static final String LEVEL_TITLE = "Volatility level";
  public static final String LEVEL_KEY_TEXT = "Low < 20%  ·  Moderate 20-40%  ·  High 40%+";
  public static final String VOLATILITY_TITLE = "Annualized volatility";
  public static final String VOLATILITY_DETAIL = "Spread of daily returns x sqrt(252)";
  public static final String PERIOD_TITLE = "Period";
  public static final String MAX_DRAWDOWN_TITLE = "Max drawdown";
  public static final String CURRENT_DRAWDOWN_TITLE = "Current drawdown";
  public static final String DAYS_UNDERWATER_TITLE = "Days underwater";
  public static final String VALUE_AT_RISK_TITLE = "95% Value at Risk";
  public static final String BEST_DAY_TITLE = "Best day";
  public static final String WORST_DAY_TITLE = "Worst day";
  public static final String UP_STREAK_TITLE = "Longest up run";
  public static final String DOWN_STREAK_TITLE = "Longest down run";

  public static final String PRICE_CHART_TITLE = "Daily close";
  public static final String PRICE_CHART_EMPTY = "A stock's prices appear here";
  public static final String DRAWDOWN_CHART_TITLE = "Drawdown from peak (%)";
  public static final String DRAWDOWN_CHART_NOTE = "0% = AT A NEW HIGH";
  public static final String DRAWDOWN_CHART_EMPTY = "How far below its high it closed each day";

  /** Status line before any stock has been analyzed. */
  public static final String NO_STOCK_TEXT = "Enter a ticker to see its risk report.";
  /** Status line while a report loads; %s is the ticker. */
  public static final String ANALYZING_TEXT = "Analyzing %s...";
  public static final String UNEXPECTED_ERROR_PREFIX = "Something went wrong: ";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private String titleText = "";
  private String statusText = "";
  private String levelKey = "";
  private String levelText = NO_VALUE;
  private String volatilityText = NO_VALUE;
  private String periodText = NO_VALUE;
  private String periodDetail = "";
  private String maxDrawdownText = NO_VALUE;
  private String maxDrawdownDetail = "";
  private String currentDrawdownText = NO_VALUE;
  private String currentDrawdownDetail = "";
  private String daysUnderwaterText = NO_VALUE;
  private String daysUnderwaterDetail = "";
  private String valueAtRiskText = NO_VALUE;
  private String valueAtRiskDetail = "";
  private String bestDayText = NO_VALUE;
  private String bestDayDetail = "";
  private String worstDayText = NO_VALUE;
  private String worstDayDetail = "";
  private String upStreakText = NO_VALUE;
  private String downStreakText = NO_VALUE;
  private String streakDetail = "";
  private List<String> chartDateLabels = List.of();
  private List<Double> closes = List.of();
  private List<Double> drawdowns = List.of();
  private String error;

  /**
   * Returns the stock, e.g. "ACME (Acme Corp)".
   *
   * @return the text, or "" when there is no report
   */
  public String getTitleText() {
    return titleText;
  }

  public void setTitleText(String titleText) {
    this.titleText = titleText;
  }

  /**
   * Returns the line under the tab's top, e.g. "Showing ACME (Acme Corp)".
   *
   * @return the text, or "" when there is no report
   */
  public String getStatusText() {
    return statusText;
  }

  public void setStatusText(String statusText) {
    this.statusText = statusText;
  }

  /**
   * Returns the volatility level as a key the view can pick a colour from.
   *
   * @return "LOW", "MODERATE", "HIGH", or "" when there is no report
   */
  public String getLevelKey() {
    return levelKey;
  }

  public void setLevelKey(String levelKey) {
    this.levelKey = levelKey;
  }

  public String getLevelText() {
    return levelText;
  }

  public void setLevelText(String levelText) {
    this.levelText = levelText;
  }

  public String getVolatilityText() {
    return volatilityText;
  }

  public void setVolatilityText(String volatilityText) {
    this.volatilityText = volatilityText;
  }

  public String getPeriodText() {
    return periodText;
  }

  public void setPeriodText(String periodText) {
    this.periodText = periodText;
  }

  public String getPeriodDetail() {
    return periodDetail;
  }

  public void setPeriodDetail(String periodDetail) {
    this.periodDetail = periodDetail;
  }

  public String getMaxDrawdownText() {
    return maxDrawdownText;
  }

  public void setMaxDrawdownText(String maxDrawdownText) {
    this.maxDrawdownText = maxDrawdownText;
  }

  public String getMaxDrawdownDetail() {
    return maxDrawdownDetail;
  }

  public void setMaxDrawdownDetail(String maxDrawdownDetail) {
    this.maxDrawdownDetail = maxDrawdownDetail;
  }

  public String getCurrentDrawdownText() {
    return currentDrawdownText;
  }

  public void setCurrentDrawdownText(String currentDrawdownText) {
    this.currentDrawdownText = currentDrawdownText;
  }

  public String getCurrentDrawdownDetail() {
    return currentDrawdownDetail;
  }

  public void setCurrentDrawdownDetail(String currentDrawdownDetail) {
    this.currentDrawdownDetail = currentDrawdownDetail;
  }

  public String getDaysUnderwaterText() {
    return daysUnderwaterText;
  }

  public void setDaysUnderwaterText(String daysUnderwaterText) {
    this.daysUnderwaterText = daysUnderwaterText;
  }

  public String getDaysUnderwaterDetail() {
    return daysUnderwaterDetail;
  }

  public void setDaysUnderwaterDetail(String daysUnderwaterDetail) {
    this.daysUnderwaterDetail = daysUnderwaterDetail;
  }

  public String getValueAtRiskText() {
    return valueAtRiskText;
  }

  public void setValueAtRiskText(String valueAtRiskText) {
    this.valueAtRiskText = valueAtRiskText;
  }

  public String getValueAtRiskDetail() {
    return valueAtRiskDetail;
  }

  public void setValueAtRiskDetail(String valueAtRiskDetail) {
    this.valueAtRiskDetail = valueAtRiskDetail;
  }

  public String getBestDayText() {
    return bestDayText;
  }

  public void setBestDayText(String bestDayText) {
    this.bestDayText = bestDayText;
  }

  public String getBestDayDetail() {
    return bestDayDetail;
  }

  public void setBestDayDetail(String bestDayDetail) {
    this.bestDayDetail = bestDayDetail;
  }

  public String getWorstDayText() {
    return worstDayText;
  }

  public void setWorstDayText(String worstDayText) {
    this.worstDayText = worstDayText;
  }

  public String getWorstDayDetail() {
    return worstDayDetail;
  }

  public void setWorstDayDetail(String worstDayDetail) {
    this.worstDayDetail = worstDayDetail;
  }

  public String getUpStreakText() {
    return upStreakText;
  }

  public void setUpStreakText(String upStreakText) {
    this.upStreakText = upStreakText;
  }

  public String getDownStreakText() {
    return downStreakText;
  }

  public void setDownStreakText(String downStreakText) {
    this.downStreakText = downStreakText;
  }

  /**
   * Returns the line under both streak tiles, "in a row" when there is a report.
   *
   * @return the text, or ""
   */
  public String getStreakDetail() {
    return streakDetail;
  }

  public void setStreakDetail(String streakDetail) {
    this.streakDetail = streakDetail;
  }

  /**
   * Returns the trading days under both charts, already formatted, e.g. "20 NOV 2026".
   *
   * @return the labels; empty when there is no report
   */
  public List<String> getChartDateLabels() {
    return chartDateLabels;
  }

  /**
   * Returns each day's close, one per chart date.
   *
   * @return the values; empty when there is no report
   */
  public List<Double> getCloses() {
    return closes;
  }

  /**
   * Returns each day's drawdown as a negative percentage (or 0 at a new high), one per chart date,
   * so the drawdown chart hangs below zero.
   *
   * @return the values; empty when there is no report
   */
  public List<Double> getDrawdowns() {
    return drawdowns;
  }

  /**
   * Sets both charts' data at once. Pass empty lists to clear them.
   *
   * @param chartDateLabels the trading days, formatted
   * @param closes each day's close
   * @param drawdowns each day's drawdown, negative or 0
   */
  public void setCharts(List<String> chartDateLabels, List<Double> closes, List<Double> drawdowns) {
    this.chartDateLabels = chartDateLabels;
    this.closes = closes;
    this.drawdowns = drawdowns;
  }

  /**
   * Returns the error about the request.
   *
   * @return the message, or null when there is no error
   */
  public String getError() {
    return error;
  }

  /**
   * Sets the error about the request.
   *
   * @param error the message, or null for none
   */
  public void setError(String error) {
    this.error = error;
  }

  /**
   * Alerts listening views that the stored information changed. The old value is null so the
   * event fires even if nothing visibly differs (e.g. the same error twice in a row).
   */
  public void firePropertyChanged() {
    support.firePropertyChange(VIEW_NAME, null, this);
  }

  /**
   * Registers a view to be alerted when the stored information changes.
   *
   * @param listener usually the view
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }
}
