package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.PriceHistory;
import entity.PricePoint;
import entity.Quote;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.PriceHistoryDataAccessInterface;
import use_case.QuoteDataAccessInterface;
import use_case.StockDataUnavailableException;

class CachingStockDataAccessObjectTest {

  private static final LocalDate DAY = LocalDate.of(2026, 12, 2);

  /** A clock the test can move forward. */
  private static class MovableClock extends Clock {
    Instant now = Instant.parse("2026-12-03T15:00:00Z");

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }

  /** Counts requests, standing in for the API; fails when {@code fail} is set. */
  private static class CountingSource
      implements QuoteDataAccessInterface, PriceHistoryDataAccessInterface {
    int quoteCalls;
    int historyCalls;
    boolean fail;

    @Override
    public Quote getQuote(String symbol) throws StockDataUnavailableException {
      quoteCalls++;
      if (fail) {
        throw new StockDataUnavailableException("limit reached");
      }
      return new Quote(symbol, 100, 1, 1, DAY);
    }

    @Override
    public PriceHistory getDailyHistory(String symbol) throws StockDataUnavailableException {
      historyCalls++;
      if (fail) {
        throw new StockDataUnavailableException("limit reached");
      }
      return new PriceHistory(symbol, List.of(new PricePoint(DAY, 1, 1, 1, 1, 1)));
    }
  }

  private final CountingSource source = new CountingSource();
  private final MovableClock clock = new MovableClock();
  private final CachingStockDataAccessObject cache =
      new CachingStockDataAccessObject(source, source, clock, Duration.ofMinutes(15));

  @Test
  void repeatRequestsUseTheCache() throws Exception {
    final Quote quote = cache.getQuote("IBM");
    final PriceHistory history = cache.getDailyHistory("IBM");

    assertSame(quote, cache.getQuote("IBM"));
    assertSame(history, cache.getDailyHistory("ibm "));
    assertEquals(1, source.quoteCalls);
    assertEquals(1, source.historyCalls);
  }

  @Test
  void eachSymbolIsCachedSeparately() throws Exception {
    cache.getDailyHistory("IBM");
    cache.getDailyHistory("MSFT");

    assertEquals(2, source.historyCalls);
  }

  @Test
  void expiredEntriesAreFetchedAgain() throws Exception {
    cache.getQuote("IBM");
    clock.now = clock.now.plus(Duration.ofMinutes(16));
    cache.getQuote("IBM");

    assertEquals(2, source.quoteCalls);
  }

  @Test
  void failuresAreNotCached() throws Exception {
    source.fail = true;
    assertThrows(StockDataUnavailableException.class, () -> cache.getDailyHistory("IBM"));

    source.fail = false;
    cache.getDailyHistory("IBM");
    assertEquals(2, source.historyCalls);
  }
}
