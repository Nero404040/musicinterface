<p align="center"><img src="docs/banner.svg" width="100%" alt="Musicinterface, lock screen music player for Android: a pixel-art phone showing a music player on the lock screen, with floating notes and an animated equalizer"></p>

> 🚧 **In development.** Things may change or break between versions.

# Musicinterface

**A big, customizable music player on your Android lock screen, so you don't have to unlock your phone every time.**

Turn on *music mode* and whenever the screen comes on while music is on, a full player is already there over the lock screen: cover art, progress bar, play / pause / skip, your queue (*Up next*), output device, volume and a sleep timer. Swipe the cover to change songs, double-tap the sides to jump ±10 s. Close it with the ✕ and it stays off until you turn it on again from the quick settings tile.

Works with **any music app**: YouTube Music (official and ReVanced), **Spotify**, Apple Music, Deezer, Tidal, Amazon Music, SoundCloud… It controls whichever one is playing; if several are open, YouTube Music and Spotify go first. The queue (*Up next*) shows up only if the app shares it (YouTube Music does).

### Highlights

- 10 layouts (One UI card, spinning disc, big cover, glass, immersive, cassette, ring, minimal, visualizer and a **free layout** where you drag every piece where you want it).
- Every part is customizable on its own: background (blurred cover, aurora, mesh, stars, waves…), colors, progress bar style, buttons, fonts, sizes, corners, clock, animations and gestures.
- 30+ ready-made style packs, and you can save your own.
- Live preview while you customize.
- Spanish or English, following your phone's language.
- No account, no ads, no tracking. The only thing it downloads is the small cover art of the songs in your queue (from Google's image servers, over HTTPS).

## Download

Get the latest `musicinterface-vX.Y.Z.apk` from **[Releases](../../releases/latest)** and open it on your phone. Android will ask you to allow installing apps from your browser or file manager the first time.

Each release also includes `SHA256SUMS.txt` if you want to check the file.

**Requirements:** Android 12 or newer, and any music app. iPhone is not supported: iOS doesn't let apps draw over the lock screen or control other apps' music, not even Spotify's.

## Setup guide

> 📖 **Guía completa en español:** [docs/GUIA-ES.md](docs/GUIA-ES.md)

Menus have different names on every brand, so first do the **common steps**, then look up **your system** below.

### 1. Install the APK

1. On your phone, open **[Releases](../../releases/latest)** and download `musicinterface-vX.Y.Z.apk`.
2. Open the downloaded file. The first time, Android asks you to allow your browser (or file manager) to *install unknown apps* → allow it, go back and tap **Install**.
3. If Google Play Protect shows a warning ("unrecognized app"), tap **More details → Install anyway**. It appears because the app isn't on the Play Store.

### 2. Allow "restricted settings" (Android 13 and newer)

Android blocks notification access for apps installed from an APK until you allow it once:

1. Try step 3.1 below. If the switch is greyed out or you see **"Restricted setting"**, tap OK.
2. Go to **Settings → Apps → Music Interface**.
3. Tap the **⋮** menu (top right) → **Allow restricted settings** and confirm with your PIN/fingerprint.
4. Go back to step 3.1 — now the switch works.

(On some phones the ⋮ menu only appears after you've tried to enable the permission once.)

### 3. Grant the permissions (the app guides you)

Open **Music Interface**. Any missing permission appears as a card at the top with a button:

1. **Notification access** → find *Music Interface* in the list → turn it on → Allow. It's what lets the app see and control your music app. It doesn't read or store your notifications.
2. **Notifications** → Allow. Used for a split second to open the player when the screen turns on; nothing is shown to you.
3. **Full-screen notifications** (Android 14+) → turn on *Allow full-screen notifications* for Music Interface. This is what lets the player appear over the lock screen.

### 4. Turn it on

- In the app, switch on **Lock screen music**, or
- add the **Lock screen music** tile to quick settings and use it from the lock screen (it works without unlocking).

Play something in your music app, lock the phone, turn the screen on. The ✕ on the player turns the mode off until you switch it on again.

### 5. Your system

Most problems come from battery savers that close background apps. Follow the section for your phone.

<details>
<summary><b>Samsung — One UI</b></summary>

- **Battery:** Settings → Apps → Music Interface → Battery → **Unrestricted**.
- **Sleeping apps:** Settings → Battery (or *Device care → Battery*) → **Background usage limits** → make sure Music Interface is **not** in *Sleeping apps* or *Deep sleeping apps*. Optionally add it to **Never sleeping apps**.
- **Full-screen notifications:** Settings → Apps → Music Interface → *Full-screen notifications* (or *Appear on top / Special access → Full-screen notifications*) → on.
- **Restricted settings:** Settings → Apps → Music Interface → ⋮ → *Allow restricted settings*.
- **Quick settings tile:** swipe down twice → tap ✏️ (*Edit*) → drag **Lock screen music** into your tiles.
- **Lock screen:** Settings → Lock screen → make sure the lock screen type isn't *None* (the player shows over the lock screen; with *None* there is no lock screen).
- Note: One UI's own media card (Now Bar) keeps working; Music Interface just shows a bigger player on top.

</details>

<details>
<summary><b>Google Pixel and stock Android (Android One, emulators…)</b></summary>

- **Battery:** Settings → Apps → Music Interface → **App battery usage** → **Unrestricted**.
- **Full-screen notifications:** Settings → Apps → Special app access → **Full-screen notifications** → Music Interface → on.
- **Notification access:** Settings → Notifications → **Device & app notifications** → Music Interface → on.
- **Restricted settings:** Settings → Apps → Music Interface → ⋮ → *Allow restricted settings*.
- **Tile:** swipe down twice → ✏️ → drag **Lock screen music**.

</details>

<details>
<summary><b>Xiaomi, Redmi, POCO — HyperOS / MIUI</b></summary>

Xiaomi is the strictest; do all of these:

- **Autostart:** Settings → Apps → Manage apps → Music Interface → **Autostart** → on.
- **Battery:** same screen → **Battery saver** → **No restrictions**.
- **Other permissions:** same screen → *Other permissions* → allow **Show on Lock screen** and **Display pop-up windows while running in the background** (without these the player cannot appear over the lock screen).
- **Notifications:** same screen → Notifications → allow, and allow *Lock screen* notifications.
- **Lock in recents:** open recent apps, long-press Music Interface → 🔒 **Lock**, so cleaning recents doesn't kill it.
- **Restricted settings (HyperOS 2 / Android 14+):** Manage apps → Music Interface → ⋮ → *Allow restricted settings*.
- **Tile:** swipe down from the top right → edit (✏️ / *Sort*) → add **Lock screen music**.

</details>

<details>
<summary><b>OnePlus, OPPO, realme — OxygenOS / ColorOS / realme UI</b></summary>

- **Battery:** Settings → Apps → App management → Music Interface → **Battery usage** → turn on **Allow background activity** and **Allow auto launch** (on some versions: *Battery → More settings → Optimize battery use → Don't optimize*).
- **Auto launch:** Settings → Apps → **Auto launch** → Music Interface → on.
- **Floating windows / lock screen:** App management → Music Interface → Permissions → allow *Display over other apps* if present.
- **Lock in recents:** recent apps → ⋮ or long-press on Music Interface → **Lock**.
- **Restricted settings:** App management → Music Interface → ⋮ → *Allow restricted settings*.

</details>

<details>
<summary><b>vivo, iQOO — Funtouch OS / OriginOS</b></summary>

- **Background:** Settings → Battery → **Background power consumption management** → Music Interface → **Allow**.
- **Autostart:** i Manager (or Settings → Apps) → **App manager → Autostart manager** → Music Interface → on.
- **Lock screen:** Settings → Apps → Music Interface → Permissions → allow **Display on lock screen** and **Display pop-up windows**.
- **Lock in recents:** recent apps → swipe down on Music Interface (lock icon).

</details>

<details>
<summary><b>Huawei, Honor — EMUI / MagicOS</b></summary>

- **App launch:** Settings → Battery → **App launch** → Music Interface → turn off *Manage automatically*, then turn on **Auto-launch, Secondary launch and Run in background**.
- **Battery optimization:** Settings → Apps → Music Interface → Battery → *Don't allow* optimization.
- **Lock screen:** App info → Notifications → allow *Lock screen notifications*.
- Note: Huawei phones without Google services can't run YouTube Music officially, but the app works with any other music app you have (Spotify, Huawei Music…).

</details>

<details>
<summary><b>Motorola (Hello UI / My UX), Nothing OS, Sony, ASUS, Fairphone and others</b></summary>

These are close to stock Android:

- **Battery:** Settings → Apps → Music Interface → Battery → **Unrestricted** (or *Don't optimize*).
- **Full-screen notifications:** Settings → Apps → Special app access → Full-screen notifications → on.
- **Restricted settings:** App info → ⋮ → *Allow restricted settings*.
- **ASUS:** also check *Mobile Manager → Auto-start manager*.
- **Sony:** also check Settings → Battery → *STAMINA mode* isn't restricting it.

</details>

### Troubleshooting

| Problem | Fix |
|---|---|
| The **Notification access** switch is greyed out | Allow *restricted settings* (step 2). |
| The player **never** appears | Check the three permission cards are gone in the app, *Lock screen music* is on and your music app has something loaded (playing or paused). |
| It **stops appearing after a while** | Battery saver killed it: follow your system's section, then open the app once. |
| It appears but **asks to unlock** when I touch it | Touch the player controls, not the empty background; the *Unlock* button is the only thing that unlocks. |
| Closed it with ✕ and it doesn't come back | That's intended: ✕ turns the mode off. Turn it on from the tile or the app. |
| Queue covers don't load | They need internet. Everything else works offline. |
| Want it gone for good | Turn off *Lock screen music* or uninstall the app. |

[dontkillmyapp.com](https://dontkillmyapp.com) has screenshots of these battery settings for almost every brand.

## Privacy

- Permissions: notification access (to control your music app), notifications and full-screen notifications (to open the player over the lock screen), internet (only for queue cover art).
- Nothing leaves your phone except the requests for those cover images to Google's image servers (HTTPS only, no cookies, no account).
- No analytics, no ads, no backups of your data.

## Build it yourself

```bash
./gradlew :app:assembleDebug
```

Release builds are signed in GitHub Actions when a `v*` tag is pushed; the signing key is never stored in this repository.

---

**🇪🇸 ¿Hablas español?** Lee la [guía completa en español](docs/GUIA-ES.md).
