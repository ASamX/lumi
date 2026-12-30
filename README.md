# Lumi

A free period and PMS wellness companion for Android: a small robot called Lumi, a cycle
estimate, a drinks and food library, self-care, and a private journal. No ads, no analytics.

The app has accounts: she signs up with an email and password, confirms the email, and her
records live in her account so the same account opens on another phone. The phone keeps a
local copy so the app still works offline and syncs when the connection returns. Journal
entries and check-in notes are encrypted on the device before they are stored or synced, and
that key never leaves the phone.

This repository is the **foundation sprint**. What is real and what is a placeholder is
listed at the bottom.

## Modules

```
app                     Application, navigation, bottom bar, WorkManager wiring
core/common             small shared utilities (dates)
core/designsystem       colours, type, shapes, cards, buttons, chips, the Lumi robot
domain                  pure Kotlin: models, repository interfaces, use cases, cycle maths
data                    Room, DataStore, Android Keystore encryption, repository implementations
features/home           the one real screen this sprint
features/onboarding     welcome, cycle setup, preferences, Lumi personality
features/cycle          placeholder
features/nourish        placeholder
features/care           placeholder
features/lumi           placeholder
```

Stack: Kotlin, Jetpack Compose, MVVM with repositories, Room, DataStore, WorkManager, Coil,
Hilt. minSdk 26, targetSdk 35.

## Build

The APK is built by GitHub Actions (`.github/workflows/build.yml`) and needs four repository
secrets: `LUMI_KEYSTORE_BASE64`, `LUMI_KEYSTORE_PASSWORD`, `LUMI_KEY_ALIAS`,
`LUMI_KEY_PASSWORD`. The keystore itself is never committed; a copy lives in the Lumi folder
of the owner's Google Drive.

```
./gradlew :app:assembleRelease
```

`isMinifyEnabled` and `isShrinkResources` are both false on purpose: nothing is stripped out
of the code to save space.

## Privacy and accounts

- Firebase (free Spark plan, project `lumi-5367c`, region eur3) holds the account and the
  synced records: Firestore for the data, Firebase Auth for email and password with a
  verification email. No analytics product is enabled and no advertising SDK is present.
- Journal text and check-in notes are encrypted with an AES-256-GCM key held in the Android
  Keystore before they are written, so the server only ever stores ciphertext for those fields.
- The phone keeps a local Room copy and is the source of truth while offline; writes queue and
  sync when the connection returns.
- `android:allowBackup="false"` and the data extraction rules exclude the local database from
  device and cloud backup.
- Deleting the account removes the account and its stored records.
- The Firebase config arrives as a repository secret at build time; it is not committed.

## The robot

`LumiRobot` in `core/designsystem` draws Lumi as a small glossy lilac-and-white robot with a
dark screen face, curved smiling eyes and rosy cheeks. It is driven by four states only:
`IDLE`, `GREETING`, `THINKING`, `COMFORTING`. Every screen uses the same composable, so the
look can be swapped in one place.

The next step for the look is a rendered 3D model: short transparent loops exported as a frame
sequence and played by the same composable. When those frames land under
`core/designsystem/src/main/assets/lumi/<state>/`, `LumiRobot` plays them instead of drawing
the vector robot, and no screen changes.

## Overlay, prepared but not built

The owner's decision: inside the app Lumi is always there; over other apps she may appear only
during period days; it must be switchable off completely in settings.

None of that is in this sprint. Where it would attach:

- a new `features/overlay` module with a foreground `Service` that draws a small Lumi window;
- permission `android.permission.SYSTEM_ALERT_WINDOW` (Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
  plus a notification channel for the foreground service and `POST_NOTIFICATIONS` on Android 13+;
- the drawing is already shared: the service renders the same `LumiRobot(state)` composable
  inside a `ComposeView` in a `WindowManager` overlay, so the states and the look stay in one
  place;
- the "period days only" rule reads `CycleEstimate.phase == MENSTRUAL` from `domain`, which is
  already computed, and the off switch is a single boolean in `UserPreferences`.

## Real vs placeholder in this sprint

Real: design system (light and dark, RTL, English and Egyptian Arabic), splash, welcome, cycle
onboarding with skippable date and lengths, preferences (favourites, dislikes, dietary,
allergies kept separate, language), Lumi personality and talk preference, Home with greeting,
Lumi, a clearly-labelled cycle estimate, quick check-in, one daily drink or food suggestion and
Take Care of Me, encrypted local storage, one optional daily nudge.

Placeholder: the Cycle, Nourish, Care and Lumi tabs say what is coming. Lumi's conversation is a
small offline script, not a model.
