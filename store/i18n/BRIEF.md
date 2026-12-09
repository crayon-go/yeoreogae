# Translation brief — Multi Apps (Korean name 여러개)

Android app that runs apps already installed on the phone in separate "spaces" (app cloning / dual apps), so a user can use several accounts of the same app without logging out. Play flavor shows AdMob ads. Source language for wording: **English** (`values/`), with Korean (`values-ko/`) as the original intent when English is ambiguous.

## Files to write per language (qualifier `<q>`)

1. `app/src/main/res/values-<q>/strings.xml`, `strings_common.xml`, `strings_home.xml`, `strings_screens.xml`, `strings_docs.xml`
   - exactly the same `<string>`, `<plurals>`, `<string-array>` names as the English files in `app/src/main/res/values/` (do not copy `translatable="false"` entries; there may be none)
   - do not translate colors.xml / themes.xml
2. `engine/Bcore/src/main/res/values-<q>/strings.xml` — only the 4 `yrg_*` strings of `engine/Bcore/src/main/res/values/strings.xml`
3. `store/i18n/<play-lang>.json` — Play store texts, schema below

## Rules

- Keep the brand **"Multi Apps"** untranslated (Latin letters) everywhere. Keep Google, Google Play, AdMob, Android untranslated.
- Use the words Android itself uses in that language for system things (home screen, notifications, force stop, clear cache, screen lock, fingerprint, dark mode, settings, storage).
- Pick ONE natural word for "space" (the isolated copy of an app) and use it consistently; same for "original app".
- Tone: friendly, short, plain; like a well-made consumer app. Buttons and labels about as short as the English (screens are narrow). No exclamation marks unless the English has them.
- Placeholders (`%1$s`, `%1$d`, `%2$s`…) must be kept exactly, same count, same numbers. Grammar may reorder them.
- Android XML escaping: apostrophe `\'`, double quote `\"`, a leading `@` or `?` must be escaped, `&` → `&amp;`, `<` → `&lt;`. Keep `\n` where the English has it. Keep any `<xliff:g>` or HTML tags if present.
- Plurals: include the CLDR categories the language needs:
  ja, zh, th, vi, id(in): `other` only · de, tr: `one`, `other` · fr, es, it, pt: `one`, `many`, `other` (`many` same text as `other`) · ru: `one`, `few`, `many`, `other`.
- File header comment: one short line in English like `<!-- Japanese. Keys must match values/ -->`.
- Legal document bodies are not in resources (in-app they fall back to English) — only translate the titles in strings_docs.xml.
- Do not touch any other file. Do not run gradle builds (the lead will build). Do not commit.

## Verification (run before finishing)

```
python3 -I tools/i18n-verify.py <q>
```
It checks XML parses, key parity with English, placeholder parity, plural categories. Fix everything it reports.

## store/i18n/<play-lang>.json schema

```json
{
  "lang": "ja-JP",
  "title": "Multi Apps - …",            // ≤ 30 characters, starts with "Multi Apps - " + localized "Multiple Accounts" (or the closest natural short phrase)
  "short": "…",                          // ≤ 80 characters, from the English short description; NO other companies' app names
  "full": "…",                           // translation of the English full description in store/listing.md (section 'English listing' → Full description). Keep the ■ headers and · bullets, keep every fact (ads, AdMob, 10 minutes, privacy). ≤ 4000 chars
  "release_notes_1_4_2": "…",           // ≤ 500 chars, from 'Release notes 1.4.2 (16)'; replace the first bullet with "<this language> is now supported" style line, and the last bullet ("In English, the app is now called 'Multi Apps'") with "The app is now called 'Multi Apps'" in this language
  "shots": [                             // captions drawn on the 5 store screenshots; title has exactly one \n line break, both lines short (≤ ~14 CJK chars or ~22 Latin chars per line); sub ≤ ~45 Latin / ~28 CJK chars, one line
    {"id": "home",      "title": "…\n…", "sub": "…"},
    {"id": "create",    "title": "…\n…", "sub": "…"},
    {"id": "sheet",     "title": "…\n…", "sub": "…"},
    {"id": "home_dark", "title": "…\n…", "sub": "…"},
    {"id": "welcome",   "title": "…\n…", "sub": "…"}
  ],
  "glossary": {"space": "…", "original app": "…"}
}
```
English captions for reference (tools/store/make_screenshots.py SHOTS_EN):
- home: "Same app,\nseparate accounts" / "Stop logging out to switch between work and personal"
- create: "Pick an app,\nchoose how many" / "Each space starts empty, so you sign in separately"
- sheet: "Shortcuts & alerts\nfor every space" / "Open from home; alerts show which space"
- home_dark: "Easy on the eyes\nat night" / "Follow your device setting or pick a theme yourself"
- welcome: "No sign-up.\nStays on your phone" / "No personal data collected; spaces stay on device"
The json must be valid JSON (no comments).
