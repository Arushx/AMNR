package data_access;

import entity.PriceHistory;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;

/**
 * Remembers price histories in memory so the same stock isn't fetched twice (Decorator pattern).
 *
 * <p>It wraps another {@link PriceHistoryDataAccessInterface} and implements the same interface,
 * so the use cases can't tell the difference. Sharing one instance lets a later use case reuse the
 * history a search already fetched. Failures are not remembered, so the next request tries again.
 * {@code synchronized} because several tabs share one instance from their own background threads.
 */
public class CachingPriceHistoryDataAccessObject implements PriceHistoryDataAccessInterface {

  private final PriceHistoryDataAccessInterface source;
  private final Map<String, PriceHistory> cache = new HashMap<>();

  /**
   * Creates the cache.
   *
   * @param source where histories come from when they aren't cached, e.g. Alpha Vantage
   */
  public CachingPriceHistoryDataAccessObject(PriceHistoryDataAccessInterface source) {
    this.source = source;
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
}
