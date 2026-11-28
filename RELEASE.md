# Release Process

Checklist to publish a new version. Run all commands from the repository root in
PowerShell (Windows). Requires JDK 21:

```powershell
$env:JAVA_HOME="C:\Users\christophe.buerki\.jdks\jbr-21.0.11"
```

The GitHub CLI (`gh`) must be installed and authenticated to publish the
release (`gh auth login`). If `gh` is not on the PATH, add it, e.g.:

```powershell
$env:PATH += ";C:\Program Files\GitHub CLI"
```

## 1. Commit pending work

The working tree should be clean before bumping the version.

```powershell
git status --short
```

Commit outstanding changes in logical units (UI polish, tooling, docs, ...).
Use the Conventional Commit format from `AGENTS.md`; load the `git-commits` skill
for the type table. Do not commit `local.properties`, keystores, secrets or
session files (covered by `.gitignore`).

## 2. Bump the version

Edit `app/build.gradle.kts` -> `defaultConfig`:

- `versionCode`: increment by 1.
- `versionName`: next semantic version (e.g. `0.2.0` -> `0.3.0`).

Update the other places that carry the version number:

- `fastlane/metadata/android/en-US/changelogs/`: rename the changelog file to
  `<versionCode>.txt` (e.g. `4.txt`) so it matches the new version code.
- `CHANGELOG.md` (covered in step 3).

Do **not** hand-edit `fdroid/ch.tichu.counter.yml` here. Its `Builds` entry
carries the commit hash of the release tag, which does not exist yet, and F-Droid
builds the tagged commit. Step 6a generates the entry instead.

## 3. Update CHANGELOG.md

Add a new section at the top:

```markdown
## [<version>] - <YYYY-MM-DD>
```

Group changes under `### Added`, `### Changed`, `### Fixed` (or `### Removed`).
Keep the existing `## [0.1.0]` entry below as history.

## 4. Verify

```powershell
.\gradlew.bat testDebugUnitTest spotlessApply detekt assembleDebug assembleRelease
```

All checks must pass before committing. Also make sure no stale version number
is left hard-coded anywhere:

```powershell
rg "Version [0-9]+\.[0-9]+\.[0-9]+" --glob "**/strings.xml"
```

The settings screen reads the version dynamically from the package info, so
this check should return nothing (or only intentional entries).

## 5. Commit version + changelog

```powershell
git add app/build.gradle.kts CHANGELOG.md fastlane/metadata/android/en-US/changelogs/
git commit -m "chore(release): prepare the <version> release with changelog"
```

The F-Droid metadata is not part of this commit; step 6a generates its entry
from the tag.

## 6. Tag the release

Tag the release commit with a version tag (F-Droid uses these tags to detect
new versions):

```powershell
git tag v<version>
git push origin v<version>
```

The tag must point at the commit from step 5. F-Droid builds that commit and
reads the fastlane changelog from it, so a tag placed before the changelog is
committed leaves the build without a changelog entry.

## 6a. Update the F-Droid metadata

```powershell
.\tools\release-store.ps1 -Version <version> -VersionCode <code>
```

This reads the tag, adds a `Builds` entry pinned to the tagged commit, ensures
the top-level `Binaries:` verification URL exists, and bumps `CurrentVersion`
and `CurrentVersionCode`. Add a `-WhatIf` run first if you want to see the diff
before it writes.

Run this only after the tag exists — either step 6 or `release-github.ps1`,
which creates and pushes it. The script resolves the tag to its commit, so
`Builds.commit` is always the commit F-Droid builds; without the tag it fails
with "Tag v<version> does not resolve to a commit".

## 7. Push

```powershell
git push origin master
```

## 8. Create the GitHub release

Write the release announcement (Markdown, English) based on the CHANGELOG
entry to a notes file (e.g. `release-notes.md`):

- Title: `Tichu Counter <version>`
- Short intro line
- Sections per change group (`### Scoring screen`, `### Game setup`, `### Fixes`,
  `### Housekeeping`)
- `## What's still planned` (statistics, backup/export, remote sync)
- `## Install` with the debug APK path
  `app\build\outputs\apk\debug\app-debug.apk` and the build command

Create the release on GitHub and attach the release APK:

```powershell
gh release create v<version> `
  app\build\outputs\apk\release\app-release.apk `
  --title "Tichu Counter <version>" `
  --notes-file release-notes.md
```

The **signed** `app-release.apk` is the reference F-Droid verifies against:
F-Droid copies its signature onto its own rebuild, so an unsigned file cannot
be verified at all. `release-github.ps1` therefore refuses to publish when the
signing properties are missing.

To change the notes or assets later:

```powershell
gh release edit v<version> --notes-file release-notes.md
```

## Release signing

The release key is **not** part of the repository. `assembleRelease` stays
unsigned until the four Gradle properties below are present, so a checkout
without them builds the unsigned APK that F-Droid expects.

Create `~/.gradle/gradle.properties` (global, never in the project):

```properties
tichu.storeFile=C:/Users/<you>/.secrets/tichu-release.jks
tichu.storePassword=<store password>
tichu.keyAlias=tichu
tichu.keyPassword=<key password>
```

Use forward slashes; backslashes are escape characters in properties files.
Keep the keystore outside the repository and back it up (KeePass attachment).
The key cannot be replaced without users having to reinstall.

With the properties set, `assembleRelease` additionally writes
`app/build/outputs/apk/release/app-release.apk`, signed with that key. Verify
the signature with:

```powershell
$apksigner = "$env:LOCALAPPDATA\Android\Sdk\build-tools\35.0.0\apksigner.bat"
& $apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk
```

Reproducible builds (F-Droid) need the reference APK to be the signed
`app-release.apk`, built from the tagged commit in a clean tree: F-Droid builds
exactly that commit, and anything the build picks up from the working tree shows
up as a difference. AGP's `META-INF/version-control-info.textproto` is not a
factor - the `android.application` convention plugin disables the task that
writes it, and `tools/verify-apk.ps1` fails if an entry appears anyway.

## What F-Droid's byte comparison depends on

F-Droid rebuilds the tagged commit and compares the result with the published
APK. Two things in this repository exist for that comparison and must stay:

- `org.gradle.parallel=false` and `org.gradle.workers.max=1` in
  `gradle.properties`. With them a fresh build here and on the F-Droid
  buildserver produce an identical `classes.dex` (measured 2026-10-14).
- `tools/release-github.ps1` builds the release with `--no-build-cache`. A R8
  result restored from the Gradle build cache carried a different `classes.dex`
  than a fresh build, and that is what made F-Droid reject the 0.6.7 APK.

So when you build a reference APK by hand, pass `--no-build-cache`; a `clean`
build alone is not enough, the cache is still consulted for tasks that are not
up to date.

## Notes

- Two JDKs are installed on this machine: `java`/`keytool` on `PATH` are JDK 17,
  `JAVA_HOME` points to JDK 21. Always set `JAVA_HOME` explicitly (see step 0),
  both for reproducible builds and because Gradle resolves `java` from `PATH`.
- Without signing properties the attached APK is the unsigned build; F-Droid
  builds from source and signs it with its own key.
- Update `docs/architecture/10-roadmap.md` when a phase item is completed.
- F-Droid picks up new versions from the version tags (see step 6); keep the
  tagging scheme consistent (`v` prefix).
