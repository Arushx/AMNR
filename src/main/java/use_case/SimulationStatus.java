package use_case;

/** Whether a {@link PriceSimulation} is moving forward, waiting, or done. */
public enum SimulationStatus {
  /** Days can be advanced. */
  RUNNING,
  /** Waiting for the user to resume, either because they paused or because the target was hit. */
  PAUSED,
  /** The last day has been replayed. */
  FINISHED
}
