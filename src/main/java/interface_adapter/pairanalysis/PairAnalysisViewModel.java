package interface_adapter.pairanalysis;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/**
 * Stores the information the pair analysis view needs to display.
 *
 * <p>Every piece of text the view shows comes from here: the fixed labels below, and the results
 * the presenter writes before calling {@link #firePropertyChanged()}. The view registers with
 * {@link #addPropertyChangeListener} and redraws from the getters when alerted. The view does no
 * formatting of its own.
 */
public class PairAnalysisViewModel {

  public static final String VIEW_NAME = "pair analysis";
  /**
   * The event name {@link #fireFirstTickerChanged()} uses, so the view fills Stock A only when
   * asked to and not on every result.
   */
  public static final String FIRST_TICKER_PROPERTY = "first ticker";
  /** The label of this view's pill on the Research tab. */
  public static final String SUBTAB_TITLE = "Pair analysis";

  public static final String FIRST_TICKER_LABEL = "Stock A";
  public static final String SECOND_TICKER_LABEL = "Stock B";
  public static final String TICKER_TOOLTIP =
      "A ticker, company name or description, e.g. KO, coca cola or big oil companies";
  public static final String ANALYZE_BUTTON_LABEL = "ANALYZE PAIR";
  public static final String CALCULATING_TEXT = "Calculating…";
  public static final String UNEXPECTED_ERROR_PREFIX = "Something went wrong: ";

  public static final String CORRELATION_LABEL = "Return correlation";
  public static final String PAIR_LABEL = "Pair";
  public static final String DETAIL_LABEL = "Detail";
  /** Shown in a result field while there is no result. */
  public static final String NO_VALUE = "—";

  public static final String PRICE_CHART_TITLE = "Normalized price (start = 100)";
  public static final String PRICE_CHART_EMPTY = "Analyze a pair to compare their prices";
  public static final String SPREAD_CHART_TITLE = "Spread z-score";
  public static final String SPREAD_CHART_NOTE = "DASHED LINES AT −2σ · 0 · +2σ";
  public static final String SPREAD_CHART_EMPTY = "Analyze a pair to see its spread";
  public static final String RETURNS_CHART_TITLE = "Daily returns";
  public static final String RETURNS_CHART_EMPTY = "Analyze a pair to see returns";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private String firstTicker = "";
  private String pairText = "";
  private String correlationText = "";
  private String detailText = "";
  private String error;
  private String firstSymbolError;
  private String secondSymbolError;
  private List<String> firstSuggestionLabels = List.of();
  private List<String> firstSuggestionSymbols = List.of();
  private List<String> secondSuggestionLabels = List.of();
  private List<String> secondSuggestionSymbols = List.of();
  private String firstLegendText = "";
  private String secondLegendText = "";
  private String returnsAxesText = "";
  private List<String> chartDateLabels = List.of();
  private List<Double> firstNormalized = List.of();
  private List<Double> secondNormalized = List.of();
  private List<Double> spreadScores = List.of();
  private List<Double> firstReturns = List.of();
  private List<Double> secondReturns = List.of();

  /**
   * Returns the ticker to put in the Stock A field, e.g. from "Compare in Research".
   *
   * @return the ticker, or "" when none was given
   */
  public String getFirstTicker() {
    return firstTicker;
  }

  public void setFirstTicker(String firstTicker) {
    this.firstTicker = firstTicker;
  }

  /**
   * Returns the stocks that were compared, e.g. "KO (Coca-Cola Co) &amp; PEP (PepsiCo Inc)".
   *
   * @return the text, or "" when there is no result
   */
  public String getPairText() {
    return pairText;
  }

  public void setPairText(String pairText) {
    this.pairText = pairText;
  }

  public String getCorrelationText() {
    return correlationText;
  }

  public void setCorrelationText(String correlationText) {
    this.correlationText = correlationText;
  }

  public String getDetailText() {
    return detailText;
  }

  public void setDetailText(String detailText) {
    this.detailText = detailText;
  }

  /**
   * Returns the error about the request as a whole.
   *
   * @return the message, or null when there is no error
   */
  public String getError() {
    return error;
  }

  /**
   * Sets the error about the request as a whole.
   *
   * @param error the message, or null for none
   */
  public void setError(String error) {
    this.error = error;
  }

  /**
   * Returns the problem with the first symbol field.
   *
   * @return the message, or null when the field is fine
   */
  public String getFirstSymbolError() {
    return firstSymbolError;
  }

  /**
   * Sets the problem with the first symbol field.
   *
   * @param firstSymbolError the message, or null for none
   */
  public void setFirstSymbolError(String firstSymbolError) {
    this.firstSymbolError = firstSymbolError;
  }

  /**
   * Returns the problem with the second symbol field.
   *
   * @return the message, or null when the field is fine
   */
  public String getSecondSymbolError() {
    return secondSymbolError;
  }

  /**
   * Sets the problem with the second symbol field.
   *
   * @param secondSymbolError the message, or null for none
   */
  public void setSecondSymbolError(String secondSymbolError) {
    this.secondSymbolError = secondSymbolError;
  }

  /**
   * Returns the stocks to offer for the first field when it wasn't a symbol, e.g.
   * "KO  Coca-Cola Co".
   *
   * @return the labels, best first; empty when there is nothing to offer
   */
  public List<String> getFirstSuggestionLabels() {
    return firstSuggestionLabels;
  }

