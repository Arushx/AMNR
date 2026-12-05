package use_case;

import entity.PriceSimulation;

/**
 * Keeps the price replay that is currently running, so the use case that starts it and the use
 * case that moves it along work on the same one.
 */
public interface PriceSimulationDataAccessInterface {

  /**
   * Stores the simulation, replacing any earlier one.
   *
   * @param simulation the simulation to keep
   */
  void save(PriceSimulation simulation);

  /**
   * Returns the stored simulation.
   *
   * @return the simulation, or null if none has been started
   */
  PriceSimulation get();
}
