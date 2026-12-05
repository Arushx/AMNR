package data_access;

import use_case.PriceSimulation;
import use_case.PriceSimulationDataAccessInterface;

/**
 * Keeps one price simulation in memory. Only one replay runs at a time, and it is not needed after
 * the app closes.
 */
public class InMemoryPriceSimulationDataAccessObject
    implements PriceSimulationDataAccessInterface {

  private PriceSimulation simulation;

  @Override
  public void save(PriceSimulation simulation) {
    this.simulation = simulation;
  }

  @Override
  public PriceSimulation get() {
    return simulation;
  }
}
