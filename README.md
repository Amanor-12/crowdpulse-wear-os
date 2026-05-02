# CrowdPulse

CrowdPulse is a Wear OS capstone app that gives the user a quick sense of how busy their current environment feels. It combines three lightweight signals:

- Simulated nearby device activity
- Time-of-day crowd pressure
- Manual user check-ins

The result is a live crowd density score, built for short watch interactions rather than phone-style flows.

## Demo

![CrowdPulse Wear OS demo](docs/screenshots/crowdpulse-demo.gif)

## Highlights

- Wrist-first UI built with Jetpack Compose for Wear OS
- Dynamic crowd density scoring with simulated nearby activity, time patterns, and manual check-ins
- Glanceable Tile support for watch-face-adjacent access
- Busy / quiet notifications driven by state changes
- Local persistence with DataStore and lightweight background refresh scheduling

## Tech Stack

- Kotlin
- Jetpack Compose for Wear OS
- WorkManager
- Android DataStore
- Wear Tiles / ProtoLayout

## Screenshots

| Main screen | Signals + trend |
| --- | --- |
| ![Main CrowdPulse screen](docs/screenshots/01-main-screen.png) | ![Signal breakdown and trend](docs/screenshots/02-signal-breakdown.png) |

| Alerts enabled | Notification |
| --- | --- |
| ![Alerts enabled state](docs/screenshots/03-alerts-on.png) | ![CrowdPulse notification](docs/screenshots/04-notification.png) |

## Capstone Fit

- `Jetpack Compose for Wear OS`: custom wrist-first UI in [`app/src/main/java/com/regan/crowdpulse/ui/CrowdPulseRoute.kt`](app/src/main/java/com/regan/crowdpulse/ui/CrowdPulseRoute.kt)
- `Notifications`: busy/quiet state change alerts in [`app/src/main/java/com/regan/crowdpulse/notifications/CrowdNotificationManager.kt`](app/src/main/java/com/regan/crowdpulse/notifications/CrowdNotificationManager.kt)
- `Tile`: quick-glance Tile provider in [`app/src/main/java/com/regan/crowdpulse/tile/CrowdPulseTileService.kt`](app/src/main/java/com/regan/crowdpulse/tile/CrowdPulseTileService.kt)
- `Background feature`: periodic updates through WorkManager in [`app/src/main/java/com/regan/crowdpulse/workers/CrowdPulseWorker.kt`](app/src/main/java/com/regan/crowdpulse/workers/CrowdPulseWorker.kt)
- `Proper data handling`: DataStore-backed persistence in [`app/src/main/java/com/regan/crowdpulse/data/CrowdRepository.kt`](app/src/main/java/com/regan/crowdpulse/data/CrowdRepository.kt)
- `Performance + accessibility`: lightweight on-device scoring, low-frequency background work, 48dp+ tap targets, semantic labels, high-contrast status colors

## Feature Summary

1. Dynamic crowd density score from 0-100.
2. Busy / steady / quiet status summaries.
3. Manual check-in action to nudge the live score.
4. Tile for instant watch-face-adjacent access.
5. Notifications when the environment becomes notably busy or quiet.
6. Mini history trend so the user can see how the signal has been changing.

## Architecture

- `domain/`
  Crowd scoring engine and status thresholds.
- `data/`
  DataStore-backed repository for the last snapshot, history, alert state, and recent check-ins.
- `ui/`
  Compose for Wear screen, custom score dial, signal cards, and alert controls.
- `workers/`
  Background refresh scheduling and periodic worker.
- `tile/`
  Wear Tile rendering from cached local data.

## Running the Project

1. Open this folder in Android Studio.
2. Let Gradle sync and install any missing SDK packages for Wear OS.
3. Run the `app` module on a Wear OS emulator or physical watch.
4. Add the CrowdPulse tile from the watch tile carousel to test the glanceable surface.
5. Toggle notifications on and leave the app running long enough to allow a background refresh cycle.

## Testing

- Unit tests are in [`app/src/test/java/com/regan/crowdpulse/domain/CrowdSignalEngineTest.kt`](app/src/test/java/com/regan/crowdpulse/domain/CrowdSignalEngineTest.kt)
- Run:

```bash
./gradlew test
```

## Screenshot Checklist

Capture these before submission:

1. Main score screen on a round watch emulator.
2. Signal breakdown and trend section.
3. Smart alerts enabled state.
4. Notification shown on-device.
5. CrowdPulse Tile in the tile carousel.

## Notes

- Nearby device activity is simulated on purpose so the project stays lightweight and suitable for a course capstone.
- The scoring model is deterministic and inexpensive, which keeps background work wearable-friendly.
- If your local Android Studio install uses newer Wear libraries, keep the architecture and replace dependency versions only as needed.
