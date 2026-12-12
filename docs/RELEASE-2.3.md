Cashatk 2.3

This update improves transaction review, receipt verification, and smaller-screen layouts.

- Pip drafts can be edited before saving. Invalid amounts show a correction prompt. Failed saves preserve the draft for retry.
- Receipt review includes selectable recognized text. Combined and itemized views preserve their edits. Saving prevents the dialog from closing mid-operation.
- Transaction rows and totals fit long values. Goal and budget progress handles zero targets. Charts include screen-reader summaries and actions.
- Category management follows Arabic reading direction. Invalid stored theme choices fall back to Folio.
- Bank SMS permission status refreshes after returning from Android settings. A settings shortcut is available when permission is missing.

The app keeps the same package and development signing key for installation over earlier versions. Receipt OCR supports Latin text. Review extracted prices and categories before saving. Cloud replies require a user-supplied key.

No connected Android device or emulator was available for camera, SMS, Keystore or animation testing. The experimental-API lint checks remain disabled because of the documented detector crash described in the 2.2 notes.

Verification on 2026-12-22

APK assembly and all 24 unit tests passed. Android instrumentation tests compiled but were not executed. The APK signature was verified. Full lint was stopped after an unusually long run under sustained machine load and remains incomplete.
