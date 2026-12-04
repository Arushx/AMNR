package interface_adapter.price_alert;

/**
 * Everything the price alert view needs to display, already formatted.
 *
 * <p>Set Price Target fills in the target and puts the replay on day 1. Each step of Simulate Price
 * then updates the day, prices and status. {@code notification} is filled only on the update for
 * the day the target was hit, so the view shows it once.
 */
public class PriceAlertState {

  private String symbol = "";
  private String targetText = "";
  private String dayText = "";
  private String dateText = "";
  private String chartDateText = "";
  private String closeText = "";
  private String rangeText = "";
  private String statusText = "";
  private String hitCountText = "";
  private boolean ready;
  private boolean running;
  private boolean finished;
  private String notification;
  private String error;

  public String getSymbol() {
    return symbol;
  }

  public void setSymbol(String symbol) {
    this.symbol = symbol;
  }

  /**
   * Returns the target and direction, e.g. "Alert when AAPL rises to $110.00".
   *
   * @return the target description, or "" before a target is set
   */
  public String getTargetText() {
    return targetText;
  }

  public void setTargetText(String targetText) {
    this.targetText = targetText;
  }

  /**
   * Returns how far the replay is, e.g. "Day 2 of 100".
   *
   * @return the day counter
   */
  public String getDayText() {
    return dayText;
  }

  public void setDayText(String dayText) {
    this.dayText = dayText;
  }

  public String getDateText() {
    return dateText;
  }

  public void setDateText(String dateText) {
    this.dateText = dateText;
  }

  /**
   * Returns the replay's day in the same form as the search chart's date labels, e.g.
   * "05 AUG 2026", so the view can find that day on the chart.
   *
   * @return the day as a chart label
   */
  public String getChartDateText() {
    return chartDateText;
  }

  public void setChartDateText(String chartDateText) {
    this.chartDateText = chartDateText;
  }

  /**
   * Returns the day's close, e.g. "$101.00".
   *
   * @return the close
   */
  public String getCloseText() {
    return closeText;
  }

  public void setCloseText(String closeText) {
    this.closeText = closeText;
  }

  /**
   * Returns the day's open, high and low, e.g. "Open $100.00  High $101.50  Low $99.80".
   *
   * @return the range, or "" on the starting day
   */
  public String getRangeText() {
    return rangeText;
  }

  public void setRangeText(String rangeText) {
    this.rangeText = rangeText;
  }

  /**
   * Returns the replay's status for display: "Running", "Paused" or "Finished".
   *
   * @return the status
   */
  public String getStatusText() {
    return statusText;
  }

  public void setStatusText(String statusText) {
    this.statusText = statusText;
  }

  public String getHitCountText() {
    return hitCountText;
  }

  public void setHitCountText(String hitCountText) {
    this.hitCountText = hitCountText;
  }

  /**
   * Returns whether a target is set and there is a replay to control.
   *
   * @return true once Set Price Target has succeeded
   */
  public boolean isReady() {
    return ready;
  }

  public void setReady(boolean ready) {
    this.ready = ready;
  }

  /**
   * Returns whether the replay is moving. The clock ticks only while this is true.
   *
   * @return true if running, false if paused, finished or not started
   */
  public boolean isRunning() {
    return running;
  }

  public void setRunning(boolean running) {
    this.running = running;
  }

  public boolean isFinished() {
    return finished;
  }

  public void setFinished(boolean finished) {
    this.finished = finished;
  }

  /**
   * Returns the message to show because the target was hit on this day.
   *
   * @return the message, or null if this update is not a hit
   */
  public String getNotification() {
    return notification;
  }

  public void setNotification(String notification) {
    this.notification = notification;
  }

  /**
   * Returns why the last action failed.
   *
   * @return the message, or null if it succeeded
   */
  public String getError() {
    return error;
  }

  public void setError(String error) {
    this.error = error;
  }
}
