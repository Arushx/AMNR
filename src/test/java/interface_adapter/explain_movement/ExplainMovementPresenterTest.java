package interface_adapter.explain_movement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.beans.PropertyChangeEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.explain_movement.ExplainMovementOutputData;

class ExplainMovementPresenterTest {

  private ExplainMovementViewModel viewModel;
  private ExplainMovementPresenter presenter;
  private List<PropertyChangeEvent> events;

  @BeforeEach
  void setUp() {
    viewModel = new ExplainMovementViewModel();
    presenter = new ExplainMovementPresenter(viewModel);
    events = new ArrayList<>();
    viewModel.addPropertyChangeListener(events::add);
  }

  /** A made-up result: ACME fell 8.4% with one cited article. */
  private static ExplainMovementOutputData drop(String newsError) {
    return new ExplainMovementOutputData(
        "ACME", "Acme Corp", LocalDate.of(2026, 10, 30), LocalDate.of(2026, 11, 27),
        100, 91.6, -8.4, "DOWN",
        "Acme Corp (ACME) fell 8.4% between ..., likely related to: \"ACME reports loss\" [1].",
        List.of(new ExplainMovementOutputData.Source(
            "ACME reports loss", "Example Wire", "https://example.com/a",
            LocalDateTime.of(2026, 11, 3, 8, 15), "NEGATIVE")),
        newsError);
  }

  @Test
  void successShowsHeaderSummaryAndSources() {
    presenter.prepareSuccessView(drop(""));

    ExplainMovementState state = viewModel.getState();
    assertEquals("ACME fell 8.4% from Oct 30 to Nov 27, 2026", state.getHeaderText());
    assertEquals("DOWN", state.getDirection());
    assertTrue(state.getSummaryText().startsWith("Acme Corp (ACME) fell 8.4%"));
    assertEquals(1, state.getSources().size());
    ExplainMovementState.SourceRow row = state.getSources().get(0);
    assertEquals("[1]", row.getNumber());
    assertEquals("ACME reports loss", row.getHeadline());
    assertEquals("Example Wire, Nov 3, 2026", row.getDetail());
    assertEquals("Negative", row.getSentiment());
    assertEquals("https://example.com/a", row.getUrl());
    assertEquals("", state.getMessageText());
    assertEquals("", state.getSentimentSourceText());
    assertEquals(1, events.size());
  }

  @Test
  void newsFailureShowsTheMoveAndTheReason() {
    presenter.prepareSuccessView(drop("Finnhub rate limit reached, try again in a minute"));

    ExplainMovementState state = viewModel.getState();
    assertEquals("ACME fell 8.4% from Oct 30 to Nov 27, 2026", state.getHeaderText());
    assertEquals("", state.getSummaryText());
    assertEquals(
        "News unavailable: Finnhub rate limit reached, try again in a minute",
        state.getMessageText());
  }

  @Test
  void sentimentSourceIsAddedToTheResult() {
    presenter.prepareSuccessView(drop(""));

    presenter.prepareSentimentSource("Loughran-McDonald Master Dictionary");

    ExplainMovementState state = viewModel.getState();
    assertEquals("Sentiment: Loughran-McDonald Master Dictionary",
        state.getSentimentSourceText());
    assertEquals("ACME fell 8.4% from Oct 30 to Nov 27, 2026", state.getHeaderText());
    assertEquals(2, events.size());
  }

  @Test
  void failureClearsTheOldResult() {
    presenter.prepareSuccessView(drop(""));
    presenter.prepareSentimentSource("FinBERT");

    presenter.prepareFailView("No US stock or ETF has the ticker NOPE.");

    ExplainMovementState state = viewModel.getState();
    assertEquals("No US stock or ETF has the ticker NOPE.", state.getMessageText());
    assertEquals("", state.getHeaderText());
    assertEquals("", state.getSummaryText());
    assertTrue(state.getSources().isEmpty());
    assertEquals("", state.getSentimentSourceText());
  }

  @Test
  void headersForRisesFlatMovesAndYearChanges() {
    ExplainMovementOutputData rise =
        new ExplainMovementOutputData("ACME", "", LocalDate.of(2025, 12, 30),
            LocalDate.of(2026, 1, 30), 100, 112.34, 12.34, "UP", "", List.of(), "");
    assertEquals("ACME rose 12.3% from Dec 30, 2025 to Jan 30, 2026",
        ExplainMovementPresenter.headerText(rise));

    ExplainMovementOutputData flat =
        new ExplainMovementOutputData("ACME", "", LocalDate.of(2026, 3, 2),
            LocalDate.of(2026, 3, 9), 100, 100.4, 0.4, "FLAT", "", List.of(), "");
    assertEquals("ACME was roughly flat (+0.4%) from Mar 2 to Mar 9, 2026",
        ExplainMovementPresenter.headerText(flat));
  }

  @Test
  void sentimentLabelsInWords() {
    assertEquals("Positive", ExplainMovementPresenter.capitalize("POSITIVE"));
    assertEquals("", ExplainMovementPresenter.capitalize(""));
  }
}
