package entity;

/** Which way the price has to move to reach a {@link PriceTarget}. */
public enum AlertCondition {
  /** The target is above the starting price; it is reached when the price rises to it. */
  ABOVE,
  /** The target is below the starting price; it is reached when the price falls to it. */
  BELOW
}
