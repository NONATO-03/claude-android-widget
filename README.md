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

An Android home-screen widget that shows your **Claude** usage limits at a glance —
the same limits shared by the Claude app, claude.ai and Claude Code.
**Sign in once with your Claude account; no key or token to copy.**

- **Session** — the rolling 5-hour window, with its reset time
- **Weekly** — the rolling 7-day window, with its reset time

It reads the same numbers as claude.ai's *Settings → Usage* page (and Claude Code's
`/usage`), and the design is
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
- 🔑 **No key needed** — tap *Sign in with Claude* and log in like in a browser; the widget keeps the session
- 📱 **Opens the Claude app** — tap the widget to jump straight into the official Claude app; ⚙ opens settings
- 🇧🇷 **English and Portuguese (BR)** — follows the phone's language
- 🔄 **Auto refresh** — every 30 minutes via WorkManager, plus a manual ⟳ button
- 📴 **Offline-friendly** — results are cached; when offline or when the API throttles, the widget shows cached numbers with a note instead of hammering the endpoint
- 🪶 **Tiny** — no third-party runtime dependencies beyond AndroidX core + WorkManager

## How it works

Tapping **Sign in with Claude** opens claude.ai inside the app. Once you're
logged in, the widget keeps that session (on the phone only) and reads
`GET https://claude.ai/api/organizations/{org}/usage` — the request behind
claude.ai's *Settings → Usage* page. It returns `five_hour` and `seven_day`
objects, each with `utilization` (0–100) and `resets_at`. If claude.ai's bot
check turns away a plain HTTP request, the app asks an invisible WebView
instead, which passes it like a normal browser.

> **Why not read the login from the Claude app directly?** Android keeps every
> app's data private to that app; no other app can read the Claude app's
> session without root. Signing in once here is the closest thing — same
> account, same limits — and tapping the widget opens the Claude app.

The old path still exists under *Advanced*: paste a Claude Code OAuth token and
the widget calls `GET https://api.anthropic.com/api/oauth/usage` instead.

## Getting started

1. **Requirements** — an Android 8.0+ phone and a Claude **Pro/Max** plan.
2. **Install** — grab `claude-limit-widget-debug` from the latest
   [**Build APK** workflow run](https://github.com/NONATO-03/claude-limit-widget/actions)
   (unzip → install the APK), or build from source (below).
3. **Add the widget** — long-press the home screen → *Widgets* → **Claude limits**.
4. **Sign in** — tap **Sign in with Claude** and log in with the account you use
   in the Claude app. Then **Done**.

Sign-in tips:

- Use **Continue with email**. Google blocks its own sign-in inside other apps
  (*"disallowed_useragent"*); if your Claude account is a Google one, type that
  same Gmail address — claude.ai matches accounts by email.
- If claude.ai emails you a **link** instead of a code, copy it and tap
  **Paste link** on the sign-in screen (or share the link to *Claude Limits*).
- If the widget ever says you were signed out, tap ⚙ → **Sign in again**.
  **Sign out** in settings wipes the session and cached numbers.

### Advanced: Claude Code token

If sign-in doesn't work for you, open *Advanced: use a Claude Code token instead*
in settings and paste the `accessToken` from a machine where Claude Code is
signed in:

| OS | Where |
| --- | --- |
| **Windows** | `%USERPROFILE%\.claude\.credentials.json` → `claudeAiOauth.accessToken` |
| **Linux / WSL** | `~/.claude/.credentials.json` → `claudeAiOauth.accessToken` |
| **macOS** | Keychain Access → search *"Claude Code-credentials"* |

```sh
jq -r '.claudeAiOauth.accessToken' ~/.claude/.credentials.json
```

These tokens expire after a few hours, which is why signing in is now the default.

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
│   ├── ConfigActivity.kt      # settings: sign in, sign out, advanced token
│   ├── LoginActivity.kt       # claude.ai sign-in in a WebView
│   ├── ClaudeApp.kt           # opens the official Claude app
│   ├── UsageApi.kt            # claude.ai usage + Claude Code token endpoint
│   ├── WebViewFetcher.kt      # browser-engine fallback for claude.ai
│   ├── UsageWorker.kt         # WorkManager refresh (30 min + manual)
│   ├── Usage.kt               # data model + reset-time formatting
│   └── Prefs.kt               # session/token + cached usage storage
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

**Is my login safe?**
The session stays in the app's private storage and in its own WebView, and is
only ever sent to `claude.ai`. **Sign out** deletes both.

**Can it use the Claude app's login without signing in again?**
No. Android sandboxes each app's data, so no other app can read it. You sign in
once here; the widget keeps the session until claude.ai ends it.

**The widget says the API is throttling.**
The usage endpoint rate-limits aggressively. The widget backs off and shows
cached data; it recovers on a later cycle by itself.

**Does this work with the free plan?**
Session/weekly limits are a subscription feature — with no subscription there
is nothing to display.

## Disclaimer

Unofficial hobby project — not affiliated with or endorsed by Anthropic.
The usage endpoints are undocumented and may change or disappear. The spark
mark in this app is an original hand-drawn homage, not Anthropic's asset.

## License

[MIT](LICENSE)
