# SimpleAndroidAppSD2025

Minimal Android app that connects to a BLE sensor, receives samples, timestamps them, and appends them to a CSV file in the app's external files directory.

## How to use

1. Open this folder in Android Studio.
2. Let Gradle sync. Set your SDK to API 31+.
3. Build & run on a physical Android device with BLE.

## UI Workflow

- **Scan**: Tap the "Scan" button to discover nearby BLE devices. A list will populate in real-time.
- **Stop**: Tap "Stop" to end scanning.
- **Connect**: Tap any device in the list to connect to it.
- **Disconnect**: Tap to disconnect from the current device.
- **Save ON/OFF**: Toggle to enable/disable CSV appending.
- **Status**: View connection and sample logs below.

## CSV Format

- Location: `/sdcard/Android/data/com.example.simpleble/files/samples.csv`
- Columns: `timestamp_iso`, `timestamp_ms`, `value`
- Access via Android Studio Device File Explorer

## Notes

- The app requests runtime Bluetooth/Location permissions (Android S+ uses `BLUETOOTH_SCAN`/`BLUETOOTH_CONNECT`; older Android uses `ACCESS_FINE_LOCATION`).
- The BLE characteristic/service UUIDs are placeholders; adjust them to your sensor's UUIDs in `BleManager.kt` if different.
- Sample parsing: 4-byte payloads are treated as little-endian floats; others shown as hex strings. Customize in `MainActivity.kt`.

## Next steps

- Replace placeholder UUIDs with your sensor's actual service/characteristic UUIDs.
- Customize sample parsing logic for your sensor format.
- Add background collection (Foreground Service) and battery management.
- Add unit/instrumentation tests.
