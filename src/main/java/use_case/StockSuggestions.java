package use_case;

import entity.StockListing;
import java.util.List;

/**
 * Finds the stocks to offer for text that isn't a known ticker, the same way in every search box
 * (Watchlist, Pair Analysis and Strategies): company-name matches ("coca cola"), or, when no name
 * matches, semantic-search matches ("big oil companies").
 */
public final class StockSuggestions {

  private StockSuggestions() {
  }

  /**
   * Returns the name matches, or the semantic matches if there are no name matches. A failed
   * semantic search just means no matches.
   *
   * @param nameMatches stocks whose company name matches the text, best first
   * @param finder the semantic search; may be null for name matches only
   * @param text what the user typed
   * @param max the most semantic matches to return
   * @return the stocks to offer, best first; empty if nothing matches
   */
  public static List<StockListing> of(
      List<StockListing> nameMatches, RelatedStockFinder finder, String text, int max) {
    if (!nameMatches.isEmpty() || finder == null) {
      return nameMatches;
    }
    try {
      return finder.findRelated(text.trim(), max);
    } catch (StockDataUnavailableException e) {
      return List.of();
    }
  }
}
