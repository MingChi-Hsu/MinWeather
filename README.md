# MinWeather
[![CI](https://github.com/MingChi-Hsu/MinWeather/actions/workflows/ci.yml/badge.svg)](https://github.com/MingChi-Hsu/MinWeather/actions/workflows/ci.yml) ![](https://img.shields.io/badge/Platform-Android-green) ![](https://img.shields.io/badge/Language-Kotlin-purple)

<a href="https://play.google.com/store/apps/details?id=com.mindyhsu.minweather"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" width="200"/></a>

MinWeather is a side project built with Jetpack Compose to demonstrate modern Android development practices. It follows MVVM and Clean Architecture, with separate UI, domain and data layers. The app also integrates essential Android tools, including Hilt for dependency injection, Retrofit and Kotlinx Serialization for API and data handling, and Room for offline caching. 

## Features
### Current Location Weather
- Automatically fetches the current weather for your location

### Rich Weather Details
- Displays a wide variety of weather conditions including temperature, feels-like temperature, humidity, probability of precipitation (PoP), wind speed, visibility, sunrise and sunset

### Forecasts
- 24-hour forecast in 3-hour intervals
- 5-day forecast at a glance

<img src="doc/screenshots/home.png" alt="Weather and forecast for London" width="200"/>

### City Search
- Enables city-name search to view weather details
- Type-ahead suggestions (autocomplete) for faster, more accurate results
- Quick access to the 5 most recently viewed places

<img src="doc/screenshots/city_search.png" alt="Search results for London" width="200"/>

### Offline Support
- Shows the weather saved on the device straight away, then refreshes it when it is out of date
- Keeps showing saved weather without a connection, with a retry button when there is nothing to show
- Shows when the weather was last updated, and pull down to update it

### Home Screen Widget
- Shows the current weather for a place you choose
- Picks the forecast for the time of day, so it stays useful between updates
- Updates when you open the app, and in the background when its weather is more than 12 hours old

<img src="doc/screenshots/widget.png" alt="Widget showing the weather for London on the home screen" width="200"/>

### Light & Dark Mode
- Fully supports system light and dark themes

<img src="doc/screenshots/dark_home.png" alt="Weather for London in dark mode" width="200"/>

### Localisation
- App text and weather descriptions in English and Traditional Chinese; other languages fall back to English
- Dates and times follow the device's language and region (e.g. 13/11 in the UK, 11/13 in the US)
- Place names follow the device's language where available (e.g. 雷丁 for Reading in Chinese)

## Technical Highlights
### Architecture
- Used **MVVM** and the **Repository Pattern** for clear separation of concerns
- Followed **Clean Architecture**: **use cases** and domain models in a domain layer, with repository interfaces implemented by the data layer
- Managed UI state with **ViewModel** and **StateFlow**
- Implemented dependency injection with **Hilt**

### UI
- Built the UI with **Jetpack Compose** and **Material3** for a modern, responsive experience
- Built the home screen widget with **Glance**
- Supported **Adaptive App Icons** and **Themed App Icons**

### Data
- Integrated **REST APIs** with **Retrofit** and parsed JSON with **Kotlinx Serialization**
- Cached weather and recent places with **Room** as the single source of truth, observed as **Flow**; current conditions are refreshed after 10 minutes and the forecast after an hour
- Scheduled background updates for the widget with **WorkManager**
- Retrieved the user's approximate location with **FusedLocationProviderClient**
- Loaded images with **Coil**

### Quality & Delivery
- Wrote **unit tests** with **JUnit**, **kotlinx-coroutines-test** and **Robolectric**, using fake repositories
- Shrank and obfuscated release builds with **R8**
- Monitored crashes and unexpected failures with **Firebase Crashlytics**, without sending locations or search text, and uploaded R8 mapping files on release for readable stack traces
- Set up **CI/CD** with **GitHub Actions**: lint, unit tests and build on every push, and signed release bundles from version tags, uploaded to Google Play internal testing automatically, with release candidate tags for builds before a release

## Release Note
| Version | Date       | Description |
| ------- |------------| ----------- |
| 1.1.0 | 2026-12-31 | - Added a home screen widget for a place you choose<br>- Added offline support: saved weather shows straight away and stays available without a connection<br>- Shows when the weather was last updated, and pull down to update it<br>- Place names follow the device's language<br>- Uses only your approximate location<br>- Clearer messages when location is denied, turned off or unavailable |
| 1.0.3 | 2026-11-19 | - Smaller app size with R8 code and resource shrinking |
| 1.0.2 | 2026-11-18 | - Weather descriptions follow the app language (Traditional Chinese or English)<br>- Dates and times follow the device's language and region |
| 1.0.1 | 2026-11-11 | - Fixed the 5-day forecast showing the same high and low temperature<br>- Fixed the 5-day forecast showing night-time icons<br>- Fixed the location name shown after picking a searched place |
| 1.0.0 | 2026-11-08 | - First release on Google Play (closed testing)<br>- Added Traditional Chinese localisation<br>- Added OpenWeather attribution with logo and link<br>- Updated app icons and added a monochrome icon for themed icons<br>- Upgraded target SDK to 36 (Android 16) |
| | 2026-09-26 | - Fixed location not being retrieved right after installation (no cached last location)<br>- Fixed the "Unable to access location" message flashing before the permission dialog appears<br>- Fixed weather failing to load when the API omits optional fields (missing values now show the placeholder). |
|  | 2025-08-25 | MVP development |

## APIs
- OpenWeather
  - [Current Weather](https://openweathermap.org/current)
  - [5 Day / 3 Hour Forecast](https://openweathermap.org/forecast5)
  - [Geocoding](https://openweathermap.org/api/geocoding-api)
  - Weather data provided by [OpenWeather](https://openweathermap.org/)

## Libraries
- [Jetpack Compose](https://developer.android.com/jetpack/compose): Modern UI toolkit
- [Glance](https://developer.android.com/jetpack/androidx/releases/glance): Home screen widget
- [Hilt](https://dagger.dev/hilt/): Dependency Injection
- [Retrofit](https://square.github.io/retrofit/) + [OkHttp](https://square.github.io/okhttp/) + [Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization): Networking & JSON
- [Room](https://developer.android.com/training/data-storage/room): Local database for cached weather, recent places and the widget's place
- [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent): Background updates for the widget
- [Coil](https://github.com/coil-kt/coil): Image loading
- [Google Play Services Location](https://developers.google.com/android/guides/overview): Device location
- [Accompanist Permissions](https://google.github.io/accompanist/permissions/): Runtime permissions in Compose
- [Timber](https://github.com/JakeWharton/timber): Logging
- [Firebase Crashlytics](https://firebase.google.com/docs/crashlytics): Crash and non-fatal error reports

## Fonts
- [jf open 粉圓](https://github.com/justfont/open-huninn-font): SIL Open Font License 1.1
- [Iansui 芫荽](https://github.com/ButTaiwan/iansui): SIL Open Font License 1.1

## Requirements
- Android Studio Narwhal Feature Drop | 2025.1.2 or newer
- Android Gradle Plugin 8.12.2
- Gradle 8.13 (via gradle-wrapper)
- Kotlin 1.9.0
- Min SDK 28, Target SDK 36 (Android 16)

## Privacy Policy
- [English](https://mingchi-hsu.github.io/app-doc/minweather/privacy-policy)
- [繁體中文](https://mingchi-hsu.github.io/app-doc/minweather/privacy-policy-zh-tw)

## Wish List
- Star / favorite multiple cities
- Support Jetpack Navigation for multi-screen navigation
- Add automated tests (Unit / UI / screenshot test)
- Display weather forecasts with charts
- Talkback
- Add an About page with open source licences, a way to send feedback and suggest features, and a link to review the app on Google Play
- Reload weather when the system language changes, so weather descriptions switch language straight away

## Contact
[Mindy Hsu](https://www.linkedin.com/in/ming-chi-hsu/)
