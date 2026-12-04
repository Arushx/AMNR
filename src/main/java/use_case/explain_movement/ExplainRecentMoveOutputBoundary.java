package use_case.explain_movement;

/**
 * Everything {@link ExplainMovementOutputBoundary} reports, plus which sentiment method labeled
 * the news, so the screen can show e.g. "Sentiment: FinBERT".
 */
public interface ExplainRecentMoveOutputBoundary extends ExplainMovementOutputBoundary {

  /**
   * Called after a successful explanation whose news was labeled.
   *
   * @param name the method's name, e.g. "FinBERT" or "Loughran-McDonald Master Dictionary"
   */
  void prepareSentimentSource(String name);
}
