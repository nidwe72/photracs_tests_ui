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

`run.sh` builds the backend (`../cyrodracs`) and the web app
(`../cyrodracs_frontend`) only when their code changed, starts both on
ports 8181/8282 against a fresh copy of `snapshot/photracs.db`, runs the
tests and stops everything. Failed tests leave `screenshot.png` and
`trace.zip` under `artifacts/<run>/<test>/`; every run keeps its logs in
`artifacts/<run>/`.

Needs: JDK 17+, Maven, Google Chrome, Python 3, the Flutter SDK
(`../../flutter/bin/flutter` or `FLUTTER=...`).

## Layout

| Folder | What |
|---|---|
| `testkit/` | framework part (`cyrodracs.testkit`): JUnit extension, Flutter helpers, GraphQL client. Must not reference photracs; later moves to the framework. |
| `suite/` | the photracs tests (`photracs.tests.ui`) |
| `snapshot/` | test data: `photracs.db` + `snapshot.txt` (origin). Refresh on purpose with `./run.sh --refresh-snapshot` (copies the dev DB), then commit with a reason. |

## Writing a test

Annotate the class with `@UiTest`, take a `Page` parameter, and put an
`@Order` on the class (read-only tests first). Wait for GraphQL responses
or elements, never with sleeps. Rules: spec sections T6–T8.
