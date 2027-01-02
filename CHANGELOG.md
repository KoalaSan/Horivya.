# Changelog

## Horivya 1.1.8 · alpha (code 118)

### Español
- Inicio con el icono Nocturne propio de Horivya y una transición breve que respeta la reducción de movimiento.
- Bienvenida opcional, con reanudación de pasos y opción Omitir. Mantiene los datos, permisos y configuración de instalaciones existentes.
- Ajustes con estructura común: identidad, secciones agrupadas de 24 dp, búsqueda y preferencias originales.
- Panel inferior de actualizaciones desde GitHub, con versión instalada y disponible, notas, descarga animada basada en bytes reales, verificación, confirmación de instalación, reintento y aplazamiento.
- Conserva las comprobaciones de firma, checksum, paquete, copias de seguridad y canal alpha; no se instala automáticamente.

### English
- Branded Nocturne launch and a brief motion-aware transition.
- Optional, resumable first-run setup preserving existing data, permissions and preferences.
- Shared Settings layout with grouped cards, app identity, search and original settings.
- GitHub update bottom sheet shows installed and available versions, release notes, animated real-byte progress, verification, installation confirmation, retry and later.
- Existing signature, checksum, package and backup protections and alpha channel are retained; installation is never automatic.

## 0.0.45-alpha

- Live 0.0.44 testing exposed a mixed proposal that contained both studies and products but omitted the shopping errand. Coverage validation now rejects that incomplete proposal before confirmation or writes and requests a complete replacement; adding products to a list alone does not require an errand.
- Batch day-part constraints now come from the current message, overriding model guesses and stale morning/afternoon context. Recognize Spanish “esta mañana” as a morning window.
- Added ES/EN and dictation regression fixtures for the omitted errand, list-only operations, unresolved omissions and current-message time windows. These fixtures are separate from live API checks.

## 0.0.44-alpha

- Opt-in account-scoped automatic model selection: user-authorized candidates only, real text and harmless function-call probes, 24-hour validation, quota checks before each probe and no replay after model failures. Key changes erase model authorizations and validations; all catalog entries are selectable.
- Failed chat requests now count toward the local request limit without inventing token usage.
- Disabling memory now also prevents sending a saved conversation summary, even if its sharing switch remains enabled.
- Restoring AI settings resets the mode while preserving the configured connection and measured usage.
- Recheck local request/token limits before every function-calling network round.
- Record interrupted requests in the conversation, using committed action receipts to distinguish no changes from already-applied changes. Timeout interruptions now retain their specific diagnosis.
- Added privacy, settings, quota-round and Room interruption regressions; no live Gemini calls are required for these checks.

## 0.0.43-alpha

- A live mixed request on 0.0.42 reached confirmation but exposed a dependency flaw: an absent shopping list was confirmed before the full proposal.
- Batch product additions now resolve or create their list within the confirmed transaction, allowing one preview with task scheduling even without any existing list. The operation reuses repository validation, duplicate prevention, tool permissions and undo.
- Simplified ES/EN system instructions to request task and product batches together and avoid redundant model round trips for local availability/list resolution.
- Cancelling a proposal now shows an honest cancellation receipt instead of an empty-generation message. Added real Room regressions for missing lists, combined confirmation and disabled list creation.

## 0.0.42-alpha

- Live checks on 0.0.41 confirmed text generation and Function Calling with the configured model, but the mixed shopping/study request timed out before producing a proposal.
- Bound thinking to documented LOW/MINIMAL levels for compatible models, compact the tools for mixed creation requests, and retain full editing tools for existing-data and availability changes.
- Show real local-reading, planning and applying stages, with optional diagnostics containing only stage, round, elapsed time and call count. Keep network waits bounded and cancellable.

## 0.0.41-alpha

- Stabilized the conversation subscription and scroll to new messages; differentiated user, assistant and error bubbles and moved voice controls into existing AI settings.
- Decode SSE event boundaries and ordinary JSON responses; preserve tool signatures, use only candidate zero, reject truncated/blocked calls and distinguish protocol, network, TLS and timeout failures without storing server text.
- Keep scheduled activities fixed during AI planning, recompute duration edits through the local planner, validate stale previews and use real commitments in free-slot queries.
- Preserve mixed-action receipts, include every child operation in confirmation and undo shopping additions alongside planned tasks without overwriting subsequent edits.
- Reset dictation sessions and listeners on close/retry and handle microphone startup failures.
- Preserve study and protected blocks when changing a single workday; derive tool permission switches from the actual registry.
- Close cancelled network streams promptly and test actual request serialization, HTTP error mapping and cancellation using fake HTTP connections.
- Restore Room schema assets for migration tests; fix the mixed-intent test fixture and add transport, scheduling, idempotency and compound undo regressions.

## 0.0.40-alpha

- Persisted Gemini connection and generation errors in the conversation history so a failed request never silently disappears when the screen returns to idle.

## 0.0.39-alpha

