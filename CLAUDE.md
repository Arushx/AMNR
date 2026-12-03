# CLAUDE.md

CSC207 team project: a Bloomberg-terminal-style Java desktop app for viewing stock data (search, watchlist, pair analysis, historical data, news around peaks and dips, strategy backtesting). `README.md` holds the user stories, use cases, entities and API notes; each layer package has its own `README.md` with layer rules.

## Hard requirements
- **Clean Architecture** — strict layer boundaries (below). Not negotiable.
- **Java Swing** for all UI.
- **SOLID** as far as practical: small interfaces (one kind of data per data access interface), interactors depend on abstractions passed into their constructors, one responsibility per class.
- **Google Java Style**, enforced by Checkstyle 10.26.1 (`checkstyle/google_checks.xml`) during `mvn compile`; warnings fail the build. Test sources are not checked. `PackageName` is suppressed so underscore packages (`use_case`, `data_access`, `interface_adapter`) are allowed.

## Commands
```bash
mvn compile                                           # build + Checkstyle
mvn test                                              # JUnit 5 tests
mvn compile exec:java -Dexec.mainClass=app.Main       # run the app (needs ALPHA_VANTAGE_API_KEY)
```
JDK 11+. `pom.xml` targets Java 11 (`maven.compiler.source`/`target`), a course-template default rather than a hard requirement; while it stays at 11, write code that compiles on Java 11 (no records, switch expressions, text blocks, or post-11 library methods like `List.getFirst()`), since `-source 11` won't catch newer APIs when building on a newer JDK. Dependencies: `org.json`, `okhttp`, JUnit Jupiter. No mocking library.

## Layers and dependency rules
| Package | Layer | May import |
|---|---|---|
| `entity` | Enterprise business rules | only `entity` |
| `use_case/<name>/` | Application business rules | `entity`, shared `use_case` types |
| `interface_adapter/<name>/` | Interface adapters | `use_case`, `entity` — never `view` or `data_access` |
| `view` | Frameworks & drivers (Swing) | `interface_adapter` |
| `data_access` | Frameworks & drivers (API, files) | implements `use_case` interfaces |
| `app` | Main component | everything; `Main` + `AppBuilder` wire it all |

**Entities** are immutable, validate in the constructor (throw `IllegalArgumentException`), and return new objects rather than mutating. Subpackages are fine (e.g. `entity/backtesting/analysis/Pair`).

**Use case package** `use_case/<name>/` contains `XInputBoundary`, `XInputData`, `XInteractor`, `XOutputBoundary`, `XOutputData`, and `XDataAccessInterface` if the data isn't already covered by a shared one. Input/output data are immutable and carry plain values (strings, numbers, lists of them) — entities don't leak out to adapters. Interactors report every outcome through the output boundary (`prepareSuccessView`, `prepareFailView(String)`, …); they never return results or throw to the controller.

**Shared use case types** live at the top of `use_case`: `PriceHistoryDataAccessInterface`, `QuoteDataAccessInterface`, `StockListingDataAccessInterface`, and `StockDataUnavailableException` (user-safe message). Reuse these before adding new interfaces.

**Interface adapters** follow the course notes (CSC207 notes ch. 11), which the team has chosen over the older `State`-based pattern still mentioned in `src/main/java/interface_adapter/README.md`:
- **Controller** — turns raw view input into `XInputData` and calls the input boundary. Takes plain strings; no Swing types, no validation.
- **Presenter** — implements the output boundary, turns output data into ready-to-display strings, writes them into the view model with setters, then calls `firePropertyChanged()`.
- **View model** — a plain storage class: private fields with getters/setters, a `PropertyChangeSupport`, `addPropertyChangeListener(...)`, and `firePropertyChanged()` (fires with a null old value so repeats still notify). **No separate `State` class and no generic base class.** See `interface_adapter/pairanalysis/PairAnalysisViewModel.java`.

**Views** (`view/`) are Swing `JPanel`s that read the view model, listen for its changes, and call the controller. No business logic and no formatting (the presenter formats). Run use cases that hit the network in a `SwingWorker`, and update Swing components on the EDT (`SwingUtilities.invokeLater`).

**`app/AppBuilder`** is the only place that knows concrete classes from every layer. Each use case adds `addXUseCase()` (builds data access → presenter → interactor → controller) and `addXView()`, chained from `Main`.

## Data source: Alpha Vantage
- Key comes from the `ALPHA_VANTAGE_API_KEY` environment variable (or a git-ignored `.env`). **Never commit a key.**
- Free tier: **25 requests/day, 1 request/second**. `AlphaVantageClient` spaces requests 1.1 s apart. Avoid designs that call the API per keystroke or per repaint.
- Endpoints in use: `GLOBAL_QUOTE`, `TIME_SERIES_DAILY` (last ~100 trading days), `LISTING_STATUS` (all US stocks/ETFs, downloaded once and cached in `data/listing_status.csv`, which is git-ignored). Use the cached listing (`StockDirectory`) for symbol/name lookups instead of the API.
- Data access objects translate provider errors (`AlphaVantageException`) into `StockDataUnavailableException` so use cases never see provider types.

## Testing
- JUnit 5, mirroring the main package structure under `src/test/java`.
- **Tests never call the live API.** Use saved responses in `src/test/resources/alphavantage/` for parser/DAO tests, and hand-written fakes (in-memory data access, recording presenter) for interactor and presenter tests — see `use_case/pairanalysis/PairAnalysisInteractorTest.java`.
- Add or update tests for every entity, interactor and presenter change.

## Team rules for AI-generated code (TeamContract.md)
- Only commit AI-generated code the committer can explain: how each class fits into Clean Architecture and what it does. Explain the structure of what you write.
- Commit in reasonable, functional chunks — not one giant PR.
- Work on a feature branch and open a PR to `main`; `mvn compile` (Checkstyle) must be clean before a PR.
