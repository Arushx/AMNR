package interface_adapter.explain_movement;

import interface_adapter.ViewModel;

/**
 * What the "Why did it move?" box on the Watchlist tab shows. Uses the team's shared {@link
 * ViewModel}: the presenter sets a new {@link ExplainMovementState} and fires a change.
 *
 * <p>The fixed texts the box needs are here too, so the view writes no text of its own.
 */
public class ExplainMovementViewModel extends ViewModel<ExplainMovementState> {

  public static final String VIEW_NAME = "explain movement";

  public static final String BUTTON_LABEL = "EXPLAIN THIS MOVE";
  public static final String BUTTON_TOOLTIP =
      "Find the news around this stock's move over the chosen range "
          + "(uses 1 Alpha Vantage and 1-2 Finnhub requests)";
  public static final String IDLE_TEXT =
      "Search for a stock and pick a range, then ask<br>which news likely moved it.";
  public static final String RUNNING_TEXT =
      "Reading the news... The first run may download FinBERT (111 MB).";
  public static final String UNEXPECTED_ERROR_PREFIX = "Something went wrong: ";
  public static final String SENTIMENT_PREFIX = "Sentiment: ";
  public static final String NEWS_ERROR_PREFIX = "News unavailable: ";

  /** Creates the view model with the empty state. */
  public ExplainMovementViewModel() {
    super(VIEW_NAME, new ExplainMovementState());
  }
}
