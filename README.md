# Project App (Android)

Personal project manager: a project list plus a detail screen with
attributes (key/value), tasks (checkboxes), notes (timestamped) and a
done/not-done status. Data is stored on the device in a private JSON file.
Plain Java, Android framework only, no third-party libraries. Android 8.0+.

## Get the APK — option A: GitHub (no installs needed)
1. Create a new GitHub repository and upload this folder's contents
   (including the hidden `.github` folder).
2. Open the **Actions** tab; the "Build APK" workflow runs on every push
   (or press "Run workflow").
3. When it finishes, download **ProjectApp-apk** from the run's Artifacts,
   unzip it, and copy `app-debug.apk` to your phone.

## Option B: Android Studio
Open this folder in Android Studio, let it sync, then
Build ▸ Build App Bundle(s)/APK(s) ▸ Build APK(s).

## Installing on the phone
Open the APK on the phone and allow "Install unknown apps" for the
browser/file manager when Android asks.

## Using the app
- **+ NEW** creates a project; tap a project to open it.
- Checkbox on a list row toggles done; long-press a row to delete.
- Overflow menu filters All / Active / Done.
- In a project: tap an attribute to edit it, long-press a task to rename it,
  trash icons delete items. Everything saves automatically.
