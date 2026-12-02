# Development

## Dev container

The [dev container](https://containers.dev/) in `.devcontainer/` uses the shared Android build container
`ghcr.io/drehtuer/android` from [BuildContainers](https://github.com/drehtuer/BuildContainers), pinned by digest. CI
builds in the very same image (see [Continuous integration](#continuous-integration-and-sonarcloud)), so a failing CI
build can be reproduced in the dev container with the same command.

| Component                  | Version                                                              |
|----------------------------|----------------------------------------------------------------------|
| Base image                 | Ubuntu 26.04                                                         |
| JDK                        | OpenJDK 21 (`/usr/lib/jvm/java-21-openjdk-amd64`)                    |
| Android SDK platforms      | 37.0 (the one this app compiles with), 37.1, 37.2                    |
| Android build tools        | 37.0.0 (this app), 36.0.0                                            |
| Android platform tools     | latest at image build time (`adb`)                                   |
| Also                       | git, GitHub CLI, Node.js, Docker CLI                                 |

What exactly is in the image, and how it is kept up to date, is described in the
[BuildContainers README](https://github.com/drehtuer/BuildContainers#readme). In short:

- The container user is `builder`. The dev container CLI gives it the host user's UID, so files in the workspace
  belong to the host user.
- The SDK licences are accepted and the SDK is writable, so the Android Gradle plugin can download further SDK
  packages itself; they last until the container is rebuilt. Gradle is not installed: the project uses the wrapper.
- The Gradle cache (`~/.gradle`) is the named volume `nextalarm-gradle`, so dependencies survive a rebuild. It belongs
  to this repository alone: Gradle's lock handoff does not cross containers, so two devcontainers on one Gradle cache
  block each other's builds. `~/.android` is the volume `android-user`, which all repositories using the build
  containers share.

VS Code extensions installed in the container: Kotlin, Gradle, Mermaid preview for Markdown and EditorConfig.

To use it, open the repository in VS Code and choose **Dev Containers: Reopen in Container**. To build from the host
(for example from Claude Code running there), use the [dev container CLI](https://github.com/devcontainers/cli):

```bash
devcontainer up   --workspace-folder .
devcontainer exec --workspace-folder . ./gradlew coverageReports :app:assembleDebug
```

### Updating SDK versions

The SDK packages come with the image. `compileSdk` and `buildToolsVersion` in `app/build.gradle.kts` and
`data/build.gradle.kts` choose among them. A version the image does not have yet is downloaded by the Android Gradle
plugin on first use, in the dev container and in CI alike; add it to the image in
[BuildContainers](https://github.com/drehtuer/BuildContainers) (`ANDROID_PACKAGES` in `images/android/Dockerfile`), so
it is not downloaded on every CI run, and update the digest here once it is published.

## Building and testing

| Command                            | What it does                                                        |
|------------------------------------|---------------------------------------------------------------------|
| `./gradlew :app:assembleDebug`     | Builds the debug APK.                                               |
| `./gradlew :app:assembleRelease`   | Builds the release APK, signed if the key is set up (see [Releases](#releases)). |
| `./gradlew coverageReports`        | Runs the unit tests of all modules and writes their coverage reports. |

Every APK build also leaves a copy under the name it is shared with, in `app/build/outputs/named-apk/<variant>/`:
`NextAlarm-debug-<version>-<UTC build time>.apk` (e.g. `NextAlarm-debug-0.1.0-20261107-221624.apk`) and
`NextAlarm-<version>.apk`, or `NextAlarm-<version>-unsigned.apk` without the key. The folder only holds the latest one.
AGP's own output (`app/build/outputs/apk/debug/app-debug.apk`) keeps its name.

The coverage reports are JaCoCo XML and HTML files, written to `domain/build/reports/jacoco/test/` and to
`build/reports/coverage/test/debug/` in `app` and `data`. They contain line and branch coverage.

Robolectric downloads its Android runtime from Maven Central into `~/.m2/repository` on the first run. Maven Central
sometimes answers this download with HTTP 429; if a test fails with `Failed to fetch maven artifact`, run it again later.

### Updating dependencies

Gradle checks every dependency against the checksums in `gradle/verification-metadata.xml`, and the build fails on
one it does not know. After adding or updating a dependency, including a version in `gradle/libs.versions.toml`,
regenerate the file and review the change. Use an empty Gradle cache, because artifacts that are already cached can
be missed, and the build then fails on a clean machine such as CI:

```bash
GRADLE_USER_HOME=$(mktemp -d) ./gradlew --write-verification-metadata sha256 --no-configuration-cache \
    clean coverageReports :app:assembleDebug :app:assembleDebugAndroidTest sonarResolver
```

## Continuous integration and SonarCloud

[`.github/workflows/build.yml`](../.github/workflows/build.yml) runs on every pull request and on every push to
`main`. It builds the app, runs the unit tests with coverage and sends the analysis to
[SonarCloud](https://sonarcloud.io/project/overview?id=drehtuer_NextAlarmApp), which shows the line and branch coverage.
Pull requests from forks and from Dependabot skip the SonarCloud step, as their runs get no access to `SONAR_TOKEN`
(Dependabot's runs only get Dependabot secrets). Their changes are analysed on `main` after the merge. Renovate's
pull requests come from branches in this repository and are analysed like any other. Dependabot still opens security
updates (see [Dependency updates and security](#dependency-updates-and-security)).

SonarCloud can only import coverage from a CI analysis, so this needs two settings outside the repository:

1. In SonarCloud, turn off **Automatic Analysis** under **Administration → Analysis Method**. It cannot run alongside
   a CI analysis.
2. In SonarCloud, generate a token under **My Account → Security**, and store it in GitHub as the repository secret
   `SONAR_TOKEN` under **Settings → Secrets and variables → Actions**.

The job runs in the build container (`container:` with the same image and digest as the dev container), so there is
nothing to keep in line between the two. Java takes its home directory from the container's user database
(`/home/builder`), not from `$HOME`, so the workflows set `GRADLE_USER_HOME` and cache Robolectric's download there.

Findings that are wrong for this project are ignored in the `sonar` block of `build.gradle.kts`, each with its reason,
rather than in SonarCloud, so that the decision is reviewed with the code:

- `xml:S5332` (clear-text traffic) in the manifest: it is allowed on purpose, for podcasts (see
  [Feeds](architecture.md#feeds)).
- `kotlin:S7204` (no obfuscation in the release build) in `app/build.gradle.kts`: the source code is public, so
  obfuscation would hide nothing. Shrinking with R8 would be a separate decision, tested on the phone.

## Dependency updates and security

| What | Where | What it does |
| --- | --- | --- |
| Renovate updates | `renovate.json5` | Weekly pull requests for Gradle dependencies, the Gradle wrapper, GitHub Actions and the build container, opened early on Monday. A release is only proposed after 14 days, except for the build container, which is our own image. Minor and patch updates of Gradle dependencies come in one pull request, the actions in another, and a new build container digest in a third, which moves the dev container and all workflows at once. The Dependency Dashboard issue lists everything that is waiting. Runs from the [Renovate app](https://github.com/apps/renovate). |
| Dependabot alerts and security updates | Repository settings | Alerts for dependencies with a known vulnerability, and pull requests that fix them. |
| Dependency submission | `.github/workflows/dependency-submission.yml` | On every push to `main`, sends the resolved Gradle dependencies to GitHub's dependency graph, which cannot read them from the build files. The alerts for Gradle dependencies depend on it. |
| CodeQL | `.github/workflows/codeql.yml` | Code scanning with the security and quality queries, for the Kotlin code and the workflows, on pull requests, on `main` and weekly. Findings are under **Security → Code scanning**. |
| Repository hygiene | `.github/workflows/prek.yml` | On pull requests and on `main`, runs the [prek](https://prek.j178.dev) hooks in `.pre-commit-config.yaml`: whitespace, merge markers, private keys, executable bits, and the syntax of YAML, JSON, TOML and XML files. `prek install` makes the same checks the local git hook; `prek run --all-files` reproduces the job. |
| OpenSSF Scorecard | `.github/workflows/scorecard.yml` | Checks the repository's security practices on `main` and weekly, and publishes the score shown in the README. |
| Secret scanning | Repository settings | Finds committed secrets and blocks pushes that contain them. |
| Private vulnerability reporting | Repository settings | How [SECURITY.md](SECURITY.md) asks for vulnerabilities to be reported. |

**Renovate's Gradle pull requests may still fail until the checksums are added.** Renovate regenerates
`gradle/verification-metadata.xml` itself, with `./gradlew --write-verification-metadata sha256 dependencies`. That
task only resolves the root project's dependencies, and not every configuration the build uses, so artifacts of the
modules, of lint or of the Android Gradle plugin can still be missing; it is also not confirmed that the hosted app runs
the Gradle wrapper at all. If the build fails on an unknown artifact, check out the pull request's branch, regenerate the
file as described in [Updating dependencies](#updating-dependencies), review the change and push it to the branch.
Renovate stops rebasing a branch once someone else has pushed to it; ticking the rebase box in the pull request starts
it again, and throws the pushed commit away. If this becomes the normal case, `gitIgnoredAuthors` in `renovate.json5`
lets Renovate keep rebasing over a known author.

Renovate leaves `.github/workflows/claude-review.yml` alone, because it is generated by the
[ansible-github](https://github.com/drehtuer/ansible-github) playbook and the next run would revert any change; its
actions are updated in the playbook's template.

The JDK and the Android SDK packages come with the build container, so Renovate updates them by proposing its new
digest; see [Updating SDK versions](#updating-sdk-versions).

**Security floors for the build tools.** Alerts for libraries that only the build tools use (the Android Gradle plugin,
lint, JaCoCo, KSP, Hilt) can't be fixed by a Renovate pull request, because no build file names them. `settings.gradle.kts`
raises each of them to its first fixed version (`securityFloors`), in every configuration of every project and in the
build scripts' classpath; none of them ships in the APK. For a new alert of this kind, add the library and its fixed
version there and regenerate the checksums. Remove an entry once the tools require a fixed version themselves; `./gradlew
:app:dependencies` shows a raised version as `->` with the reason "security floor".

**Alerts that are not fixed in the code:**

- CodeQL's `java/local-variable-is-never-read`: every `data object` was reported on the first line of its file, because
  the `equals` that the Kotlin compiler generates casts into a variable it never reads. The query is excluded in
  `.github/codeql/codeql-config.yml`. Unused variables in the source are still reported by the Kotlin compiler and by
  SonarCloud (`kotlin:S1481`).
- Scorecard's checks for code review, branch protection, maintenance, fuzzing, the OpenSSF best-practices badge and CI
  tests describe how the repository is run (one maintainer, a young project), not a flaw in it. They stay open as a
  reminder, and are not dismissed. The Gradle wrapper JAR (`BinaryArtifacts`) is checked by `gradle/actions/setup-gradle`
  against Gradle's published checksums on every CI run.

CodeQL runs as a workflow (advanced setup), because Kotlin is only analysed while it is compiled. The default setup
under **Settings → Code security** must stay off, as the two cannot run side by side.

## Documentation site

[`.github/workflows/pages.yml`](../.github/workflows/pages.yml) publishes `README.md` and `docs/` as the GitHub Pages site
<https://drehtuer.github.io/NextAlarmApp/> with every release: `release.yml` calls it once the release is published, as a
release made by a workflow starts no other workflow, and it also runs for a release published by hand. It can also be
started by hand under
**Actions → Documentation → Run workflow**, for a branch or tag.

1. `.github/scripts/stage-pages.sh` copies the pages into one directory: `README.md` becomes the start page
   `index.md` and the files of `docs/` sit next to it. Links that leave `docs/` (to `LICENSE` or a workflow, say) are
   rewritten to the file on GitHub at the release's tag, so the site matches the release.
2. `actions/jekyll-build-pages` builds it with the same Jekyll and plugins as GitHub Pages. Links between the Markdown
   files become links between the pages. The site's configuration, theme and includes are in `.github/pages/`, so that
   `docs/` holds only Markdown.
3. GitHub's Jekyll does not render Mermaid, so `.github/pages/_includes/head-custom.html` draws the diagrams in the
   browser with Mermaid from jsDelivr, at a fixed version.

This needs two settings outside the repository:

1. Under **Settings → Pages**, the source must be **GitHub Actions**.
2. The `github-pages` environment only lets `main` deploy by default, but a release runs on its tag. Under
   **Settings → Environments → github-pages → Deployment branches and tags**, add a tag rule such as `v*`.

To preview the site, stage it and build it with the image the action uses (a token is needed for the repository
metadata):

```bash
.github/scripts/stage-pages.sh _pages https://github.com/drehtuer/NextAlarmApp main
docker run --rm -v "$PWD":/ws -w /ws -e GITHUB_WORKSPACE=/ws -e GITHUB_REPOSITORY=drehtuer/NextAlarmApp \
    -e INPUT_SOURCE=_pages -e INPUT_DESTINATION=_site -e INPUT_FUTURE=false -e INPUT_VERBOSE=false \
    -e INPUT_BUILD_REVISION=local -e INPUT_TOKEN="$(gh auth token)" \
    --entrypoint /entrypoint.sh ghcr.io/actions/jekyll-build-pages:v1.0.13
```

`_pages/` and `_site/` are ignored by Git. Keep the image version in line with `actions/jekyll-build-pages` in the
workflow.

## Releases

[`.github/workflows/release.yml`](../.github/workflows/release.yml) runs when a tag `v<version>` is pushed. Releases are
immutable once published, so the release only comes into being when everything is ready:

1. The tag must match `versionName` in `app/build.gradle.kts`, and the signing secrets must exist; otherwise the workflow
   stops before anything is published.
2. It runs the unit tests and builds the release APK, signed with the release key, without any Gradle cache.
3. `apksigner` verifies the signature. The APK gets a `SHA256SUMS` file and a
   [build provenance attestation](https://docs.github.com/en/actions/security-for-github-actions/using-artifact-attestations).
4. The release is created as a draft with generated notes, gets `NextAlarm-<version>.apk` and `SHA256SUMS`, and is then
   published. Versions before 1.0 are marked as pre-releases.
5. The [documentation site](#documentation-site) is published for the tag.

To make a release, raise `versionName` (and `versionCode`) in `app/build.gradle.kts` on `main`, then:

```bash
git tag -a v0.1.0 -m "NextAlarm 0.1.0"
git push origin v0.1.0
```

If the workflow fails before publishing, nothing is released: fix the cause, delete the tag (and a draft release, if one
was made) and push the tag again. Once a release is published, its tag and files cannot be changed; a fix is a new
version.

### The signing key

The release key signs every version. Android only installs an update signed with the same key, so **if the key is lost,
installed copies cannot be updated** and have to be uninstalled, which deletes their settings. Keep the keystore and its
password in a password manager, separately from the repository.

Create it once, as a PKCS12 keystore with the alias `nextalarm`:

```bash
keytool -genkeypair -keystore nextalarm-release.p12 -storetype PKCS12 -alias nextalarm \
    -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=NextAlarm"
```

Then store two repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Value |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | The keystore, Base64-encoded: `base64 -w0 nextalarm-release.p12` |
| `SIGNING_KEYSTORE_PASSWORD` | The password given to `keytool`. In a PKCS12 keystore it is also the key's password |

The build reads the key from the environment: `SIGNING_KEYSTORE_FILE` (path to the keystore),
`SIGNING_KEYSTORE_PASSWORD`, and optionally `SIGNING_KEY_ALIAS` (default `nextalarm`). Without `SIGNING_KEYSTORE_FILE`
the release APK is unsigned. To sign one locally:

```bash
SIGNING_KEYSTORE_FILE=/path/to/nextalarm-release.p12 SIGNING_KEYSTORE_PASSWORD=... ./gradlew :app:assembleRelease
```

The certificate's SHA-256 digest is printed in the workflow's log (`apksigner verify --print-certs`). It identifies the
key, for F-Droid or for anyone checking a download.

## Running on the Pixel 10a

The container has no emulator (no hardware acceleration under WSL/Docker) and no USB access. Most code is tested
on the JVM anyway (see [architecture.md](architecture.md#testing)). For instrumented tests and manual testing, use
wireless debugging:

1. On the phone: **Settings → System → Developer options → Wireless debugging**, then **Pair device with pairing
   code**.
2. In the container: `adb pair <ip>:<pairing-port>` and enter the code.
3. Then `adb connect <ip>:<port>` with the port shown on the Wireless debugging screen. This port changes whenever
   wireless debugging restarts.

The phone and the development machine must be in the same network. `adb` on the development machine works as well, if
it is installed there.

To install and start the debug build:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n de.drehtuer.nextalarm/.MainActivity
```

### Silent device tests

`app/src/androidTest` holds tests that only a real phone can answer. They fire real alarms through the real receivers,
but every alarm plays at volume 0, without vibration or speech, so they can run at any time. They don't change the phone's
alarm volume or ask for the audio focus, which would pause what plays. Their screen can still light up. They use their own alarms in the app's database and delete them.

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w de.drehtuer.nextalarm.test/androidx.test.runner.AndroidJUnitRunner
```

The one exception to the silence is a database that fails while an alarm fires: the app then cannot know that the alarm is
silent, and rings the bundled sound at full level. See [When the database fails](architecture.md#when-the-database-fails).

`am instrument` force-stops the app first. That clears its registered alarms until the app next starts, when the
recovery sweep registers them again, so open the app afterwards. Add `-e holdSeconds 15` to keep the alarm screen up for
a screenshot.

These fire with `sendBroadcast`. Two more tests go through the real `AlarmManager`, and are skipped unless an argument asks
for them. The first leaves a silent alarm behind, and the process ends with the test, so the alarm fires later in a cold
process. The second ends it:

```bash
# Rings silently in 5 minutes. The title of the alarm starts with "Device test".
adb shell am instrument -w -e class de.drehtuer.nextalarm.SilentDeviceTest#silentAlarmThroughAlarmManager \
    -e silentAlarmIn 300 de.drehtuer.nextalarm.test/androidx.test.runner.AndroidJUnitRunner

# Dismisses every device test alarm, and deletes it.
adb shell am instrument -w -e class de.drehtuer.nextalarm.SilentDeviceTest#endSilentAlarms \
    -e endSilentAlarms true de.drehtuer.nextalarm.test/androidx.test.runner.AndroidJUnitRunner
```

The alarm has volume 0, no vibration, no speech and no news, and the test fails rather than create one with anything else.
It stays silent through its ring timeout and snooze. Android may clear the registration when the instrumentation ends and
stops the app: if the alarm does not fire, that is the first thing to check (`adb shell dumpsys alarm`), rather than a fault
in the alarm path. Opening the app registers it again, through the recovery sweep. The second command starts a process of
its own, so it finds no sound to stop unless the sweep rang the alarm in it, and it goes by the stored state.

`AccountAccessDeviceTest` checks that Android's account chooser makes a sync account visible to the app, which "Sync now"
needs (see [re-planning triggers](architecture.md#re-planning-triggers)). It needs someone at the phone to pick the
account, so it only runs with the account type. It opens the app, shows the chooser and waits up to two minutes; the app
closes when the test ends. A pick stays until the app is uninstalled.

```bash
adb shell am instrument -w -e class de.drehtuer.nextalarm.AccountAccessDeviceTest -e accountType bitfire.at.davdroid \
    de.drehtuer.nextalarm.test/androidx.test.runner.AndroidJUnitRunner
```

The silent suite grants the app the notification permission itself, so it also runs on a fresh install, before onboarding.
