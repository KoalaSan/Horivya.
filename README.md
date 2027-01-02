<p align="center">
  <img src="docs/assets/horivya-icon-512.png" alt="Horivya logo: a fern frond growing out of a check mark" width="120">
</p>

<h1 align="center">Horivya — Open-Source Android To-Do List, Daily Planner &amp; Reminders</h1>

<p align="center">
  <strong>A beautiful, offline-first Android task manager with recurring reminders, shopping lists, routines, calendar planning, and interactive Material 3 widgets.</strong>
</p>

<p align="center">
  <a href="https://github.com/KoalaSan/Horivya./releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/KoalaSan/Horivya.?label=release&color=2F6B4F"></a>
  <a href="https://github.com/KoalaSan/Horivya./actions/workflows/release.yml"><img alt="Release workflow" src="https://github.com/KoalaSan/Horivya./actions/workflows/release.yml/badge.svg"></a>
  <a href="LICENSE"><img alt="MIT License" src="https://img.shields.io/badge/license-MIT-2F6B4F"></a>
  <img alt="Android 8.0 or newer" src="https://img.shields.io/badge/Android-8.0%2B-2F6B4F">
  <img alt="No tracking" src="https://img.shields.io/badge/tracking-none-2F6B4F">
</p>

<p align="center">
  <a href="https://github.com/KoalaSan/Horivya./releases/latest"><strong>⬇ Download the latest APK</strong></a>
</p>

Horivya is a **free Android task manager** and **daily planner** that keeps everything on your phone. Plan your day
on a calm Today dashboard, add tasks in a couple of taps, get **reliable reminders**, repeat tasks the way you
actually need, tick off groceries one-handed, follow daily routines and check things off right from your **home-screen
widgets**. It is an **open-source Android productivity app** built with Kotlin and Jetpack Compose — no mandatory Horivya account,
no ads and no trackers. It keeps core data local. Optional update checks, Gemini and Google Drive features use the network and can be turned off.

<p align="center">
  <img src="docs/screenshots/01-today.png" width="24%" alt="Today dashboard with progress, overdue and today's tasks">
  <img src="docs/screenshots/07-shopping-list.png" width="24%" alt="Shopping list grouped by aisle with prices">
  <img src="docs/screenshots/09-routines.png" width="24%" alt="Daily routines with step check-off">
  <img src="docs/screenshots/14-today-dark.png" width="24%" alt="Today dashboard in dark theme">
</p>

## Contents