  /**
   * Returns the tickers of {@link #getFirstSuggestionLabels()}, in the same order.
   *
   * @return the tickers
   */
  public List<String> getFirstSuggestionSymbols() {
    return firstSuggestionSymbols;
  }

  /**
   * Sets the stocks to offer for the first field.
   *
   * @param labels what to show for each stock
   * @param symbols each stock's ticker, in the same order
   */
  public void setFirstSuggestions(List<String> labels, List<String> symbols) {
    this.firstSuggestionLabels = List.copyOf(labels);
    this.firstSuggestionSymbols = List.copyOf(symbols);
  }

  /**
   * Returns the stocks to offer for the second field when it wasn't a symbol.
   *
   * @return the labels, best first; empty when there is nothing to offer
   */
  public List<String> getSecondSuggestionLabels() {
    return secondSuggestionLabels;
  }

  /**
   * Returns the tickers of {@link #getSecondSuggestionLabels()}, in the same order.
   *
   * @return the tickers
   */
  public List<String> getSecondSuggestionSymbols() {
    return secondSuggestionSymbols;
  }

  /**
   * Sets the stocks to offer for the second field.
   *
   * @param labels what to show for each stock
   * @param symbols each stock's ticker, in the same order
   */
  public void setSecondSuggestions(List<String> labels, List<String> symbols) {
    this.secondSuggestionLabels = List.copyOf(labels);
    this.secondSuggestionSymbols = List.copyOf(symbols);
  }

  /**
   * Returns the price chart's legend entry for the first stock, e.g. "━ KO".
   *
   * @return the text, or "" when there is no result
   */
  public String getFirstLegendText() {
    return firstLegendText;
  }

  /**
   * Returns the price chart's legend entry for the second stock, e.g. "┅ PEP".
   *
   * @return the text, or "" when there is no result
   */
  public String getSecondLegendText() {
    return secondLegendText;
  }

  /**
   * Returns the caption naming the returns chart's axes, e.g. "→ KO return    ↑ PEP return".
   *
   * @return the text, or "" when there is no result
   */
  public String getReturnsAxesText() {
    return returnsAxesText;
  }

  /**
   * Sets the chart legend and axis captions.
   *
   * @param firstLegendText the first stock's legend entry, or ""
   * @param secondLegendText the second stock's legend entry, or ""
   * @param returnsAxesText the returns chart's axis caption, or ""
   */
  public void setChartLabels(
      String firstLegendText, String secondLegendText, String returnsAxesText) {
    this.firstLegendText = firstLegendText;
    this.secondLegendText = secondLegendText;
    this.returnsAxesText = returnsAxesText;
  }

  /**
   * Returns the shared trading dates the price and spread charts are drawn over, already
   * formatted, e.g. "20 NOV 2026".
   *
   * @return the labels; empty when there is no result
   */
  public List<String> getChartDateLabels() {
    return chartDateLabels;
  }

  /**
   * Returns the first stock's prices rescaled to start at 100, one per chart date.
   *
   * @return the values; empty when there is no result
   */
  public List<Double> getFirstNormalized() {
    return firstNormalized;
  }

  /**
   * Returns the second stock's prices rescaled to start at 100, one per chart date.
   *
   * @return the values; empty when there is no result
   */
  public List<Double> getSecondNormalized() {
    return secondNormalized;
  }

  /**
   * Returns the spread's z-score, one per chart date.
   *
   * @return the values; empty when there is no result
   */
  public List<Double> getSpreadScores() {
    return spreadScores;
  }

  /**
   * Returns the first stock's daily returns, the scatter chart's x values.
   *
   * @return the values; empty when there is no result
   */
  public List<Double> getFirstReturns() {
    return firstReturns;
  }

  /**
   * Returns the second stock's daily returns, the scatter chart's y values.
   *
   * @return the values; empty when there is no result
   */
  public List<Double> getSecondReturns() {
    return secondReturns;
  }

  /**
   * Sets every chart series at once. Pass empty lists to clear the charts.
   *
   * @param chartDateLabels the shared trading dates, formatted
   * @param firstNormalized the first stock's rescaled prices
   * @param secondNormalized the second stock's rescaled prices
   * @param spreadScores the spread z-scores
   * @param firstReturns the first stock's daily returns
   * @param secondReturns the second stock's daily returns
   */
  public void setCharts(
      List<String> chartDateLabels,
      List<Double> firstNormalized,
      List<Double> secondNormalized,
      List<Double> spreadScores,
      List<Double> firstReturns,
      List<Double> secondReturns) {
    this.chartDateLabels = chartDateLabels;
    this.firstNormalized = firstNormalized;
    this.secondNormalized = secondNormalized;
    this.spreadScores = spreadScores;
    this.firstReturns = firstReturns;
    this.secondReturns = secondReturns;
  }

  /**
   * Alerts listening views that the stored information changed. The old value is null so the
   * event fires even if nothing visibly differs (e.g. the same error twice in a row).
   */
  public void firePropertyChanged() {
    support.firePropertyChange(VIEW_NAME, null, this);
  }

  /**
   * Alerts listening views that {@link #getFirstTicker()} changed, under {@link
   * #FIRST_TICKER_PROPERTY}.
   */
  public void fireFirstTickerChanged() {
    support.firePropertyChange(FIRST_TICKER_PROPERTY, null, this);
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
