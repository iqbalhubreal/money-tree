# 🌳 Money Tree

A calm idle/tycoon game for Android (Kotlin + Jetpack Compose). Virtual currency only.

This repo contains the **MVP (weeks 1-4 of the build plan)**:
tap-to-earn, 5 upgrades, 4 tree species (Banyan, Neem, Mango, Bonsai; new ones unlock after Replants), a rain weather bonus, festival fruit (Diwali, Holi, Christmas), harvest fruit events, pests and storms, a 7-day login streak, 20 achievements, offline earnings with a welcome-back dialog, Replant (prestige) with Seeds,
local save with a backup copy, settings, and unit tests for the economy.

## Run it
1. Open the folder in **Android Studio** (Ladybug or newer) and press Run.
2. Optional, to build from the terminal: install Gradle 8.10+, run `gradle wrapper` once, then `./gradlew assembleDebug`.
3. Economy tests: `./gradlew testDebugUnitTest`.

## Tuning the economy
All balance numbers are in `app/src/main/assets/game_config.json` (costs, growth rate, offline cap, seed bonus, tree stages, species).
Defaults were simulated so the first Replant lands around 45-60 minutes of play (about 1 tap/sec).

## Architecture
- `engine/` pure Kotlin game math (`GameEngine`), no Android classes, fully unit tested
- `data/` `GameViewModel` (tick loop, offline gaps, autosave every 5s) and `SaveStore` (atomic write + backup file)
- `ui/` Compose screens: Home (animated tree + events), Upgrades, Garden (Replant + species), Goals (achievements), Settings

Offline earnings use the saved timestamp (a clock set backwards pays nothing, capped at 8h, 50% rate).
Gaps while the app is running use `elapsedRealtime`, which ignores device clock changes.

## GitHub Actions
- `build.yml` runs tests and builds a debug APK on every push/PR (APK is downloadable under the run's Artifacts).
- `release.yml` runs on tags like `v0.1.0` and attaches the APK and AAB to a GitHub Release.
  For a Play-ready signed build add repo secrets: `KEYSTORE_BASE64` (base64 of your .jks), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

```bash
git init && git add . && git commit -m "Money Tree MVP"
git branch -M main
git remote add origin https://github.com/<you>/money-tree.git
git push -u origin main
git tag v0.1.0 && git push origin v0.1.0
```

## Weather bonus and festivals
- Rain at the player's city (or approximate location) gives +20% growth for that day. Checked on launch and every 30 minutes.
- The bonus works without location: players can pick a city, and only *approximate* (coarse) location is ever requested.
- Festival windows (+10% passive income and festival-coloured fruit) are listed in `game_config.json`. Diwali and Holi move every year, so
  add new dates each year (currently covered: Diwali to 2027, Holi to 2028, Christmas to 2028).
- **Licensing:** the weather provider is Open-Meteo, whose free API is for **non-commercial use only** (and needs the attribution link shown in Settings).
  That is fine for development and an ad-free closed beta. **Before you turn on ads or purchases, get a commercial plan or switch provider.**
  Both the URL and an optional API key are in `game_config.json` (`weatherBaseUrl`, `weatherApiKey`).
- Declare approximate location, and the weather request, in the Play Console Data safety form and the privacy policy.

## Events, streak and achievements
- **Harvest fruit** ripens every ~3 minutes (randomised) and pays about 3 minutes of income (min. 30 taps). Auto-harvest collects it automatically for half.
- **Pests and storms** appear every ~4 minutes once a run passes 500 coins: tap a few times to resolve for a bonus. Pests slow income 30% while active.
  Unresolved events just expire. Nothing is ever taken away, and timers only run while the app is open (being away is never punished).
- **Daily streak**: day 1-7 login rewards that grow, resetting if a day is missed. Going backwards in device time gives nothing.
- **20 achievements** are computed from saved lifetime stats (taps, coins, upgrades, harvests...) with claimable rewards; all are defined in `game_config.json`.
- Streak days use the device's local date, so a determined player can change their clock. That is acceptable for a small reward, but for competitive features use server time.

## Not in the MVP yet (per the plan)
Sound effects (toggle is stored, no audio assets yet), ads/billing, Hindi localization, notifications, analytics, shared Forest.
