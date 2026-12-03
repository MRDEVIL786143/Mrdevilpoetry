# MR DEVIL Poetry

**Words that stay.**  
An offline-first Urdu Shayari & Poetry Android application crafted in Kotlin, Jetpack Compose, Material 3, Room DB, and WorkManager.

**Developed by MR DEVIL**  
© MR DEVIL. All rights reserved.

---

## Features

- **154+ Bundled Original Urdu Poems** across 14 categories (`Sad`, `Dard/Udasi`, `Bewafai`, `Mohabbat/Romantic`, `Dosti`, `Funny/Mazahiya`, `Zindagi`, `Motivational`, `Dua/Islamic`, `Maa-Baap`, `Judai`, `Intezar`, `Attitude`, `Eid/Special`) and 4 forms (`2-line sher`, `4-line`, `ghazal`, `nazm`).
- **Authentic Typography**: Bundled `Noto Nastaliq Urdu` (RTL with generous line height so diacritics never clip), `Cormorant Garamond` serif for Roman Urdu, and `Plus Jakarta Sans` for UI.
- **Online + Offline Sync**: Automatically merges new or updated poetry from your GitHub raw JSON URL on launch and every 6 hours via WorkManager, while remaining 100% functional offline.
- **Reader & 6 Reading Themes**: Swipe between poems (`HorizontalPager`), customize font size and Nastaliq line spacing, toggle Roman Urdu, and switch between `Obsidian`, `Charcoal`, `Paper`, `Sepia`, `Midnight`, and `Crimson`.
- **Shareable Image Cards**: Render any poem onto 6 editorial card templates with a gold frame, `MR` monogram watermark, and `MR DEVIL` signature—ready to save to Gallery or share to WhatsApp/Instagram Status.
- **Offline Favorites & Named Collections**: Organize saved poetry into custom collections and export all favorites as formatted text.
- **Create My Own Notebook**: Write, save, style, and share your own original shayari locally.
- **Gemini 2.5 Flash Poetry Studio**: Optionally enter your personal Gemini API key in **Settings** (encrypted locally with `EncryptedSharedPreferences`) to generate 5 original Urdu + Roman Urdu shers by category and mood.
- **Daily "Poetry of the Day" Notification**: Choose your preferred daily reminder time in Settings.

---

## `poetry.json` Format (Adding Thousands More Poems)

Both the bundled `app/src/main/assets/poetry.json` and your remote GitHub sync file use a JSON array of objects with the exact fields below:

```json
[
  {
    "id": "mrd_sad_012",
    "category": "Sad",
    "type": "2-line sher",
    "urdu": "پہلا مصرع اردو میں یہاں لکھیں\nدوسرا مصرع اردو میں یہاں لکھیں",
    "roman": "Pehla misra Roman Urdu mein yahan likhein\nDoosra misra Roman Urdu mein yahan likhein",
    "author": "MR DEVIL",
    "dateAdded": "2026-12-02",
    "isFavorite": false
  }
]
```

### Field Reference

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | `string` | Yes | Unique stable ID (e.g. `"mrd_sad_012"`). Used to merge updates without overwriting user favorites. |
| `category` | `string` | Yes | One of: `Sad`, `Dard/Udasi`, `Bewafai`, `Mohabbat/Romantic`, `Dosti`, `Funny/Mazahiya`, `Zindagi`, `Motivational`, `Dua/Islamic`, `Maa-Baap`, `Judai`, `Intezar`, `Attitude`, `Eid/Special`. |
| `type` | `string` | Yes | One of: `2-line sher`, `4-line`, `ghazal`, `nazm`. |
| `urdu` | `string` | Yes | Urdu script text. Separate lines with `\n`. |
| `roman` | `string` | Optional | Roman Urdu transliteration. Separate lines with `\n`. |
| `author` | `string` | Optional | Defaults to `"MR DEVIL"`. |
| `dateAdded` | `string` | Optional | ISO date `"YYYY-MM-DD"` used for `Newest` sorting. |
| `isFavorite` | `boolean` | Optional | Defaults to `false` (existing user favorites are always preserved during sync). |

### Configuring Remote Sync

1. Host your `poetry.json` in a GitHub repository (e.g. `https://raw.githubusercontent.com/<USERNAME>/<REPO>/main/poetry.json`).
2. Open **Settings → Online + Offline Sync** in the app, paste your raw URL, and tap **Save URL** / **Sync Now**.

---

## Upload to GitHub & Download Your APK

1. **Create a new repository** on GitHub (e.g. `MR-DEVIL-Poetry`).
2. **Push this project** to the `main` branch:
   ```bash
   git init
   git add .
   git commit -m "Initial commit: MR DEVIL Poetry"
   git branch -M main
   git remote add origin https://github.com/<YOUR_USERNAME>/<YOUR_REPO>.git
   git push -u origin main
   ```
3. GitHub Actions (`.github/workflows/build.yml`) will automatically build the app on every push to `main` (or manually via the **Actions** tab → **Run workflow**).
4. **Find and download your APK**:
   - Open your repository's **Code** tab on GitHub.
   - Look at the right sidebar (or top section on mobile) and click **Releases**.
   - Under the latest release (`v1`, `v2`, ...), download **`MR-DEVIL-Poetry.apk`** and install it on your Android device.
