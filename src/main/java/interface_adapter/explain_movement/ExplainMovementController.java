package interface_adapter.explain_movement;

import java.time.Period;
import java.util.Map;
import use_case.explain_movement.ExplainRecentMoveInputBoundary;
import use_case.explain_movement.ExplainRecentMoveInputData;

/**
 * Turns "explain this stock over this range" from the Watchlist tab into a call to the use case.
 *
 * <p>The range labels are the chart's buttons. The same mapping lives in {@code
 * SearchStockController}; it is copied here for now so that class stays untouched.
 */
public class ExplainMovementController {

  /** How far back each range button reaches. "100D" is missing on purpose: it means everything. */
  private static final Map<String, Period> RANGES =
      Map.of(
          "1D", Period.ofDays(1),
          "1W", Period.ofWeeks(1),
          "1M", Period.ofMonths(1),
          "3M", Period.ofMonths(3));

  private final ExplainRecentMoveInputBoundary interactor;

  /**
   * Creates the controller.
   *
   * @param interactor the use case to run
   */
  public ExplainMovementController(ExplainRecentMoveInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Explains the stock's move over a range. Contacts the stock and news APIs, so the view must
   * call it off the Swing Event Dispatch Thread (e.g. from a {@code SwingWorker}).
   *
   * @param symbol the ticker of the stock shown
   * @param rangeLabel the chosen range button, e.g. "1M"; "100D" or anything unknown means the
   *     whole history
   */
  public void execute(String symbol, String rangeLabel) {
    interactor.execute(new ExplainRecentMoveInputData(symbol, RANGES.get(rangeLabel)));
  }
}
