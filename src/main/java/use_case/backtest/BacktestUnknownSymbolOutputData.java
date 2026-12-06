package use_case.backtest;

import java.util.List;

/**
 * Says which of the entered symbols don't match any known stock. At least one of them is unknown.
 * Immutable.
 */
public class BacktestUnknownSymbolOutputData {

  private final List<String> symbols;
  private final List<Boolean> unknown;
  private final List<List<String>> suggestedSymbols;
  private final List<List<String>> suggestedNames;

  /**
   * Creates the output data.
   *
   * @param symbols the symbols as looked up (trimmed, upper case), in input order
   * @param unknown for each symbol, whether no stock has it
   */
  public BacktestUnknownSymbolOutputData(List<String> symbols, List<Boolean> unknown) {
    this(symbols, unknown, List.of(), List.of());
  }

  /**
   * Creates the output data with stocks to suggest in place of each unknown symbol: company-name
   * matches, or semantic-search matches when the text describes stocks ("big oil companies").
   *
   * @param symbols the symbols as looked up (trimmed, upper case), in input order
   * @param unknown for each symbol, whether no stock has it
   * @param suggestedSymbols for each symbol, the tickers to offer, best first; may be empty
   * @param suggestedNames for each symbol, the company names of those tickers, in the same order
   */
  public BacktestUnknownSymbolOutputData(
      List<String> symbols,
      List<Boolean> unknown,
      List<List<String>> suggestedSymbols,
      List<List<String>> suggestedNames) {
    this.symbols = List.copyOf(symbols);
    this.unknown = List.copyOf(unknown);
    this.suggestedSymbols = List.copyOf(suggestedSymbols);
    this.suggestedNames = List.copyOf(suggestedNames);
  }

  public List<String> getSymbols() {
    return symbols;
  }

  /**
   * Returns whether the symbol at the given position matches no known stock.
   *
   * @param index the symbol's position, as entered
   * @return true if the symbol is unknown
   */
  public boolean isUnknown(int index) {
    return unknown.get(index);
  }

  /**
   * Returns the tickers to offer in place of the symbol at the given position.
   *
   * @param index the symbol's position, as entered
   * @return the tickers, best first; empty when there are none
   */
  public List<String> getSuggestedSymbols(int index) {
    return index < suggestedSymbols.size() ? suggestedSymbols.get(index) : List.of();
  }

  /**
   * Returns the company names of {@link #getSuggestedSymbols(int)}, in the same order.
   *
   * @param index the symbol's position, as entered
   * @return the names
   */
  public List<String> getSuggestedNames(int index) {
    return index < suggestedNames.size() ? suggestedNames.get(index) : List.of();
  }
}
