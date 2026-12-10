Cashatk 2.2

This update fixes recurrence toggling, import previews, and report exports.

- Switching recurrence on resumes an existing paused schedule. Editing another field preserves a paused schedule. Deleted schedules can be recreated.
- Duplicate checks finish before the import preview appears, preventing background checks from replacing review edits.
- Imports inspect file names, MIME types and file signatures. PDFs are copied into a bounded temporary file so stream-only providers work.
- Date parsing rejects trailing text and ambiguous year interpretation.
- PDF exports run on an IO dispatcher, report progress and prevent duplicate export requests.
- Analytics loading failures show a retry action.

Receipt recognition uses Latin text. Review receipt totals, taxes and categories before saving. Bank SMS requires Android permission and a configured sender. Cloud Pip requires a key entered in the app.

The APK is signed with the same development key as earlier builds. Android 7.0 or later is required. Install over the existing app to preserve data.

Device testing is still needed for camera providers, incoming SMS permissions, Android Keystore and animation rendering. No connected phone or emulator was available in this workspace.

Lint has a known tooling limitation in this environment. AndroidX ExperimentalDetector crashes in Kotlin analysis on ImportDialog.kt with “Unexpected owner function”. UnsafeOptInUsageError and UnsafeOptInUsageWarning are disabled to allow other checks to run. Kotlin compilation continues to enforce opt-in requirements.

Verification on 2026-12-21

APK assembly completed and signature verification passed. All 24 unit tests passed. Android instrumentation tests compiled but were not run on a device. The combined Gradle process was terminated with exit code 143 during the remaining lint work, so a complete lint report is unavailable.

APK SHA-256

`84fdef992995ea14d850fa3aeca31a630890202aef54e982c9b8c3f44802deb5`
