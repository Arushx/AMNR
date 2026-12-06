package data_access;

import entity.NewsArticle;
import entity.Sentiment;
import java.io.IOException;
import java.util.List;
import use_case.explain_movement.SentimentClassifier;
import use_case.explain_movement.SentimentUnavailableException;

/**
 * FinBERT, loaded the first time it is needed instead of when the app starts.
 *
 * <p>The first {@link #classify} downloads the model if it is missing (111 MB, once) and loads it,
 * which can take a while, so it must run off the Swing thread like every use case call. If that
 * fails (no internet, bad download, unsupported computer), this and every later call throw {@link
 * SentimentUnavailableException} straight away without trying again, so a {@code
 * FallbackSentimentClassifier} can use the dictionary instead.
 */
public class LazyFinbertSentimentClassifier implements SentimentClassifier {

  /** Loads a ready classifier; may take long and may fail. */
  interface Loader {
    SentimentClassifier load() throws IOException;
  }

  private final Loader loader;
  private SentimentClassifier model;
  private String failure;

  /**
   * Uses the FinBERT files in the given folder, downloading them there if missing.
   *
   * @param files where the model is, or will be saved
   */
  public LazyFinbertSentimentClassifier(FinbertModelFiles files) {
    this(() -> {
      files.downloadMissing();
      return LocalFinbertSentimentClassifier.load(files);
    });
  }

  LazyFinbertSentimentClassifier(Loader loader) {
    this.loader = loader;
  }

  @Override
  public List<Sentiment> classify(List<NewsArticle> articles)
      throws SentimentUnavailableException {
    return loadedModel().classify(articles);
  }

  /** Loads the model once; later calls reuse it, or repeat the first failure without retrying. */
  private synchronized SentimentClassifier loadedModel() throws SentimentUnavailableException {
    if (model == null && failure == null) {
      try {
        model = loader.load();
      } catch (IOException | RuntimeException e) {
        failure = "FinBERT is unavailable: " + e.getMessage();
      }
    }
    if (failure != null) {
      throw new SentimentUnavailableException(failure);
    }
    return model;
  }
}
