package interface_adapter.risk_report;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/**
 *
 */
public class RiskReportViewModel {

  public static final String VIEW_NAME = "risk report";

  public static final String TAB_TITLE = "Risk";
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

  /** Status line when the Watchlist tab shows no stock. */
  public static final String NO_STOCK_TEXT =
      "Search for a stock on the Watchlist tab to see its risk report.";
  /** Status line while a report loads; %s is the ticker. */
  public static final String ANALYZING_TEXT = "Analyzing %s...";
  public static final String UNEXPECTED_ERROR_PREFIX = "Something went wrong: ";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private String titleText = "";
  private String error;

  /**
   *
   */
  public String getTitleText() {
    return titleText;
  }

  public void setTitleText(String titleText) {
    this.titleText = titleText;
  }

  /**
   *
   */
  }

  }

  /**
   *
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

  }

  }

  }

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

  }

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
