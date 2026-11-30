package interface_adapter.risk_report;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Stores the information the risk report view needs to display.
 *
 * <p>The presenter writes ready-to-display strings here and then calls {@link
 * #firePropertyChanged()}; the view registers with {@link #addPropertyChangeListener} and redraws
 * from the getters when alerted. The view does no formatting of its own. Every text is "" when
 * there is no report.
 */
public class RiskReportViewModel {

  public static final String VIEW_NAME = "risk report";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private String titleText = "";
  private String periodText = "";
  private String levelText = "";
  private String volatilityText = "";
  private String maxDrawdownText = "";
  private String currentDrawdownText = "";
  private String daysUnderwaterText = "";
  private String upStreakText = "";
  private String downStreakText = "";
  private String bestDayText = "";
  private String worstDayText = "";
  private String valueAtRiskText = "";
  private String error;

  /**
   * Returns the stock, e.g. "NVDA (NVIDIA Corp)".
   *
   * @return the text
   */
  public String getTitleText() {
    return titleText;
  }

  public void setTitleText(String titleText) {
    this.titleText = titleText;
  }

  /**
   * Returns the period, e.g. "Mar 2, 2026 to Jul 24, 2026 (100 trading days)".
   *
   * @return the text
   */
  public String getPeriodText() {
    return periodText;
  }

  public void setPeriodText(String periodText) {
    this.periodText = periodText;
  }

  /**
   * Returns the volatility label, e.g. "High volatility".
   *
   * @return the text
   */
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

  public String getMaxDrawdownText() {
    return maxDrawdownText;
  }

  public void setMaxDrawdownText(String maxDrawdownText) {
    this.maxDrawdownText = maxDrawdownText;
  }

  public String getCurrentDrawdownText() {
    return currentDrawdownText;
  }

  public void setCurrentDrawdownText(String currentDrawdownText) {
    this.currentDrawdownText = currentDrawdownText;
  }

  public String getDaysUnderwaterText() {
    return daysUnderwaterText;
  }

  public void setDaysUnderwaterText(String daysUnderwaterText) {
    this.daysUnderwaterText = daysUnderwaterText;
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

  public String getBestDayText() {
    return bestDayText;
  }

  public void setBestDayText(String bestDayText) {
    this.bestDayText = bestDayText;
  }

  public String getWorstDayText() {
    return worstDayText;
  }

  public void setWorstDayText(String worstDayText) {
    this.worstDayText = worstDayText;
  }

  public String getValueAtRiskText() {
    return valueAtRiskText;
  }

  public void setValueAtRiskText(String valueAtRiskText) {
    this.valueAtRiskText = valueAtRiskText;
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
