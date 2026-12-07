# AMNR: Stock Terminal
**A desktop stock terminal: search any US stock by ticker, name or plain English, track it, get alerts, see why it moved, and test trading rules on its history.**

![Searching IBM: latest price, today's change and a one-month chart with its peak and dip](images/screenshots/uc1_search_ticker.png)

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
| 2 | As a retail investor, I want to add and remove stocks from a saved watchlist so I can monitor them without searching for them each time. | Andrew Tu |
| 3 | As a retail investor, I want to determine if two stocks trade in pairs so that I can better inform my strategies. | Matteo Grassia |
| 4 | As a retail investor, I want to relate each stock’s performance to a popular news event so that I can find out why that company’s stock price fluctuated. | Reuben Kurian Mathew |
| 5 | As a retail investor, I want to test strategies against historical stock data so I can forecast future performance. | Matteo Grassia |
| 6 | As a retail investor, I want to get the notification for the stock price and trend, so that I can act when the price hits my desired range. | Andrew Tu |
| 7 | As a new investor, I want to find stocks by describing them, like "biggest banks", so that I can discover companies I don't know by name. | Arush Gupta |
| 8 | As a retail investor, I want to see how volatile and risky a stock has been recently, so I can judge whether it fits how much risk I'm willing to take. | Reuben Kurian Mathew |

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

### Use Case 2: Watchlist
- **Actor:** a retail investor (User Story 2).
- **Precondition:** the investor is logged in.
- **Trigger:** the investor presses ★ ADD TO WATCHLIST or ☆ REMOVE FROM WATCHLIST on a stock.
- **Success outcome:** the stock is saved to (or removed from) the investor's watchlist, and the list is still there after logging in again.
- **Main scenario:**
  1. The investor logs in. The app loads their saved watchlist.
  2. The investor searches for a stock, such as `IBM` (Use Case 1).
  3. IBM is not saved yet, so the app shows ★ ADD TO WATCHLIST.
  4. The investor presses it. The app saves IBM, lists it under My watchlist and shows "Added IBM".
  5. The next time they log in, IBM is still in the list.
- **Extensions:**
  - 1a. Not logged in: the app says "You must be logged in to use the watchlist".
  - 3a. IBM is already saved: the button reads ☆ REMOVE FROM WATCHLIST; pressing it removes IBM.
  - 4a. The ticker is not valid: the app shows "Invalid ticker" and saves nothing.
  - 4b. The database can't be reached: the app shows the error, and the list doesn't change.

### Use Case 3: Pair Analysis
- **Actor:** a retail investor (User Story 3).
- **Precondition:** the app is open on the Research tab’s Pair analysis subtab.
- **Trigger:** The investor enters two stocks and clicks Analyze Pair.
- **Success outcome:** the app shows the correlation between the stocks daily returns, how many trading days it is based on, and tree charts; normalized prizes, z-score, and scatter of their daily returns.
- **Main scenario:**
  1. The investor enters two symbols, such as ‘KO’ and ‘PEP’, and clicks Analyze Pair.
  2. The app shows both company names, the return correlation, and the three charts.
  3. The investor reads the carts to judge wheterh the pair moves together.
- **Extensions:**
  - 1a.  The investor came from Search Stock with “Compare in Research”. Stock A is already filled in.
  - 1b. A field holds a company name instead of a ticker: the app marks that field and lists matching stocks to pick from.
  - 1c.  Both fields are empty, or the same stock is entered twice: the app asks for two different stocks.
  - 2a. The prices can’t be fetched, or the stocks share fewer than three trading days: the app presents the error and shows no result.


### Use Case 4: Semantic Analysis (Explain Movement)
- **Actor:** A retail investor (User Story 4).
- **Precondition:** They've searched a stock on the Watchlist tab, so its chart is showing, and they've picked a range such as 1M
- **Trigger:** They click EXPLAIN THIS MOVE in the “Why did it move?” box
- **Success outcome:** They see how much the stock moved, a one-paragraph summary of the news that likely caused it, and the top 3 clickable sources, each labelled Positive, Negative, or Neutral
- **Main scenario:**
    1. The app checks the ticker against the list of known stocks and gets the company's name
    2. It gets the daily prices from Alpha Vantage and measures the move: % change and direction
    3. It gets the company's news from Finnhub, from 2 days before the range starts to the end
    4. It keeps only articles about the company and labels each one's sentiment with FinBERT
    5. It scores the articles
    6. It writes the summary with numbered sources and shows the top 3 with clickable links
- **Extensions:**
  - 3a. If news can't be loaded, the price move still shows, but with "News unavailable: ..."
  - 4a. If FinBERT can't load, the Loughran-McDonald Dictionary is used instead, and the result says which method was used
  - 4b. If no articles about the company were found, then this will be the output: "No news about this company was found for this period"

### Use Case 5: Backtesting Strategies
- **Actor:** a retail investor (User Story 5).
- **Precondition:** the app is open on the strategies tab.
- **Trigger:** The investor picks a strategy, enters the stock symbol(s), and presses RUN BACKTEST.
- **Success outcome:** The app shows how the strategy would have done on the stocks' past daily price histories: the period tested and number of trades, and the win rate.
- **Main scenario:**
    1. The investor picks a strategy, such as Pair trading. The app shows what it does and one symbol filled per stock it needs.
    2. The investor enters the symbols, such as ‘KO’ and ‘PEP’, and clicks Run Backtest.
    3. The app shows the strategy’s results.
- **Extensions:**
  - 2a. A field holds a company name or description instead of a symbol: the app marks that field and lists matching stocks to pick from.
  - 2b. A field is empty, or the same stock is entered twice: the app says what’s missing.
  - 3a. The prices can’t be fetched, or there isn’t enough shared price history: the app gives an explanation and shows no result.


### Use Case 6: Price Alert
- **Actor:** a retail investor (User Story 6).
- **Precondition:** a stock is on screen (found with Use Case 1).
- **Trigger:** the investor enters a target price, picks ▲ RISES TO or ▼ FALLS TO and presses SET ALERT.
- **Success outcome:** the app shows TARGET HIT on the first day the price reaches the target, and pauses the replay.
- **Main scenario:**
  1. The investor searches for a stock, such as `IBM` (Use Case 1).
  2. They enter a target price ($243) and choose ▲ RISES TO or ▼ FALLS TO.
  3. They press SET ALERT ON IBM. The app replays the daily prices, one day at a time.
  4. When the price reaches the target, the app shows TARGET HIT: "IBM rose to your target of $243.00 on Sep 11, 2026." and pauses.
  5. The investor can RESUME, set a NEW TARGET or go BACK.
- **Extensions:**
  - 1a. No stock shown: the app says "Search for a stock first."
  - 2a. The target is empty, zero or negative: "Enter a positive target price."
  - 2b. No direction picked: "Choose whether the price should rise or fall to it."
  - 3a. Under 2 days of prices: "Not enough price history to replay IBM."
  - 4a. The price never reaches the target: the replay ends with "Replay finished."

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
- **Actor:** A retail investor (User Story 8).
- **Precondition:** The app is open on the Research tab with the Risk subtab selected
- **Trigger:** They type a ticker and click ANALYZE RISK (or press Enter)
- **Success outcome:** They see the volatility level, 8 risk metric tiles, and 2 charts (daily close and drawdown from peak)
- **Main scenario:**
  1. The app checks the ticker against the list of known stocks
  2. It gets the last 100 trading days of prices, reusing any the app already cached
  3. _RiskMetrics_ computes everything from the daily closes
  4. The presenter formats it and the view fills the tiles and charts
- **Extensions:**
  - 1a. If there’s a blank ticker, output: "Enter a ticker symbol"
  - 1b. If there’s an unknown ticker, output: "No stock has that ticker"
  - 2a. If there’s an API error or rate limit error, then the error is shown on the status line

---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Cases |
|---|---|
| Arush Gupta | Use Cases 1, 7 |
| Andrew Tu | Use Cases 2, 6 |
| Matteo Grassia | Use Cases 3, 5 |
| Reuben Kurian Mathew | Use Cases 4, 8 |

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
| Backtesting / Analysis | `TradingStrategy` and its rules `MomentumStrategy`, `PairTradingStrategy`, `AfterHoursStrategy`, `RandomStrategy` (three share the `CloseSignalStrategy` template) · `Trade` (one buy and sell) · `BacktestResult` (return, win rate, buy-and-hold) · `Pair` (two stocks' correlation and spread) |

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
Real screenshots of the current app, one per use case.

| Use Case 1: Search Stock | Use Case 2: Watchlist |
|---|---|
| ![IBM's latest price and one-month chart](images/screenshots/uc1_search_ticker.png) | ![IBM saved to the watchlist in the sidebar](images/screenshots/uc2_watchlist.png) |
| **Use Case 3: Pair Analysis** | **Use Case 4: Explain Movement** |
| ![KO and PEP: return correlation, normalized prices, spread z-score and daily returns](images/screenshots/uc3_pair_analysis.png) | ![IBM rose 6.4%, with a summary citing the news and FinBERT sentiment](images/screenshots/uc4_explain_movement.png) |
| **Use Case 5: Backtest a Strategy** | **Use Case 6: Price Alert** |
| ![Trend following on IBM: total return, versus buy and hold, trades and win rate](images/screenshots/uc5_backtest.png) | ![An alert when IBM falls to , replaying day by day](images/screenshots/uc6_price_alert.png) |
| **Use Case 7: Semantic Search** | **Use Case 8: Risk Report** |
| ![Typing "biggest banks" lists BAC, RY, HSBC, JPM and TD](images/screenshots/uc7_semantic_search.png) | ![IBM's volatility level, drawdowns, Value at Risk and charts](images/screenshots/uc8_risk_report.png) |

Searching by company name: typing "apple" lists the matching companies.

![Typing "apple" lists the matching companies](images/screenshots/search_company_name.png)

---
## Design Diagrams
Diagrams are written in PlantUML in `plantuml/`, with rendered images in `plantuml/images/`.

### UML Class Diagram
- Use Case 1, Search Stock: [`use_case_1_class_diagram.svg`](plantuml/images/use_case_1_class_diagram.svg) ([source](plantuml/use_case_1_class_diagram.puml))
- Use Case 2, Watchlist: [`use_case_2_class_diagram.svg`](plantuml/images/use_case_2_class_diagram.svg) ([source](plantuml/use_case_2_class_diagram.puml))
- Use Case 3, Pair Analysis [`use_case_3_class_diagram`](plantuml/images/use_case_3_class_diagram.svg) ([source](plantuml/use_case_3_class_diagram.puml))
- Use Case 4, Semantic Analysis: [`use_case_4_class_diagram.svg`](plantuml/images/use_case_4_class_diagram.svg) ([source](plantuml/use_case_4_class_diagram.puml))
- Use Case 5, Strategies [`use_case_5_class_diagram.svg`](plantuml/images/use_case_5_class_diagram.svg) ([source](plantuml/use_case_5_class_diagram.puml))
- Use Case 6, Price Alert: [`use_case_6_class_diagram.svg`](plantuml/images/use_case_6_class_diagram.svg) ([source](plantuml/use_case_6_class_diagram.puml))
- Use Case 7, Semantic Search: [`use_case_7_class_diagram.svg`](plantuml/images/use_case_7_class_diagram.svg) ([source](plantuml/use_case_7_class_diagram.puml))
- Use Case 8, Search Stock: [`use_case_8_class_diagram.svg`](plantuml/images/use_case_8_class_diagram.svg) ([source](plantuml/use_case_8_class_diagram.puml))


### Sequence Diagrams
- Use Case 1, Search Stock: [`use_case_1_sequence_diagram.svg`](plantuml/images/use_case_1_sequence_diagram.svg) ([source](plantuml/use_case_1_sequence_diagram.puml))
- Use Case 2, Watchlist: [`use_case_2_sequence_diagram.svg`](plantuml/images/use_case_2_sequence_diagram.svg) ([source](plantuml/use_case_2_sequence_diagram.puml))
- Use Case 3, Pair Analysis: [`use_case_3_sequence_diagram.svg`](plantuml/images/use_case_3_sequence_diagram.svg) ([source](plantuml/use_case_3_sequence_diagram.puml))
- Use Case 4, Semantic Analysis: [`use_case_4_sequence_diagram.svg`](plantuml/images/use_case_4_sequence_diagram.svg) ([source](plantuml/use_case_4_sequence_diagram.puml))
- Use Case 5, Strategies: [`use_case_5_sequence_diagram.png`](plantuml/images/use_case_5_sequence_diagram.png) ([source](plantuml/use_case_5_sequence_diagram.puml))
- Use Case 6, Price Alert: [`use_case_6_sequence_diagram.svg`](plantuml/images/use_case_6_sequence_diagram.svg) ([source](plantuml/use_case_6_sequence_diagram.puml))
- Use Case 7, Semantic Search: [`use_case_7_sequence_diagram.svg`](plantuml/images/use_case_7_sequence_diagram.svg) ([source](plantuml/use_case_7_sequence_diagram.puml))
- Use Case 8, Search Stock: [`use_case_8_sequence_diagram.svg`](plantuml/images/use_case_8_sequence_diagram.svg) ([source](plantuml/use_case_8_sequence_diagram.puml))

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
