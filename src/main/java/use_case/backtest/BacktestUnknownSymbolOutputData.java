package use_case.backtest;

import java.util.List;

/**
 * Says which of the entered symbols don't match any known stock. At least one of them is unknown.
 * Immutable.
 */
public class BacktestUnknownSymbolOutputData {

  private final List<String> symbols;
  private final List<Boolean> unknown;

  /**
   * Creates the output data.
   *
   * @param symbols the symbols as looked up (trimmed, upper case), in input order
   * @param unknown for each symbol, whether no stock has it
   */
  public BacktestUnknownSymbolOutputData(List<String> symbols, List<Boolean> unknown) {
    this.symbols = List.copyOf(symbols);
    this.unknown = List.copyOf(unknown);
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
}
