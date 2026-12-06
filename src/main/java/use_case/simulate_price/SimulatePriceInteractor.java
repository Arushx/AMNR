package use_case.simulate_price;

import entity.PricePoint;
import entity.PriceTarget;
import entity.TargetHit;
import use_case.PriceSimulation;
import use_case.PriceSimulationDataAccessInterface;
import use_case.SimulationStatus;

/**
 * Applies one action to the replay that Set Price Target started: advance a day, pause or resume.
 *
 * <p>Actions that don't fit the replay's state are ignored rather than rejected, because the clock
 * may tick once more just after a pause, a hit or the last day. Every call reports the current
 * day, marked as a hit if the price crossed the target on it.
 */
public class SimulatePriceInteractor implements SimulatePriceInputBoundary {

  static final String NO_SIMULATION = "Set a price target first.";

  private final PriceSimulationDataAccessInterface simulationDataAccess;
  private final SimulatePriceOutputBoundary presenter;

  /**
   * Creates the interactor.
   *
   * @param simulationDataAccess holds the current replay
   * @param presenter shows the replay
   */
  public SimulatePriceInteractor(
      PriceSimulationDataAccessInterface simulationDataAccess,
      SimulatePriceOutputBoundary presenter) {
    this.simulationDataAccess = simulationDataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(SimulatePriceInputData inputData) {
    final PriceSimulation simulation = simulationDataAccess.get();
    if (simulation == null) {
      presenter.prepareFailView(NO_SIMULATION);
      return;
    }

    final TargetHit hit = apply(simulation, inputData.getAction());
    simulationDataAccess.save(simulation);

    presenter.prepareDayView(dayOutput(simulation, hit));
  }

  /** Applies the action if it fits the replay's state, and returns the hit if there was one. */
  private static TargetHit apply(PriceSimulation simulation, SimulatePriceAction action) {
    final SimulationStatus status = simulation.getStatus();
    TargetHit hit = null;
    if (action == SimulatePriceAction.ADVANCE) {
      if (status == SimulationStatus.RUNNING) {
        hit = simulation.advance();
      }
    } else if (status != SimulationStatus.FINISHED) {
      if (action == SimulatePriceAction.PAUSE) {
        simulation.pause();
      } else {
        simulation.resume();
      }
    }
    return hit;
  }

  private static SimulatePriceDayOutputData dayOutput(PriceSimulation simulation, TargetHit hit) {
    final PricePoint day = simulation.getCurrentDay();
    final PriceTarget target = simulation.getTarget();
    return new SimulatePriceDayOutputData(
        target.getSymbol(),
        day.getDate(),
        simulation.getDayNumber(),
        simulation.getTotalDays(),
        day.getOpen(),
        day.getHigh(),
        day.getLow(),
        day.getClose(),
        target.getTargetPrice(),
        target.getCondition(),
        hit == null ? null : hit.getType(),
        simulation.getStatus(),
        simulation.getHitCount());
  }
}
