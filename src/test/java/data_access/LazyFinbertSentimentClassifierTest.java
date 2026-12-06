package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.NewsArticle;
import entity.Sentiment;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.explain_movement.SentimentUnavailableException;

/** Uses a fake loader, so no model is downloaded or run. */
class LazyFinbertSentimentClassifierTest {

  private static final List<NewsArticle> ONE =
      List.of(
          new NewsArticle(
              "ACME news", "", "Example Wire", "https://example.com/a",
              LocalDateTime.of(2026, 3, 3, 9, 0), List.of("ACME")));

  private int loads;

  @Test
  void loadsOnlyOnceAndReusesTheModel() throws SentimentUnavailableException {
    LazyFinbertSentimentClassifier classifier =
        new LazyFinbertSentimentClassifier(() -> {
          loads++;
          return articles -> List.of(Sentiment.NEGATIVE);
        });

    assertEquals(0, loads, "nothing is loaded before the first use");
    assertEquals(List.of(Sentiment.NEGATIVE), classifier.classify(ONE));
    classifier.classify(ONE);

    assertEquals(1, loads);
  }

  @Test
  void failureIsReportedAndNotRetried() {
    LazyFinbertSentimentClassifier classifier =
        new LazyFinbertSentimentClassifier(() -> {
          loads++;
          throw new IOException("no internet");
        });

    SentimentUnavailableException first =
        assertThrows(SentimentUnavailableException.class, () -> classifier.classify(ONE));
    assertThrows(SentimentUnavailableException.class, () -> classifier.classify(ONE));

    assertEquals("FinBERT is unavailable: no internet", first.getMessage());
    assertEquals(1, loads);
  }
}
