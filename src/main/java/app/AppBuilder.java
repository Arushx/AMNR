package app;

import data_access.AlphaVantageClient;
import data_access.AlphaVantageParser;
import data_access.AlphaVantageStockDataAccessObject;
import data_access.CachingPriceHistoryDataAccessObject;
import data_access.FileStockListingDataAccessObject;
import data_access.InMemoryPriceSimulationDataAccessObject;
import data_access.SqliteUserDataAccessObject;
import data_access.SqliteWatchlistDataAccessObject;
import interface_adapter.ViewManagerModel;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.pairanalysis.PairAnalysisController;
import interface_adapter.pairanalysis.PairAnalysisPresenter;
import interface_adapter.pairanalysis.PairAnalysisViewModel;
import interface_adapter.price_alert.PriceAlertViewModel;
import interface_adapter.price_alert.SetPriceTargetController;
import interface_adapter.price_alert.SetPriceTargetPresenter;
import interface_adapter.price_alert.SimulatePriceController;
import interface_adapter.price_alert.SimulatePricePresenter;
import interface_adapter.search_stock.SearchStockController;
import interface_adapter.search_stock.SearchStockPresenter;
import interface_adapter.search_stock.SearchStockViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.watchlist.WatchlistController;
import interface_adapter.watchlist.WatchlistPresenter;
import interface_adapter.watchlist.WatchlistViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import use_case.UserStorageException;
import use_case.WatchlistStorageException;
import use_case.login.LoginInteractor;
import use_case.pairanalysis.PairAnalysisInputBoundary;
import use_case.pairanalysis.PairAnalysisInteractor;
import use_case.search_stock.SearchStockInputBoundary;
import use_case.search_stock.SearchStockInteractor;
import use_case.set_price_target.SetPriceTargetInteractor;
import use_case.signup.SignupInteractor;
import use_case.simulate_price.SimulatePriceInteractor;
import use_case.watchlist.WatchlistInteractor;
import view.LoginView;
import view.PairAnalysisView;
import view.SignupView;
import view.StrategiesView;
import view.WatchlistView;
import view.tui.Shortcuts;
import view.tui.TabBar;
import view.tui.Theme;

/**
 * Assembles the Clean Architecture engine for each use case and wires it into one window.
 *
 * <p>This is the "Main component": the only place that knows about concrete classes from every
 * layer. Each use case lead adds an {@code addXView()} method that registers their view in
 * {@link #cardPanel}, and an {@code addXUseCase()} method that creates the data access object,
 * presenter, interactor and controller and connects them. Calls are chained in {@link Main}.
 */
public class AppBuilder {

  private static final String TITLE = "AMNR"; // TODO Decide if this is our final
  private static final Path LISTING_FILE = Path.of("data", "listing_status.csv");
  /** User accounts and their watchlists, in one SQLite file. DB isn't tracked by git*/
  private static final Path DATABASE_FILE = Path.of("data", "amnr.db");
  /** The screen holding the tab bar and tabs, shown once someone is logged in. */
  private static final String APP_SCREEN = LoggedInViewModel.VIEW_NAME;

  /** Whether the Strategies tab can be opened. Off until the backtesting engine exists. */
  private static final boolean STRATEGIES_ENABLED = false;
  private static final String STRATEGIES_DISABLED_REASON =
      "Coming soon: strategies and backtesting are not built yet";

  private final CardLayout cardLayout = new CardLayout();
  private final JPanel cardPanel = new JPanel(cardLayout);

  /** The whole window's screens: log in, sign up, and the tabs ({@link #APP_SCREEN}). */
  private final CardLayout screenLayout = new CardLayout();
  private final JPanel screenPanel = new JPanel(screenLayout);
  private String activeScreen = APP_SCREEN;

  private final ViewManagerModel viewManagerModel = new ViewManagerModel();
  private final LoggedInViewModel loggedInViewModel = new LoggedInViewModel();
  private final LoginViewModel loginViewModel = new LoginViewModel();
  private final SignupViewModel signupViewModel = new SignupViewModel();
  private LoginController loginController;
  private SignupController signupController;
  private LoginView loginView;
  private SignupView signupView;

  private final WatchlistViewModel watchlistViewModel = new WatchlistViewModel();
  private WatchlistController watchlistController;

  private final SearchStockViewModel searchStockViewModel = new SearchStockViewModel();
  private SearchStockController searchStockController;

  /**
   * Price histories fetched by Search Stock, kept so a later use case on the same stock (e.g. the
   * price alert replay) reuses them instead of calling the API again. Set by {@link
   * #addSearchStockUseCase()}.
   */
  private CachingPriceHistoryDataAccessObject priceHistoryDataAccess;

