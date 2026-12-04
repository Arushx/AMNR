package use_case.explain_movement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static use_case.explain_movement.TestData.DAY1;
import static use_case.explain_movement.TestData.article;

import entity.NewsArticle;
import entity.Sentiment;
import java.util.List;
import org.junit.jupiter.api.Test;

class FallbackSentimentClassifierTest {

  private static final List<NewsArticle> ONE = List.of(article("ACME news", DAY1));

  private static SentimentClassifier always(Sentiment label) {
    return articles -> List.of(label);
  }

  private static final SentimentClassifier FAILING =
      articles -> {
        throw new SentimentUnavailableException("model missing");
      };

  @Test
  void usesThePrimaryWhenItWorks() throws SentimentUnavailableException {
    SentimentClassifier classifier =
        new FallbackSentimentClassifier(always(Sentiment.POSITIVE), always(Sentiment.NEGATIVE));

    assertEquals(List.of(Sentiment.POSITIVE), classifier.classify(ONE));
  }

  @Test
  void usesTheBackupWhenThePrimaryFails() throws SentimentUnavailableException {
    SentimentClassifier classifier =
        new FallbackSentimentClassifier(FAILING, always(Sentiment.NEGATIVE));

    assertEquals(List.of(Sentiment.NEGATIVE), classifier.classify(ONE));
  }

  @Test
  void failsWhenBothFail() {
    SentimentClassifier classifier = new FallbackSentimentClassifier(FAILING, FAILING);

    assertThrows(SentimentUnavailableException.class, () -> classifier.classify(ONE));
  }

  @Test
  void remembersWhichNamedClassifierWasUsed() throws SentimentUnavailableException {
    FallbackSentimentClassifier working =
        new FallbackSentimentClassifier(
            always(Sentiment.POSITIVE), "FinBERT",
            always(Sentiment.NEGATIVE), "Loughran-McDonald Master Dictionary");
    assertEquals("", working.getLastSource());
    working.classify(ONE);
    assertEquals("FinBERT", working.getLastSource());

    FallbackSentimentClassifier fallingBack =
        new FallbackSentimentClassifier(
            FAILING, "FinBERT", always(Sentiment.NEGATIVE),
            "Loughran-McDonald Master Dictionary");
    fallingBack.classify(ONE);
    assertEquals("Loughran-McDonald Master Dictionary", fallingBack.getLastSource());

    fallingBack.clearLastSource();
    assertEquals("", fallingBack.getLastSource());
  }

  @Test
  void unnamedClassifiersReportNothing() throws SentimentUnavailableException {
    FallbackSentimentClassifier classifier =
        new FallbackSentimentClassifier(always(Sentiment.POSITIVE), always(Sentiment.NEGATIVE));

    classifier.classify(ONE);

    assertEquals("", classifier.getLastSource());
  }
}
