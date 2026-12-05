package interface_adapter.price_alert;

import entity.AlertCondition;
import use_case.set_price_target.SetPriceTargetInputBoundary;
import use_case.set_price_target.SetPriceTargetInputData;

/** Turns the target the user entered into input data and starts the Set Price Target use case. */
public class SetPriceTargetController {

  private final SetPriceTargetInputBoundary interactor;

  /**
   * Creates the controller.
   *
   * @param interactor the use case to start
   */
  public SetPriceTargetController(SetPriceTargetInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Sets a price target and starts a new replay.
   *
   * <p>Text that is not a number is passed on as {@link Double#NaN}; the interactor rejects it and
   * the presenter shows the error, like any other invalid target.
   *
   * @param symbol the ticker of the stock on screen
   * @param targetText the target price as typed, e.g. "180.50"
   * @param rising true to alert when the price rises to the target, false when it falls to it
   */
  public void execute(String symbol, String targetText, boolean rising) {
    final AlertCondition condition = rising ? AlertCondition.FROM_BELOW : AlertCondition.FROM_ABOVE;
    interactor.execute(new SetPriceTargetInputData(symbol, parse(targetText), condition));
  }

  private static double parse(String text) {
    if (text == null) {
      return Double.NaN;
    }
    try {
      return Double.parseDouble(text.trim());
    } catch (NumberFormatException e) {
      return Double.NaN;
    }
  }
}
