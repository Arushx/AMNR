package view.tui;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.text.JTextComponent;

/** Window-wide keyboard shortcuts that stay out of the way while the user is typing. */
public final class Shortcuts {

  private Shortcuts() {}

  /**
   * Runs an action when a key is pressed anywhere in the component's window, unless a text field
   * has the keyboard focus (so typing "1" or "/" into a field still types it).
   *
   * @param component the component whose window listens for the key
   * @param key the key, e.g. {@code KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0)}
   * @param name a name for the binding, unique within the component
   * @param action what to run
   */
  public static void bindOutsideText(
      JComponent component, KeyStroke key, String name, Runnable action) {
    component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
    component.getActionMap().put(name, new AbstractAction() {
      @Override
      public void actionPerformed(ActionEvent event) {
        final Component owner =
            KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (!(owner instanceof JTextComponent)) {
          action.run();
        }
      }
    });
  }
}
