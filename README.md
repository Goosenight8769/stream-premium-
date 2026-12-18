# Streamer Premium (Fabric, Minecraft 26.3)

A see-through **STREAM CHAT** overlay for your screen. It shows live Twitch and YouTube chat, with viewer counts in the top-right corner of the panel. A **green up arrow** shows when viewers go up and a **red down arrow** when they go down. You can change everything from **Mod Menu**.

## 1. Build the mod (one time)

You need **JDK 25** (for example, Temurin 25 from adoptium.net).

Open a terminal in this folder and run:

- Windows: `gradlew.bat build`
- Mac/Linux: `./gradlew build`

The first build downloads Minecraft and Fabric, so it takes a few minutes. When it's done, the mod is at:

`build/libs/streamer-premium-1.0.0.jar`

## 2. Install

Put these jars in your `.minecraft/mods` folder:

1. `streamer-premium-1.0.0.jar` (the one you just built)
2. **Fabric API** for 26.3
3. **Mod Menu** for 26.3 (needed for the settings button)

Launch Minecraft 26.3 with **Fabric Loader 0.20.1 or newer**.

## 3. Set it up

Open **Mods → Streamer Premium → the settings (gear) button**.

**Connections tab**
- **Twitch channel name**: just your channel name, like `voltburst321`. Chat is read-only and needs no login. The viewer count comes from decapi.me and updates every 30 seconds.
- **YouTube API key**: free to get. Go to console.cloud.google.com, create a project, enable **YouTube Data API v3**, then go to Credentials → Create API key.
- **YouTube channel ID**: the `UC...` ID from youtube.com/account_advanced.
- **YouTube video ID or link (optional)**: paste your live stream link here to skip searching for it. This saves a lot of quota.
- **YouTube check**: how often chat is checked. The free quota is 10,000 units a day. At 10 seconds you get about 5 hours of streaming a day; if you stream longer, raise it to 15–20s.
- **Demo mode**: fake chat and viewer changes, so you can test the look without being live.
- **Reconnect now**: reconnects right away.

**Look tab**: overlay on/off, which corner, offsets, width, number of messages, background see-through amount, message fade, how long the viewer arrow stays, header text, header/viewer count/icons/text shadow/border toggles.

Settings are saved to `config/streamerpremium.json`. Pressing F1 hides the overlay along with the rest of the HUD.

## If the build fails

Minecraft 26.3 is very new, and a few Minecraft class/method names may have changed. If `gradlew build` shows a compile error, copy the error text and send it to Claude to fix.
