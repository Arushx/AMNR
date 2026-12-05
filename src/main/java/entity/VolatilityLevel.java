package entity;

/**
 * A plain-language label for a stock's annualized volatility.
 *
 * <ul>
 *   <li>LOW: under {@value #MODERATE_FROM}% a year (a broad index fund is usually about 15-20%).
 *   <li>MODERATE: {@value #MODERATE_FROM}% up to {@value #HIGH_FROM}%.
 *   <li>HIGH: {@value #HIGH_FROM}% or more (common for fast-growing tech and meme stocks).
 * </ul>
 *
 * <p>The cutoffs are a rule of thumb, not an official standard.
 */
public enum VolatilityLevel {
  LOW,
  MODERATE,
  HIGH;

  /** Annualized volatility, in percent, from which a stock counts as MODERATE. */
  public static final double MODERATE_FROM = 20.0;

  /** Annualized volatility, in percent, from which a stock counts as HIGH. */
  public static final double HIGH_FROM = 40.0;

  /**
   * Labels an annualized volatility.
   *
   * @param annualizedPercent the annualized volatility in percent, e.g. 32.5
   * @return its level
   * @throws IllegalArgumentException if the value is negative or not a finite number
   */
  public static VolatilityLevel of(double annualizedPercent) {
    if (!Double.isFinite(annualizedPercent) || annualizedPercent < 0) {
      throw new IllegalArgumentException("volatility must be a finite, non-negative number");
    }
    if (annualizedPercent >= HIGH_FROM) {
      return HIGH;
    }
    if (annualizedPercent >= MODERATE_FROM) {
      return MODERATE;
    }
    return LOW;
  }
}
