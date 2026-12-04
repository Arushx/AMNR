package interface_adapter.search_stock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Period;
import org.junit.jupiter.api.Test;
import use_case.search_stock.SearchStockInputData;

class SearchStockControllerTest {

  private SearchStockInputData sent;
  private final SearchStockController controller =
      new SearchStockController(inputData -> sent = inputData);

  @Test
  void rangeLabelBecomesAPeriod() {
    controller.execute("AAPL", "1M");

    assertEquals("AAPL", sent.getQuery());
    assertEquals(Period.ofMonths(1), sent.getRange());
  }

  @Test
  void maxMeansTheWholeHistory() {
    controller.execute("AAPL", "100D");

    assertNull(sent.getRange());
  }

  @Test
  void plainSearchUsesTheDefaultRange() {
    controller.execute("AAPL");

    assertEquals(Period.ofMonths(1), sent.getRange());
  }
}
