# AutomationExercise AI Test Framework

Selenium + TestNG test automation framework for the practice site https://automationexercise.com/,
with an AI layer (OpenAI) for agents that help write and triage tests.

## Stack

Java 17, Maven, Selenium 4, TestNG, Log4j2, Jackson, Page Object Model, GitHub Actions.

## Running tests

| Command | What runs |
|---|---|
| `mvn test -Psmoke -Dheadless=true` | Smoke suite: the core paths (about 2 minutes) |
| `mvn test -Pregression -Dheadless=true` | Full UI and API regression, 2 classes in parallel |
| `mvn test -Papi` | API tests only, no browser |
| `mvn test` | Everything except the `demo` and `explore` groups |
| `mvn test -Dtest=CartTest` | One class |

Useful options: `-Dbrowser=edge`, `-Dheadless=true`, `-Dblock.ads=false`.
Configuration lives in `src/main/resources/config/config.properties`; any key can be overridden with a
`-D` system property or an environment variable (`base.url` becomes `BASE_URL`).

## How it is organised

```
src/main/java/.../framework
  api/          SiteApi: the site's 14 practice APIs (fast account setup and cleanup)
  base/         BaseTest (browser per test, automatic account cleanup), BasePage (safe actions)
  components/   Header, Sidebar, Subscription, ProductGrid (shared page parts)
  pages/        One class per page: Home, Products, ProductDetails, Cart, Checkout, Payment, ...
  driver/       DriverFactory (Chrome/Edge, ad blocking, downloads), DriverManager (thread-safe)
  listeners/    Screenshots on failure, retry of transient failures only
  ai/           AIClient interface, OpenAIClient, FakeAIClient, message types
src/test/java/.../tests
  smoke/ regression/<module>/ api/   Site tests, tagged with scenario IDs from the inventory
  framework/ ai/                     Offline unit tests of the framework itself
  explore/                           Page exploration (records the DOM; run on request)
```

## Design rules

- Tests talk to page methods, never to locators. Pages contain no assertions.
- Locators come from evidence: exploration reports (`explore` group) or the site's official test cases.
- Every test that needs an account creates its own through the API and deletes it afterwards, pass or fail.
- Ads are blocked in the browser (Google "vignette" ads otherwise cover the page and steal clicks).
- Only transient Selenium errors and the site's "queue full" page are retried, never assertion failures.
- No secrets in the repository: the OpenAI key comes from the `OPENAI_API_KEY` environment variable.

## Test coverage

Each test's `description` starts with the scenario IDs it covers from
[docs/test-scenario-inventory.md](docs/test-scenario-inventory.md).

## CI

`.github/workflows/tests.yml` runs the framework unit tests and the smoke suite on every pull request,
the full regression nightly, and any suite on demand. Reports and screenshots are uploaded as artifacts.
