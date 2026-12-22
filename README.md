# Lab #5 — Notes Storage

An Android notes app in Kotlin demonstrating dual local persistence with **SQLite** (primary) and an internal **JSON file** (secondary), unified through a repository layer with two-way synchronization and a multi-Activity Material UI.

## Features

- **Unified notes list** with Material chips to filter by **All**, **SQLite**, or **JSON**
- **Storage badges** on each note card (`SQLite`, `JSON`, or `Both`) and formatted last-updated timestamps
- **Empty states** tailored to whether no notes exist or the active filter has no matches
- **Edge-to-edge layout** with `WindowInsets` handling and light/night theme support
- **Two-way sync** triggered from the toolbar with a detailed `Snackbar` summary
- **Input validation** and delete confirmation dialogs

## Multi-Activity Flow

1. **`MainActivity`** (`activity_main.xml`) — Launcher screen displaying the `RecyclerView` of merged notes (`NoteAdapter`), storage filter chips, toolbar **Sync** action, and floating action button (`+`).
   - Tapping **+** launches `NoteEditorActivity` in create mode, pre-selecting `JSON` if the JSON filter is active, otherwise `SQLite`.
   - Tapping a note card passes `EXTRA_NOTE_ID` to `NoteEditorActivity` in edit mode.
2. **`NoteEditorActivity`** (`activity_note_editor.xml`) — Form screen for creating, editing, choosing the target storage (`SQLite (Primary)` or `JSON File (Secondary)`), and deleting notes.
   - Returns `RESULT_OK` with `EXTRA_RESULT_ACTION` (`saved_sqlite`, `saved_json`, or `deleted`) so `MainActivity` refreshes the list and shows feedback.

Both screens communicate via `ActivityResultContracts.StartActivityForResult`.

## CRUD Operations

All operations go through `NoteRepository`:

- **Create** — Generates a UUID and timestamp, then saves to the selected storage (`save(note, source)`).
- **Read** — `getMergedNotes(filter)` merges both stores (preferring the newer `updatedAt` copy when present in both) sorted newest-first; `getStoredNote(id)` loads a single note and its storage badge.
- **Update** — Editing an existing note updates its `updatedAt` timestamp and upserts it into the chosen storage.
- **Delete** — Toolbar delete action prompts a `MaterialAlertDialogBuilder` confirmation, then calls `deleteEverywhere(id)` to remove the note from both SQLite and JSON storage.

## Dual Storage Architecture

Both backends implement the `NoteStorage` interface (`getAll`, `getById`, `upsert`, `delete`, `replaceAll`):

- **Primary — `SqliteNoteStorage`** (`SQLiteOpenHelper`): stores notes in `notes.db` (table `notes` with `id` primary key, `title`, `content`, and `updated_at`). Uses `CONFLICT_REPLACE` for upserts and wraps `replaceAll` in a transaction.
- **Secondary — `JsonFileNoteStorage`**: stores notes as a JSON array in internal app storage (`filesDir/notes.json`). Writes atomically via a temporary file (`notes.json.tmp`), calling `fd.sync()` before renaming to `notes.json`.

## Sync Feature

Tapping **Sync** in `MainActivity` invokes `NoteRepository.sync()`, which performs a two-way merge across SQLite and JSON:

- Notes present in only one store are copied to the other.
- Notes present in both stores keep the version with the newer `updatedAt` timestamp (breaking ties with equal timestamps if contents differ by updating JSON from SQLite).
- Each store is rewritten only if it received additions or updates.
- Returns a `SyncResult` reporting counts added/updated in each store and total notes, shown in a `Snackbar`.

## Validation

In `NoteEditorActivity`, saving trims title and content and checks that neither is blank:

- Sets inline `TextInputLayout` errors on missing title/content (`error_title_required`, `error_content_required`).
- Shows a `Toast` (`error_empty_note`) and aborts saving if invalid.
- Clears field errors automatically as the user types via `doAfterTextChanged`.

## Localization (`strings.xml`)

All UI text—titles, actions, filter labels, storage badges, formatted strings (`note_updated_format`, `current_storage_format`, `msg_sync_summary_detail`), validation errors, dialogs, and snackbar messages—is externalized in `app/src/main/res/values/strings.xml` rather than hardcoded in Kotlin or XML layouts. Additional locales can be added by creating `res/values-<lang>/strings.xml` files.

## Build Instructions

### Requirements

- **Android Studio** (with AGP `9.4.1` support)
- **JDK 11** or higher
- **Android SDK** — `compileSdk` / `targetSdk` `37`, `minSdk` `24`

### Android Studio

1. Open the `lab5` project folder in Android Studio.
2. Wait for Gradle sync to finish.
3. Select an emulator or connected device running API 24+ and click **Run**.

### Command Line (Gradle)

On Windows (PowerShell/CMD):

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat test
```

On macOS/Linux:

```bash
./gradlew assembleDebug
./gradlew test
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. To install it directly on a running device/emulator, run `.\gradlew.bat installDebug` (or `./gradlew installDebug`).
