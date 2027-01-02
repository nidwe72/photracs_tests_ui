# photracs_tests_ui

UI tests of the photracs (photo/camera) application, built on the
cyrodracs framework. Playwright for Java + JUnit 5 + Maven.
Spec: `../cyrodracs_docs/docs/specs/testing.md`.

## Run

```bash
./run.sh                    # all tests, short summary, exit code 0/1/2
./run.sh -- AppLoadsTest    # only matching tests
./run.sh --help             # all options
./run.sh --build-only                          # build only (also: --ports 8183 8283)
./run.sh --no-build --shard 2/2 --ports 8183 8283   # test only: one shard, other ports
```

`run.sh` builds the backend (`../photracs`, after installing the framework
jar from `../cyrodracs`) and the web app (`../photracs_frontend` on the
library `../cyrodracs_frontend`, through the app's ignored
`pubspec_overrides.yaml`) only when their code changed, starts both on
ports 8181/8282 against a fresh copy of `snapshot/photracs.db`, runs the
tests and stops everything. Failed tests leave `screenshot.png` and
`trace.zip` under `artifacts/<run>/<test>/`; every run keeps its logs in
`artifacts/<run>/`. The artifacts of the last 3 runs are kept, older ones
are deleted at the start of a run (`UI_ARTIFACTS_KEEP=<n>`, 0 keeps all).

Build and test can be split (`--build-only`, `--no-build`), and runs on
other ports (`--ports`, own web build `.cache/web-<port>`) with their own
reports folder (`--reports-dir`) and artifacts folder (`--run-id`) can run
at the same time. The full gate runs the suite as two such shards at once
(`--shard k/n`; the classes of each shard are in `shards.txt`, written by
`./run.sh --plan-shards 2` from the last test times; a line `together A B`
keeps classes in one shard). Spec: `testing.md` T11.

The tests build on the framework's UI testkit (`cyrodracs.testkit`: JUnit
extension, Flutter helpers, GraphQL client, the walk-through), the module
`cyrodracs-testkit` of [cyrodracs](https://github.com/nidwe72/cyrodracs).
`pom.xml` names the release `com.github.nidwe72.cyrodracs:cyrodracs-testkit:v0.10.0`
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
| `shards.txt` | the classes of each shard of the gate (`run.sh --plan-shards`, `--shard`) |
| `snapshot/` | test data: `photracs.db` (the only test database, also for the backend tests) + `snapshot.txt` (origin). Changes only through numbered migrations (`../photracs/tools/apply-migrations.sh`), never copied from the dev DB. |

## Writing a test

Annotate the class with `@UiTest`, take a `Page` parameter, and put an
`@Order` on the class (read-only tests first). Wait for GraphQL responses
or elements, never with sleeps. Rules: spec sections T6–T8.

`WalkThroughTest` walks every list, form and form table generically
(testing.md T10). When a screen changes on purpose, adjust its value
hints (`HINTS`) or known gaps (`KNOWN_GAPS`, each with "until Wn" or a
reason) there, not the testkit (a framework change).