  private final PriceAlertViewModel priceAlertViewModel = new PriceAlertViewModel();
  private SetPriceTargetController setPriceTargetController;
  private SimulatePriceController simulatePriceController;

  private final PairAnalysisViewModel pairAnalysisViewModel = new PairAnalysisViewModel();
  private PairAnalysisController pairAnalysisController;

  private final TabBar tabBar = new TabBar(this::showTab);
  private WatchlistView watchlistView;
  private PairAnalysisView pairAnalysisView;

  /**
   * Builds the Sign Up and Log In engines, which share one user database.
   *
   * <p>Accounts are stored in {@code data/amnr.db}, created on first use. A successful signup
   * opens the login screen; a successful login opens the tabs.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the database can't be opened
   */
  public AppBuilder addAuthUseCases() {
    final SqliteUserDataAccessObject userDataAccess;
    try {
      userDataAccess = new SqliteUserDataAccessObject(databasePath());
    } catch (UserStorageException e) {
      throw new IllegalStateException(e.getMessage(), e);
    }
    final SignupPresenter signupPresenter =
        new SignupPresenter(viewManagerModel, signupViewModel, loginViewModel);
    signupController = new SignupController(new SignupInteractor(userDataAccess, signupPresenter));
    final LoginPresenter loginPresenter =
        new LoginPresenter(viewManagerModel, loginViewModel, loggedInViewModel);
    loginController = new LoginController(new LoginInteractor(userDataAccess, loginPresenter));
    return this;
  }

  /**
   * Adds the login and signup screens. Once added, the app starts on the login screen and the
   * tabs open only after a login. Call {@link #addAuthUseCases()} first.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the use cases have not been added yet
   */
  public AppBuilder addAuthViews() {
    if (loginController == null) {
      throw new IllegalStateException("call addAuthUseCases() before addAuthViews()");
    }
    loginView =
        new LoginView(loginController, loginViewModel, () -> showScreen(SignupViewModel.VIEW_NAME));
    signupView =
        new SignupView(
            signupController, signupViewModel, () -> showScreen(LoginViewModel.VIEW_NAME));
    screenPanel.add(loginView, LoginViewModel.VIEW_NAME);
    screenPanel.add(signupView, SignupViewModel.VIEW_NAME);
    activeScreen = LoginViewModel.VIEW_NAME;
    // Presenters change the active view; switch screens to match.
    viewManagerModel.addPropertyChangeListener(
        event -> showScreen(viewManagerModel.getActiveView()));
    return this;
  }

  /**
   * Builds the Watchlist engine: data access, presenter, interactor and controller.
   *
   * <p>Watchlists are stored next to the accounts in {@code data/amnr.db}. Call
   * {@link #addAuthUseCases()} first, since each saved stock refers to its user.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the user database has not been set up, or can't be opened
   */
  public AppBuilder addWatchlistUseCase() {
    if (loginController == null) {
      throw new IllegalStateException("call addAuthUseCases() before addWatchlistUseCase()");
    }
    final SqliteWatchlistDataAccessObject watchlistDataAccess;
    try {
      watchlistDataAccess = new SqliteWatchlistDataAccessObject(databasePath());
    } catch (WatchlistStorageException e) {
      throw new IllegalStateException(e.getMessage(), e);
    }
    final WatchlistPresenter presenter = new WatchlistPresenter(watchlistViewModel);
    watchlistController =
        new WatchlistController(new WatchlistInteractor(watchlistDataAccess, presenter));
    return this;
  }

  /**
   * Builds the Search Stock engine: data access, presenter, interactor and controller.
   *
   * <p>Reads the Alpha Vantage key from the {@code ALPHA_VANTAGE_API_KEY} environment variable. The
   * list of every stock is kept in {@code data/listing_status.csv}, downloaded on first use.
   * The search view (added separately) uses {@link #searchStockViewModel} to display results and
   * {@link #searchStockController} to start a search.
   *
   * <p>Price histories go through {@link #priceHistoryDataAccess}, so each one the search fetches
   * is kept for later use cases. Quotes are live and are not kept.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalArgumentException if the API key environment variable is not set
   */
  public AppBuilder addSearchStockUseCase() {
    final AlphaVantageClient client =
        new AlphaVantageClient(System.getenv("ALPHA_VANTAGE_API_KEY"));
    final AlphaVantageParser parser = new AlphaVantageParser();
    final AlphaVantageStockDataAccessObject stockDataAccess =
        new AlphaVantageStockDataAccessObject(client, parser);
    final FileStockListingDataAccessObject listingDataAccess =
        new FileStockListingDataAccessObject(LISTING_FILE, client, parser);
    priceHistoryDataAccess = new CachingPriceHistoryDataAccessObject(stockDataAccess);

    final SearchStockPresenter presenter = new SearchStockPresenter(searchStockViewModel);
    final SearchStockInputBoundary interactor =
        new SearchStockInteractor(
            listingDataAccess, stockDataAccess, priceHistoryDataAccess, presenter);
    searchStockController = new SearchStockController(interactor);
    return this;
  }

