# AMNR: Stock Terminal
## Team Information
### Team Members
- Arush Gupta
- Matteo Grassia
- Reuben Kurian Mathew
- Andrew Tu

---
## Project Description
### Domain
Our project aims to provide a finance terminal experience that gives users a comprehensive view of stock market data. Users will be able to search for stocks, create saved watchlists, and explore historical prices through interactive graphs with customizable date ranges. They will also be able to compare multiple stocks, analyze correlations, and view news events alongside significant price movements to help contextualize market activity.

We also aim to provide a backtesting system that allows users to evaluate quantitative trading strategies suite, such as pairs trading and moving-average crossover strategies, using historical stock data. Users will be able to configure strategy parameters, select a testing period and initial investment, and evaluate simulated performance through portfolio value graphs, trade histories, and metrics such as total return and maximum drawdown. 
By saving strategies and comparing their results against a buy-and-hold benchmark, users can explore how different approaches would have performed under past market conditions.

---
## User Stories
### User Story 1
As a part-time investor who only knows a company's name, I want to find its stock and see how its price moved over a time range I choose, so that I can decide whether it's worth a closer look.
### User Story 2
As a retail investor, I want to add and remove stocks from a saved watchlist so I can monitor them without searching for them each time.
### User Story 3
As a retail investor, I want to determine if two stocks trade in pairs.
### User Story 4
As a retail investor, I want to search for historical stock data so I can forecast future performance.
### User Story 5
As a retail investor, I want to relate the peaks and dips of each stock to a popular news event that occurred at that moment so that I can find out why the stock price fluctuated.
### User Story 6
As a retail investor, I want to get the notification for the stock price and trend, so that I can act when the price hit my desired range.
### User Story 7
As a new investor who doesn't know many company names, I want to describe the kind of company I'm looking for, like "biggest banks", so that I can discover stocks that fit my idea.

---
## Use Cases
### Use Case 1: Search Stock
- **Actor:** an investor (User Story 1).
- **Precondition:** the app is open on the Watchlist tab.
- **Trigger:** the user types a ticker or a company name in the search box and presses Enter.
- **Success outcome:** the stock's latest price, its change for the day, and a chart of its price over the chosen time range are shown.
- **Main scenario:**
  1. The user types a ticker, such as `IBM`, and presses Enter.
  2. The app finds the ticker in its list of every US stock.
  3. The app gets the stock's latest price and its recent daily prices.
  4. The app shows the price, the day's change, and a one-month chart with the change, high and low for that month.
  5. The user picks another time range (1 day, 1 week, 3 months or 100 days), and the chart and numbers update without asking the API again.
- **Extensions:**
  - 1a. The user types a company name, such as `apple`: the five best matching companies are listed, and picking one shows that stock.
  - 1b. No ticker or company name matches: the app looks for related stocks by meaning instead (Use Case 7).
  - 1c. The search box is empty: the app asks the user to enter a ticker or company name.
  - 2a. A ticker that isn't in the list but looks like one (such as `SHOP.TO`) is still tried.
  - 3a. The prices can't be fetched (for example, the daily API limit was reached or there is no internet): the app shows the reason.
### Use Case 2
Save stocks to a watchlist for easy reference/monitoring
### Use Case 3
Compare historical data for two stocks and calculate correlations between the stocks' daily returns.
### Use Case 4
Tell the user of popular news events that occurred at the moment a specific stock peaked or dipped.
### Use Case 5
Test trading strategies on stocks of your choosing.
### Use Case 6
User alert for stock price 
### Use Case 7: Semantic Search
- **Actor:** an investor (User Story 7).
- **Precondition:** the app is open. The search model and the company index are on the computer, or can be downloaded once.
- **Trigger:** the user types a description that isn't a ticker or a company name, such as "biggest banks", and presses Enter.
- **Success outcome:** a ranked list of stocks matching the description is shown to pick from.
- **Main scenario:**
  1. The user types "biggest banks" and presses Enter.
  2. No ticker or company name matches, so the app compares the description with what each of 5,875 US companies does.
  3. Ranking words such as "biggest" sort the matches by company size.
  4. The best five matches are listed (for "biggest banks": BAC, RY, HSBC, JPM, TD).
  5. The user picks one and sees its price and chart (Use Case 1).
