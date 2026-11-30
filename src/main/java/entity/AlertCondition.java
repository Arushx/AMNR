package entity;

/** Which way the user wants the price to reach a {@link PriceTarget}. Chosen by the user. */
public enum AlertCondition {
  /** Alert when the price comes up from below and reaches the target. */
  FROM_BELOW,
  /** Alert when the price comes down from above and reaches the target. */
  FROM_ABOVE
}