  /**
   * Builds the Set Price Target and Simulate Price engines, which share one replay.
   *
   * <p>The replay reads prices through Search Stock's cache, so a stock that was just searched
   * needs no second API call. Call {@link #addSearchStockUseCase()} first.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if Search Stock has not been added yet
   */
  public AppBuilder addPriceAlertUseCases() {
    if (priceHistoryDataAccess == null) {
      throw new IllegalStateException(
          "call addSearchStockUseCase() before addPriceAlertUseCases()");
    }
    final InMemoryPriceSimulationDataAccessObject simulationDataAccess =
        new InMemoryPriceSimulationDataAccessObject();
    setPriceTargetController =
        new SetPriceTargetController(
            new SetPriceTargetInteractor(
                priceHistoryDataAccess,
                simulationDataAccess,
                new SetPriceTargetPresenter(priceAlertViewModel)));
    simulatePriceController =
        new SimulatePriceController(
            new SimulatePriceInteractor(
                simulationDataAccess, new SimulatePricePresenter(priceAlertViewModel)));
    return this;
  }

  /**
   * Builds the Pair Analysis engine: data access, presenter, interactor and controller.
   *
   * <p>Reads the Alpha Vantage key from the {@code ALPHA_VANTAGE_API_KEY} environment variable.
   * Symbols are checked against the stock list in {@code data/listing_status.csv} (downloaded on
   * first use) before any prices are requested.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalArgumentException if the API key environment variable is not set
   */
  public AppBuilder addPairAnalysisUseCase() {
    final AlphaVantageClient client =
        new AlphaVantageClient(System.getenv("ALPHA_VANTAGE_API_KEY"));
    final AlphaVantageParser parser = new AlphaVantageParser();
    final AlphaVantageStockDataAccessObject stockDataAccess =
        new AlphaVantageStockDataAccessObject(client, parser);
    final FileStockListingDataAccessObject listingDataAccess =
        new FileStockListingDataAccessObject(LISTING_FILE, client, parser);

    final PairAnalysisPresenter presenter = new PairAnalysisPresenter(pairAnalysisViewModel);
    final PairAnalysisInputBoundary interactor =
        new PairAnalysisInteractor(listingDataAccess, stockDataAccess, presenter);
    pairAnalysisController = new PairAnalysisController(interactor);
    return this;
  }

  /**
   * Adds tab 1, Watchlist and stock search. Call {@link #addSearchStockUseCase()},
   * {@link #addWatchlistUseCase()} and {@link #addPriceAlertUseCases()} first, since the tab needs
   * their controllers.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the use cases have not been added yet
   */
  public AppBuilder addWatchlistTab() {
    if (searchStockController == null) {
      throw new IllegalStateException("call addSearchStockUseCase() before addWatchlistTab()");
    }
    if (watchlistController == null) {
      throw new IllegalStateException("call addWatchlistUseCase() before addWatchlistTab()");
    }
    if (setPriceTargetController == null) {
      throw new IllegalStateException("call addPriceAlertUseCases() before addWatchlistTab()");
    }
    watchlistView =
        new WatchlistView(
            searchStockController,
            searchStockViewModel,
            this::openInResearch,
            watchlistController,
            watchlistViewModel,
            loggedInViewModel,
            this::logout,
            setPriceTargetController,
            simulatePriceController,
            priceAlertViewModel);
    addTab(WatchlistView.VIEW_NAME, "Watchlist", watchlistView);
    return this;
  }

  /**
   * Adds tab 2, Research (pair analysis). Call {@link #addPairAnalysisUseCase()} first, since
   * the tab needs its controller.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the use case has not been added yet
   */
  public AppBuilder addResearchTab() {
    if (pairAnalysisController == null) {
      throw new IllegalStateException("call addPairAnalysisUseCase() before addResearchTab()");
    }
    pairAnalysisView = new PairAnalysisView(pairAnalysisController, pairAnalysisViewModel);
    addTab(pairAnalysisView.getViewName(), "Research", pairAnalysisView);
    return this;
  }

