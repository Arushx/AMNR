package data_access;

import entity.PriceHistory;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;

/**
 * Remembers each stock's daily prices for a short time (Decorator pattern), so asking twice in a
 * row costs one Alpha Vantage request instead of two. Daily prices change at most once a day, so
 * a few minutes of reuse never shows stale data that matters.
 *
 * <p>It wraps another {@link PriceHistoryDataAccessInterface} and implements the same interface,
 * so use cases can't tell the difference. Failures are not remembered.
 */
public class RecentPriceHistoryCache implements PriceHistoryDataAccessInterface {

  private final PriceHistoryDataAccessInterface source;
  private final Duration keepFor;
  private final Clock clock;
  private final Map<String, Entry> entries = new HashMap<>();

  /**
   * Creates the cache.
   *
   * @param source where prices come from when they aren't remembered, e.g. Alpha Vantage
   * @param keepFor how long a history is reused, e.g. 10 minutes
   * @param clock the current time; passed in so tests can move it
   */
  public RecentPriceHistoryCache(
      PriceHistoryDataAccessInterface source, Duration keepFor, Clock clock) {
    this.source = source;
    this.keepFor = keepFor;
    this.clock = clock;
  }

  @Override
  public synchronized PriceHistory getDailyHistory(String symbol)
      throws StockDataUnavailableException {
    final String key = symbol.trim().toUpperCase(Locale.ROOT);
    final Instant now = clock.instant();
    final Entry entry = entries.get(key);
    if (entry != null && now.isBefore(entry.fetchedAt.plus(keepFor))) {
      return entry.history;
    }
    final PriceHistory history = source.getDailyHistory(symbol);
    entries.put(key, new Entry(history, now));
    return history;
  }

  /** One remembered history and when it was fetched. */
  private static final class Entry {
    private final PriceHistory history;
    private final Instant fetchedAt;

    private Entry(PriceHistory history, Instant fetchedAt) {
      this.history = history;
      this.fetchedAt = fetchedAt;
    }
  }
}
