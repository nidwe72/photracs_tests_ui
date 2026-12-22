# photracs_tests_ui

UI tests of the photracs (photo/camera) application, built on the
cyrodracs framework. Playwright for Java + JUnit 5 + Maven.
Spec: `../cyrodracs_docs/docs/specs/testing.md`.

## Run

```bash
./run.sh                    # all tests, short summary, exit code 0/1/2
./run.sh -- AppLoadsTest    # only matching tests
./run.sh --help             # all options
```

`run.sh` builds the backend (`../photracs`, after installing the framework
jar from `../cyrodracs`) and the web app (`../photracs_frontend` on the
library `../cyrodracs_frontend`, through the app's ignored
`pubspec_overrides.yaml`) only when their code changed, starts both on
ports 8181/8282 against a fresh copy of `snapshot/photracs.db`, runs the
tests and stops everything. Failed tests leave `screenshot.png` and
`trace.zip` under `artifacts/<run>/<test>/`; every run keeps its logs in
`artifacts/<run>/`.

The tests build on the framework's UI testkit (`cyrodracs.testkit`: JUnit
extension, Flutter helpers, GraphQL client, the walk-through), the module
`cyrodracs-testkit` of [cyrodracs](https://github.com/nidwe72/cyrodracs).
`pom.xml` names the release `com.github.nidwe72.cyrodracs:cyrodracs-testkit:v0.3.0`
from JitPack, the same framework version as `../photracs` and its web app.
For local work `run.sh` calls `../photracs/tools/ensure-framework.sh`, which
installs the testkit from `../cyrodracs` and writes the git-ignored private
switch `.mvn/maven.config` (group `sciens`, the framework's working version);
delete the file to build on the release.

Needs: JDK 17+, Maven, Google Chrome, Python 3, the Flutter SDK
(`../../flutter/bin/flutter` or `FLUTTER=...`).

## Layout

| Folder | What |
|---|---|
| `suite/` | the photracs tests (`photracs.tests.ui`) |
| `snapshot/` | test data: `photracs.db` (the only test database, also for the backend tests) + `snapshot.txt` (origin). Changes only through numbered migrations (`../photracs/tools/apply-migrations.sh`), never copied from the dev DB. |

## Writing a test

Annotate the class with `@UiTest`, take a `Page` parameter, and put an
`@Order` on the class (read-only tests first). Wait for GraphQL responses
or elements, never with sleeps. Rules: spec sections T6–T8.

`WalkThroughTest` walks every list, form and form table generically
(testing.md T10). When a screen changes on purpose, adjust its value
hints (`HINTS`) or known gaps (`KNOWN_GAPS`, each with "until Wn" or a
reason) there, not the testkit (a framework change).
