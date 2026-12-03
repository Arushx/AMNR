package use_case.pairanalysis;

import java.util.List;

/**
 * Says which of the two requested symbols don't match any known stock. At least one of them is
 * unknown. Immutable.
 */
public class PairAnalysisUnknownSymbolOutputData {

  private final String firstSymbol;
  private final String secondSymbol;
  private final boolean firstUnknown;
  private final boolean secondUnknown;
  private final List<String> firstSuggestedSymbols;
  private final List<String> firstSuggestedNames;
  private final List<String> secondSuggestedSymbols;
  private final List<String> secondSuggestedNames;

  /**
   * Creates the output data.
   *
   * @param firstSymbol the first symbol, as looked up (trimmed, upper case)
   * @param secondSymbol the second symbol, as looked up (trimmed, upper case)
   * @param firstUnknown whether no stock has the first symbol
   * @param secondUnknown whether no stock has the second symbol
   */
  public PairAnalysisUnknownSymbolOutputData(
      String firstSymbol, String secondSymbol, boolean firstUnknown, boolean secondUnknown) {
    this(firstSymbol, secondSymbol, firstUnknown, secondUnknown,
        List.of(), List.of(), List.of(), List.of());
  }

  /**
   * Creates the output data with stocks to suggest in place of each unknown symbol: company-name
   * matches, or semantic-search matches when the text describes stocks ("big oil companies").
   *
   * @param firstSymbol the first symbol, as looked up (trimmed, upper case)
   * @param secondSymbol the second symbol, as looked up (trimmed, upper case)
   * @param firstUnknown whether no stock has the first symbol
   * @param secondUnknown whether no stock has the second symbol
   * @param firstSuggestedSymbols tickers to offer for the first field, best first; may be empty
   * @param firstSuggestedNames the company names of those tickers, in the same order
   * @param secondSuggestedSymbols tickers to offer for the second field, best first; may be empty
   * @param secondSuggestedNames the company names of those tickers, in the same order
   */
  public PairAnalysisUnknownSymbolOutputData(
      String firstSymbol,
      String secondSymbol,
      boolean firstUnknown,
      boolean secondUnknown,
      List<String> firstSuggestedSymbols,
      List<String> firstSuggestedNames,
      List<String> secondSuggestedSymbols,
      List<String> secondSuggestedNames) {
    this.firstSymbol = firstSymbol;
    this.secondSymbol = secondSymbol;
    this.firstUnknown = firstUnknown;
    this.secondUnknown = secondUnknown;
    this.firstSuggestedSymbols = List.copyOf(firstSuggestedSymbols);
    this.firstSuggestedNames = List.copyOf(firstSuggestedNames);
    this.secondSuggestedSymbols = List.copyOf(secondSuggestedSymbols);
    this.secondSuggestedNames = List.copyOf(secondSuggestedNames);
  }

  public String getFirstSymbol() {
    return firstSymbol;
  }

  public String getSecondSymbol() {
    return secondSymbol;
  }

  public boolean isFirstUnknown() {
    return firstUnknown;
  }

  public boolean isSecondUnknown() {
    return secondUnknown;
  }

  public List<String> getFirstSuggestedSymbols() {
    return firstSuggestedSymbols;
  }

  public List<String> getFirstSuggestedNames() {
    return firstSuggestedNames;
  }

  public List<String> getSecondSuggestedSymbols() {
    return secondSuggestedSymbols;
  }

  public List<String> getSecondSuggestedNames() {
    return secondSuggestedNames;
  }
}
