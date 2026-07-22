<p align="center">
  <img src="assets/banner.png" alt="Claude Limit Widget" width="100%" />
</p>

<p align="center">
  <b>English</b> · <a href="README.pt-BR.md">Português (BR)</a>
</p>

<p align="center">
  <a href="https://github.com/NONATO-03/claude-limit-widget/actions/workflows/android.yml"><img src="https://github.com/NONATO-03/claude-limit-widget/actions/workflows/android.yml/badge.svg" alt="Build APK" /></a>
  <img src="https://img.shields.io/badge/platform-Android%208%2B-3DDC84?logo=android&logoColor=white" alt="Android 8+" />
  <img src="https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/license-MIT-D97757" alt="MIT" />
</p>

# Claude Limit Widget

An Android home-screen widget that shows your **Claude Code** usage limits at a glance:

- **Session** — the rolling 5-hour window, with its reset time
- **Weekly** — the rolling 7-day window, with its reset time

It reads the same numbers as Claude Code's own `/usage` command, and the design is
pure Claude: warm cream, soft ink, terracotta meters, serif accents, a hand-drawn
spark, and a status line written in Claude's editorial voice.

## Screenshots

| Light | Dark (running hot) |
| :---: | :---: |
| ![Widget in light mode](assets/widget-light.png) | ![Widget in dark mode](assets/widget-dark.png) |

## Features

- 📊 **Both limits, live** — session (5 h) and weekly (7 d) utilization with reset times
- 🎨 **Claude theme end-to-end** — cream `#FAF9F5`, ink `#141413`, terracotta `#D97757`; dark mode follows Claude's charcoal `#262624` automatically
- 🔥 **Heat states** — meters and percentages turn deep red at 85 %+, and the status line shifts with usage: *"All quiet — plenty of headroom." → "Warming up nicely." → "Running hot — pace yourself." → "Redline — a limit is imminent."*
- 🔄 **Auto refresh** — every 30 minutes via WorkManager, plus a manual ⟳ button
- 📴 **Offline-friendly** — results are cached; when offline or when the API throttles, the widget shows cached numbers with a note instead of hammering the endpoint
- 🪶 **Tiny** — no third-party runtime dependencies beyond AndroidX core + WorkManager

## How it works

The widget calls Anthropic's OAuth usage endpoint —
`GET https://api.anthropic.com/api/oauth/usage` with the
`anthropic-beta: oauth-2025-04-20` header — using your Claude Code OAuth token.
The response contains `five_hour` and `seven_day` objects, each with
`utilization` (0–100) and `resets_at`. That's exactly what Claude Code's
`/usage` command shows.

> **Important:** this needs the token that **Claude Code (the terminal CLI)**
> stores when you sign in with your Claude subscription. It is *not* the
> developer API key from the Console, and there is no way to read these limits
> from a plain claude.ai web session — the numbers only exist behind Claude
> Code's own token.

## Getting started

### 1. Requirements

- An Android 8.0+ phone
- A Claude **Pro/Max subscription**, signed into **Claude Code** on any computer

### 2. Install the app

Grab `claude-limit-widget-debug` from the latest
[**Build APK** workflow run](https://github.com/NONATO-03/claude-limit-widget/actions)
(unzip → install the APK), or build from source (below).

### 3. Copy your token

On the machine where Claude Code is signed in:

| OS | Where |
| --- | --- |
| **Windows** | `%USERPROFILE%\.claude\.credentials.json` → `claudeAiOauth.accessToken` |
| **Linux / WSL** | `~/.claude/.credentials.json` → `claudeAiOauth.accessToken` |
| **macOS** | Keychain Access → search *"Claude Code-credentials"* |

One-liner on Windows (PowerShell):

```powershell
(Get-Content "$env:USERPROFILE\.claude\.credentials.json" | ConvertFrom-Json).claudeAiOauth.accessToken
```

One-liner on Linux / WSL / macOS-with-jq:

```sh
jq -r '.claudeAiOauth.accessToken' ~/.claude/.credentials.json
```

### 4. Add the widget

Long-press your home screen → *Widgets* → **Claude Code limits** → paste the
token → **Save & refresh**. Done.

> ⚠️ **Tokens expire after a few hours.** If the widget says the token was
> rejected, open Claude Code, send it any message (that refreshes the stored
> token), then copy and paste the new token. Treat the token like a password —
> it stays in the app's private storage and is only ever sent to
> `api.anthropic.com`.

## Building from source

Open the project in Android Studio, or on the command line:

```sh
gradle :app:assembleDebug   # Gradle 8.7+, JDK 17, Android SDK 35
```

(No wrapper is checked in; Android Studio or `gradle wrapper` will set one up.)

## Project structure

```
app/src/main/
├── java/dev/nonato/claudelimits/
│   ├── ClaudeLimitWidget.kt   # AppWidgetProvider: renders the widget
│   ├── ConfigActivity.kt      # token entry screen
│   ├── UsageApi.kt            # calls the OAuth usage endpoint
│   ├── UsageWorker.kt         # WorkManager refresh (30 min + manual)
│   ├── Usage.kt               # data model + reset-time formatting
│   └── Prefs.kt               # token + cached usage storage
└── res/
    ├── layout/widget_claude_limits.xml   # the widget itself
    ├── drawable/ic_spark.xml             # hand-drawn spark homage
    └── values{,-night}/colors.xml        # Claude palette, light & dark
```

## Design palette

| Role | Light | Dark |
| --- | --- | --- |
| Background | `#FAF9F5` | `#262624` |
| Text | `#141413` | `#FAF9F5` |
| Accent / meters | `#D97757` | `#D97757` |
| Meter track | `#ECE9DF` | `#3B3A36` |
| Hot (≥ 85 %) | `#B0432F` | `#E0574B` |

## FAQ

**Why no "Sign in with Claude" button?**
Anthropic doesn't offer an OAuth flow for third-party apps; the login used by
Claude Code is private to it. Pasting the token Claude Code already holds is
the reliable path.

**The widget says the API is throttling.**
The usage endpoint rate-limits aggressively. The widget backs off and shows
cached data; it recovers on a later cycle by itself.

**Does this work with the free plan?**
Session/weekly limits are a subscription feature — with no subscription there
is nothing to display.

## Disclaimer

Unofficial hobby project — not affiliated with or endorsed by Anthropic.
The usage endpoint is undocumented and may change or disappear. The spark
mark in this app is an original hand-drawn homage, not Anthropic's asset.

## License

[MIT](LICENSE)
