package view.tui;

import java.util.List;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;

/**
 * A list of suggested stocks that drops down under a ticker field when it held a company name or
 * a description instead of a symbol. Picking one puts its ticker in the field and runs the
 * search again.
 */
public class SuggestionMenu extends JPopupMenu {

  /**
   * Shows the suggestions under a field, replacing any shown before.
   *
   * @param field the field the suggestions are for
   * @param labels what to show for each stock, e.g. "KO  Coca-Cola Co"
   * @param symbols each stock's ticker, in the same order
   * @param onPick runs after a pick has filled the field, e.g. to run the analysis again
   */
  public void offer(JTextField field, List<String> labels, List<String> symbols, Runnable onPick) {
    removeAll();
    for (int i = 0; i < labels.size(); i++) {
      final String symbol = symbols.get(i);
      final JMenuItem item = new JMenuItem(labels.get(i));
      item.setFont(Theme.font(13f, false));
      item.addActionListener(event -> {
        field.setText(symbol);
        onPick.run();
      });
      add(item);
    }
    if (field.isShowing()) {
      show(field, 0, field.getHeight() + 2);
    }
  }
}
