# ASCEND: your life, leveled up

A futuristic personal growth app for Android (built for the Samsung S26 Ultra + Huawei Watch D3).

## What's inside (Version 1)

| Tab | What it does |
|---|---|
| **Today** | Daily Power ring, level/XP, quick actions (+250 ml water, meal, workout, study), today's habits, learning missions, weekly challenge |
| **Learn** | Courses with progress ring, start → target date, pace ("3 lessons behind"), focus timer (15/25/45 min), daily log with notes + key takeaways |
| **Health** | *Exercise*: steps ring, 7-day chart, workouts (watch + manual) · *Diet*: calorie ring, protein, animated water orb, one-tap saved meals · *Body*: weight trend, sleep chart, resting heart rate, blood pressure |
| **Habits** | Build & break habits, streaks with 1 grace day/week, +/− counters, 28-day heatmap, automatic screen time, slip triggers |
| **Ascend** | Levels & XP, weekly comfort-zone challenge (fear before → after), courage log, weekly review, insights, achievements |

Everything is stored privately on your phone. Back it up any time from **Today → ⚙ Settings → Export backup**.

---

## Install it on your phone (about 20 minutes, one time)

### 1. Install Android Studio (free)
Download from **developer.android.com/studio** and install with default settings.

### 2. Open the project
1. Unzip `Ascend.zip`.
2. Android Studio → **Open** → select the `Ascend` folder.
3. Wait for "Gradle sync" to finish (first time downloads a few hundred MB).
   *If Studio offers to upgrade the Android Gradle Plugin, accept it.*

### 3. Prepare your S26 Ultra
1. **Settings → About phone → Software information** → tap **Build number** 7 times (enables Developer options).
2. **Settings → Developer options** → turn on **USB debugging**.
3. Connect the phone with a USB cable and tap **Allow** on the phone.

### 4. Run
Select your phone at the top of Android Studio and press the green **▶ Run** button.
Ascend installs and opens on your phone. Done!

> **No computer setup?** Push this folder to a GitHub repository. The included workflow
> (`.github/workflows/build-apk.yml`) builds the APK in the cloud. Download it from the
> **Actions** tab and open it on your phone (allow "Install unknown apps").

---

## Connect your Huawei Watch D3

Huawei Health does not write to Health Connect by itself, so a bridge app is needed:

**Watch D3 → Huawei Health → Health Sync → Health Connect → Ascend**

1. Make sure your watch syncs to the **Huawei Health** app as usual.
2. Install **Health Sync** (by Appy Happs) from the Play Store. It has a free trial, then a small one-time fee.
3. In Health Sync: choose **Huawei Health** as the source and **Health Connect** as the destination.
   Enable steps, activities, sleep, heart rate, weight, blood pressure.
4. In Ascend: **Health tab → Connect health data** → allow all.

Ascend refreshes every time you open it. Tap **SYNC** to refresh manually.

## Automatic screen time
Habits tab → **Allow usage access** → find **Ascend** → turn it on.
Your daily screen time and top 3 apps then fill in automatically (including the past 7 days).

---

## Ideas for Version 2
- Home-screen widgets (+water, habit check-off)
- Evening reminder only if something isn't logged
- Barcode / photo calorie logging
- AI weekly coach summary
- Cloud backup & sync
