# 📱 NMAMIT Attendance Tracker — Native Android App (`v1.1.0`)

<p align="center">
  <img src="https://img.shields.io/badge/Version-v1.1.0-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Version v1.1.0" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0.20" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0+)-000000?style=for-the-badge" alt="Min SDK 26" />
</p>

<p align="center">
  <a href="https://github.com/Sujal-GS/NMAMIT-Attendance-Tracker/releases/latest"><strong>⬇️ Download Latest Release APK</strong></a>
</p>

A **standalone, production-ready native Android application** built with **Kotlin** and **Jetpack Compose (Material 3 + Haze Liquid Glass)**. It connects **directly over HTTPS** to the NITTE / NMAMIT University Solutions portal (`studentportal.universitysolutions.in`)—requiring **no external proxy server**—to deliver real-time attendance analytics, multi-day leave planning, CIE/IA mark sheets, offline snapshots, a home screen widget, and background shortage alerts.

---

## 📸 Screenshots (App & Home Screen Widget)

<table>
  <tr>
    <td align="center" width="16.6%">
      <img src="../docs/screenshots/android-login.png" alt="Login Screen" width="180" /><br />
      <sub><strong>Captcha Login Gate</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="../docs/screenshots/android-calendar.png" alt="Calendar Tab" width="180" /><br />
      <sub><strong>Calendar &amp; Period Log</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="../docs/screenshots/android-planner.png" alt="Subject Planner & Simulator" width="180" /><br />
      <sub><strong>Planner &amp; What-If Sim</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="../docs/screenshots/android-matrix.png" alt="Activity Matrix Heatmap" width="180" /><br />
      <sub><strong>Activity Matrix &amp; Insights</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="../docs/screenshots/android-ia-marks.png" alt="IA Marks Sheet" width="180" /><br />
      <sub><strong>CIE / IA Marks Sheet</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="../docs/screenshots/android-widget.png" alt="Home Screen Widget" width="180" /><br />
      <sub><strong>Home Screen Widget</strong></sub>
    </td>
  </tr>
</table>

> **Home Screen Widget Included:** Add the resizable Jetpack Glance **NMAMIT Attendance** widget to your Android home screen to view overall attendance %, safe bunk margin, and a scrollable summary of all subjects at a glance.

---

## 🏗️ Architecture & Key Features

### 🔐 Security & Direct Networking
- **Direct HTTPS Portal Client:** `OkHttp 4` + `Retrofit 2` + `PortalCookieJar` with Modern TLS and IPv4-first DNS resolution (`NetworkClient.kt`)—eliminates emulator/Wi-Fi IPv6 timeouts and removes any dependency on `server.js`.
- **Hardware-Backed Credential Vault:** Encrypts saved credentials locally using **AES-256-GCM** backed by **Android KeyStore (`TEE`/`StrongBox`)** (`CryptoManager.kt`) and `DataStore Preferences` (`SessionManager.kt`), enabling automatic silent session recovery.
- **Captcha-Protected Portal Login:** Fetches and refreshes portal captchas directly from the university portal.

### 🎨 Liquid Glass UI & Navigation
- **Apple Liquid Glass Design:** Pure dark `#000000` canvas with real-time backdrop blur (`dev.chrisbanes.haze:haze:1.3.1`), frosted glass cards, collapsible header, and a floating iOS-style bottom dock.
- **Smooth `HorizontalPager` + Pull-to-Refresh:** Swipe or tap between all 4 tabs, with `GlassPullToRefreshBox` enabled across Calendar, Planner, Matrix, and IA Marks.

### 📊 Four Interactive Dashboard Tabs
1. **Calendar Log (`CalendarTab.kt`):**
   - Interactive monthly grid with `Present`, `Partial`, and `Absent` status indicators and monthly attendance stats.
   - Tapping any date smoothly auto-scrolls (`animateScrollBy`) to the period-by-period timetable log.
2. **Subject Planner (`SubjectPlannerTab.kt`):**
   - Overall aggregate ring (`OverallMetricRing`) and per-subject attendance cards with **75% (Min)**, **85% (Optimal)**, and **90% (Distinction)** target pills.
   - Quick search, sorting (**Lowest %**, **Least Bunk Buffer**), and **Below Target** filtering.
   - **Absent Dates & Local Condonation Tags (`DashboardModals.kt`):** Inspect missed classes per subject and tag absences locally as *Medical*, *Duty / Event*, or *Wrong Mark* with personal notes to preview your corrected percentage alongside the official portal percentage.
   - **What-If Sandbox:** Toggle between **Quick Sim** (individual subject or overall +/- classes) and **Leave Planner** (multi-day planned leave impact simulator).
3. **Activity Matrix (`ActivityMatrixTab.kt`):**
   - GitHub-style semester contribution heatmap with **Auto Sem**, **Odd (Aug–Dec)**, and **Even (Jan–Jun)** window selectors and subject filtering.
   - Computes attendance streaks, weakest/strongest weekday patterns, and monthly attendance trends.
