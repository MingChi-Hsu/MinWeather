# Release Checklist

Go through this list before pushing a version tag.

## 1. Decide the version

Format: `vMAJOR.MINOR.PATCH` for a release, `vMAJOR.MINOR.PATCH-rc.N` for a release candidate

| Bump | When |
| ---- | ---- |
| PATCH (`1.0.x`) | Bug fixes and small tweaks, no new features |
| MINOR (`1.x.0`) | New features |
| MAJOR (`x.0.0`) | Big redesign or product direction change |

- MINOR and PATCH must be 99 or less, and N between 1 and 98
- versionCode = MAJOR * 1000000 + MINOR * 10000 + PATCH * 100 + N, with 99 in place of N for the release, so the release is newer than all its release candidates (`v1.1.0-rc.1` -> 1010001, `v1.1.0` -> 1010099)
- The tag automatically sets `versionCode` / `versionName` in `build.gradle.kts`.

| Tag | Use it for |
| --- | ---------- |
| `v1.1.0-rc.1`, `v1.1.0-rc.2`, ... | Builds for internal testing before the release, including ones that only have part of the version's features |
| `v1.1.0` | The release itself, once all its features are merged |

## 2. Before tagging

For a release candidate, only the first item and the privacy policy check in section 3 are needed.

- All changes for this version are merged into `main` through pull requests, and CI is green
- Tested on a real device or emulator, in both light and dark mode, and in English and Traditional Chinese
- Add release note for this version in `README.md`
- Update the Play Store release notes in `distribution/whatsnew/` (`whatsnew-en-GB` and `whatsnew-zh-TW`, 500 characters max each)
- Update `README.md` Requirements if AGP, Gradle, Kotlin or SDK versions changed
- New UI strings are also in `values-zh-rTW/strings.xml` (lint fails on missing translations)

## 3. Only when relevant

- **Screenshots and feature graphic** (`doc/play-store/`) updated if the UI changed noticeably
- **Privacy policy** (app-doc repo) and Play Console **Data safety** updated if the app collects new data or uses a new third-party service (e.g. Crashlytics, a new API)
- **Store listing text** updated if features changed

## 4. Tag and release

```bash
git checkout main
git pull
git tag vX.Y.Z
git push origin vX.Y.Z
```

- The Release workflow on GitHub Actions succeeded (it uploads to Google Play before creating the GitHub Release)
- `MinWeather-X.Y.Z.aab` is attached to the GitHub Release; release candidates are marked as pre-releases

## 5. Google Play

Every tag uploads to **internal testing**. Nothing reaches production until it is promoted in Play Console.

- The new version appears in internal testing in Play Console, with the release notes from `distribution/whatsnew/`
- Install the update from Play as an internal tester and check weather loads (confirms the API key secret works)
- Search the workflow log for `CrashlyticsMappingFileRelease` to check the mapping file was uploaded, so crash reports from this version have readable class names
- For a release only: in Play Console, promote this release from internal testing to production, and send the changes for review
