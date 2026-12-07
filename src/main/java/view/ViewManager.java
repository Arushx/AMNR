package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.logged_in.LoggedInViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import view.tui.TabBar;
import view.tui.Theme;

/**
 * Shows whichever view {@link ViewManagerModel} names. Presenters set the model's active view, and
 * this class flips the cards to match; it holds no business logic.
 *
 * <p>The window has whole-window screens (log in, sign up) and the app screen, which is the tab bar
 * above the open tab. The active view can name a screen, a tab, or a subtab inside a tab; for a tab
 * or subtab the app screen is shown with that tab open. Clicking a tab is only navigation, so it
 * switches tabs here directly.
 */
public class ViewManager extends JPanel implements PropertyChangeListener {

  /** The app screen's name: the view the login presenter opens. */
  private static final String APP_SCREEN = LoggedInViewModel.VIEW_NAME;

  private final ViewManagerModel viewManagerModel;
  private final CardLayout screenLayout = new CardLayout();
  private final Set<String> screens = new HashSet<>();

  private final TabBar tabBar = new TabBar(this::showTab);
  private final CardLayout tabLayout = new CardLayout();
  private final JPanel tabCards = new JPanel(tabLayout);
  private final Set<String> tabs = new HashSet<>();

  /** Which tab holds each subtab, keyed by the subtab's view name. */
  private final Map<String, String> subtabTabs = new HashMap<>();
  private final Map<String, ResearchView> subtabHosts = new HashMap<>();

  /**
   * Creates the manager with an empty app screen and registers it with the model.
   *
   * @param viewManagerModel names the view to show
   */
  public ViewManager(ViewManagerModel viewManagerModel) {
    setLayout(screenLayout);
    setBackground(Theme.BG);
    this.viewManagerModel = viewManagerModel;
    viewManagerModel.addPropertyChangeListener(this);

    final JPanel appScreen = new JPanel(new BorderLayout());
    appScreen.setBackground(Theme.BG);
    appScreen.add(tabBar, BorderLayout.NORTH);
    appScreen.add(tabCards, BorderLayout.CENTER);
    addScreen(APP_SCREEN, appScreen);
  }

  /**
   * Adds a whole-window screen, such as the login form.
   *
   * @param name the view name presenters switch to
   * @param view the screen
   */
  public void addScreen(String name, JComponent view) {
    add(view, name);
    screens.add(name);
  }

  /**
   * Adds a tab to the app screen. The first tab added is the one open at first.
   *
   * @param key the view name presenters switch to
   * @param title the tab's label, e.g. "Watchlist"
   * @param view the tab's view
   */
  public void addTab(String key, String title, JComponent view) {
    tabCards.add(view, key);
    tabBar.addTab(key, title);
    tabs.add(key);
    if (tabs.size() == 1) {
      showTab(key);
    }
  }

  /**
   * Adds a subtab to a Research-style tab, so presenters can switch straight to it.
   *
   * @param tabKey the key the host tab was added under
   * @param host the tab that holds the subtab
   * @param key the subtab's view name
   * @param title the subtab's label
   * @param view the subtab's view
   */
  public void addSubtab(
      String tabKey, ResearchView host, String key, String title, JComponent view) {
    host.addSubtab(key, title, view);
    subtabTabs.put(key, tabKey);
    subtabHosts.put(key, host);
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    // Presenters may run on a background worker thread; Swing must be updated on the EDT.
    final String name = viewManagerModel.getActiveView();
    if (SwingUtilities.isEventDispatchThread()) {
      show(name);
    } else {
      SwingUtilities.invokeLater(() -> show(name));
    }
  }

  private void show(String name) {
    if (screens.contains(name)) {
      screenLayout.show(this, name);
    } else if (tabs.contains(name)) {
      showTab(name);
      screenLayout.show(this, APP_SCREEN);
    } else if (subtabTabs.containsKey(name)) {
      subtabHosts.get(name).showSubtab(name);
      showTab(subtabTabs.get(name));
      screenLayout.show(this, APP_SCREEN);
    }
  }

  private void showTab(String key) {
    if (!tabBar.isTabEnabled(key)) {
      return;
    }
    tabLayout.show(tabCards, key);
    tabBar.setActive(key);
  }
}
