package use_case.search_stock;

import java.time.Period;

/**
 * What the user searched for, exactly as typed: a ticker ("aapl") or a company name ("apple"),
 * and optionally how far back from the latest price to show.
 */
public class SearchStockInputData {

  private final String query;
  private final Period range;

  /**
   * Creates input data for a search over the whole price history.
   *
   * @param query the text the user entered
   */
  public SearchStockInputData(String query) {
    this(query, null);
  }

  /**
   * Creates input data for a search over the most recent part of the price history.
   *
   * @param query the text the user entered, or the ticker of the stock already shown
   * @param range how far back from the latest price to show, e.g. six months, or null for the
   *     whole history
   */
  public SearchStockInputData(String query, Period range) {
    this.query = query;
    this.range = range;
  }

  public String getQuery() {
    return query;
  }

  /**
   * Returns how far back from the latest price to show.
   *
   * @return the period, or null for the whole history
   */
  public Period getRange() {
    return range;
  }
}