- **Extensions:**
  - 2a. The search model can't run on this computer: the app matches the description by keywords instead.
  - 2b. First search ever: the app builds its company index once (about 16 seconds) and saves it, so later searches take about a tenth of a second.
  - 4a. Nothing is related: the app says that no stocks match.
  - The same search works in the Research (Pair Analysis) and Strategies (Backtest) fields.
### Use Case 8
N/A



---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Case |
|-------------|--------------|
| Arush Gupta | Use Case 1,7|
| Matteo Grassia| Use Case 3,5|
| Reuben Mathew | Use Case 4,8|
| Andrew Tu | Use Case 2, 6|

---
## Entities
### PricePoint
One trading day of a stock's prices.
- **Fields:** `date`, `open`, `high`, `low`, `close`, `volume`
- **Rules:** prices are positive, the low is not above the high, volume is not negative

### PriceHistory
A stock's daily prices, always ordered from oldest to newest.
- **Fields:** `symbol`, `points` (list of `PricePoint`)
- **Methods:** `between(start, end)`, `getLatest()`, `getHighestClose()` (peak), `getLowestClose()` (dip)
- **Rules:** the symbol is not blank; no two days share a date

### Quote
The latest price of a stock and how much it moved since the previous close.
- **Fields:** `symbol`, `price`, `change`, `changePercent`, `latestTradingDay`

### User
An account that can log in and own a watchlist. Stored in the `users` table of the local SQLite database.
- **Fields:** `username`, `password`
- **Rules:** neither is blank; the username has no spaces and is unique ignoring case

### Watchlist
The ticker symbols one user has saved, in the order they were added. Stored in the `watchlist` table of the local SQLite database.
- **Fields:** `username`, `symbols` (list of ticker symbols)
- **Methods:** `contains(symbol)`, `withSymbol(symbol)`, `withoutSymbol(symbol)` (both return a new watchlist)
- **Rules:** symbols are stored trimmed and uppercase (1–5 letters, optionally a class letter such as `BRK.B`); no symbol appears twice

---
## API Usage
**API Name:** Alpha Vantage (stock market data)

**Documentation:** https://www.alphavantage.co/documentation/

**How it is used in the program:**
- `GLOBAL_QUOTE`: the latest price and daily change for a stock (search and watchlist).
- `TIME_SERIES_DAILY`: the last 100 trading days of prices for a stock (historical charts, pair comparison, peaks and dips).
- `LISTING_STATUS`: the list of every US stock and ETF (ticker, company name, exchange), downloaded once and saved to `data/listing_status.csv` so company-name searches ("apple" → AAPL) cost no API requests. Successfully called.
- Planned: `NEWS_SENTIMENT` for news around price peaks and dips (to be confirmed, as it may require a paid key).

**Called successfully?** Yes: `GLOBAL_QUOTE`, `TIME_SERIES_DAILY` and `LISTING_STATUS` all work with our own key (real responses are saved in `src/test/resources/alphavantage/` and used by our tests).

**Limits:** the free key allows 25 requests per day and 1 request per second. The client spaces requests at least 1.1 seconds apart, and tests use saved responses instead of the live API.

**Setup:** set your key in the environment variable `ALPHA_VANTAGE_API_KEY` (for example in IntelliJ: *Run* → *Edit Configurations* → *Environment variables*). Never commit a key.

**API Name:** Finnhub (company news, for Use Case 4)

**Documentation:** https://finnhub.io/docs/api/company-news

