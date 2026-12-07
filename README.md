# Screen On

Keep your Android screen awake for as long as you need, from the app or a Quick Settings tile. When it turns off, whether you turn it off, the timer ends, the battery runs low, or the phone restarts, your own screen timeout comes back exactly as it was.

<p align="center">
  <img src="docs/images/home-on.png" width="240" alt="Screen On running a one-hour timer, dark theme" />
  &nbsp;
  <img src="docs/images/home-light.png" width="240" alt="Screen On running a one-hour timer, light theme" />
  &nbsp;
  <img src="docs/images/home-off.png" width="240" alt="Screen On turned off" />
</p>

## Features

- **Tap the power button.** One tap keeps the screen on and another lets it sleep again. The card around it says whether it's on and how long is left; a timed session also shows a track from its start time to its end time. Turning on spreads a teal tint out from the button and a soft glow blooms around it; the glow breathes a few times, then holds still so an open session costs no extra battery.
- **Auto-off timer.** Under **Keep on for**, pick 15 min, 30 min, 1 hr, 2 hr, or ∞ (until you turn it off). Or tap **Custom** and slide to your own length, from 5 minutes to 12 hours; that slot then keeps it for next time. The app shows when it will turn off, for example *"Until 5:18 PM, then back to 30 seconds"*. Picking a different length while it's on restarts the timer from now.
- **Always visible.** In both modes a quiet notification shows that the screen is being kept on, counts down to when it turns off, and has a **Turn off** button.
- **Still-on reminder.** With ∞ picked, a reminder comes every 2 hours so a forgotten session doesn't drain your battery. It rides on the app's existing alarm, so it never wakes the phone. You can mute it under *Still-on reminders* in the app's notification settings.
- **Turn off on low battery.** On by default. It turns itself off at 20% unless the phone is charging. Pick Off, 5, 10, 15, 20 or 30% in the *Battery guard* row; it says in plain words what it will do.
- **Restarts are handled.** A restart always counts as off, and your own timeout is restored as soon as the phone starts. This also works on phones that block apps from starting at boot.
- **Start when phone turns on.** Off by default. Turn it on and Screen On starts again by itself every time the phone powers on, using your chosen method and timer. Phones that block apps from starting at boot simply stay off.
- **Dim the screen.** Off by default (it starts at 30% once turned on). Open *Dim screen* and tap or slide along the bar to Off, 10, 20, 30, 40, 50 or 70%; the bar fills up to your level, and while you hold it the app shows that level on screen, and every session then runs at that brightness. Auto-brightness pauses for the session. When the session ends, your brightness and auto-brightness come back as they were, unless you changed the brightness yourself in the meantime, in which case your new setting is kept. Needs settings access in both methods. Dimming never brightens: if your brightness is already below the dim level, it's left as it is. You can also pick a level right from the notification: expand it and tap Off or a percentage on the same bar.
- **Easy to scan.** Three parts: the status card, the session length, and a list of settings. Each setting is one row showing its current value; tap *Method*, *Dim screen* or *Battery guard* to open its control underneath. If something needs a permission, a short notice with **Allow** appears with that setting.
- **Light, dark or automatic.** The round button next to the title switches between a light theme, a dark theme, and following the system (the default). Your choice is remembered.
- **Your timeout, untouched.** Screen On saves the exact timeout you had and puts it back. If you change the timeout yourself while it's on, it keeps your new choice.
- **Light on battery and memory.** Nothing wakes the phone while the screen is off.

## Two ways to stay awake

| Method | How it works | Background cost |
|---|---|---|
| **Timeout** | Raises the system screen timeout to its maximum, then puts your own timeout back when it turns off. | None. Nothing runs. |
| **Wake lock** | A tiny foreground service holds the screen awake and leaves your timeout alone. It releases the lock whenever the screen is off. | A small service while on |

<p align="center">
  <img src="docs/images/notification.png" width="420" alt="Screen On notification, expanded: when it turns off, a countdown, the dim bar and a Turn off button" />
</p>

### Permissions

- **Modify system settings** (Timeout mode). The app opens the right settings screen the first time you use it.
- **Alarms & reminders** (optional, Android 12+). This lets the timer end on the minute in Timeout mode. If it's missing, a "Timer may end a few minutes late · Allow" notice appears under the timer lengths. Wake lock mode doesn't need it.
- **Notifications** (optional, Android 13+). Asked once, the first time you turn it on. Used for the status notification and the still-on reminder. Both modes work without it.

## Quick Settings tile

<p align="center">
  <img src="docs/images/tile.png" width="420" alt="Keep screen on tile in Quick Settings, showing when the timer ends" />
</p>

**Android 13 and newer:** tap **Add** in the *Shortcut* row at the bottom of the app and confirm. The row goes away once the tile is added.

**Any version:**

1. Swipe down twice from the top of the screen to open Quick Settings.
2. Tap the **pencil** (edit) icon.
3. Find **Keep screen on** (the ∞ icon) and drag it into your tiles.
4. Tap **Done**.

Tap the tile to turn it on or off using the method and timer chosen in the app. While a timer is running, the tile shows when it ends. Long-press it to open the app.

## Download

Get the latest APK from [Releases](../../releases). Requires Android 7.0 or newer.

## Building

Open the project in Android Studio, or run `./gradlew assembleDebug`.

Development happens on `main`. Every push to `production` is tested and built by GitHub Actions. When `versionName` in `app/build.gradle.kts` is new, a signed APK is published as a GitHub release, with notes from `.github/release-notes/v<version>.md`. See [`.github/workflows/release.yml`](.github/workflows/release.yml).

Graphics and text for a Google Play listing are in [`docs/play-store`](docs/play-store).
