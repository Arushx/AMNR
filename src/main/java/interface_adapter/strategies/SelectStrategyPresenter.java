package interface_adapter.strategies;

import java.util.List;
import use_case.select_strategy.SelectStrategyOutputBoundary;
import use_case.select_strategy.SelectStrategyOutputData;

/**
 * Puts the chosen strategy's name, description and ticker fields into the view model. An old
 * backtest result is cleared, since it belongs to the previous strategy.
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
    viewModel.setSelectedStrategyId(outputData.getStrategyId());
    viewModel.setStrategyName(outputData.getName());
    viewModel.setStrategyDescription(outputData.getDescription());
    viewModel.setStockLabels(outputData.getStockLabels());
    viewModel.setStockErrors(List.of());
    viewModel.setError(null);
    viewModel.clearResult();
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.setError(errorMessage);
    viewModel.firePropertyChanged();
  }
}
