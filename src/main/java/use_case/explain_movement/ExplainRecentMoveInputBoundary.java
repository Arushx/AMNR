package use_case.explain_movement;

/** "Explain the recent move of this stock", as the stock screen's controller sees it. */
public interface ExplainRecentMoveInputBoundary {

  /**
   * Explains how a stock moved over its most recent prices and which news likely caused it.
   *
   * @param inputData the stock and how far back to look
   */
  void execute(ExplainRecentMoveInputData inputData);
}
