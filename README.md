# Project App (Android)

Personal project manager built with Kotlin + Jetpack Compose (Material 3).

- **Project list**: cards with status, attributes, task progress and note count;
  filter All / Active / Done; "New project" button.
- **Project screen** with three tabs:
  - **Details**: name, In progress / Done status, description, attributes (name: value).
  - **Tasks**: checklist with progress, add / edit / delete.
  - **Notes**: note cards; "New note" opens a full-screen editor above the keyboard.
- Light and dark mode. Data is stored on the phone (private JSON file). Android 8.0+.

## Getting the APK
Every push to `main` builds the app on GitHub Actions and publishes it as the
**latest** release:
https://github.com/ClaudeRepo620/ProjectApp/releases/download/latest/ProjectApp.apk

Builds are signed with the fixed key in `app/keystore/`, so new versions install
as updates over old ones and keep your data.