- Persisted onboarding theme and accent selections immediately so locale or activity recreation cannot restore older appearance settings.

## 0.0.38-alpha

- Added an automated coverage assertion for the combined shopping and study request: list lookup, product additions and scheduled tasks remain available together.

## 0.0.37-alpha

- Preserved valid Gemini candidates, mixed text/function calls, finish reasons and prompt feedback instead of treating missing visible text as a transport failure.
- Added HTTP diagnostics for invalid keys, denied access, invalid models, quota, timeouts and server errors without logging secrets.
- Added independent text, Function Calling and local-planning diagnostics in AI settings.
- Fixed the selected-model translation placeholder and kept successful action receipts visible when Gemini returns no final text.

## 0.0.36-alpha

- Reworked Android speech dictation with partial transcription, audio level, lifecycle-safe cleanup and actionable error states.
- Added persistent offline preference and bounded listening duration controls.
- Preserved recoverable text after silence, network, language and service errors.

## 0.0.35-alpha

- Stabilized temporal expressions such as “esta tarde” and spoken time ranges.
- Prevented equivalent scheduled tasks from being created again.
- Added protocol and instrumentation coverage for mixed study/shopping requests.

## 0.0.34-alpha

- Improved mixed-intent coverage for study, errands and shopping requests, including dictation errors.
- Added one combined confirmation and rollback for mixed local actions.
- Replaced the prepared-plan "Thinking..." state with a ready proposal state.

All notable changes to Horivya are listed here. Every push to `main` is published automatically as a GitHub Release
named `vMAJOR.MINOR.BUILD` (see [docs/RELEASING.md](docs/RELEASING.md)); the release page lists the commits it contains.

## Unreleased

### Added
- Plans: tasks for a week, month or year, with a Plans view and a Today section (database version 2, migrated
  automatically).
- Subtasks inside every task: a Subtasks section in the editor and expandable subtasks in every list.
- Streaks for routines and repeating tasks on Today, task rows, the editor, the routine widget and Insights.
- Quick Add understands repeats (“every monday and thursday”, “every 3 days”, “monthly”) and plans (“this month”).
- New day starts at: choose when “today” rolls over.
- Update check: Horivya can look for a newer release on GitHub once a day and show a popup with the new version,
  short release notes and **Download** (opens the APK in your browser), **Later** and **Skip this version**. Release
  builds ask once on first start whether to turn it on; *Settings → Updates* has the switch, **Check now**, the last
  check time and the installed version.

### Changed
- Horivya now has the `INTERNET` permission, used only by the optional update check (one HTTPS request to
  `api.github.com` at most once a day, nothing about you or your tasks is sent). The build and release checks still
  reject network-state, Wi-Fi-state, broad storage and advertising-ID permissions.

### Fixed
- Horivya AI: organizing several items (for example tomorrow afternoon's homework) now schedules every requested
  item with the offline planner over real availability, shows one editable plan preview to confirm, and never
  duplicates tasks on a retry.
- Voice input in the AI chat no longer opens the system Google recognizer activity; it uses an in-app
  overlay with the recognized text shown editable, respecting the auto-send option.
- Crashes when acting on a task, list or routine that had just been deleted (stale widgets, open screens, undo).
- A fast double tap on a repeating task in the app could complete two occurrences.
- Long-overdue repeating tasks now catch up in one step; negative amounts keep their minus sign; navigation labels
  no longer break mid-word at large font sizes.

## 1.0 — first public release

### Added
- Today dashboard with greeting, progress, overdue and due-today tasks, routines, upcoming reminders and important tasks.
- Tasks: lists, priorities, tags, notes, checklists, pinning, duplicate, archive, Recently deleted with restore,
  multi-select bulk actions, search, sort, filters and manual ordering.
- Smart views: Inbox, Today, Tomorrow, This week, Upcoming, Overdue, Important, No due date, Recently created,
  Completed and All tasks.
- Quick Add sheet with keyboard focus, add-another, and visible local date/time/priority/tag recognition.
- Repeating tasks: daily, weekdays, chosen weekdays, weekly, monthly, yearly, custom intervals, repeat after
  completion, end on a date or after a number of times, pause/resume and skip.
- Reminders: several per task, snooze, complete or move to tomorrow from the notification, recovery after restart,
  time-zone and clock changes, optional daily agenda.
- Shopping lists with aisles, quantities, units, suggestions, buy again, duplicate detection, prices and totals,
  templates and sharing as text.
- Daily routines with steps, weekdays, optional reminder time, per-day check-off, progress and history.
- Calendar with month and week views, projected repeats and quick rescheduling.
- Five interactive home-screen widgets: Today's tasks, Quick Add, Shopping list, Weekly agenda and Daily routine.
- Templates, focus timer, insights, JSON backup and restore (merge or replace) and calendar (.ics) export.
- Material You dynamic colour, light, dark and AMOLED black themes, five accent palettes.
- Original Horivya fern-check logo and adaptive, themed launcher icon.
