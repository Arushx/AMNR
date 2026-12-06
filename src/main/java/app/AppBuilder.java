package app;

import data_access.AlphaVantageClient;
import data_access.AlphaVantageParser;
import data_access.AlphaVantageStockDataAccessObject;
import data_access.CachingNewsDataAccessObject;
import data_access.CachingPriceHistoryDataAccessObject;
import data_access.FileProfileVectorDataAccessObject;
import data_access.FileStockListingDataAccessObject;
import data_access.FinbertModelFiles;
import data_access.FinnhubClient;
import data_access.FinnhubNewsDataAccessObject;
import data_access.FinnhubNewsParser;
import data_access.InMemoryPriceSimulationDataAccessObject;
import data_access.LazyFinbertSentimentClassifier;
import data_access.MiniLmModelFiles;
import data_access.OnnxTextEmbedder;
import data_access.RecentPriceHistoryCache;
import data_access.ResourceStockProfileDataAccessObject;
import data_access.SentimentLexiconLoader;
import data_access.SqliteUserDataAccessObject;
import data_access.SqliteWatchlistDataAccessObject;
import interface_adapter.ViewManagerModel;
import interface_adapter.explain_movement.ExplainMovementController;
import interface_adapter.explain_movement.ExplainMovementPresenter;
import interface_adapter.explain_movement.ExplainMovementViewModel;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.pairanalysis.PairAnalysisController;
import interface_adapter.pairanalysis.PairAnalysisPresenter;
import interface_adapter.pairanalysis.PairAnalysisViewModel;
import interface_adapter.risk_report.RiskReportController;
import interface_adapter.risk_report.RiskReportPresenter;
import interface_adapter.risk_report.RiskReportViewModel;
import interface_adapter.price_alert.PriceAlertViewModel;
import interface_adapter.price_alert.SetPriceTargetController;
import interface_adapter.price_alert.SetPriceTargetPresenter;
import interface_adapter.price_alert.SimulatePriceController;
import interface_adapter.price_alert.SimulatePricePresenter;
import interface_adapter.search_stock.SearchStockController;
import interface_adapter.search_stock.SearchStockPresenter;
import interface_adapter.search_stock.SearchStockViewModel;
import interface_adapter.semantic_search.SemanticSearchController;
import interface_adapter.semantic_search.SemanticSearchPresenter;
import interface_adapter.semantic_search.SemanticSearchViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.strategies.BacktestController;
import interface_adapter.strategies.BacktestPresenter;
import interface_adapter.strategies.SelectStrategyController;
import interface_adapter.strategies.SelectStrategyPresenter;
import interface_adapter.strategies.StrategiesViewModel;
import interface_adapter.watchlist.WatchlistController;
import interface_adapter.watchlist.WatchlistPresenter;
import interface_adapter.watchlist.WatchlistViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import use_case.NewsDataAccessInterface;
import use_case.NewsUnavailableException;
import use_case.PriceHistoryDataAccessInterface;
import use_case.UserStorageException;
import use_case.WatchlistStorageException;
import use_case.backtest.BacktestInputBoundary;
import use_case.backtest.BacktestInteractor;
import use_case.explain_movement.EvidenceSelector;
import use_case.explain_movement.ExplainMovementInteractor;
import use_case.explain_movement.ExplainRecentMoveInteractor;
import use_case.explain_movement.ExtractiveMoveSummarizer;
import use_case.explain_movement.FallbackSentimentClassifier;
import use_case.explain_movement.LexiconSentimentClassifier;
import use_case.login.LoginInteractor;
import use_case.pairanalysis.PairAnalysisInputBoundary;
import use_case.pairanalysis.PairAnalysisInteractor;
import use_case.risk_report.RiskReportInputBoundary;
import use_case.risk_report.RiskReportInteractor;
import use_case.search_stock.SearchStockInputBoundary;
import use_case.search_stock.SearchStockInteractor;
import use_case.select_strategy.SelectStrategyInputBoundary;
import use_case.select_strategy.SelectStrategyInteractor;
import use_case.semantic_search.KeywordProfileMatcher;
import use_case.semantic_search.SemanticProfileMatcher;
import use_case.semantic_search.SemanticSearchInputBoundary;
import use_case.semantic_search.SemanticSearchInteractor;
import use_case.semantic_search.StockRanker;
import use_case.set_price_target.SetPriceTargetInteractor;
import use_case.signup.SignupInteractor;
import use_case.simulate_price.SimulatePriceInteractor;
import use_case.strategy.AfterHoursStrategyFactory;
import use_case.strategy.MomentumStrategyFactory;
import use_case.strategy.PairTradingStrategyFactory;
import use_case.strategy.RandomStrategyFactory;
import use_case.strategy.StrategyFactory;
import use_case.watchlist.WatchlistInteractor;
import view.ExplainMovementSection;
import view.LoginView;
import view.PairAnalysisView;
import view.ResearchView;
import view.RiskReportView;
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
  private static final Path NEWS_CACHE = Path.of("data", "news-cache");
  /** How long Use Case 4 reuses a stock's prices, so one explanation costs one request. */
  private static final Duration PRICE_REUSE = Duration.ofMinutes(10);
  private static final String FINBERT_NAME = "FinBERT";
  private static final String DICTIONARY_NAME = "Loughran-McDonald Master Dictionary";
  private static final Path MODEL_FOLDER = Path.of("data", "models", "all-MiniLM-L6-v2");
  private static final Path VECTOR_FILE = Path.of("data", "profile_vectors.bin");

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

  /*
   * Alpha Vantage data access, shared by every tab and created by connectToAlphaVantage(). One
   * client means one per-second rate limit for the whole app, and price histories go through one
   * cache, so a stock fetched in one tab (or for one date range) is reused everywhere.
   */
  private AlphaVantageStockDataAccessObject stockDataAccess;
  private FileStockListingDataAccessObject listingDataAccess;
  private CachingPriceHistoryDataAccessObject priceHistoryDataAccess;

  private final PriceAlertViewModel priceAlertViewModel = new PriceAlertViewModel();
  private SetPriceTargetController setPriceTargetController;
  private SimulatePriceController simulatePriceController;

  private final SemanticSearchViewModel semanticSearchViewModel = new SemanticSearchViewModel();
  private SemanticSearchController semanticSearchController;
  private StockRanker stockRanker;

  private final PairAnalysisViewModel pairAnalysisViewModel = new PairAnalysisViewModel();
  private PairAnalysisController pairAnalysisController;

  private final RiskReportViewModel riskReportViewModel = new RiskReportViewModel();
  private RiskReportController riskReportController;

  private final ExplainMovementViewModel explainMovementViewModel = new ExplainMovementViewModel();
  private ExplainMovementController explainMovementController;
  private final StrategiesViewModel strategiesViewModel = new StrategiesViewModel();
  private Map<String, StrategyFactory> strategies;
  private SelectStrategyController selectStrategyController;
  private BacktestController backtestController;

  private final TabBar tabBar = new TabBar(this::showTab);
  private WatchlistView watchlistView;
  private PairAnalysisView pairAnalysisView;
  private ResearchView researchView;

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
   * <p>Quotes and price histories go through {@link #priceHistoryDataAccess}, so each one the
   * search fetches is kept, and changing the date range makes no API calls.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalArgumentException if the API key environment variable is not set
   */
  public AppBuilder addSearchStockUseCase() {
    connectToAlphaVantage();

    final SearchStockPresenter presenter = new SearchStockPresenter(searchStockViewModel);
    final SearchStockInputBoundary interactor =
        new SearchStockInteractor(
            listingDataAccess,
            priceHistoryDataAccess,
            priceHistoryDataAccess,
            presenter,
            stockRanker());
    searchStockController = new SearchStockController(interactor);
    return this;
  }

  /**
   * Builds the Semantic Search engine: find stocks from a sentence like "best selling oil stocks".
   *
   * <p>Needs no API key. Stock profiles ship with the app; the embedding model is downloaded once
   * into {@code data/models/}, and profile embeddings are saved in
   * {@code data/profile_vectors.bin}.
   * The same ranker also gives Search Stock its suggestions when nothing matches by name.
   *
   * @return this builder, so calls can be chained
   */
  public AppBuilder addSemanticSearchUseCase() {
    final SemanticSearchPresenter presenter = new SemanticSearchPresenter(semanticSearchViewModel);
    final SemanticSearchInputBoundary interactor =
        new SemanticSearchInteractor(stockRanker(), presenter);
    semanticSearchController = new SemanticSearchController(interactor);
    return this;
  }

  /**
   * Creates the shared Alpha Vantage data access on first use.
   *
   * @throws IllegalArgumentException if the {@code ALPHA_VANTAGE_API_KEY} variable is not set
   */
  private void connectToAlphaVantage() {
    if (stockDataAccess == null) {
      final AlphaVantageClient client =
          new AlphaVantageClient(System.getenv("ALPHA_VANTAGE_API_KEY"));
      final AlphaVantageParser parser = new AlphaVantageParser();
      stockDataAccess = new AlphaVantageStockDataAccessObject(client, parser);
      listingDataAccess = new FileStockListingDataAccessObject(LISTING_FILE, client, parser);
      priceHistoryDataAccess =
          new CachingPriceHistoryDataAccessObject(stockDataAccess, stockDataAccess);
    }
  }

  /** Creates the shared semantic ranker on first use, so every use case uses one copy. */
  private StockRanker stockRanker() {
    if (stockRanker == null) {
      final OnnxTextEmbedder embedder = new OnnxTextEmbedder(new MiniLmModelFiles(MODEL_FOLDER));
      stockRanker =
          new StockRanker(
              new ResourceStockProfileDataAccessObject(
                  ResourceStockProfileDataAccessObject.DEFAULT_RESOURCE),
              new SemanticProfileMatcher(
                  embedder, new FileProfileVectorDataAccessObject(VECTOR_FILE)),
              new KeywordProfileMatcher());
    }
    return stockRanker;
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
    connectToAlphaVantage();

    final PairAnalysisPresenter presenter = new PairAnalysisPresenter(pairAnalysisViewModel);
    final PairAnalysisInputBoundary interactor =
        new PairAnalysisInteractor(
            listingDataAccess, priceHistoryDataAccess, presenter, stockRanker());
    pairAnalysisController = new PairAnalysisController(interactor);
    return this;
  }

  /**
   * Builds the Select Strategy engine: presenter, interactor and controller. Uses no network.
   *
   * @return this builder, so calls can be chained
   */
  public AppBuilder addSelectStrategyUseCase() {
    final SelectStrategyPresenter presenter = new SelectStrategyPresenter(strategiesViewModel);
    final SelectStrategyInputBoundary interactor =
        new SelectStrategyInteractor(getStrategies(), presenter);
    selectStrategyController = new SelectStrategyController(interactor);
    return this;
  }

  /**
   * Builds the Backtest engine: data access, presenter, interactor and controller.
   *
   * <p>Reads the Alpha Vantage key from the {@code ALPHA_VANTAGE_API_KEY} environment variable.
   * Symbols are checked against the stock list in {@code data/listing_status.csv} (downloaded on
   * first use) before any prices are requested.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalArgumentException if the API key environment variable is not set
   */
  public AppBuilder addBacktestUseCase() {
    connectToAlphaVantage();

    final BacktestPresenter presenter = new BacktestPresenter(strategiesViewModel);
    final BacktestInputBoundary interactor =
        new BacktestInteractor(
            getStrategies(), listingDataAccess, priceHistoryDataAccess, presenter, stockRanker());
    backtestController = new BacktestController(interactor);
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
   * Adds tab 2, Research, with Pair analysis as its first subtab. Call {@link
   * #addPairAnalysisUseCase()} first, since the subtab needs its controller.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the use case has not been added yet
   */
  public AppBuilder addResearchTab() {
    if (pairAnalysisController == null) {
      throw new IllegalStateException("call addPairAnalysisUseCase() before addResearchTab()");
    }
    pairAnalysisView = new PairAnalysisView(pairAnalysisController, pairAnalysisViewModel);
    researchView = new ResearchView();
    researchView.addSubtab(
        pairAnalysisView.getViewName(), PairAnalysisViewModel.SUBTAB_TITLE, pairAnalysisView);
    addTab(ResearchView.VIEW_NAME, "Research", researchView);
    return this;
  }

  /**
   * Builds the Risk Report engine (Use Case 8): data access, presenter, interactor and controller.
   *
   * <p>Reads the Alpha Vantage key from the {@code ALPHA_VANTAGE_API_KEY} environment variable.
   * The ticker is checked against the stock list in {@code data/listing_status.csv} before any
   * prices are requested.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalArgumentException if the API key environment variable is not set
   */
  public AppBuilder addRiskReportUseCase() {
    final AlphaVantageClient client =
        new AlphaVantageClient(System.getenv("ALPHA_VANTAGE_API_KEY"));
    final AlphaVantageParser parser = new AlphaVantageParser();
    final AlphaVantageStockDataAccessObject stockDataAccess =
        new AlphaVantageStockDataAccessObject(client, parser);
    final FileStockListingDataAccessObject listingDataAccess =
        new FileStockListingDataAccessObject(LISTING_FILE, client, parser);

    final RiskReportPresenter presenter = new RiskReportPresenter(riskReportViewModel);
    final RiskReportInputBoundary interactor =
        new RiskReportInteractor(listingDataAccess, stockDataAccess, presenter);
    riskReportController = new RiskReportController(interactor);
    return this;
  }

  /**
   * Adds the Risk subtab to Research (Use Case 8), with its own ticker field. Call {@link
   * #addRiskReportUseCase()} and {@link #addResearchTab()} first.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the use case or the Research tab has not been added yet
   */
  public AppBuilder addRiskSubtab() {
    if (riskReportController == null || researchView == null) {
      throw new IllegalStateException(
          "call addRiskReportUseCase() and addResearchTab() before addRiskSubtab()");
    }
    final RiskReportView riskReportView =
        new RiskReportView(riskReportController, riskReportViewModel);
    researchView.addSubtab(
        riskReportView.getViewName(), RiskReportViewModel.SUBTAB_TITLE, riskReportView);
    return this;
  }

  /**
   * Adds tab 3, Strategies and backtesting. Call {@link #addSelectStrategyUseCase()} and {@link
   * #addBacktestUseCase()} first, since the tab needs their controllers.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if either use case has not been added yet
   */
  public AppBuilder addStrategiesTab() {
    if (selectStrategyController == null || backtestController == null) {
      throw new IllegalStateException(
          "call addSelectStrategyUseCase() and addBacktestUseCase() before addStrategiesTab()");
    }
    final StrategiesView strategiesView =
        new StrategiesView(selectStrategyController, backtestController, strategiesViewModel);
    addTab(strategiesView.getViewName(), "Strategies", strategiesView);
    return this;
  }

  /**
   * Builds the Explain Movement engine (Use Case 4): which news likely moved a stock.
   *
   * <ul>
   *   <li>Prices: Alpha Vantage ({@code ALPHA_VANTAGE_API_KEY}), reused for a few minutes so one
   *       explanation costs one request.
   *   <li>News: Finnhub ({@code FINNHUB_API_KEY}), saved in {@code data/news-cache}. Without the
   *       key the app still starts and the box says the key is missing.
   *   <li>Sentiment: FinBERT, downloaded on the first explanation into {@code FINBERT_MODEL_DIR}
   *       or {@code ~/.amnr/models}, with the Loughran-McDonald Master Dictionary as the backup.
   * </ul>
   *
   * @return this builder, so calls can be chained
   * @throws IllegalArgumentException if the Alpha Vantage key environment variable is not set
   */
  public AppBuilder addExplainMovementUseCase() {
    final AlphaVantageClient client =
        new AlphaVantageClient(System.getenv("ALPHA_VANTAGE_API_KEY"));
    final AlphaVantageParser parser = new AlphaVantageParser();
    final PriceHistoryDataAccessInterface prices =
        new RecentPriceHistoryCache(
            new AlphaVantageStockDataAccessObject(client, parser), PRICE_REUSE,
            Clock.systemUTC());
    final FileStockListingDataAccessObject listingDataAccess =
        new FileStockListingDataAccessObject(LISTING_FILE, client, parser);
    final FallbackSentimentClassifier sentiment =
        new FallbackSentimentClassifier(
            new LazyFinbertSentimentClassifier(
                new FinbertModelFiles(
                    FinbertModelFiles.directoryOrDefault(System.getenv("FINBERT_MODEL_DIR")))),
            FINBERT_NAME,
            dictionaryClassifier(),
            DICTIONARY_NAME);

    final ExplainMovementPresenter presenter =
        new ExplainMovementPresenter(explainMovementViewModel);
    final ExplainMovementInteractor explainMovement =
        new ExplainMovementInteractor(
            prices, newsDataAccess(), sentiment, new EvidenceSelector(),
            new ExtractiveMoveSummarizer(), presenter);
    final ExplainRecentMoveInteractor interactor =
        new ExplainRecentMoveInteractor(
            listingDataAccess, prices, explainMovement, presenter, sentiment);
    explainMovementController = new ExplainMovementController(interactor);
    return this;
  }

  /**
   * Fills the Watchlist tab's "Why did it move?" box with the Explain Movement section. Call
   * {@link #addWatchlistTab()} and {@link #addExplainMovementUseCase()} first.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the tab or the use case has not been added yet
   */
  public AppBuilder addExplainMovementSection() {
    if (watchlistView == null || explainMovementController == null) {
      throw new IllegalStateException(
          "call addWatchlistTab() and addExplainMovementUseCase() before "
              + "addExplainMovementSection()");
    }
    watchlistView.setExplainContent(
        new ExplainMovementSection(
            explainMovementController, explainMovementViewModel, searchStockViewModel,
            watchlistView::getSelectedRange));
    return this;
  }

  /** Finnhub news, saved to files; or, without a key, a source that says the key is missing. */
  private static NewsDataAccessInterface newsDataAccess() {
    final String key = System.getenv("FINNHUB_API_KEY");
    if (key == null || key.isBlank()) {
      return (symbol, from, to) -> {
        throw new NewsUnavailableException(
            "set the FINNHUB_API_KEY environment variable to load news");
      };
    }
    return new CachingNewsDataAccessObject(
        new FinnhubNewsDataAccessObject(new FinnhubClient(key), new FinnhubNewsParser()),
        NEWS_CACHE, Clock.systemUTC());
  }

  /** The Loughran-McDonald classifier; its word list is bundled, so failing here is a bug. */
  private static LexiconSentimentClassifier dictionaryClassifier() {
    try {
      return new LexiconSentimentClassifier(new SentimentLexiconLoader().loadDefault());
    } catch (IOException e) {
      throw new UncheckedIOException("could not read the bundled sentiment dictionary", e);
    }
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

  /**
   * Returns every strategy the user can backtest, keyed by id, creating them on first use. Both
   * strategy use cases share this one map. Adding a strategy means adding its factory here.
   */
  private Map<String, StrategyFactory> getStrategies() {
    if (strategies == null) {
      strategies = new LinkedHashMap<>();
      for (StrategyFactory factory :
          List.of(
              new PairTradingStrategyFactory(),
              new AfterHoursStrategyFactory(),
              new MomentumStrategyFactory(),
              new RandomStrategyFactory(new Random()))) {
        strategies.put(factory.getId(), factory);
      }
    }
    return strategies;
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

  /**
   * Switches to Research's Pair analysis subtab with the ticker in Stock A; used by Watchlist's
   * "Compare" button.
   */
  private void openInResearch(String ticker) {
    if (pairAnalysisView != null) {
      pairAnalysisView.setFirstTicker(ticker);
      researchView.showSubtab(pairAnalysisView.getViewName());
      showTab(ResearchView.VIEW_NAME);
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
