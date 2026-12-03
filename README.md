# MR DEVIL Poetry

**Words that stay.**  
An unlimited-poetry Urdu Shayari & Poetry Android application crafted in Kotlin, Jetpack Compose, Material 3, Room DB, Paging 3, WorkManager, and optional Firebase Community.

**Developed by MR DEVIL**  
© MR DEVIL. All rights reserved.

---

## What's New in v2 (Unlimited Poetry Edition)

1. **Mega Classical Library (`tools/build_poetry.py` + GitHub Actions)**:
   - Automated pipeline (`.github/workflows/build-poetry.yml`) runs weekly or manually via **Actions → Run workflow**.
   - Harvests ONLY verified public-domain classical Urdu poets (`Mirza Ghalib`, `Allama Iqbal`, `Meer Taqi Meer`, `Dagh Dehlvi`, `Bahadur Shah Zafar`, `Momin Khan Momin`, `Sheikh Ibrahim Zauq`) from `amir9ume/urdu_ghazals_rekhta`, splits into deduplicated 2-line couplets (`ur` + matching `en` Roman Urdu), merges your original bundled seed poems, and commits `poetry.json` to the repo root.
   - Streaming HTTP download with `Range` resume + chunked `JsonReader` (500 rows per Room transaction) smoothly handles **10,000+ poems** with live progress (`Downloading library... 3,200 / 8,000`) and Paging 3 in **Explore**.

2. **Community Shayari Tab (Firebase Firestore + Anonymous Auth)**:
   - Readers publish original verses without login (`by <Display Name>`), browse **Newest** or **Trending**, Like, Copy, Save to Favorites, Share as Image Card, Report (`>= 3` reports auto-hidden), or Delete their own posts.
   - Daily rate limit of 5 posts/user/day, profanity & length moderation, plus a dedicated **Community Rules & Terms** screen.
   - Safe fallback: if `app/google-services.json` is not present yet, the Community tab shows **"Community not set up yet"** and every offline/AI feature keeps working normally.

3. **Gemini Studio: Fill Library & Auto-Grow**:
   - **Fill Library** in Studio runs a foreground WorkManager job to generate `10` / `20` / `50` / `100` original couplets across chosen categories in batches of 10 with ~4s pacing, automatic HTTP `429` backoff, Pause/Resume/Stop controls, and Urdu-text deduplication.
   - **Auto-grow library** toggle in Settings schedules a daily background task to add `5`, `10`, or `20` unique couplets per category.
   - **Export library as `poetry.json`** in Settings streams your entire Room archive to a shareable JSON file.

---

## Part A Setup: Generating Your Mega `poetry.json` on GitHub

1. Push this repository to GitHub (`main` branch).
2. Open your repo on GitHub → **Actions** tab → **Build Mega Poetry Library** → **Run workflow**.
3. Once finished, `poetry.json` will appear in your repo root (`https://raw.githubusercontent.com/<USERNAME>/<REPO>/main/poetry.json`).
4. Paste that raw URL into **Settings → Online + Offline Sync → Poetry JSON Feed URL** and tap **Sync Now**.

---

## Part B Setup: Enabling Community (Firebase Console → GitHub)

If you want to activate the **Community** tab:

1. Go to [Firebase Console](https://console.firebase.google.com/) and click **Create a project** (free Spark plan works).
2. **Enable Anonymous Authentication**:
   - In the left sidebar, open **Build → Authentication → Get started**.
   - Open the **Sign-in method** tab, click **Anonymous**, toggle **Enable**, and click **Save**.
3. **Create Cloud Firestore Database**:
   - Open **Build → Firestore Database → Create database**.
   - Choose **Start in production mode** and select your nearest region.
4. **Deploy Security Rules**:
   - Open the **Rules** tab inside Firestore Database.
   - Copy the entire contents of `firestore.rules` from this repository's root, paste it into the editor, and click **Publish**.
5. **Register the Android App & Download `google-services.json`**:
   - Open **Project Settings** (gear icon) → **Your apps → Add app → Android**.
   - Enter Android package name: `com.aistudio.mrdevilpoetry.qxtmvw` (must match `applicationId` in `app/build.gradle.kts`).
   - Download `google-services.json`.
6. **Commit `google-services.json` to GitHub**:
   - Place the downloaded file at `app/google-services.json` in this repository and push to `main`.
   - GitHub Actions (`.github/workflows/build.yml`) will automatically build a new APK with Community enabled!

---

## Build APK via GitHub Actions

1. Push to `main` (or trigger **Actions → Build Android APK → Run workflow**).
2. Open **Releases** on the right sidebar of your GitHub repository and download **`MR-DEVIL-Poetry.apk`**.
