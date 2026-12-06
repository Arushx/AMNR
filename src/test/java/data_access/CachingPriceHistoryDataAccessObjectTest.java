package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.PriceHistory;
import entity.PricePoint;
import entity.Quote;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;

class CachingPriceHistoryDataAccessObjectTest {

  /** Counts calls, and can be switched to fail. Returns a new history on every call. */
  private static class CountingSource implements PriceHistoryDataAccessInterface {
    private int calls;
    private boolean fail;

    @Override
    public PriceHistory getDailyHistory(String symbol) throws StockDataUnavailableException {
      calls++;
      if (fail) {
        throw new StockDataUnavailableException("Alpha Vantage is down");
      }
      return new PriceHistory(
          symbol,
          List.of(new PricePoint(LocalDate.of(2026, 8, 3), 100, 101, 99, 100.5, 1000)));
    }
  }

  @Test
  void secondRequestForTheSameSymbolIsNotFetchedAgain() throws StockDataUnavailableException {
    CountingSource source = new CountingSource();
    CachingPriceHistoryDataAccessObject cache = new CachingPriceHistoryDataAccessObject(source);

    PriceHistory first = cache.getDailyHistory("AAPL");
    PriceHistory second = cache.getDailyHistory("AAPL");

    assertEquals(1, source.calls);
    assertSame(first, second);
  }

  @Test
  void symbolCaseAndSpacesDoNotMatter() throws StockDataUnavailableException {
    CountingSource source = new CountingSource();
    CachingPriceHistoryDataAccessObject cache = new CachingPriceHistoryDataAccessObject(source);

    PriceHistory first = cache.getDailyHistory("aapl");
    PriceHistory second = cache.getDailyHistory(" AAPL ");

    assertEquals(1, source.calls);
    assertSame(first, second);
  }

  @Test
  void differentSymbolsAreFetchedSeparately() throws StockDataUnavailableException {
    CountingSource source = new CountingSource();
    CachingPriceHistoryDataAccessObject cache = new CachingPriceHistoryDataAccessObject(source);

    PriceHistory apple = cache.getDailyHistory("AAPL");
    PriceHistory ibm = cache.getDailyHistory("IBM");

    assertEquals(2, source.calls);
    assertNotSame(apple, ibm);
  }

  @Test
  void failureIsNotRememberedSoTheNextRequestTriesAgain() throws StockDataUnavailableException {
    CountingSource source = new CountingSource();
    CachingPriceHistoryDataAccessObject cache = new CachingPriceHistoryDataAccessObject(source);

    source.fail = true;
    assertThrows(StockDataUnavailableException.class, () -> cache.getDailyHistory("AAPL"));
    source.fail = false;
    cache.getDailyHistory("AAPL");

    assertEquals(2, source.calls);
  }

  @Test
  void quotesAreRememberedToo() throws StockDataUnavailableException {
    final int[] calls = {0};
    CachingPriceHistoryDataAccessObject cache =
        new CachingPriceHistoryDataAccessObject(
            new CountingSource(),
            symbol -> {
              calls[0]++;
              return new Quote(symbol, 100, 1, 1, LocalDate.of(2026, 8, 3));
            });

    Quote first = cache.getQuote("AAPL");
    Quote second = cache.getQuote(" aapl ");

    assertEquals(1, calls[0]);
    assertSame(first, second);
  }
}