**How it is used in the program:**
- `company-news`: news articles about one company in a date range (headline, summary, source, link, publish time, related tickers). Used to explain why a stock rose or fell.

**Called successfully?** Not yet with a real key. The parser is tested against a made-up response in Finnhub's documented format (`src/test/resources/finnhub/`).

**Limits:** the free tier gives 1 year of news history and about 60 requests per minute. One request returns a limited number of articles, so long date ranges are fetched 30 days at a time.

**Setup:**
1. Sign up for a free account at https://finnhub.io/register. Your API key is shown on the dashboard.
2. Put it in the environment variable `FINNHUB_API_KEY`, the same way as the Alpha Vantage key. For example, in IntelliJ go to *Run* → *Edit Configurations* → *Environment variables* and add `FINNHUB_API_KEY=your_key`. Do this for the `Main` configuration and for any test configuration where you want the live test to run.
3. Optional check: `mvn test` runs `FinnhubClientTest.fetchesRealCompanyNews` (1 request) when the variable is set.

The key is sent in the `X-Finnhub-Token` header, not in the URL. Never commit it.

**Sentiment word list (Use Case 4, no API):** `src/main/resources/sentiment/Loughran-McDonald_MasterDictionary_1993-2025.csv` is the Loughran-McDonald Master Dictionary from the [Notre Dame Software Repository for Accounting and Finance](https://sraf.nd.edu/loughranmcdonald-master-dictionary/). It is free for academic use; see their page for the terms. A word counts as positive or negative when its `Positive` or `Negative` column holds a positive year (the year it was added); a negative year such as `-2020` means it was removed, and those words are ignored.

**Sentiment model (Use Case 4, optional, no API key):** [FinBERT](https://huggingface.co/ProsusAI/finbert) by ProsusAI (Araci, 2019, arXiv:1908.10063), a BERT model trained on financial news, labels each article positive, negative or neutral. It catches headline words the dictionary misses ("plunge", "surge", "lawsuit").
- **Files:** from the ONNX copy at [Xenova/finbert](https://huggingface.co/Xenova/finbert), pinned to commit `8f269ab`. `vocab.txt` and `config.json` are small and bundled in `src/main/resources/finbert/`. The model, `onnx/model_quantized.onnx` (111 MB), is too big for GitHub (100 MB limit), so it is downloaded instead.
- **First run:** the model is downloaded once to `~/.amnr/models/finbert-8f269ab/` (on Windows, `C:\Users\<you>\.amnr\...`) and checked against a fixed SHA-256 checksum. If the download fails (e.g. no internet), the app uses the dictionary instead.
- **Speed (measured on a cloud CPU):** about 1 s to load the model, then about 0.8 s for 64 articles.
- **Runs locally** with Microsoft's ONNX Runtime (`com.microsoft.onnxruntime:onnxruntime`, which includes Windows, macOS and Linux support). There is no Hugging Face account or key.
- **License:** FinBERT is CC BY-NC-SA 4.0, so non-commercial use only, with credit to ProsusAI.
- **Testing with the real model:** tests never download anything unless you ask them to. Either:
  - put `FINBERT_DOWNLOAD=true` in your `.env`: `LocalFinbertSentimentClassifierTest.matchesPythonOnRealHeadlines` downloads the model the same way the app will, then checks the Java results against Python's. After the first run it reuses the file. It saves to `FINBERT_MODEL_DIR` if you set it (e.g. `FINBERT_MODEL_DIR=D:/models/finbert`, with forward slashes), otherwise to `~/.amnr/models/finbert-8f269ab/`; or
  - download `onnx/model_quantized.onnx` yourself into a folder (keep the name `model_quantized.onnx`) and set `FINBERT_MODEL_DIR` to that folder; the same test then runs without downloading.

  See `src/test/resources/finbert/README.md` for where the expected answers come from.
### Stock profiles dataset (Use Case 7)
`src/main/resources/stock_profiles.csv` lists 5,875 active US stocks (NYSE, NASDAQ, NYSE American) with `symbol, name, sector, industry, market_cap, description`. Semantic search ("best selling oil stocks") embeds these profiles, so it needs no Alpha Vantage requests to know what each company does.

- **Source:** [FinanceDatabase](https://github.com/JerBouma/FinanceDatabase) by Jeroen Bouma, MIT License (see `src/main/resources/stock_profiles_LICENSE.txt`).
- **Changes:** kept only non-delisted US common stocks (removed preferred shares, warrants, units, rights and notes), kept the first sentences of each description (at most about 300 characters), and blanked the generic placeholder descriptions.

**Search model (Use Case 7, no API key):** [all-MiniLM-L6-v2](https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2) by sentence-transformers (Apache 2.0) turns each company profile and each search into 384 numbers that capture its meaning, so similar meanings get similar numbers.
- **Files:** the quantized ONNX model, `onnx/model_qint8.onnx` (23 MB), and `vocab.txt`, pinned to commit `1110a24`. They are downloaded once to `data/models/all-MiniLM-L6-v2/` and checked against fixed SHA-256 checksums.
- **First search:** the 5,875 profiles are turned into numbers once (about 16 seconds) and saved to `data/profile_vectors.bin` (8.8 MB). Later runs load that file in about a second, and each search takes about a tenth of a second.
- **Runs locally** with ONNX Runtime: no account, key or rate limit, and it works offline after the first download. If the model can't run, the search falls back to keyword matching.
- **Why this model:** on 18 test searches, the 5× bigger `all-mpnet-base-v2` found no more of the expected companies (40 vs 41 in the top 10), and took 110 MB to download and 67 s to build the index.

---
## Design Diagrams
Diagrams are written in PlantUML in the `plantuml/` folder. To view one, open it in IntelliJ with the PlantUML Integration plugin, or paste it into the PlantUML web editor.

### UML Class Diagram
- Use Case 7 (Semantic Search): [`plantuml/use_case_7_class_diagram.puml`](plantuml/use_case_7_class_diagram.puml)
- Use Case 1 (Search Stock): [`plantuml/use_case_1_class_diagram.puml`](plantuml/use_case_1_class_diagram.puml)

### Sequence Diagrams
- Use Case 7 (Semantic Search): [`plantuml/use_case_7_sequence_diagram.puml`](plantuml/use_case_7_sequence_diagram.puml)
- Use Case 1 (Search Stock): [`plantuml/use_case_1_sequence_diagram.puml`](plantuml/use_case_1_sequence_diagram.puml)

---
## How to Run
Requires JDK 11+ and Maven.

1. Clone the repo and open it in IntelliJ as a Maven project.
2. Run `app.Main` (or `mvn compile exec:java -Dexec.mainClass=app.Main`).
3. `mvn compile` also runs CheckStyle (Google Java Style); fix any reported violations before opening a PR.
   To see the same warnings in IntelliJ, install CheckStyle-IDEA, add `checkstyle/google_checks.xml`, and set the version to 10.26.1.

API keys go in environment variables (or a local `.env`, which is git-ignored), never in source code.

The app opens on a login screen; choose *Create account* the first time. Accounts and watchlists are saved in `data/amnr.db` (created on first run, git-ignored), so each teammate has their own. Delete that file to start over.

### Package layout (Clean Architecture)
| Package | Layer | Contains |
|---|---|---|
| `entity` | Enterprise Business Rules | Domain objects (e.g. `Stock`) |
| `use_case/<name>` | Application Business Rules | Interactor, input/output boundaries and data, data access interface |
| `interface_adapter/<name>` | Interface Adapters | Controller, presenter, view model, state |
| `view` | Frameworks & Drivers | Swing views |
| `data_access` | Frameworks & Drivers | API clients and file persistence |
| `app` | Main component | `Main` and `AppBuilder`, which wire everything together |

---
## Notes
[Any additional project information.]
