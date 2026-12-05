package interface_adapter.explain_movement;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.explain_movement.ExplainMovementOutputData;
import use_case.explain_movement.ExplainRecentMoveOutputBoundary;

/**
 * Turns the explain-movement result into text for the "Why did it move?" box.
 *
 * <p>Used as the presenter of both {@code ExplainMovementInteractor} and {@code
 * ExplainRecentMoveInteractor}, so it receives the result, any failure, and which sentiment method
 * labeled the news.
 */
public class ExplainMovementPresenter implements ExplainRecentMoveOutputBoundary {

  private static final DateTimeFormatter SHORT_DATE =
      DateTimeFormatter.ofPattern("MMM d", Locale.US);
  private static final DateTimeFormatter LONG_DATE =
      DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);

  private final ExplainMovementViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the display text goes
   */
  public ExplainMovementPresenter(ExplainMovementViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(ExplainMovementOutputData out) {
    final boolean newsFailed = !out.getNewsError().isEmpty();
    final List<ExplainMovementState.SourceRow> rows = new ArrayList<>();
    for (int i = 0; i < out.getSources().size(); i++) {
      final ExplainMovementOutputData.Source source = out.getSources().get(i);
      final String date = LONG_DATE.format(source.getPublishedAt());
      rows.add(
          new ExplainMovementState.SourceRow(
              "[" + (i + 1) + "]",
              source.getHeadline(),
              source.getPublisher().isEmpty() ? date : source.getPublisher() + ", " + date,
              capitalize(source.getSentiment()),
              source.getUrl()));
    }
    viewModel.setState(
        new ExplainMovementState(
            headerText(out),
            out.getDirection(),
            newsFailed ? "" : out.getSummary(),
            rows,
            "",
            newsFailed ? ExplainMovementViewModel.NEWS_ERROR_PREFIX + out.getNewsError() : ""));
    viewModel.firePropertyChange();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.setState(new ExplainMovementState("", "", "", List.of(), "", errorMessage));
    viewModel.firePropertyChange();
  }

  @Override
  public void prepareSentimentSource(String name) {
    viewModel.setState(
        viewModel.getState()
            .withSentimentSourceText(ExplainMovementViewModel.SENTIMENT_PREFIX + name));
    viewModel.firePropertyChange();
  }

  /** E.g. "NVDA fell 8.4% from Oct 31 to Nov 28, 2026", or "... was roughly flat (+0.4%) ...". */
  static String headerText(ExplainMovementOutputData out) {
    final String move;
    final double change = out.getChangePercent();
    switch (out.getDirection()) {
      case "UP":
        move = "rose " + String.format(Locale.US, "%.1f%%", change);
        break;
      case "DOWN":
        move = "fell " + String.format(Locale.US, "%.1f%%", -change);
        break;
      default:
        move = "was roughly flat (" + String.format(Locale.US, "%+.1f%%", change) + ")";
        break;
    }
    return out.getSymbol() + " " + move + " from " + startDate(out.getStart(), out.getEnd())
        + " to " + LONG_DATE.format(out.getEnd());
  }

  /** Leaves out the start's year when it is the same as the end's: "Oct 31" vs "Dec 30, 2025". */
  private static String startDate(LocalDate start, LocalDate end) {
    return start.getYear() == end.getYear() ? SHORT_DATE.format(start) : LONG_DATE.format(start);
  }

  /** "NEGATIVE" becomes "Negative". */
  static String capitalize(String label) {
    if (label == null || label.isEmpty()) {
      return "";
    }
    return label.charAt(0) + label.substring(1).toLowerCase(Locale.ROOT);
  }
}
