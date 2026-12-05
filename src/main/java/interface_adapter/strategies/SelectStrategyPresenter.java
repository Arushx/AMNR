package interface_adapter.strategies;

import java.util.ArrayList;
import java.util.List;
import use_case.select_strategy.SelectStrategyOutputBoundary;
import use_case.select_strategy.SelectStrategyOutputData;

/**
 * Puts the chosen strategy's name, description and ticker fields into a new {@link
 * StrategiesState}. The old backtest outcome is dropped, since it belongs to the previous
 * strategy; a failure keeps the current state and adds the error.
 */
public class SelectStrategyPresenter implements SelectStrategyOutputBoundary {

  private final StrategiesViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the display information goes
   */
  public SelectStrategyPresenter(StrategiesViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(SelectStrategyOutputData outputData) {
    // A fresh state: the old outcome belongs to the previous strategy. The typed tickers carry
    // over field by field, so switching strategies keeps the traded stock.
    final List<String> stockLabels = outputData.getStockLabels();
    final StrategiesState state = new StrategiesState();
    state.setSelectedStrategyId(outputData.getStrategyId());
    state.setStrategyName(outputData.getName());
    state.setStrategyDescription(outputData.getDescription());
    state.setStockLabels(stockLabels);
    state.setTickers(resize(viewModel.getState().getTickers(), stockLabels.size()));
    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    final StrategiesState state = new StrategiesState(viewModel.getState());
    state.setError(errorMessage);
    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }

  /** Keeps the first {@code size} tickers, adding blank ones if there are fewer. */
  private static List<String> resize(List<String> tickers, int size) {
    final List<String> result = new ArrayList<>();
    for (int i = 0; i < size; i++) {
      result.add(i < tickers.size() ? tickers.get(i) : "");
    }
    return result;
  }
}
