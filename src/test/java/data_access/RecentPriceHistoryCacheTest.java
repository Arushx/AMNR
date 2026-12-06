package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.PriceHistory;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;

class RecentPriceHistoryCacheTest {

  private int requests;
  private boolean fail;

  private final PriceHistoryDataAccessInterface source =
      symbol -> {
        requests++;
        if (fail) {
          throw new StockDataUnavailableException("daily limit reached");
        }
        return new PriceHistory(symbol, List.of());
      };

  /** A clock the test moves by hand. */
  private static final class MovableClock extends Clock {
    private Instant now = Instant.parse("2026-03-03T15:00:00Z");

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

  @Test
  void secondRequestWithinTheTimeIsReused() throws StockDataUnavailableException {
    MovableClock clock = new MovableClock();
    RecentPriceHistoryCache cache = new RecentPriceHistoryCache(source, Duration.ofMinutes(10),
        clock);

    PriceHistory first = cache.getDailyHistory("acme");
    clock.now = clock.now.plusSeconds(599);
    PriceHistory second = cache.getDailyHistory("ACME ");

    assertSame(first, second);
    assertEquals(1, requests);
  }

  @Test
  void expiredHistoryIsFetchedAgain() throws StockDataUnavailableException {
    MovableClock clock = new MovableClock();
    RecentPriceHistoryCache cache = new RecentPriceHistoryCache(source, Duration.ofMinutes(10),
        clock);

    cache.getDailyHistory("ACME");
    clock.now = clock.now.plusSeconds(600);
    cache.getDailyHistory("ACME");

    assertEquals(2, requests);
  }

  @Test
  void eachStockIsRememberedSeparately() throws StockDataUnavailableException {
    RecentPriceHistoryCache cache =
        new RecentPriceHistoryCache(source, Duration.ofMinutes(10), new MovableClock());

    cache.getDailyHistory("ACME");
    cache.getDailyHistory("BETA");
    cache.getDailyHistory("ACME");

    assertEquals(2, requests);
  }

  @Test
  void failuresAreNotRemembered() throws StockDataUnavailableException {
    RecentPriceHistoryCache cache =
        new RecentPriceHistoryCache(source, Duration.ofMinutes(10), new MovableClock());
    fail = true;
    assertThrows(StockDataUnavailableException.class, () -> cache.getDailyHistory("ACME"));

    fail = false;
    cache.getDailyHistory("ACME");

    assertEquals(2, requests);
  }
}
