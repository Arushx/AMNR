package interface_adapter.price_alert;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatting shared by the Set Price Target and Simulate Price presenters. */
final class PriceAlertFormat {

  static final String RUNNING = "Running";
  static final String PAUSED = "Paused";
  static final String FINISHED = "Finished";

  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.US);

  private PriceAlertFormat() {}

  static String money(double amount) {
    return String.format(Locale.US, "$%,.2f", amount);
  }

  static String date(LocalDate date) {
    return DATE_FORMAT.format(date);
  }

  static String dayText(int dayNumber, int totalDays) {
    return "Day " + dayNumber + " of " + totalDays;
  }

  static String hitCountText(int hitCount) {
    return hitCount == 1 ? "1 hit" : hitCount + " hits";
  }
}
