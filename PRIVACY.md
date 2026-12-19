# Privacy

Horivya is built to keep your plans on your phone.

- **No account, no sign-in.** There is nothing to register.
- **One optional network request: the update check.** Horivya has Android's `INTERNET` permission only to check
  for new versions. On the first start of a release build it asks whether to check automatically; nothing is sent
  until you agree. When it is on, the app makes **one HTTPS request to `api.github.com` at most once a day** to read
  the newest release of https://github.com/horivya-org/Horivya (its version number, release notes and download
  link). The request carries only standard headers (including a `Horivya/<version>` user agent): no account, no
  device identifier, nothing about you or your tasks. Like any web request, GitHub sees your IP address and handles it
  under [GitHub's privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).
  *Settings → Updates → Check now* makes the same request when you tap it. Turn automatic checks off any time in
  *Settings → Updates*. When you tap **Download and install**, Horivya downloads the update APK from GitHub into its
  private cache and hands it to Android's installer; Android asks you to allow Horivya to install unknown apps the
  first time and to confirm every install, and only accepts an update signed with the same key.
- **No other network use.** A build check fails if any dependency adds network-state, Wi-Fi-state, broad storage or
  advertising-ID permissions.
- **No ads, analytics, crash reporters or trackers.** No Google Play services or Firebase are included.
- **Your data stays local.** Tasks, lists, shopping lists, routines, templates and settings are stored in the app's
  private storage on your device.
- **Android cloud backup is turned off** for Horivya (`allowBackup="false"` and data-extraction rules exclude
  everything), so your data is not copied to a cloud account behind your back.
- **Backups are files you control.** *Settings → Backup & restore* writes a JSON file to a place you pick with the
  Android file picker. Nothing is uploaded. Treat that file as private: it contains your tasks in plain text.
- **Sharing is explicit.** Sharing a shopping list sends plain text only to the app you choose in Android's share sheet.
- **Links** in the About screen (GitHub repository, releases, issues) open in your browser; the browser, not
  Horivya, makes that connection.

Permissions Horivya asks for:

| Permission | Why |
| --- | --- |
| Notifications | To show reminders, routine nudges, the optional daily agenda and focus-timer alerts |
| Alarms & reminders (exact alarms) | To deliver a reminder at the minute you chose; without it reminders may arrive a few minutes late |
| Run at startup | To re-arm your reminders after the phone restarts |
| Internet (granted at install, no prompt) | Only for the optional update check and downloading an update you asked for |
| Install unknown apps (Android asks you first) | Only to hand a downloaded Horivya update to Android's installer; you confirm every install |

If you have questions, open an issue at https://github.com/horivya-org/Horivya/issues.
