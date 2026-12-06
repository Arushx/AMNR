package use_case.explain_movement;

import entity.NewsArticle;
import entity.Sentiment;
import java.util.List;

/**
 * Tries one classifier and, if it fails, uses another. For example FinBERT first, with the
 * dictionary classifier as the backup, so a model problem never stops the use case.
 *
 * <p>It is itself a {@link SentimentClassifier}, so the interactor doesn't know a fallback exists.
 * When created with names, it also remembers which of the two labeled the last articles
 * ({@link SentimentSourceReporter}).
 */
public class FallbackSentimentClassifier implements SentimentClassifier, SentimentSourceReporter {

  private final SentimentClassifier primary;
  private final SentimentClassifier backup;
  private final String primaryName;
  private final String backupName;
  private volatile String lastSource = "";

  /**
   * Creates the fallback.
   *
   * @param primary the classifier to try first
   * @param backup the classifier to use when the first one fails
   */
  public FallbackSentimentClassifier(SentimentClassifier primary, SentimentClassifier backup) {
    this(primary, "", backup, "");
  }

  /**
   * Creates the fallback with a name for each classifier, e.g. "FinBERT" and "Loughran-McDonald
   * Master Dictionary".
   *
   * @param primary the classifier to try first
   * @param primaryName the first classifier's name
   * @param backup the classifier to use when the first one fails
   * @param backupName the second classifier's name
   */
  public FallbackSentimentClassifier(
      SentimentClassifier primary, String primaryName,
      SentimentClassifier backup, String backupName) {
    this.primary = primary;
    this.backup = backup;
    this.primaryName = primaryName == null ? "" : primaryName;
    this.backupName = backupName == null ? "" : backupName;
  }

  @Override
  public List<Sentiment> classify(List<NewsArticle> articles)
      throws SentimentUnavailableException {
    try {
      final List<Sentiment> labels = primary.classify(articles);
      lastSource = primaryName;
      return labels;
    } catch (SentimentUnavailableException e) {
      final List<Sentiment> labels = backup.classify(articles);
      lastSource = backupName;
      return labels;
    }
  }

  @Override
  public void clearLastSource() {
    lastSource = "";
  }

  @Override
  public String getLastSource() {
    return lastSource;
  }
}