[Features](#features) · [Screenshots](#screenshots) · [Widgets](#interactive-home-screen-widgets) ·
[Install](#installation) · [Update](#updating-the-app) · [Build](#building-from-source) ·
[Architecture](#project-architecture) · [Releases](#github-actions-and-releases) · [Backup](#backup-and-restore) ·
[FAQ](#faq) · [Troubleshooting](#troubleshooting) · [Contributing](#contributing) · [License](#license)

## Features

- **Today dashboard** — greeting, date, progress ring, overdue and due-today tasks, today's routines, upcoming
  reminders and important tasks, with one-tap “Move to today” for everything overdue.
- **Fast capture** — the Quick Add sheet opens with the keyboard ready, stays open for the next task and recognises
  “tomorrow 6pm”, “friday”, “in 3 days”, “every monday and thursday”, “this month”, `!!` and `#tags` locally,
  showing what it understood before saving.
- **Full to-do list management** — lists, priorities, tags, notes, subtasks, pinning, duplicate, archive, Recently
  deleted with restore, multi-select bulk actions, search, sorting, filters and manual ordering.
- **Subtasks inside every task** — add, tick, rename, reorder and undo in the task, or expand a task in any list and
  tick its subtasks right there.
- **Plans for a week, month or year** — tasks with no fixed day (“clean the garage this week”, “run a 10k this year”)
  get their own Plans view and Today section instead of cluttering your day.
- **Streaks** — see how many days in a row you kept up a routine or a repeating task, on Today, the task, the routine
  widget and Insights. No points, no badges.
- **Your day, your reset time** — choose when a new day starts (midnight by default, or e.g. 3 AM for night owls).
- **Smart views** — Inbox, Today, Tomorrow, This week, Upcoming, Plans, Overdue, Important, No due date, Recently
  created, Completed and All tasks.
- **Recurring tasks for Android done right** — daily, weekdays, chosen weekdays, weekly, monthly, yearly, every N
  days/weeks/months/years, **repeat after completion**, end on a date or after N times, pause, resume and skip.
- **Reminders that respect Android** — several reminders per task, snooze, complete or move to tomorrow from the
  notification, recovery after restarts and time-zone changes, an optional daily agenda.
- **Android shopping list** — grocery aisles, quantities and units, suggestions, buy again, duplicate detection,
  optional prices and totals, templates and sharing as plain text.
- **Daily routine planner** — reusable checklists with weekdays, an optional reminder time, progress and history.
- **Calendar** — month and week views, due-task dots, projected repeats, quick rescheduling.
- **Five interactive Android home-screen widgets** — Today's tasks, Quick Add, Shopping list, Weekly agenda and Daily
  routine.
- **Material You to-do app** — dynamic colour, light, dark and AMOLED black themes, five accent palettes.
- **Offline task manager** — JSON backup and restore (merge or replace), calendar (.ics) export, focus timer and
  quiet insights. Everything works without a connection.
- **Update popup and notification** — if you allow it, Horivya checks GitHub when you open the app and every few
  hours in the background, notifies you about a newer release and offers it with its notes and a one-tap download.

## Screenshots

All screenshots are real captures from a Google Pixel 6 running Android 17, using fictional demo data.

| Today | Tasks | List | Upcoming |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01-today.png" width="200" alt="Today"> | <img src="docs/screenshots/02-tasks-overview.png" width="200" alt="Lists and smart views"> | <img src="docs/screenshots/03-task-list.png" width="200" alt="Work list"> | <img src="docs/screenshots/04-upcoming.png" width="200" alt="Upcoming grouped by day"> |
| **Task details** | **Repeat rule** | **Quick Add** | **Calendar** |
| <img src="docs/screenshots/05-task-details.png" width="200" alt="Task details"> | <img src="docs/screenshots/06-recurring-task.png" width="200" alt="Recurring task options"> | <img src="docs/screenshots/11-quick-add.png" width="200" alt="Quick Add with recognised date"> | <img src="docs/screenshots/08-calendar.png" width="200" alt="Month calendar"> |
| **Shopping** | **Routines** | **Routine history** | **Settings** |
| <img src="docs/screenshots/07-shopping-list.png" width="200" alt="Shopping list"> | <img src="docs/screenshots/09-routines.png" width="200" alt="Routines"> | <img src="docs/screenshots/10-routine-detail.png" width="200" alt="Routine detail and streak"> | <img src="docs/screenshots/12-settings.png" width="200" alt="Settings"> |
| **Dark** | **AMOLED black** | **Material You** | **Large text** |
| <img src="docs/screenshots/14-today-dark.png" width="200" alt="Dark theme"> | <img src="docs/screenshots/16-today-amoled.png" width="200" alt="AMOLED black theme"> | <img src="docs/screenshots/18-today-material-you.png" width="200" alt="Material You dynamic colour"> | <img src="docs/screenshots/21-large-text.png" width="200" alt="Large font size"> |
| **Habit streak** | **Streaks in Insights** | **Plans** | **Subtasks in a list** |
| <img src="docs/screenshots/22-habit-streak.png" width="200" alt="Repeating task with a 9-day streak"> | <img src="docs/screenshots/23-insights-streaks.png" width="200" alt="Streaks list in Insights"> | <img src="docs/screenshots/25-plans.png" width="200" alt="Plans for this week, month and year"> | <img src="docs/screenshots/26-subtasks-in-list.png" width="200" alt="Task expanded to show its subtasks"> |
| **Repeat by typing** | **Update check** | | |
| <img src="docs/screenshots/24-quick-add-repeat.png" width="200" alt="Quick Add understanding every monday and thursday"> | <img src="docs/screenshots/27-settings-updates.png" width="200" alt="Settings: updates"> | | |
| **Settings (dark)** | **Calendar (dark)** | **Shopping (AMOLED)** | **Quick Add widget** |
| <img src="docs/screenshots/13-settings-dark.png" width="200" alt="Settings in dark theme"> | <img src="docs/screenshots/15-calendar-dark.png" width="200" alt="Calendar in dark theme"> | <img src="docs/screenshots/17-shopping-amoled.png" width="200" alt="Shopping list in AMOLED black"> | <img src="docs/screenshots/widget-quick-add.png" width="120" alt="Quick Add widget"> |

**Landscape** — a side navigation rail keeps the full height for content:

<p align="center">
  <img src="docs/screenshots/19-landscape-today.png" width="48%" alt="Today dashboard in landscape with navigation rail">
  <img src="docs/screenshots/20-landscape-calendar.png" width="48%" alt="Calendar in landscape with navigation rail">
</p>

## Today dashboard

The Today screen shows your day at a glance: what is left, what is overdue, routines still to finish and the next
reminders. Complete a task with one tap (or a swipe), undo from the snackbar, swipe left to delete, long-press to
select several tasks and reschedule, re-prioritise, move or archive them together.

<p align="center">
  <img src="docs/screenshots/01-today.png" width="220" alt="Today dashboard">
  <img src="docs/screenshots/11-quick-add.png" width="220" alt="Quick Add sheet with a recognised date">
</p>

## To-do list management

Create lists with colours and favourites, add notes, tags, priorities (none, low, medium, high) and checklists, pin
what matters, duplicate tasks and archive what you want out of sight. Deleted tasks go to **Recently deleted** and can
be restored until the trash is emptied (after 7, 30 or 90 days — your choice). Search covers titles, notes, tags and
checklist steps.

<p align="center">
  <img src="docs/screenshots/02-tasks-overview.png" width="220" alt="Smart views and lists">
  <img src="docs/screenshots/03-task-list.png" width="220" alt="A task list">
  <img src="docs/screenshots/05-task-details.png" width="220" alt="Task details">
</p>

## Reminders and recurring tasks

- Reminders at the due time or 10 minutes to 1 day before; tasks with only a date remind at your default time.
- Notification buttons: **Complete**, **Snooze 15 min** and **Tomorrow**.
- Exact alarms are used when you allow *Alarms & reminders*; otherwise Android may deliver a reminder a few minutes
  late, and Horivya tells you so instead of pretending otherwise.
- Reminders are re-armed after a restart, an app update and a time or time-zone change; reminders missed while the
  phone was off are shown once it is back on (up to a day late).
- Repeating tasks are one task whose date moves forward; each finished occurrence is kept in Completed. Completing an
  overdue repeating task never leaves it overdue, and a quick double tap on a widget or notification can never complete
  the next occurrence by accident.

<p align="center">
  <img src="docs/screenshots/06-recurring-task.png" width="220" alt="Repeat rule options">
  <img src="docs/screenshots/04-upcoming.png" width="220" alt="Upcoming tasks grouped by day">
</p>

## Shopping and groceries

Type “2 kg rice” or “eggs x12” in the bar at the bottom and keep typing — the keyboard stays open. Items land in the
right aisle, show quantities and optional prices, and move to “In the cart” with one tap. Horivya remembers what you
buy for suggestions and **Buy again**, warns about duplicates, clears the cart with undo and shares the list as text.

<p align="center">
  <img src="docs/screenshots/07-shopping-list.png" width="220" alt="Shopping list with aisles and prices">
  <img src="docs/screenshots/17-shopping-amoled.png" width="220" alt="Shopping list in AMOLED black">
</p>

## Daily routines

Routines are reusable checklists — a morning start, an evening wind-down, a weekly reset. Choose the days, an optional
reminder time, then tick steps off each day. History shows the last weeks and your streak of fully completed days.

<p align="center">
  <img src="docs/screenshots/09-routines.png" width="220" alt="Routines for today">
  <img src="docs/screenshots/10-routine-detail.png" width="220" alt="Routine history and streak">
</p>

## Interactive home-screen widgets

| Today's tasks | Shopping list | Weekly agenda | Daily routine |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/widget-today.png" width="200" alt="Today's tasks widget"> | <img src="docs/screenshots/widget-shopping.png" width="200" alt="Shopping list widget"> | <img src="docs/screenshots/widget-agenda.png" width="200" alt="Weekly agenda widget"> | <img src="docs/screenshots/widget-routine.png" width="200" alt="Daily routine widget"> |

- **Today's tasks** — remaining count, progress and check-off buttons; adapts from a compact 2×2 to a large layout.
- **Quick Add** — a round button (or labelled pill) that opens the Quick Add sheet with your chosen list and due day.
- **Shopping list** — pick a list per widget; tick items off right on the home screen.
- **Weekly agenda** — the next 7 days grouped by date, with an overdue badge and an Open Calendar button.
- **Daily routine** — pick a routine per widget; tick off today's steps and watch the progress bar.

Widgets update the moment data changes — there is no polling. Add them from *Settings → Home-screen widgets* or by
long-pressing your home screen. Details: [docs/WIDGET_DESIGN.md](docs/WIDGET_DESIGN.md).

## Calendar and planning

Month and week views with due-task dots and outlined dots for upcoming repeats, a day list below the grid, long-press to
move a task to another day, and a + button that adds a task on the selected date. Export open dated tasks as an
`.ics` file to import into any calendar app.

**Google Calendar (optional):** connect it in *Availability* and Horivya reads the Google calendars Android already
syncs to your phone — events show in Today and Calendar and block time for the planner and the AI — and publishes your
dated tasks to the Google calendar you choose, keeping them in sync as tasks are created, changed, completed or
deleted. No Google sign-in inside the app and no server: everything goes through Android's on-device calendar
provider, and you pick which calendars are read and which one is written to.

<p align="center">
  <img src="docs/screenshots/08-calendar.png" width="220" alt="Month calendar">
  <img src="docs/screenshots/15-calendar-dark.png" width="220" alt="Calendar in dark theme">
</p>

## Material You themes

Follow the system or force light or dark, turn on **AMOLED black** for OLED screens, use **Material You** colours from
your wallpaper (Android 12+) or pick one of five accent palettes: Fern, Moss, Ocean, Dusk and Clay.

<p align="center">
  <img src="docs/screenshots/01-today.png" width="180" alt="Light theme">
  <img src="docs/screenshots/14-today-dark.png" width="180" alt="Dark theme">
  <img src="docs/screenshots/16-today-amoled.png" width="180" alt="AMOLED black">
  <img src="docs/screenshots/18-today-material-you.png" width="180" alt="Material You colours">
</p>

## Offline-first design

Horivya stores everything in an on-device database and works the same in flight mode. There is no sync server and
no sign-in. The optional update check is the only network use, and the app works the same without it. The download is about 4 MB, and a cold start took about 0.2 s on the test Pixel 6.

## Privacy

- No Horivya account, no ads, no analytics, no crash reporting, no Firebase. Play services auth is included only
  for the optional Google Drive backup connection.
- **One optional network request.** Horivya has the `INTERNET` permission only for the update check and for
  downloading an update you tap to install. It also declares `REQUEST_INSTALL_PACKAGES` so it can hand that update
  to Android's installer; Android asks you to allow Horivya to install unknown apps first and to confirm every
  install. On the first
  start it asks whether to check automatically; if you agree, it sends one HTTPS request to `api.github.com` when
  you open the app and every few hours in the background to read the newest version number. Nothing about you or your tasks is sent; like any web request, GitHub
  sees your IP address. Turn it off any time in *Settings → Updates*.
- The build fails if a dependency adds network-state, Wi-Fi-state, broad storage or advertising-ID permissions.
- Android cloud backup is disabled for Horivya; your backups are files you choose where to keep.

See [PRIVACY.md](PRIVACY.md).

## Android compatibility

| | |
| --- | --- |
| Minimum | Android 8.0 (API 26) |
| Target | Android 17 (API 37) |
| Tested on | Google Pixel 6, Android 17 |
| Layouts | Phones in portrait and landscape (navigation rail on wide screens), large font sizes; wide-screen layouts are not yet tested on a physical tablet |

## Installation

Horivya is distributed **only** through GitHub Releases.

1. On your Android phone open **https://github.com/KoalaSan/Horivya./releases/latest**.
2. Download `Horivya-vX.Y.Z-release.apk` from *Assets*.
3. Open the file. Android asks you to allow your browser or file manager to **install unknown apps** — this warning
   appears for every app installed outside an app store. Allow it for that app, then tap *Install*.
4. Open Horivya. When you first set a reminder, allow notifications. For on-the-minute reminders, allow
   *Alarms & reminders* in *Settings → Reminders & notifications*.

Only download Horivya from this repository. Copies from other sites may be modified.

### Verify the download (optional)

Each release lists the APK's SHA-256 checksum and includes a `.sha256` file:

```bash
sha256sum -c Horivya-vX.Y.Z-release.apk.sha256
```

The release notes also show the SHA-256 fingerprint of the signing certificate; you can compare it with
`apksigner verify --print-certs Horivya-vX.Y.Z-release.apk`.

## Updating the app

If you turned on *Check for updates automatically* (asked on first start, or *Settings → Updates*), Horivya checks
when you open the app and every few hours in the background, notifies you once per version and shows a popup with the
new version and short release notes. **Download and install** downloads the APK and opens Android's installer;
**Later** asks again next time you open the app, **Skip this version** stays quiet until an even newer one appears.
*Settings → Updates → Check now* checks right away (and turns automatic checks on if they were off).

The first time, Android asks you to allow Horivya to **install unknown apps**; allow it and the install continues.
Your data stays, and Android only accepts an update signed with the **same key** as the installed app, so an update
cannot be swapped for a tampered copy.
Without the update check, download the newer APK from the latest release yourself. Before big changes (a new phone, a
factory reset) export a backup.

## Building from source

Requirements: JDK 21 and the Android SDK with platform 37.

```bash
git clone https://github.com/KoalaSan/Horivya..git
cd Horivya
./gradlew :app:assembleDebug           # app/build/outputs/apk/debug/app-debug.apk ("Horivya Debug")
./gradlew :app:testDebugUnitTest       # unit tests
./gradlew :app:lintDebug               # Android Lint
./gradlew :app:connectedDebugAndroidTest   # instrumented tests on a connected device
```

Debug builds install next to the release app as `com.horivya.app.debug`.

## Project architecture

Kotlin, Jetpack Compose, Material 3, MVVM with `StateFlow`, Room, DataStore, WorkManager, AlarmManager, Glance for
widgets, kotlinx.serialization for backups and a small hand-written dependency container. Business rules (recurrence,
reminder maths, the Quick Add parser) are plain Kotlin with unit tests. Read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md),
the [implementation plan](docs/IMPLEMENTATION_PLAN.md) and the [product research](docs/PRODUCT_RESEARCH.md).

## GitHub Actions and releases

- [`release.yml`](.github/workflows/release.yml) — every push to `main` runs unit tests, Lint and builds, then signs,
  verifies and publishes a GitHub Release with the APK and its checksum.
- [`ci.yml`](.github/workflows/ci.yml) — pull requests and other branches: tests, Lint and builds, without secrets.

### Automatic versioning

| versionCode | versionName | Tag | APK |
| --- | --- | --- | --- |
| Release workflow run number | `1.0.<versionCode>` | `v1.0.<versionCode>` | `Horivya-v1.0.<versionCode>-release.apk` |

Re-running a workflow produces the same version and does not publish twice; an old run re-run after a newer release
does not publish a downgrade; nothing is committed back to the repository. Local builds are `1.0.0-dev`. Full details:
[docs/RELEASING.md](docs/RELEASING.md).

### Signing configuration

Release APKs are signed in GitHub Actions with a key stored in four repository secrets (`SIGNING_KEYSTORE_BASE64`,
`SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`). The workflow fails rather than publish an
unsigned or debug-signed APK, and it verifies the signature, application id and version before publishing.

## Backup and restore

*Settings → Backup & restore*:

- **Create backup now** saves a copy inside Horivya; **Export backup** writes one JSON file (tasks, lists,
  shopping with aisles, routines, templates, points, availability, focus history, profile, goals and settings —
  never your Gemini API key) to a place you choose, and local copies can be shared from the same screen.
- **Automatic backups** can run daily or weekly inside the app, keeping the newest N copies, with a gentle
  reminder if you go a long time without one.
- **Google Drive backups (your account)**: connect your Google account in the backup settings and automatic and
  manual backups upload straight to Horivya's hidden folder in your Drive (`appDataFolder`, scope
  `drive.appdata` only), like WhatsApp — on a new phone, connect the same account and restore from the list.
  No token is stored on the phone; disconnecting revokes access, and Drive copies can be deleted from the same
  screen. Requires a Google Cloud project with the Drive API enabled and an Android OAuth client for the app's
  package + signing SHA-1 (alpha/debug: `com.horivya.app.debug`, SHA-1
  `15:71:8F:AA:A7:44:98:83:54:36:C6:88:BF:3B:87:AF:B4:7E:29:6F`).
- **Drive folder backups**: or pick a Google Drive folder once in the backup settings and automatic and manual
  backups are also saved there as visible files (the Drive app uploads them), with the same retention, a visible
  status if access is lost, and restore straight from the copies in that folder. Both options can coexist.
- **Restore** shows what the file contains (date, version and counts), then **Merge** (adds what is new and skips
  what is already there, points included) or **Replace** (after confirmation, makes this phone match the backup
  exactly). Either way a safety copy of the current data is saved first, so the restore can be undone. Backups
  from older Horivya versions still restore.
- **Export to calendar (.ics)** for use in calendar apps.

Keep a recent backup somewhere safe: if you lose your phone, uninstall the app or move to a new phone, the backup is
how you get your data back.

## FAQ

**Is Horivya really free?** Yes. No subscriptions, no ads, no paid tiers. It is MIT-licensed.

**Does it sync between devices?** No. Horivya is deliberately offline. Use backup and restore to move data.

**Does Horivya go online?** The core app stores tasks locally. If automatic update checks are enabled, it checks on opening and approximately every six hours in the background; you can also check manually. GitHub receives standard request data and the app version, not tasks. Gemini and Google Drive backups are optional connections. See [Privacy](PRIVACY.md) for what they use.

**How do I get updates?** With the update check on, Horivya notifies you and shows a popup when a new version is out; tap
**Download and install** and confirm in Android's installer (the first time Android asks you to allow Horivya to
install unknown apps). Otherwise download it from the
[latest release](https://github.com/KoalaSan/Horivya./releases/latest).

**Why isn't it on Google Play?** It is published on GitHub Releases, where every build is reproducible from the
public source and signed by the project.

**Why did a reminder arrive late?** Without *Alarms & reminders* permission, or with aggressive battery saving on some
phones, Android may delay alarms. See [Troubleshooting](#troubleshooting).

**What does “repeat after completion” mean?** The next date is counted from the day you finish the task (“water the
plants 3 days after I last did”), instead of a fixed schedule.

## Troubleshooting

- **No notifications** — allow notifications for Horivya in Android settings; Today shows a banner when they are off.
- **Reminders a few minutes late** — allow *Alarms & reminders* (Settings → Reminders & notifications).
- **Reminders missing on some phones** — some manufacturers stop background apps; set Horivya's battery usage to
  *Unrestricted* (Settings → Reminders & notifications → Battery). https://dontkillmyapp.com explains it per brand.
- **“App not installed” when updating** — the installed copy was signed with a different key (for example a debug or
  third-party build). Export a backup, uninstall it, install the official APK and restore.
- **A widget shows old data** — widgets refresh on every change; if a launcher was restarted, open Horivya once.

## Contributing

Bug reports and ideas are welcome in [Issues](https://github.com/KoalaSan/Horivya./issues). Read
[CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request. Security problems: see [SECURITY.md](SECURITY.md).

## License

Horivya is released under the [MIT License](LICENSE). Copyright © 2026 com.horivya.

## Credits

Built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, WorkManager, Jetpack Glance and kotlinx libraries
(Apache License 2.0). The Horivya name, logo and icon are original to this project. User needs were informed by the
sources in [docs/PRODUCT_RESEARCH.md](docs/PRODUCT_RESEARCH.md).

## Support

Questions, problems and suggestions: [open an issue on GitHub](https://github.com/KoalaSan/Horivya./issues).
