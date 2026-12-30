<div align="center">

# 书声 · BookSpeech

**An e-book reader that reads to you — with a voice you host yourself.**

Free and open source · Android 12 or newer · [简体中文](README.zh-CN.md)

</div>

<br />

Open a book, press play, and it reads aloud. The voice is not baked into the phone: it is made by a speech server **you** run, and the app streams it a paragraph at a time as you listen. Point it at any OpenAI-compatible text-to-speech endpoint — the defaults here are tuned for [mimo2.5-tts](#the-speech-server) — and your books never leave your device except for the passage being read.

When you'd rather read for yourself, press pause. It's a quiet e-book again, open at the paragraph you had just heard.

<br />

## What it does

- **Reads aloud, hands-free.** The page follows the voice; the paragraph being read is lit. Tap any paragraph to hear it from there. The voice keeps going with the screen off, and you can pause or skip from your headphones or the lock screen.
- **Your shelf, your stars.** Sort by recency or by title, run a finger down the A–Z, narrow the shelf by star. Give a book one of seven star colours, or none.
- **A reader, too.** Warm grey on near-black at night, dark ink on warm paper by day, switching along with your phone. English books are set in Literata. Tables of contents, footnotes and the ads stamped into web novels are cleared out when you import, so what you see and hear is the story.
- **Sleep timer.** Set it and the current paragraph finishes before the voice stops.
- **It remembers.** Progress is kept per book; opening one lands you where you left off.

Opens EPUB, MOBI, AZW3 and TXT.

<br />

## What this fork set out to do

- The voice is made by a speech server **you** run yourself — nothing is downloaded or run on the phone: no multi-gigabyte model, no native engine.
- Import a book (EPUB, MOBI, AZW3 or TXT), open it, press play: the page follows the voice, and it keeps reading with the screen off.
- The app is compiled by GitHub Actions alone — no build environment on your own machine; download the finished `.apk` from the workflow run.
- Everything else stays as Baybook intended: reader, shelf, glass design.

<br />

## Privacy

Your books and your progress stay on your phone. There is no account, no analytics, no ads.

The app goes online for one thing: asking **your** speech server for the voice. Only the passage being read is sent, to the address you configure. Nothing is sent anywhere else, and the audio you've heard is cached on the device so a chapter you've listened to doesn't ask again.

<br />

## Getting started

1. Install the `.apk` — download it from the [Releases](../../releases) page, or from any workflow run's artifacts (see below).
2. Run a speech server you can reach from the phone (see [The speech server](#the-speech-server)).
3. In the app, open **Settings → Speech server** and enter the server's address, model and voice.
4. Tap **＋** to add your books, then open one and press play.

<br />

## The speech server

BookSpeech talks to any server that exposes an OpenAI-compatible speech endpoint:

```
POST {baseUrl}/audio/speech
Content-Type: application/json

{ "model": "...", "input": "...", "voice": "...", "response_format": "pcm" }
```

The response body is raw 16-bit mono PCM at 24 kHz, streamed back as it is generated. An `Authorization: Bearer <key>` header is sent when you fill in the API key field.

In **Settings → Speech server** you set:

| Field | Meaning | Default |
| --- | --- | --- |
| Server address | Base URL; `/audio/speech` is appended | _(none — required)_ |
| Model | The model name the server expects | `mimo2.5-tts` |
| Voice | The voice name the server expects | `alloy` |
| API key | Sent as a bearer token, if your server needs one | _(optional)_ |

For example, a server on your LAN at `http://192.168.1.2:5000` is entered as `http://192.168.1.2:5000`. The app permits plain HTTP so a server on a private network works without certificates.

<br />

## Built on

BookSpeech is a fork of [Baybook](https://github.com/kyoro1123/baybook) by kyoro1123. Baybook's reader, shelf, text pipeline and glass design are all still here; this fork replaces the on-device voice and translation with a speech server you run yourself, which drops the native engines and the multi-gigabyte model download entirely.

Other work it builds on:

- The English typeface: [Literata](https://github.com/googlefonts/literata), SIL Open Font License
- The lens in the glass: after [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) by Kyant, Apache License 2.0
- The foil covers: ported from [pokemon-cards-css](https://github.com/simeydotme/pokemon-cards-css) by Simon Goellner, GPL-3.0
- MOBI and AZW3 support: ported from [foliate-js](https://github.com/johnfactotum/foliate-js), MIT License

Fonts and covers belong to their respective authors.

<br />

<details>
<summary><b>For developers</b></summary>

<br />

**This project is built by GitHub Actions only — there is no local build step.** Push your changes and CI does the rest:

1. Push to any branch and the **Android** workflow runs the unit tests, lint and `assembleDebug`.
2. When the run goes green, open it and download the **`bookspeech-debug-…`** artifact — the zip holds the installable `.apk`, plus a `screenshots-…` artifact with a render of every screen.
3. If a run fails, it files an issue with an excerpt of the error, so the failure is easy to pick up.
4. Push a tag like `v1.0.0` to build a signed release and publish it.

The code is plain Kotlin — no NDK, no CMake, no native engines; the voice lives on a server, not in the app. Signing uses the repository secrets `BOOKSPEECH_KEYSTORE_B64`, `BOOKSPEECH_KEYSTORE_PASSWORD` and `BOOKSPEECH_KEY_ALIAS`; without them the runner's debug key is used.

Switching the app's language needs Android 13; on older phones the system language applies.

</details>

<br />

BookSpeech is free software under the [GPL-3.0](LICENSE). Use it, change it and share it; if you pass on a version of your own, its source has to be open under the same licence.
