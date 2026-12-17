# SwipeClean

An open-source, zero-BS Android photo and video cleaner built for personal use as an offline alternative to [SwipeGuru](https://play.google.com/store/apps/details?id=com.swipe.guru) — minus the AI gimmicks, subscriptions, ads, cloud sync, and everything else nobody asked for.

**[Download Latest APK (Direct)](https://github.com/ArunBalajiR/SwipeClean/releases/latest/download/SwipeClean.apk)** · **[All Releases](https://github.com/ArunBalajiR/SwipeClean/releases)**

---

## Why This Exists

Every "swipe to clean your gallery" app on the Play Store eventually turns into the same circus:
- *"Let our AI analyze your memories!"* (No thanks, I can tell a blurry thumb photo from a keeper by myself.)
- *"Start your 7-day free trial to delete more than 20 photos!"* (Hard pass.)
- Ads between swipes, cloud upsells, trackers, and "duplicate scanners" that burn battery in the background.
- Completely ignoring WhatsApp Videos, Telegram, and Downloads while only showing your Camera roll.

**SwipeClean** does one job: shows your photos and videos across **every** folder on your phone, lets you swipe left or right fast, and deletes your junk in one single tap.

It doesn't even declare Android's `INTERNET` permission. Even if it wanted to spy on you, the OS won't let it.

---

## Screenshots

| By Month | By Folder (Biggest First) | Swipe Deck | Trash Queue |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/home_month.png" width="200" /> | <img src="docs/screenshots/home_folder.png" width="200" /> | <img src="docs/screenshots/swipe_deck.png" width="200" /> | <img src="docs/screenshots/trash_queue.png" width="200" /> |

---

## What It Actually Does

- **Scans Every Folder on Your Phone:** Not just `DCIM/Camera`. Finds `WhatsApp Images`, `WhatsApp Video`, `Screenshots`, `Screen Recordings`, `Downloads`, `Telegram`, `Instagram`, and every other random folder hoarding gigabytes.
- **Two Clean Views:**
  - **By Month** — e.g. `Dec 2026 • 214 items • 840 MB` with a progress bar so you see what's left.
  - **By Folder** — sorted largest-first so the biggest storage hogs sit right at the top.
- **Largest Files First Chip:** Toggle it when your storage is at 99% and you want to nuke 2 GB screen recordings first instead of 40 KB memes.
- **Smooth Swipe Deck:**
  - **Swipe Right** → Keep.
  - **Swipe Left** → Stage in **Trash Queue** (nothing is deleted yet).
  - **Undo** → Instantly pulls back your last swipe if your thumb slipped.
  - **Videos Auto-Play Muted:** Tap to mute/unmute, drag the bar to scrub, no forced cropping.
- **One-Prompt Batch Delete:** Open `Trash Queue (N items • X MB)`, uncheck anything you swiped left by mistake, and hit **Delete All**. Android asks for confirmation **once** for the entire batch and moves them to your device's Trash.
- **Remembers Where You Stopped:** Close the app halfway through a folder and reopen it later—you'll pick up right at the next unreviewed photo. Want a do-over? Hit the reset icon on any month or folder.

---

## What It Intentionally Does *Not* Have

- Zero AI / ML photo scoring
- Zero ads or paywalls
- Zero cloud sync or accounts
- Zero analytics or crash trackers
- Zero `INTERNET` permission

---

## Install the APK

1. Download **[SwipeClean.apk](https://github.com/ArunBalajiR/SwipeClean/releases/latest/download/SwipeClean.apk)** on your Android phone (Android 8.0+ / recommended Android 11+ for single-prompt batch Trash).
2. Tap the downloaded APK and allow **"Install unknown apps"** if prompted.
3. Grant **Photos and videos** permission when it opens (this is only used locally on your device to read and trash your media).

---

## Build From Source (Optional)

Requires JDK 17 and Android SDK (API 34):

```bash
git clone https://github.com/ArunBalajiR/SwipeClean.git
cd SwipeClean
./gradlew assembleRelease
```

The signed APK is output to `app/build/outputs/apk/release/app-release.apk`.

---

## Built Between Sets (Credits)

> **Fun fact:** This entire app was built from a single one-shot prompt from my phone *while working out at the gym*—no laptop in sight, just resting between sets.

Made possible by:
- **Antigravity CLI** — wrote, built, tested, and packaged the entire app from one prompt.
- **Orca** — kept the mobile terminal session running right from my phone.
- **Tailscale** — bridged my Pixel 7 to my Mac over a private tailnet so I could prompt, debug, and beam the APK straight to my phone mid-workout.

---

## License

MIT — built for personal sanity. Do whatever you want with it.
