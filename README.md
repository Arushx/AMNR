# AMNR: Stock Terminal
**A desktop stock terminal: search any US stock by ticker, name or plain English, track it, get alerts, see why it moved, and test trading rules on its history.**

![Searching IBM: latest price, today's change and a one-month chart with its peak and dip](images/screenshots/search_ticker.png)

## Team Information
### Team Members
- Arush Gupta
- Matteo Grassia
- Reuben Kurian Mathew
- Andrew Tu

---
## Project Description
### Domain
Stock research for retail investors. AMNR puts the everyday questions in one window:

- **Find it:** type a ticker (`IBM`), a company name (`apple`) or a description (`biggest banks`).
- **See it:** the latest price, today's change, and a chart from 1 day to 100 days, with the peak and dip marked.
- **Keep it:** log in and save stocks to your own watchlist.
- **Watch it:** set a price alert and replay the price history to see when it would have hit.
- **Explain it:** see how much a stock moved and the news that likely caused it, with each article's sentiment.
- **Compare it:** check whether two stocks move together, and how risky one has been.
- **Test it:** backtest trading strategies (trend following, pair trading, after-hours, random) against simply buying and holding.

It runs on live market data from Alpha Vantage and Finnhub, and on AI models that run on your own computer, with no extra keys.

---
## User Stories
| # | User story | Lead |
|---|---|---|
| 1 | As an investor who only knows a company's name, I want to see its stock's recent prices so that I can decide if it's worth a closer look. | Arush Gupta |
| 2 | As a retail investor, I want to add and remove stocks from a saved watchlist so that I can monitor them without searching for them each time. | Andrew Tu |
| 3 | As a retail investor, I want to compare two stocks' price histories so that I can see whether they move together. | Matteo Grassia |
| 4 | As a retail investor, I want to relate a stock's peaks and dips to the news at that time so that I can find out why its price moved. | Reuben Kurian Mathew |
| 5 | As a retail investor, I want to test trading strategies on a stock's past prices so that I can see whether they would have beaten buying and holding. | Matteo Grassia |
| 6 | As a retail investor, I want to be alerted when a stock reaches my target price so that I can act when it hits the range I want. | Andrew Tu |
| 7 | As a new investor, I want to find stocks by describing them, like "biggest banks", so that I can discover companies I don't know by name. | Arush Gupta |
| 8 | As a retail investor, I want to see how risky a stock has been so that I can decide whether its ups and downs suit me. | Reuben Kurian Mathew |

---
## Use Cases
### Use Case 1: Search Stock
- **Actor:** an investor (User Story 1).
- **Precondition:** the app is open.
- **Trigger:** the investor searches for a ticker or a company name.
- **Success outcome:** the stock's latest price and a chart of its recent prices are shown.
- **Main scenario:**
  1. The investor enters a ticker, such as `IBM`.
  2. The app shows the stock's latest price, today's change, and a one-month price chart.
  3. The investor picks a different time range.
  4. The app updates the chart for that range.
- **Extensions:**
  - 1a. The investor enters a company name, such as "apple": the app lists the matching companies, and the investor picks one. Continue at step 2.
  - 1b. Nothing matches the name: the app looks for related stocks instead (Use Case 7).
  - 2a. The prices can't be fetched: the app says why, and nothing else changes.

### Use Case 2: Manage Watchlist
- **Actor:** a logged-in investor (User Story 2).
- **Trigger:** the investor adds or removes the stock they are viewing.
- **Main scenario:** the investor presses **Add to watchlist**; the stock is saved to their account and listed in the sidebar, including the next time they log in.
- **Extensions:** the stock is already saved: the button removes it instead.

### Use Case 3: Pair Analysis
- **Actor:** an investor (User Story 3).
- **Trigger:** the investor enters two stocks in the Research tab.
- **Main scenario:** the app shows the correlation of their daily returns, both prices rescaled to start at 100, and the spread between them.
- **Extensions:** a field isn't a ticker: the app suggests stocks by company name or description, and spends no API request on the typo.

### Use Case 4: Explain Movement
- **Actor:** an investor viewing a stock (User Story 4).
- **Trigger:** the investor clicks **Explain this move**.
- **Main scenario:** the app measures how much the stock moved, finds the company's news from that time, labels each article positive, negative or neutral, and writes a short summary citing the articles that best explain the move.
- **Extensions:** the news can't be loaded: the price move is still shown, with the reason.

### Use Case 5: Backtest a Strategy
- **Actor:** an investor (User Story 5).
- **Trigger:** the investor picks a strategy and a stock in the Strategies tab and runs it.
- **Main scenario:** the app replays the stock's recent prices one share at a time and shows the strategy's return, number of trades and win rate next to buying and holding.
- **Extensions:** a ticker is unknown: the app suggests stocks instead, before fetching any prices.

### Use Case 6: Price Alert
- **Actor:** an investor viewing a stock (User Story 6).
- **Trigger:** the investor sets a price the stock should rise to or fall to.
- **Main scenario:** the app replays the stock's price history day by day and alerts the investor on the day the price reaches the target.
- **Extensions:** the investor pauses, resumes or sets a new target at any time.

### Use Case 7: Semantic Search
- **Actor:** an investor (User Story 7).
- **Precondition:** the app is open.
- **Trigger:** the investor searches with a description that isn't a ticker or company name.
- **Success outcome:** a ranked list of matching stocks is shown.
- **Main scenario:**
  1. The investor enters a description, such as "biggest banks".
  2. The app lists the five stocks that match best. A word like "biggest" lists the largest companies first.
  3. The investor picks one and sees its prices (Use Case 1).
- **Extensions:**
  - 2a. Nothing is related: the app says that no stocks match.
  - 2b. The search model can't run on this computer: the app matches the description by keywords instead.

### Use Case 8: Risk Report
- **Actor:** an investor (User Story 8).
- **Trigger:** the investor enters a stock in the Research tab's Risk view.
- **Main scenario:** the app shows the stock's annualized volatility with a plain-language level, its maximum and current drawdown, days underwater, and its 95% Value at Risk.
- **Extensions:** the ticker is unknown: the app says so, and spends no API request.

---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Cases |
|---|---|
| Arush Gupta | 1 Search Stock, 7 Semantic Search |
| Andrew Tu | 2 Manage Watchlist, 6 Price Alert |
| Matteo Grassia | 3 Pair Analysis, 5 Backtest a Strategy |
| Reuben Kurian Mathew | 4 Explain Movement, 8 Risk Report |

---
## Entities
All in `src/main/java/entity`. They hold the core data and rules, and depend on nothing else in the program.

| Area | Entities |
|---|---|
| Prices | `PricePoint` (one day: open, high, low, close, volume) · `PriceHistory` (a stock's days, oldest first) · `Quote` (latest price and change) · `PriceMovement` (how far a stock moved over a period) · `DailyReturn` (one day's % change) |
| Stocks | `StockListing` (ticker, name, exchange) · `StockDirectory` (every stock, searchable by ticker or name) · `StockProfile` (sector, industry, size, description) · `MarketCapClass` (company size band) |
| Accounts | `User` (username and password) · `Watchlist` (a user's saved tickers, in order) |
| Alerts | `PriceTarget` (a price and which way to reach it) · `AlertCondition` · `TargetHit` (the day the target was crossed) · `HitType` |
| News | `NewsArticle` (one article about one or more companies) · `Sentiment` (positive, negative, neutral) · `Direction` (up, down, flat) |
| Risk | `RiskMetrics` (volatility, drawdowns, streaks, Value at Risk) · `VolatilityLevel` (low, moderate, high) |
| Backtesting | `TradingStrategy` and its rules `MomentumStrategy`, `PairTradingStrategy`, `AfterHoursStrategy`, `RandomStrategy` (three share the `CloseSignalStrategy` template) · `Trade` (one buy and sell) · `BacktestResult` (return, win rate, buy-and-hold) · `Pair` (two stocks' correlation and spread) |

---
## API Usage
**API Name:** Alpha Vantage (stock market data)

**Documentation:** https://www.alphavantage.co/documentation/

**How it is used in the program:**
- `GLOBAL_QUOTE`: the latest price and today's change for a stock.
- `TIME_SERIES_DAILY`: the last 100 trading days of prices, for the charts, pair analysis, risk report, price alerts and backtests.
- `LISTING_STATUS`: every US stock and ETF (ticker, name, exchange), downloaded once and saved to `data/listing_status.csv`, so company-name searches cost no requests.

**Limits:** the free key allows 25 requests a day. Prices are cached, so changing a chart's range or reusing a stock in another tab costs no extra requests, and the client waits 1.1 s between requests.

**API Name:** Finnhub (company news, for Use Case 4)

**Documentation:** https://finnhub.io/docs/api/company-news

**How it is used in the program:** `company-news` returns the news about one company over a date range (headline, summary, source, link, time). Long ranges are fetched 30 days at a time, and results are cached on disk.

**Limits:** the free tier gives 1 year of news and about 60 requests a minute.

### Setup
Put your keys in environment variables, never in the code:
- `ALPHA_VANTAGE_API_KEY` from https://www.alphavantage.co/support/#api-key
- `FINNHUB_API_KEY` from https://finnhub.io/register

In IntelliJ: *Run* → *Edit Configurations* → *Environment variables*. A local `.env` file also works and is git-ignored. Tests use saved responses (`src/test/resources/`), so they need no keys.

### Models and data that run locally (no key)
| What | Used for | Details |
|---|---|---|
| [all-MiniLM-L6-v2](https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2) (Apache 2.0) | Use Case 7 | Turns each company profile and each search into 384 numbers that capture its meaning. Downloaded once (23 MB) and checked by SHA-256. The first search builds an index of 5,875 profiles (about 16 s, saved to `data/profile_vectors.bin`); each search after that takes about 0.1 s. Falls back to keywords if the model can't run. |
| [FinanceDatabase](https://github.com/JerBouma/FinanceDatabase) (MIT) | Use Case 7 | `src/main/resources/stock_profiles.csv`: 5,875 active US stocks with sector, industry, size and a short description. |
| [FinBERT](https://huggingface.co/ProsusAI/finbert) (CC BY-NC-SA 4.0) | Use Case 4 | Labels each news article positive, negative or neutral. Downloaded once (111 MB) to `~/.amnr/models/`; if it can't be downloaded, the dictionary below is used instead. |
| [Loughran-McDonald Master Dictionary](https://sraf.nd.edu/loughranmcdonald-master-dictionary/) | Use Case 4 | A financial word list used to score sentiment without the model. |

All models run with Microsoft's ONNX Runtime on Windows, macOS and Linux.

---
## Screenshots
| Search by company name | Search by description (Use Case 7) |
|---|---|
| ![Typing "apple" lists the matching companies](images/screenshots/search_company_name.png) | ![Typing "biggest banks" lists BAC, RY, HSBC, JPM and TD](images/screenshots/semantic_search.png) |

---
## Design Diagrams
Diagrams are written in PlantUML in `plantuml/`, with rendered images in `plantuml/images/`.

### UML Class Diagram
- Use Case 1, Search Stock: [`use_case_1_class_diagram.svg`](plantuml/images/use_case_1_class_diagram.svg) ([source](plantuml/use_case_1_class_diagram.puml))
- Use Case 7, Semantic Search: [`use_case_7_class_diagram.svg`](plantuml/images/use_case_7_class_diagram.svg) ([source](plantuml/use_case_7_class_diagram.puml))

### Sequence Diagrams
- Use Case 1, Search Stock: [`use_case_1_sequence_diagram.svg`](plantuml/images/use_case_1_sequence_diagram.svg) ([source](plantuml/use_case_1_sequence_diagram.puml))
- Use Case 7, Semantic Search: [`use_case_7_sequence_diagram.svg`](plantuml/images/use_case_7_sequence_diagram.svg) ([source](plantuml/use_case_7_sequence_diagram.puml))

---
## How to Run
Requires JDK 11+ and Maven.

1. Clone the repo and open it in IntelliJ as a Maven project.
2. Set the API keys (see [Setup](#setup)).
3. Run `app.Main`, or `mvn compile exec:java -Dexec.mainClass=app.Main`.
4. The app opens on a login screen; choose *Create account* the first time.

Accounts and watchlists are saved in `data/amnr.db` (created on first run, git-ignored), so each person has their own. Delete it to start over.

To run the tests: `mvn test`.

---
## Notes
- **Clean Architecture:** each use case has its own sub-package in every layer:

  | Package | Layer | Contains |
  |---|---|---|
  | `entity` | Enterprise Business Rules | Core data and rules |
  | `use_case/<name>` | Application Business Rules | Interactor, boundaries, input and output data, data access interfaces |
  | `interface_adapter/<name>` | Interface Adapters | Controller, presenter, view model, state |
  | `view` | Frameworks & Drivers | Swing views |
  | `data_access` | Frameworks & Drivers | API clients, caches, files and SQLite |
  | `app` | Main | `Main` and `AppBuilder`, which wire everything together |

- **Code style:** `mvn compile` runs CheckStyle (Google Java Style) and fails on any violation. To see the same warnings in IntelliJ, install CheckStyle-IDEA, add `checkstyle/google_checks.xml`, and set the version to 10.26.1.
- **Tests:** about 670 JUnit tests: unit tests with fakes, integration tests against real SQLite files, and one opt-in live test (`RUN_LIVE_TESTS=true`) that calls the real APIs.
- **Workflow:** every change goes through a reviewed pull request.
