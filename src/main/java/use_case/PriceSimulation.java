package use_case;

import entity.PriceHistory;
import entity.PricePoint;
import entity.PriceTarget;
import entity.TargetHit;
import java.util.List;

/**
 * A replay of a stock's price history, one day at a time, watching for a {@link PriceTarget}.
 *
 * <p>The first day of the history is the starting point and is never checked for a hit. Each call
 * to {@link #advance()} moves to the next day and checks whether the price crossed the target, in
 * the user's chosen direction, since the day before.
 *
 * <p>A hit pauses the replay so the user can see it; {@link #resume()} carries on. After the last
 * day the replay is finished.
 */
public class PriceSimulation {

  private final List<PricePoint> days;
  private final PriceTarget target;
  private int currentIndex;
  private SimulationStatus status = SimulationStatus.RUNNING;
  private int hitCount;

  /**
   * Creates a replay positioned on the first day of the history.
   *
   * @param history the prices to replay, oldest first
   * @param target the price and direction to watch for
   * @throws IllegalArgumentException if the history has fewer than two days
   */
  public PriceSimulation(PriceHistory history, PriceTarget target) {
    if (history.getPoints().size() < 2) {
      throw new IllegalArgumentException("price history needs at least two days to replay");
    }
    this.days = history.getPoints();
    this.target = target;
  }

  /**
   * Moves to the next day and checks it against the target.
   *
   * <p>On a hit the replay pauses, unless it was the last day, which finishes it.
   *
   * @return the hit on the new day, or null if the target was not crossed
   * @throws IllegalStateException if the replay is paused or finished
   */
  public TargetHit advance() {
    if (status != SimulationStatus.RUNNING) {
      throw new IllegalStateException("simulation is " + status);
    }
    currentIndex++;
    final TargetHit hit = target.checkHit(days.get(currentIndex - 1), days.get(currentIndex));
    if (hit != null) {
      hitCount++;
      status = SimulationStatus.PAUSED;
    }
    if (currentIndex == days.size() - 1) {
      status = SimulationStatus.FINISHED;
    }
    return hit;
  }

  /**
   * Pauses the replay. Pausing when already paused does nothing.
   *
   * @throws IllegalStateException if the replay is finished
   */
  public void pause() {
    requireNotFinished();
    status = SimulationStatus.PAUSED;
  }

  /**
   * Resumes the replay. Resuming when already running does nothing.
   *
   * @throws IllegalStateException if the replay is finished
   */
  public void resume() {
    requireNotFinished();
    status = SimulationStatus.RUNNING;
  }

  public PriceTarget getTarget() {
    return target;
  }

  /**
   * Returns the starting day, whose close is the start price.
   *
   * @return the first day of the history
   */
  public PricePoint getStartDay() {
    return days.get(0);
  }

  /**
   * Returns the day the replay is on.
   *
   * @return the current day; the starting day before the first {@link #advance()}
   */
  public PricePoint getCurrentDay() {
    return days.get(currentIndex);
  }

  /**
   * Returns which day the replay is on, counting the starting day as day 1.
   *
   * @return a number from 1 to {@link #getTotalDays()}
   */
  public int getDayNumber() {
    return currentIndex + 1;
  }

  public int getTotalDays() {
    return days.size();
  }

  public SimulationStatus getStatus() {
    return status;
  }

  public int getHitCount() {
    return hitCount;
  }

  private void requireNotFinished() {
    if (status == SimulationStatus.FINISHED) {
      throw new IllegalStateException("simulation is finished");
    }
  }
}
