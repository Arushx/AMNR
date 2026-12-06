package use_case.set_price_target;

import entity.PriceHistory;
import entity.PricePoint;
import entity.PriceTarget;
import java.util.Locale;
import use_case.PriceHistoryDataAccessInterface;
import use_case.PriceSimulation;
import use_case.PriceSimulationDataAccessInterface;
import use_case.StockDataUnavailableException;

/**
 * Sets a price target on a stock and starts a new replay of its price history.
 *
 * <p>The history comes from the same source Search Stock used, so a stock that was just searched
 * needs no second API call. The new replay replaces any earlier one.
 */
public class SetPriceTargetInteractor implements SetPriceTargetInputBoundary {

  static final String INVALID_TARGET = "Enter a positive target price.";
  static final String MISSING_SYMBOL = "Search for a stock first.";
  static final String MISSING_CONDITION = "Choose whether the price should rise or fall to it.";

  private final PriceHistoryDataAccessInterface historyDataAccess;
  private final PriceSimulationDataAccessInterface simulationDataAccess;
  private final SetPriceTargetOutputBoundary presenter;

  /**
   * Creates the interactor.
   *
   * @param historyDataAccess gives the stock's daily prices
   * @param simulationDataAccess stores the new replay
   * @param presenter shows the result
   */
  public SetPriceTargetInteractor(
      PriceHistoryDataAccessInterface historyDataAccess,
      PriceSimulationDataAccessInterface simulationDataAccess,
      SetPriceTargetOutputBoundary presenter) {
    this.historyDataAccess = historyDataAccess;
    this.simulationDataAccess = simulationDataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(SetPriceTargetInputData inputData) {
    final String symbol = normalize(inputData.getSymbol());
    if (symbol.isEmpty()) {
      presenter.prepareFailView(MISSING_SYMBOL);
      return;
    }
    final double targetPrice = inputData.getTargetPrice();
    if (!Double.isFinite(targetPrice) || targetPrice <= 0) {
      presenter.prepareFailView(INVALID_TARGET);
      return;
    }
    if (inputData.getCondition() == null) {
      presenter.prepareFailView(MISSING_CONDITION);
      return;
    }

    final PriceHistory history;
    try {
      history = historyDataAccess.getDailyHistory(symbol);
    } catch (StockDataUnavailableException e) {
      presenter.prepareFailView(e.getMessage());
      return;
    }

    final PriceTarget target = new PriceTarget(symbol, targetPrice, inputData.getCondition());
    final PriceSimulation simulation;
    try {
      simulation = new PriceSimulation(history, target);
    } catch (IllegalArgumentException e) {
      presenter.prepareFailView("Not enough price history to replay " + symbol + ".");
      return;
    }

    simulationDataAccess.save(simulation);
    final PricePoint start = simulation.getStartDay();
    presenter.prepareSuccessView(
        new SetPriceTargetOutputData(
            target.getSymbol(),
            target.getTargetPrice(),
            target.getCondition(),
            start.getDate(),
            start.getClose(),
            simulation.getTotalDays()));
  }

  private static String normalize(String symbol) {
    if (symbol == null) {
      return "";
    }
    return symbol.trim().toUpperCase(Locale.ROOT);
  }
}
