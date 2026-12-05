package entity;

/** How the price got past a {@link PriceTarget} on the day it was hit.
 * Used during the notification how does the hit happen */
public enum HitType {
  /** price reached the target during the day. */
  INTRADAY,
  /** price reached the target overnight. */
  GAP
}
