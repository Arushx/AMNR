package use_case.explain_movement;

/**
 * Something that can tell which sentiment method labeled the articles last time, e.g. "FinBERT"
 * or "Loughran-McDonald Master Dictionary", so the user can see where the labels came from.
 */
public interface SentimentSourceReporter {

  /** Forgets the last source, so a run that labels nothing doesn't show an old one. */
  void clearLastSource();

  /**
   * Returns the name of the method that produced the last labels.
   *
   * @return the name, or "" if nothing was labeled since {@link #clearLastSource()}
   */
  String getLastSource();
}