4. **IA Marks / CIE (`IaMarksTab.kt`):**
   - Summary hero card (`AVG CIE /50`, evaluated courses, highest score) with toggleable **Cards View** and **Full Table** modes, plus `< 20/50` low-CIE warning indicators.

### ⚡ Offline, Widgets, Alerts & Updates
- **Offline Snapshot Cache (`OfflineCacheManager.kt`):** Saves attendance, calendar months, heatmap, and IA marks to internal JSON snapshots so the app opens instantly even without internet, showing `SYNCED` vs `CACHED` status in the header.
- **Jetpack Glance Home Screen Widget (`AttendanceWidget.kt`):** Displays an overall summary header (aggregate %, attended/conducted ratio, safe skip/recovery margin, sync time) plus a scrollable **subject-by-subject attendance list** showing every course's attended/conducted classes, percentage, and per-subject bunk/recovery buffer directly on your home screen.
- **WorkManager Shortage Alerts (`AttendanceSyncWorker.kt`, `AlertScheduler.kt`):** Periodic 12-hour background sync refreshes widget data and fires notifications when any subject drops below critical thresholds.
- **In-App Auto-Updater (`AppUpdateChecker.kt`, `AppUpdateModal.kt`):** Checks GitHub Releases (`Sujal-GS/NMAMIT-Attendance-Tracker`) on launch and displays release notes with a direct APK download button when a newer version is available.

---

## 🚀 Building & Running in Android Studio

### Prerequisites
- **Android Studio:** Ladybug / Meerkat or newer (supports AGP `8.13.2`)
- **JDK:** Java 17
- **Android SDK:** `compileSdk 34`, `minSdk 26`, `targetSdk 34`

### Steps
1. Open **Android Studio** and select **Open** → choose the `android/` directory.
2. Wait for **Gradle Sync** to finish.
3. Connect a physical Android device (USB Debugging enabled) or launch an Android Emulator (API 26+).
4. Click **Run** (`Shift + F10`) to build and launch `:app`.

### CLI Gradle Commands
```bash
# Build Debug APK
./gradlew :app:assembleDebug

# Build Minified Release APK (R8 + resource shrinking enabled)
./gradlew :app:assembleRelease
```

---

## 📂 Project Directory Structure

```
android/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/nmamit/attendance/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/
│   │   │   │   ├── local/
│   │   │   │   │   ├── OfflineCacheManager.kt    # JSON snapshot cache for offline boot
│   │   │   │   │   └── SessionManager.kt         # DataStore encrypted session persistence
│   │   │   │   ├── model/Models.kt               # DTOs, bunk/recovery math, excuse tags
│   │   │   │   ├── remote/
│   │   │   │   │   ├── AppUpdateChecker.kt       # GitHub Releases APK update checker
│   │   │   │   │   ├── AttendanceApiService.kt   # Portal Retrofit API interface
│   │   │   │   │   ├── AuthInterceptor.kt
│   │   │   │   │   ├── NetworkClient.kt          # Direct Modern TLS + IPv4-first OkHttp
│   │   │   │   │   └── PortalCookieJar.kt        # Persistent portal cookie jar
│   │   │   │   ├── repository/
│   │   │   │   │   ├── AttendanceRepository.kt   # Direct portal auth, sync & auto-relogin
│   │   │   │   │   └── DemoDataProvider.kt       # Offline sample dataset
│   │   │   │   └── security/CryptoManager.kt     # Android KeyStore AES-256-GCM vault
│   │   │   ├── ui/
│   │   │   │   ├── auth/                         # Captcha Login UI & AuthViewModel
│   │   │   │   ├── components/                   # LiquidGlassComponents, PullToRefresh, UpdateModal
│   │   │   │   ├── dashboard/
│   │   │   │   │   ├── DashboardScreen.kt        # Collapsible header, HorizontalPager & dock
│   │   │   │   │   ├── DashboardViewModel.kt     # State management & analytics engine
│   │   │   │   │   ├── components/               # SubjectCard, OverallMetricRing, AbsentDatesModal
│   │   │   │   │   └── tabs/                     # CalendarTab, SubjectPlannerTab, ActivityMatrixTab, IaMarksTab
│   │   │   │   ├── navigation/NavGraph.kt
│   │   │   │   ├── simulator/WhatIfSimulatorScreen.kt
│   │   │   │   ├── theme/                        # Dark Liquid Glass palette & typography
│   │   │   │   └── widget/                       # Jetpack Glance Home Screen Widget
│   │   │   └── worker/
│   │   │       ├── AlertScheduler.kt             # 12h WorkManager periodic scheduling
│   │   │       └── AttendanceSyncWorker.kt       # Background sync & shortage notifications
│   │   └── res/                                  # Icons, strings, XML widget provider
│   └── build.gradle.kts                          # AGP module config (v1.1.0, versionCode 3)
├── build.gradle.kts                              # AGP 8.13.2, Kotlin 2.0.20
└── settings.gradle.kts
```
