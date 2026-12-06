package data_access;

import entity.PriceHistory;
import entity.Quote;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import use_case.PriceHistoryDataAccessInterface;
import use_case.QuoteDataAccessInterface;
import use_case.StockDataUnavailableException;

/**
 * Remembers price histories in memory so the same stock isn't fetched twice (Decorator pattern).
 *
 * <p>It wraps another {@link PriceHistoryDataAccessInterface} and implements the same interface,
 * so the use cases can't tell the difference. Sharing one instance lets a later use case reuse the
 * history a search already fetched. Failures are not remembered, so the next request tries again.
 * {@code synchronized} because several tabs share one instance from their own background threads.
 *
 * <p>Given a quote source, it remembers quotes the same way, so changing the Watchlist's date
 * range, which runs the search again, makes no API calls. Prices then stay as first fetched until
 * the app restarts.
 */
public class CachingPriceHistoryDataAccessObject
    implements PriceHistoryDataAccessInterface, QuoteDataAccessInterface {

  private final PriceHistoryDataAccessInterface source;
  private final QuoteDataAccessInterface quoteSource;
  private final Map<String, PriceHistory> cache = new HashMap<>();
  private final Map<String, Quote> quotes = new HashMap<>();

  /**
   * Creates the cache.
   *
   * @param source where histories come from when they aren't cached, e.g. Alpha Vantage
   */
  public CachingPriceHistoryDataAccessObject(PriceHistoryDataAccessInterface source) {
    this(source, null);
  }

  /**
   * Creates the cache for both price histories and quotes.
   *
   * @param source where histories come from when they aren't cached, e.g. Alpha Vantage
   * @param quoteSource where quotes come from when they aren't cached; may be null for none
   */
  public CachingPriceHistoryDataAccessObject(
      PriceHistoryDataAccessInterface source, QuoteDataAccessInterface quoteSource) {
    this.source = source;
    this.quoteSource = quoteSource;
  }

  @Override
  public synchronized PriceHistory getDailyHistory(String symbol)
      throws StockDataUnavailableException {
    final String key = symbol.trim().toUpperCase(Locale.ROOT);
    PriceHistory history = cache.get(key);
    if (history == null) {
      history = source.getDailyHistory(symbol);
      cache.put(key, history);
    }
    return history;
  }

  @Override
  public synchronized Quote getQuote(String symbol) throws StockDataUnavailableException {
    if (quoteSource == null) {
      throw new StockDataUnavailableException("No quote source was given to the cache.");
    }
    final String key = symbol.trim().toUpperCase(Locale.ROOT);
    Quote quote = quotes.get(key);
    if (quote == null) {
      quote = quoteSource.getQuote(symbol);
      quotes.put(key, quote);
    }
    return quote;
  }
}
