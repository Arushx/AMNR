package data_access;

import entity.PriceHistory;
import entity.Quote;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import use_case.PriceHistoryDataAccessInterface;
import use_case.QuoteDataAccessInterface;
import use_case.StockDataUnavailableException;

/**
 * Remembers each stock's quote and price history for a while, so the API is not asked again
 * (Decorator pattern, like {@link CachingNewsDataAccessObject}).
 *
 * <p>It wraps another data access object and implements the same interfaces, so the use cases
 * can't tell the difference. The history is always the most the free API gives (the last 100
 * trading days), so switching the chart between 1D, 1W, 1M, 3M and 100D, or comparing a stock
 * that was just searched, needs no new request. Entries expire after {@link #DEFAULT_LIFETIME}
 * so prices don't go stale while the app stays open. Failures are never cached.
 */
public class CachingStockDataAccessObject
    implements QuoteDataAccessInterface, PriceHistoryDataAccessInterface {

  /** How long a quote or history is reused before it is fetched again. */
  public static final Duration DEFAULT_LIFETIME = Duration.ofMinutes(15);

  private final QuoteDataAccessInterface quoteSource;
  private final PriceHistoryDataAccessInterface historySource;
  private final Clock clock;
  private final Duration lifetime;
  private final Map<String, Entry<Quote>> quotes = new HashMap<>();
  private final Map<String, Entry<PriceHistory>> histories = new HashMap<>();

  /**
   * Creates the cache.
   *
   * @param quoteSource where quotes come from when they aren't cached, e.g. Alpha Vantage
   * @param historySource where price histories come from when they aren't cached
   * @param clock tells the time, to know when an entry has expired
   * @param lifetime how long an entry is reused
   */
  public CachingStockDataAccessObject(
      QuoteDataAccessInterface quoteSource,
      PriceHistoryDataAccessInterface historySource,
      Clock clock,
      Duration lifetime) {
    this.quoteSource = quoteSource;
    this.historySource = historySource;
    this.clock = clock;
    this.lifetime = lifetime;
  }

  @Override
  public synchronized Quote getQuote(String symbol) throws StockDataUnavailableException {
    final String key = key(symbol);
    final Entry<Quote> cached = quotes.get(key);
    if (isFresh(cached)) {
      return cached.value;
    }
    final Quote quote = quoteSource.getQuote(symbol);
    quotes.put(key, new Entry<>(quote, clock.instant()));
    return quote;
  }

  @Override
  public synchronized PriceHistory getDailyHistory(String symbol)
      throws StockDataUnavailableException {
    final String key = key(symbol);
    final Entry<PriceHistory> cached = histories.get(key);
    if (isFresh(cached)) {
      return cached.value;
    }
    final PriceHistory history = historySource.getDailyHistory(symbol);
    histories.put(key, new Entry<>(history, clock.instant()));
    return history;
  }

  private boolean isFresh(Entry<?> entry) {
    return entry != null && clock.instant().isBefore(entry.savedAt.plus(lifetime));
  }

  private static String key(String symbol) {
    return symbol.trim().toUpperCase(Locale.ROOT);
  }

  /** A cached value and when it was fetched. */
  private static final class Entry<T> {
    private final T value;
    private final Instant savedAt;

    private Entry(T value, Instant savedAt) {
      this.value = value;
      this.savedAt = savedAt;
    }
  }
}