  /**
   * Adds tab 3, Strategies and backtesting. While {@link #STRATEGIES_ENABLED} is false the tab is
   * greyed out and cannot be opened.
   *
   * @return this builder, so calls can be chained
   */
  public AppBuilder addStrategiesTab() {
    final StrategiesView strategiesView = new StrategiesView();
    addTab(StrategiesView.VIEW_NAME, "Strategies", strategiesView);
    tabBar.setTabEnabled(
        StrategiesView.VIEW_NAME, STRATEGIES_ENABLED, STRATEGIES_DISABLED_REASON);
    return this;
  }

  /**
   * Creates the application window: the login screen if {@link #addAuthViews()} was called,
   * otherwise straight to the tab bar above the open tab.
   *
   * @return the configured, not yet visible, main window
   */
  public JFrame build() {
    if (cardPanel.getComponentCount() == 0) {
      // Placeholder until the first view is added; remove once a real view exists.
      cardPanel.add(new JLabel(TITLE + " - no views yet", SwingConstants.CENTER), "placeholder");
    }
    final JFrame application = new JFrame(TITLE);
    application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    final JPanel tabs = new JPanel(new BorderLayout());
    tabs.setBackground(Theme.BG);
    tabs.add(tabBar, BorderLayout.NORTH);
    tabs.add(cardPanel, BorderLayout.CENTER);
    screenPanel.add(tabs, APP_SCREEN);
    screenPanel.setBackground(Theme.BG);
    bindTabKeys(screenPanel);
    application.setContentPane(screenPanel);
    application.setMinimumSize(new Dimension(1100, 720));
    application.setPreferredSize(new Dimension(1440, 900));
    final String firstTab = tabBar.keyAt(1);
    if (firstTab != null) {
      showTab(firstTab);
    }
    showScreen(activeScreen);
    return application;
  }

  /** Shows a whole-window screen: {@link #APP_SCREEN}, or the login or signup screen. */
  private void showScreen(String screen) {
    activeScreen = screen;
    screenLayout.show(screenPanel, screen);
    if (LoginViewModel.VIEW_NAME.equals(screen) && loginView != null) {
      loginView.focusFirstField();
    } else if (SignupViewModel.VIEW_NAME.equals(screen) && signupView != null) {
      signupView.focusFirstField();
    }
  }

  /** Forgets who is logged in, clears their watchlist from the screen and shows the login. */
  private void logout() {
    loggedInViewModel.setUsername("");
    loggedInViewModel.firePropertyChange();
    watchlistViewModel.setUsername("");
    watchlistViewModel.setSymbols(List.of());
    watchlistViewModel.setMessage(null);
    watchlistViewModel.setError(null);
    watchlistViewModel.firePropertyChange();
    viewManagerModel.setActiveView(LoginViewModel.VIEW_NAME);
    viewManagerModel.firePropertyChange();
  }

  /** Returns the database file's path, creating the data folder if needed. */
  private static String databasePath() {
    try {
      Files.createDirectories(DATABASE_FILE.getParent());
    } catch (IOException e) {
      throw new IllegalStateException(
          "Could not create the folder " + DATABASE_FILE.getParent(), e);
    }
    return DATABASE_FILE.toString();
  }

  private void addTab(String key, String title, JComponent view) {
    cardPanel.add(view, key);
    tabBar.addTab(key, title);
  }

  private void showTab(String key) {
    if (!tabBar.isTabEnabled(key)) {
      return;
    }
    cardLayout.show(cardPanel, key);
    tabBar.setActive(key);
  }

  /** Switches to Research with the ticker in Stock A; used by Watchlist's "Compare" button. */
  private void openInResearch(String ticker) {
    if (pairAnalysisView != null) {
      pairAnalysisView.setFirstTicker(ticker);
      showTab(pairAnalysisView.getViewName());
    }
  }

  /**
   * The number keys open the tab with that number, except while the user is typing or the tabs
   * are hidden behind the login screen.
   */
  private void bindTabKeys(JComponent root) {
    for (int number = 1; number <= 9; number++) {
      final int tab = number;
      Shortcuts.bindOutsideText(
          root, KeyStroke.getKeyStroke(KeyEvent.VK_0 + tab, 0), "openTab" + tab, () -> {
            final String key = tabBar.keyAt(tab);
            if (key != null && APP_SCREEN.equals(activeScreen)) {
              showTab(key);
            }
          });
    }
  }
}
