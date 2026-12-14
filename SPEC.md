# Firstfruits: spec

> "Honour the LORD with thy substance, and with the firstfruits of all thine increase." Proverbs 3:9

Firstfruits gives God the first of your day. Until you've read your Bible and prayed,
the apps you choose (TikTok, Instagram, YouTube and anything else you pick) stay locked.
Once both are done, everything opens until the next morning.

Package: `com.novasec.firstfruits` · Android 8.0+ (minSdk 26) · Kotlin + Jetpack Compose.
Works fully offline. The King James Version (public domain) is bundled.

## 1. The daily cycle

- A "day" starts at the **reset hour** (default 4:00 AM), so late nights still count as the old day.
- Each day starts locked. Two things unlock it:
  1. **Read** today's chapters (default 1) from your reading plan.
  2. **Pray** for the prayer time you chose (default 5 minutes).
- When both are done the day is **complete**: blocked apps open until the next reset,
  the streak grows, and the lock screen turns into a "well done" card.

## 2. Blocking

- An Android **Accessibility service** ("Firstfruits guard") watches which app comes to the
  front. It only looks at the app's package name; it never reads screen text.
- If the app is on your blocked list and today isn't complete, Firstfruits shows its
  **rest screen** on top. Back or "Go home" returns to the home screen.
- Suggested apps are pre-ticked on first run if installed: TikTok, Instagram, Threads,
  Facebook, YouTube, X, Snapchat, Reddit, Pinterest, Likee. Any installed app can be added.
- **Commitment lock** (on by default): while today isn't complete you can add apps and raise
  goals, but you can't remove apps, lower goals or turn the commitment lock off.

## 3. Reading

- A sequential plan through the Bible from any starting book (default: Matthew).
- The chapter is shown in a calm serif layout, verse numbers small, one verse per line.
- A chapter counts as read only when **both**:
  - you've scrolled to the end, and
  - you've spent at least half its normal reading time on the page (about 240 words a
    minute, minimum 1 minute). The timer only runs while the app is open on that page.
- After the day's chapters, you write a **takeaway**: one line on what stood out
  (at least 12 characters). It goes into your journal.

## 4. Prayer

A guided **ACTS** prayer, one step at a time, with a gentle timer:

1. **Adoration**: praise God for who He is (with a Psalm line).
2. **Confession**: be honest about where you fell short (1 John 1:9).
3. **Thanksgiving**: name things you're thankful for today.
4. **Supplication**: pray for others and yourself; your **prayer list** is shown here.

- The screen stays on during prayer and the timer runs while it's open.
- "Amen" unlocks once the prayer time is reached; a soft tone marks the moment.
- Optional prayer note goes to the journal.
- **Prayer list**: add people and needs, mark them answered (the date is kept, so you
  can look back at answered prayers).

## 5. Rest screen (shown over blocked apps)

- Warm dawn background, the **verse of the day**, and two checkmarks: Read, Pray.
- "Open my Bible" goes straight to the next step.
- **Emergency access** (for real needs, like a message you must answer): wait 30 seconds
  with the verse on screen, then type "I will come back to God today". That opens only
  that app for 10 minutes. Twice a day at most; every use is recorded in the history.

## 6. Streaks and history

- Streak of complete days, best streak, total chapters read, total minutes prayed.
- Last 4 weeks shown as dots: complete, partial, missed.
- Emergency unlocks are shown honestly but don't break the streak.

## 7. Reminders

- A daily morning reminder (default 6:00 AM) with the verse of the day.
- Re-scheduled after the phone restarts.

## 8. Setup flow

1. Pick apps to lock.
2. Android 13+: sideloaded apps need **App info > ⋮ > Allow restricted settings** before an
   accessibility service can be turned on. The app links straight to App info.
3. Turn on **Firstfruits guard** in Accessibility settings.
4. Allow notifications (Android 13+).
5. Choose start book, chapters per day, prayer minutes.

## 9. Limits (honest)

- Anyone holding the phone can still turn the guard off in Accessibility settings or
  uninstall the app. Firstfruits is a commitment aid, not a parental control.
- Websites in a browser (tiktok.com etc.) aren't blocked; add the browser if needed.

## 10. Build

- No Android SDK needed locally: GitHub Actions builds on every push to `main`, runs
  unit tests, publishes the APK to the `latest` pre-release, then runs an Android 14
  emulator check (lock appears over a blocked app, unlock after completion) and attaches
  screenshots to the same release.
- APK is signed with a fixed key in `keystore/` so each new build installs over the last.
