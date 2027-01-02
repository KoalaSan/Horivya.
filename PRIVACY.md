# Privacy

Horivya is built to keep your plans on your phone.

- **No mandatory Horivya account.** There is nothing to register with Horivya. The optional Google connection for Drive backups is initiated by you in backup settings; Calendar uses Android's on-device calendar provider. Gemini is also optional.
- **Update checks and downloads.** You can choose automatic update checks in Settings. When enabled, Horivya checks on opening or returning to the app (at most once every 15 minutes within the same process, to avoid repeated requests) and approximately every six hours in the background. Timing of background work depends on Android. A manual check in Settings works independently of the automatic setting. The app asks `api.github.com` for the published releases of https://github.com/KoalaSan/Horivya. and reads version metadata, notes and download links. The query contains standard headers including the Horivya version, not your tasks, account or device identifier. GitHub sees normal network information such as your IP under [GitHub's privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).
  Downloading an update retrieves the APK and its checksum from GitHub, verifies the file and signature against the installed package, and stores the valid APK in the app's private cache. You decide whether to install it; Android requires permission to install from Horivya and confirms every installation. You can turn off automatic checks at any time and keep the manual check available.
- **Restricted network use.** A build check rejects network-state, Wi-Fi-state, broad-storage and advertising-ID permissions. Internet is used by the GitHub updater and by optional Gemini and Google Drive features you configure.
- **Gemini AI is optional.** Without configuring Gemini, Horivya's local tasks, shopping lists and routines still work. When you use Gemini, your request and the context necessary for the enabled feature may be sent to Google's Gemini API. Horivya stores your configuration locally; the Gemini API key is excluded from backups. The app validates proposed local actions before applying them. Review AI settings before sharing personal task or goal information with the service, and disable Gemini there if you do not want that connection.
- **No ads, analytics, crash reporters or trackers.** No Firebase is included. Google Play services' auth library
  (`play-services-auth`) is included only so the optional Drive backup can ask Google for access; it is not used
  for ads, analytics or tracking, and on phones without Play services that one feature is unavailable while
  everything else keeps working.
- **Your data stays local.** Tasks, lists, shopping lists, routines, templates and settings are stored in the app's
  private storage on your device.
- **Google Calendar is optional and on-device.** If you connect it in *Availability → Google Calendar*, Horivya uses
  Android's calendar provider to read the Google calendars Android already syncs to your phone (so events can be shown
  and planning avoids them) and, if you allow writing, to publish your dated tasks into the Google calendar you pick.
  There is no Google sign-in inside Horivya, no OAuth and no server: Horivya never talks to Google directly. Whether
  those calendars then sync with Google is Android's own account sync, which you control in Android settings.
  Disconnecting stops all reading and syncing; events already published stay until you delete them in Google
  Calendar. Event titles are only displayed in the app — the planner and the AI only ever see busy time ranges.
- **Android cloud backup is turned off** for Horivya (`allowBackup="false"` and data-extraction rules exclude
  everything), so your data is not copied to a cloud account behind your back.
- **Backups are files you control.** *Settings → Backup & restore* writes a JSON file to a place you pick with the
  Android file picker, or shares it to an app you choose. Optional automatic backups (daily or weekly) are saved
  inside Horivya's private storage on this phone. If you pick a folder in the backup settings — for example a
  Google Drive folder — automatic and manual backups are also written there through Android's folder picker, and
  that folder's app (Drive) uploads them under your account; you can remove the folder at any time and copies
  already written there stay until you delete them.
- **Google Drive backup is optional and off until you connect it.** In *Settings → Backup & restore → Google
  Drive (your account)* you can connect your Google account. Horivya then talks directly to Google (Drive API)
  and uploads the same backup file to Horivya's hidden app folder (`appDataFolder`) in your Drive — a folder only
  Horivya can see, which counts towards your Drive storage. It asks only for the `drive.appdata` scope plus your
  account email (shown as "Connected as …"); it cannot see the rest of your Drive. There is no Horivya server in
  between and **no access or refresh token is stored on the phone**: a short-lived token is requested from Google
  for each upload/restore and dropped afterwards. Automatic backups reuse the same connection and pause (with a
  visible "reconnect" state) if Google asks for consent again. Disconnecting revokes Horivya's access; backups
  already in Drive stay until you delete them from the same screen. A backup contains
  your tasks, lists, shopping, routines, templates, points, availability, profile, goals and settings in plain
  text — treat it as private. Your Gemini API key is never included in a backup.
- **Sharing is explicit.** Sharing a shopping list sends plain text only to the app you choose in Android's share sheet. Diagnostic reports show the text before opening a share sheet, email draft or a GitHub issue; the optional crash log and screenshot are included only if selected. Nothing is reported automatically.
- **Links** in the About screen (GitHub repository, releases, issues) open in your browser; the browser, not
  Horivya, makes that connection.

Permissions Horivya asks for:

| Permission | Why |
| --- | --- |
| Notifications | To show reminders, routine nudges, the optional daily agenda and focus-timer alerts |
| Alarms & reminders (exact alarms) | To deliver a reminder at the minute you chose; without it reminders may arrive a few minutes late |
| Run at startup | To re-arm your reminders after the phone restarts |
| Internet (granted at install, no prompt) | For the optional update check and update download, the optional Gemini AI you configure, and the optional Google Drive backup you connect |
| Install unknown apps (Android asks you first) | Only to hand a downloaded Horivya update to Android's installer; you confirm every install |
| Calendar read/write (only if you connect Google Calendar) | To show your Google events, keep planning clear of them, and publish dated tasks to the Google calendar you choose — all through Android's on-device calendar provider |

If you have questions, open an issue at https://github.com/KoalaSan/Horivya./issues.
