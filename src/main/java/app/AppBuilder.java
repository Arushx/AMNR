package app;

import data_access.AlphaVantageClient;
import data_access.AlphaVantageParser;
import data_access.AlphaVantageStockDataAccessObject;
import data_access.CachingNewsDataAccessObject;
import data_access.FileStockListingDataAccessObject;
import data_access.FinbertModelFiles;
import data_access.FinnhubClient;
import data_access.FinnhubNewsDataAccessObject;
import data_access.FinnhubNewsParser;
import data_access.LazyFinbertSentimentClassifier;
import data_access.RecentPriceHistoryCache;
import data_access.SentimentLexiconLoader;
import interface_adapter.explain_movement.ExplainMovementController;
import interface_adapter.explain_movement.ExplainMovementPresenter;
import interface_adapter.explain_movement.ExplainMovementViewModel;
import data_access.CachingPriceHistoryDataAccessObject;
import data_access.FileProfileVectorDataAccessObject;
import data_access.FileStockListingDataAccessObject;
import data_access.MiniLmModelFiles;
import data_access.OnnxTextEmbedder;
import data_access.ResourceStockProfileDataAccessObject;
import interface_adapter.pairanalysis.PairAnalysisController;
import interface_adapter.pairanalysis.PairAnalysisPresenter;
import interface_adapter.pairanalysis.PairAnalysisViewModel;
import interface_adapter.search_stock.SearchStockController;
import interface_adapter.search_stock.SearchStockPresenter;
import interface_adapter.search_stock.SearchStockViewModel;
import interface_adapter.semantic_search.SemanticSearchController;
import interface_adapter.semantic_search.SemanticSearchPresenter;
import interface_adapter.semantic_search.SemanticSearchViewModel;
import interface_adapter.strategies.BacktestController;
import interface_adapter.strategies.BacktestPresenter;
import interface_adapter.strategies.SelectStrategyController;
import interface_adapter.strategies.SelectStrategyPresenter;
import interface_adapter.strategies.StrategiesViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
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
import use_case.explain_movement.EvidenceSelector;
import use_case.explain_movement.ExplainMovementInteractor;
import use_case.explain_movement.ExplainRecentMoveInteractor;
import use_case.explain_movement.ExtractiveMoveSummarizer;
import use_case.explain_movement.FallbackSentimentClassifier;
import use_case.explain_movement.LexiconSentimentClassifier;
import use_case.backtest.BacktestInputBoundary;
import use_case.backtest.BacktestInteractor;
import use_case.pairanalysis.PairAnalysisInputBoundary;
import use_case.pairanalysis.PairAnalysisInteractor;
import use_case.search_stock.SearchStockInputBoundary;
import use_case.search_stock.SearchStockInteractor;
import view.ExplainMovementSection;
import use_case.select_strategy.SelectStrategyInputBoundary;
import use_case.select_strategy.SelectStrategyInteractor;
import use_case.semantic_search.KeywordProfileMatcher;
import use_case.semantic_search.SemanticProfileMatcher;
import use_case.semantic_search.SemanticSearchInputBoundary;
import use_case.semantic_search.SemanticSearchInteractor;
import use_case.semantic_search.StockRanker;
import use_case.strategy.AfterHoursStrategyFactory;
import use_case.strategy.MomentumStrategyFactory;
import use_case.strategy.PairTradingStrategyFactory;
import use_case.strategy.RandomStrategyFactory;
import use_case.strategy.StrategyFactory;
import view.PairAnalysisView;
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
  private static final Path NEWS_CACHE = Path.of("data", "news-cache");
  /** How long Use Case 4 reuses a stock's prices, so one explanation costs one request. */
  private static final Duration PRICE_REUSE = Duration.ofMinutes(10);
  private static final String FINBERT_NAME = "FinBERT";
  private static final String DICTIONARY_NAME = "Loughran-McDonald Master Dictionary";
  private static final Path MODEL_FOLDER = Path.of("data", "models", "all-MiniLM-L6-v2");
  private static final Path VECTOR_FILE = Path.of("data", "profile_vectors.bin");

  private final CardLayout cardLayout = new CardLayout();
  private final JPanel cardPanel = new JPanel(cardLayout);

  private final SearchStockViewModel searchStockViewModel = new SearchStockViewModel();
  private SearchStockController searchStockController;

  /**
   * Price histories fetched by Search Stock, kept so a later use case on the same stock (e.g. the
   * price alert replay) reuses them instead of calling the API again. Set by {@link
   * #addSearchStockUseCase()}.
   */
  private CachingPriceHistoryDataAccessObject priceHistoryDataAccess;

  private final SemanticSearchViewModel semanticSearchViewModel = new SemanticSearchViewModel();
  private SemanticSearchController semanticSearchController;
  private StockRanker stockRanker;

  private final PairAnalysisViewModel pairAnalysisViewModel = new PairAnalysisViewModel();
  private PairAnalysisController pairAnalysisController;

  private final ExplainMovementViewModel explainMovementViewModel = new ExplainMovementViewModel();
  private ExplainMovementController explainMovementController;
  private final StrategiesViewModel strategiesViewModel = new StrategiesViewModel();
  private Map<String, StrategyFactory> strategies;
  private SelectStrategyController selectStrategyController;
  private BacktestController backtestController;

  private final TabBar tabBar = new TabBar(this::showTab);
  private WatchlistView watchlistView;
  private PairAnalysisView pairAnalysisView;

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
            listingDataAccess, stockDataAccess, priceHistoryDataAccess, presenter, stockRanker());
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

  /** Creates the shared semantic ranker on first use, so both use cases use one copy. */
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
    final AlphaVantageClient client =
        new AlphaVantageClient(System.getenv("ALPHA_VANTAGE_API_KEY"));
    final AlphaVantageParser parser = new AlphaVantageParser();
    final AlphaVantageStockDataAccessObject stockDataAccess =
        new AlphaVantageStockDataAccessObject(client, parser);
    final FileStockListingDataAccessObject listingDataAccess =
        new FileStockListingDataAccessObject(LISTING_FILE, client, parser);

    final BacktestPresenter presenter = new BacktestPresenter(strategiesViewModel);
    final BacktestInputBoundary interactor =
        new BacktestInteractor(getStrategies(), listingDataAccess, stockDataAccess, presenter);
    backtestController = new BacktestController(interactor);
    return this;
  }

  /**
   * Adds tab 1, Watchlist and stock search. Call {@link #addSearchStockUseCase()} first, since
   * the tab needs its controller.
   *
   * @return this builder, so calls can be chained
   * @throws IllegalStateException if the use case has not been added yet
   */
  public AppBuilder addWatchlistTab() {
    if (searchStockController == null) {
      throw new IllegalStateException("call addSearchStockUseCase() before addWatchlistTab()");
    }
    watchlistView =
        new WatchlistView(searchStockController, searchStockViewModel, this::openInResearch);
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
   * Creates the application window: the tab bar above the open tab.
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
    final JPanel root = new JPanel(new BorderLayout());
    root.setBackground(Theme.BG);
    root.add(tabBar, BorderLayout.NORTH);
    root.add(cardPanel, BorderLayout.CENTER);
    bindTabKeys(root);
    application.setContentPane(root);
    application.setMinimumSize(new Dimension(1100, 720));
    application.setPreferredSize(new Dimension(1440, 900));
    final String firstTab = tabBar.keyAt(1);
    if (firstTab != null) {
      showTab(firstTab);
    }
    return application;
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

  /** Switches to Research with the ticker in Stock A; used by Watchlist's "Compare" button. */
  private void openInResearch(String ticker) {
    if (pairAnalysisView != null) {
      pairAnalysisView.setFirstTicker(ticker);
      showTab(pairAnalysisView.getViewName());
    }
  }

  /** The number keys open the tab with that number, except while the user is typing. */
  private void bindTabKeys(JComponent root) {
    for (int number = 1; number <= 9; number++) {
      final int tab = number;
      Shortcuts.bindOutsideText(
          root, KeyStroke.getKeyStroke(KeyEvent.VK_0 + tab, 0), "openTab" + tab, () -> {
            final String key = tabBar.keyAt(tab);
            if (key != null) {
              showTab(key);
            }
          });
    }
  }
}
