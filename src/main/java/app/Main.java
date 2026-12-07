package app;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import view.tui.Theme;

/** Entry point for JoomBerg. Builds the application and shows the main window. */
public class Main {

  /**
   * Starts the program.
   *
   * @param args unused command-line arguments
   */

  public static void main(String[] args) {
    SwingUtilities.invokeLater(
        () -> {
          Theme.install();
          final JFrame application =
              new AppBuilder()
                  .addAuthUseCases()
                  .addLogoutUseCase()
                  .addAuthViews()
                  .addSearchStockUseCase()
                  .addWatchlistUseCase()
                  .addPriceAlertUseCases()
                  .addWatchlistTab()
                  .addExplainMovementUseCase()
                  .addExplainMovementSection()
                  .addPairAnalysisUseCase()
                  .addResearchTab()
                  .addRiskReportUseCase()
                  .addRiskSubtab()
                  .addSelectStrategyUseCase()
                  .addBacktestUseCase()
                  .addStrategiesTab()
                  .build();
          application.pack();
          application.setLocationRelativeTo(null);
          application.setVisible(true);
        });
  }
}
