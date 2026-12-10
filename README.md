# Cashatk for Android

Cashatk 2.2 uses Kotlin, Jetpack Compose and Room. Home, Transactions, Analytics, Planning and Profile share a bottom navigation bar. The main finance screens and category picker use Compose. Onboarding, the profile editor and device lock use Android XML layouts.

Use the floating + button to record an expense or income, scan a receipt or import a statement. Tap an entry to edit it. Under Planning, manage budgets, savings goals and automatic entries. Repeats support every 1 to 365 days, weeks, months or years with an optional end date. A daily worker and an app-open check record due entries. Earlier transactions marked recurring need a schedule before automatic posting starts.

## Import

- Take a photo or choose an image or PDF. The on-device ML Kit model recognizes Latin text. PDFs use up to five pages. Review the total or switch to individual items. Check tax, discounts, dates and suggested categories before saving.
- Use CSV or the first XLSX worksheet with Date, Description, Amount and Type columns. Prefer YYYY-MM-DD. Type can be expense or income. Without Type, negative amounts are expenses and positive amounts are income. Debit and Credit columns can replace Amount. Duplicate checks compare the date, transaction type, amount and trimmed description.
- In Profile, add the exact bank sender ID and grant incoming SMS permission if available. Only new, recognized EGP messages from enabled senders create entries. Debits and credits go to Other with no description. Check imported transactions against your bank records. Removing a sender stops future imports.

## Pip

Try “I spent 250 EGP on groceries yesterday” to preview a transaction and confirm it. Undo is available in the chat. Pip answers locally in English and Arabic. Optional DeepSeek replies require your own key, kept in memory while the dialog is open unless you choose Remember on this device. That option encrypts the key using Android Keystore. Use Forget saved key to remove it. The question, monthly totals, previous spending and category and goal summaries go to DeepSeek. API fees may apply. Failed requests fall back to local rules.

## Build

With Android SDK 36 configured, run `./gradlew :app:assembleDebug :app:testDebugUnitTest`. The output is `app/build/outputs/apk/debug/app-debug.apk`. Room schema version 4 includes migrations from versions 2 and 3.

## Team 40 (IS — Year 4)

| # | Student ID | Name | Dept | Year |
| --- | --- | --- | --- | --- |
| 1 | 2023170380 | عمر أحمد سيد محمد حسنين | IS | 4 |
| 2 | 2023170395 | عمر محمد حسن أحمد عمر | IS | 4 |
| 3 | 2023170379 | عمر احمد خلف احمد سند | IS | 4 |
| 4 | 2023170385 | عمر ايهاب محمد احمد | IS | 4 |
| 5 | 2023170532 | محمد محمود احمد محمود نيازي | IS | 4 |
| 6 | 2023170001 | أحمد مدحت محمد سعيد علي إبراهيم | IS | 4 |
