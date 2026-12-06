package interface_adapter.explain_movement;

import java.util.List;

/**
 * Everything the "Why did it move?" box shows after a request, as ready-to-display text.
 * Immutable: the presenter makes a new state for each result. Texts are "" when not shown.
 */
public class ExplainMovementState {

  private final String headerText;
  private final String direction;
  private final String summaryText;
  private final List<SourceRow> sources;
  private final String sentimentSourceText;
  private final String messageText;

  /** Creates the empty state shown before any request. */
  public ExplainMovementState() {
    this("", "", "", List.of(), "", "");
  }

  /**
   * Creates a state.
   *
   * @param headerText e.g. "NVDA fell 8.4% from Oct 31 to Nov 28, 2026"
   * @param direction "UP", "DOWN", "FLAT", or "" when there is no result; picks the header colour
   * @param summaryText the explanation sentence
   * @param sources the cited articles, in citation order
   * @param sentimentSourceText e.g. "Sentiment: FinBERT"
   * @param messageText an error or a note such as "News unavailable: ..."
   */
  public ExplainMovementState(
      String headerText,
      String direction,
      String summaryText,
      List<SourceRow> sources,
      String sentimentSourceText,
      String messageText) {
    this.headerText = headerText;
    this.direction = direction;
    this.summaryText = summaryText;
    this.sources = List.copyOf(sources);
    this.sentimentSourceText = sentimentSourceText;
    this.messageText = messageText;
  }

  /**
   * Returns a copy of this state with the sentiment method's line set.
   *
   * @param text e.g. "Sentiment: FinBERT"
   * @return the new state
   */
  public ExplainMovementState withSentimentSourceText(String text) {
    return new ExplainMovementState(
        headerText, direction, summaryText, sources, text, messageText);
  }

  public String getHeaderText() {
    return headerText;
  }

  public String getDirection() {
    return direction;
  }

  public String getSummaryText() {
    return summaryText;
  }

  public List<SourceRow> getSources() {
    return sources;
  }

  public String getSentimentSourceText() {
    return sentimentSourceText;
  }

  public String getMessageText() {
    return messageText;
  }

  /** One cited article, ready to display. Immutable. */
  public static class SourceRow {
    private final String number;
    private final String headline;
    private final String detail;
    private final String sentiment;
    private final String url;

    /**
     * Creates a row.
     *
     * @param number e.g. "[1]", matching the summary
     * @param headline the article's title
     * @param detail e.g. "Reuters, Mar 3, 2026"
     * @param sentiment "Positive", "Negative" or "Neutral"
     * @param url the link to the article
     */
    public SourceRow(String number, String headline, String detail, String sentiment, String url) {
      this.number = number;
      this.headline = headline;
      this.detail = detail;
      this.sentiment = sentiment;
      this.url = url;
    }

    public String getNumber() {
      return number;
    }

    public String getHeadline() {
      return headline;
    }

    public String getDetail() {
      return detail;
    }

    public String getSentiment() {
      return sentiment;
    }

    public String getUrl() {
      return url;
    }
  }
}
