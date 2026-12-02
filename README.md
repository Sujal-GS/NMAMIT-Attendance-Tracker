# 🎓 NMAMIT Attendance Tracker

<p align="center">
  <img src="https://img.shields.io/badge/Android%20App-v1.1.0-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android App v1.1.0" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Node.js-20.x-339933?style=for-the-badge&logo=nodedotjs&logoColor=white" alt="Node.js" />
  <img src="https://img.shields.io/badge/PWA-Ready-5A0FC8?style=for-the-badge&logo=pwa&logoColor=white" alt="PWA" />
  <img src="https://img.shields.io/badge/Vercel-Serverless-000000?style=for-the-badge&logo=vercel&logoColor=white" alt="Vercel" />
  <img src="https://img.shields.io/badge/Department-Cyber%20Security-00E5FF?style=for-the-badge" alt="Cyber Security" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
</p>

<p align="center">
  <strong>Available on Web (PWA) & as a Dedicated, Fully Functional Native Android App</strong><br />
  <a href="https://github.com/Sujal-GS/NMAMIT-Attendance-Tracker/releases/latest"><strong>⬇️ Download Latest Android APK (v1.1.0)</strong></a> ·
  <a href="android/README.md"><strong>📱 Android App Documentation</strong></a>
</p>

---

## 📖 Overview

**NMAMIT Attendance Tracker** is a next-generation, high-performance academic intelligence platform designed specifically for students of **NMAMIT / Nitte Deemed to be University**. It interfaces securely with the University Solutions student portal (`studentportal.universitysolutions.in`) to transform raw, tabular attendance and CIE records into rich, actionable visualizations, predictive simulations, and semester analytics.

The project ships in **two complete, production-ready platforms**:
1. **📱 Dedicated Native Android App (`android/`, v1.1.0):** A standalone Kotlin + Jetpack Compose application with an Apple-inspired Liquid Glass UI, direct HTTPS portal syncing (no intermediate proxy server required), hardware-backed Android KeyStore AES-256-GCM encryption, offline snapshot caching, a Jetpack Glance home screen widget, and automated background shortage alerts.
2. **🌐 Web App & PWA (`public/`, `server.js`):** A responsive Glassmorphic web dashboard with Three.js dynamic beams, Attendance Wrapped story cards, and stateless AES-256-GCM Express proxy deployed on Vercel.

---

## 📱 Native Android App (v1.1.0 — Production Ready)

> **No backend server required:** The Android app communicates directly with `studentportal.universitysolutions.in` over Modern TLS with an IPv4-first DNS resolver and persistent session cookie jar, while storing credentials locally inside hardware-backed Android KeyStore (`TEE`/`StrongBox`).

### 📸 Android App & Home Screen Widget Screenshots

<table>
  <tr>
    <td align="center" width="16.6%">
      <img src="docs/screenshots/android-login.png" alt="Android Login Screen" width="180" /><br />
      <sub><strong>Captcha Login Gate</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="docs/screenshots/android-calendar.png" alt="Android Calendar Log" width="180" /><br />
      <sub><strong>Calendar &amp; Period Log</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="docs/screenshots/android-planner.png" alt="Android Subject Planner & Simulator" width="180" /><br />
      <sub><strong>Planner &amp; What-If Sim</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="docs/screenshots/android-matrix.png" alt="Android Activity Matrix" width="180" /><br />
      <sub><strong>Activity Matrix &amp; Insights</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="docs/screenshots/android-ia-marks.png" alt="Android IA Marks Sheet" width="180" /><br />
      <sub><strong>CIE / IA Marks Sheet</strong></sub>
    </td>
    <td align="center" width="16.6%">
      <img src="docs/screenshots/android-widget.png" alt="Android Home Screen Widget" width="180" /><br />
      <sub><strong>Home Screen Widget</strong></sub>
    </td>
  </tr>
</table>

> **Includes a Native Home Screen Widget:** Pin the **NMAMIT Attendance** widget directly to your Android home screen for instant, scrollable subject-by-subject attendance %, safe skip buffers, and recovery counts without opening the app.

### ✨ Android App Highlights

- **Apple Liquid Glass UI (`Haze 1.3.1` + Compose Material 3):** Pure dark `#000000` canvas with real-time frosted glass cards, collapsible header, floating iOS-style bottom dock, smooth `HorizontalPager` tab switching, and **Pull-to-Refresh** (`GlassPullToRefreshBox`) across all 4 tabs.
- **📅 Calendar Log:** Interactive month calendar with per-day attendance dots (`Present`, `Partial`, `Absent`), monthly totals, and smooth animated auto-scroll straight to the selected date's period-by-period timetable breakdown.
- **🧮 Subject Planner & Multi-Day Leave Simulator:**
  - Switchable target thresholds: **75% (Min)**, **85% (Optimal)**, and **90% (Distinction)** with exact safe skip buffers and consecutive recovery class counts.
  - Sort by **Lowest %**, **Least Bunk Buffer**, or filter **Below Target** subjects.
  - **Absent Dates & Local Condonation Tags:** Inspect missed dates per subject and locally tag absences as *Medical*, *Duty / Event*, or *Wrong Mark* with notes to preview your corrected percentage alongside the official portal percentage.
  - **What-If Sandbox:** Toggle between **Quick Sim** (per-subject or aggregate +/- classes) and **Leave Planner** (multi-day leave impact calculator).
- **🟩 Activity Matrix:** GitHub-style semester contribution heatmap with **Auto Sem**, **Odd (Aug–Dec)**, and **Even (Jan–Jun)** window pills, subject filtering, attendance streak stats, and day-of-week / monthly trend charts.
- **📊 CIE / IA Marks Sheet:** Summary hero card (`AVG CIE /50`, evaluated courses, top score), toggleable **Cards View** and **Full Table** layouts, and low-CIE (`< 20/50`) warning badges.
- **💾 Offline Snapshot Cache:** Persists your last synced attendance, calendar months, heatmap, and IA marks locally (`OfflineCacheManager`) for instant startup and offline viewing with clear `SYNCED` / `CACHED` status indicators.
- **🧩 Jetpack Glance Home Screen Widget:** Displays a compact overall summary header (`%`, total attended/conducted, safe bunk/recovery buffer, sync time) alongside a scrollable **subject-by-subject attendance list** with color-coded percentages and per-subject bunk/recovery margins right on your home screen.
- **🔔 WorkManager Shortage Alerts:** Optional 12-hour background sync (`AttendanceSyncWorker`) that refreshes widget data and sends notifications if any subject drops below 85% / 75%.
- **🔄 In-App GitHub Release Updater:** Checks `Sujal-GS/NMAMIT-Attendance-Tracker` releases on startup and prompts with release notes and direct APK download when a new version is published.

👉 **See [`android/README.md`](android/README.md) for the full Android architecture, directory layout, and Android Studio build guide.**

---

## 🌟 Core Web / PWA Features

### 📅 1. Interactive Calendar & Timetable Matrix
- **Day-by-Day Inspection:** Navigate across months to inspect class-by-class attendance records with detailed subject codes, timestamps, and status indicators (`Present`, `Absent`, `Holiday`).
- **Client-Side Session Caching:** Accelerates repeat visits using structured `sessionStorage` caching (`att_month_YYYY-MM`), reducing network overhead by up to 80%.

### 🟩 2. GitHub-Style Contribution Heatmap
- **Semester-Calibrated Grid:** Automatically maps attendance across a 22-week span beginning from the semester start (August).
- **Streak & Consistency Analytics:** Computes continuous attendance streaks, current streak velocity, and active attendance density.
- **Progressive Batch Ingestion:** Fetches historical months asynchronously in parallel pairs with intelligent date boundaries, skipping non-instructional Sundays and future dates.

### 🎯 3. What-If Attendance Simulator & Margin Calculator
- **Bunk Budget Calculator:** Instantly calculates the exact number of classes you can afford to miss while staying safely above the mandatory 85% or 75% thresholds.
- **Recovery Class Planner:** Determines precisely how many consecutive classes you must attend to recover from a low attendance percentage.
- **Interactive Sandbox:** Adjust sliders for individual subjects to project future semester attendance outcomes before making decisions.

### 🚨 4. Danger Radar & Analytics
- **Early-Warning System:** Flags subjects nearing or below critical attendance limits (75% / 85%) with visual severity indicators.
- **Day-of-Week DNA:** Visualizes attendance patterns by weekday (Monday–Saturday) to identify behavioral trends.
- **Subject Leaderboard:** Ranks subjects from highest to lowest attendance with individual margin indicators.

### 🏆 5. Attendance Wrapped (Semester Story Recap)
- **Spotify-Style 9:16 Story Card:** Generates a personalized, downloadable recap card showcasing your attendance tier, total hours attended, top subject, and streak records.
- **Archetype Persona Badges:** Classifies attendance behavior into fun student personas (*"Attendance Overachiever"*, *"Calculated Gambler"*, *"Danger Zone Navigator"*).
- **One-Tap Share & Download:** Native HTML5 Canvas rendering for instant sharing on WhatsApp, Instagram, and LinkedIn.

### 📱 6. Progressive Web App (PWA)
- **Zero-Friction Installation:** Fully installable as a standalone app on iOS, Android, macOS, and Windows.
- **Offline-First Resilience:** Integrated Service Worker caches application assets, themes, and WebGL modules for instant boot times.
- **Standalone Auto-Detection:** Automatically hides redundant install prompts when running inside native app wrappers or standalone display mode.

### 🎨 7. Three.js WebGL Dynamic Beams Background
- Custom hardware-accelerated WebGL ambient light beams and particle physics responding dynamically to user interaction.

---

## 🏗️ System Architecture

```mermaid
flowchart TD
    subgraph Android ["Native Android App (Standalone Direct HTTPS)"]
        AUI["Jetpack Compose + Liquid Glass (Haze)"]
        ACrypto["Android KeyStore AES-256-GCM + CookieJar"]
        ACache["OfflineSnapshot Cache + Glance Widget + WorkManager"]
        AUI --> ACrypto
        AUI --> ACache
    end

    subgraph Client ["Web Client Layer (Browser / PWA)"]
        UI["Glassmorphic UI / Custom CSS"]
        WebGL["Three.js Ambient Beams Engine"]
        Cache["sessionStorage / localStorage"]
        Modules["Heatmap | Calendar | Simulator | Wrapped | Analytics"]
    end

    subgraph Serverless ["Express Backend Proxy (Vercel Serverless)"]
        Router["Express App & Secure Endpoints"]
        CryptoEngine["AES-256-GCM Stateless Token Engine"]
        RateLimit["IP-Based Sliding Window Rate Limiter"]
        Optimizer["Parallel Fetch & Normalization Engine"]
    end

    subgraph Portal ["University Solutions Portal"]
        Auth["Portal Captcha & Auth Gate"]
        Data["Student Academic & Attendance Database"]
    end

    ACrypto -->|Direct Modern TLS HTTPS| Auth
    UI -->|HTTPS Request| Router
    Router -->|Stateless Decrypt / Cookie Rehydrate| CryptoEngine
    Router -->|Rate Check| RateLimit
    Router -->|Aggregated Proxy Calls| Auth
    Auth --> Data
    Data --> Optimizer
    Optimizer -->|Normalized JSON| Router
    Router -->|Encrypted Session Token + Data| Client
    Client --> Cache
    Client --> Modules
```

---

## 🛡️ Cyber Security Engineering

As a project engineered by students from the **Department of Cyber Security**, security and student privacy are baked into every layer of both the Android and Web architectures:

### 1. Android Hardware-Backed KeyStore (TEE / StrongBox)
- Student credentials saved for silent session recovery are encrypted on-device with **AES-256-GCM** using a key generated inside **Android KeyStore**, never leaving the device or touching any third-party server.

### 2. Stateless AES-256-GCM Session Encryption (Web Proxy)
- **No Server Database / Zero Credential Storage:** Student passwords and credentials are **never stored** on any database or server.
- **Cold-Start Resilience:** Sessions are encrypted into a stateless, authenticated cryptographic token (`sess_...`) using **AES-256-GCM** with an initialization vector (IV) and authentication tag.

### 3. Ephemeral Captcha Token Bridging
- To bridge the multi-step captcha authentication flow across disparate serverless Lambda invocations, the portal's `PHPSESSID` cookie is encrypted inside an authenticated captcha token (`cap_...`) with a strict **5-minute expiration window**.

### 4. Comprehensive Security Headers & Abuse Prevention
- Strict HTTP headers (`X-Content-Type-Options: nosniff`, `X-Frame-Options: SAMEORIGIN`, `Referrer-Policy`, `Permissions-Policy`), in-memory login rate limiting, and context-aware XSS sanitization.

---

## 🧮 Mathematical Formulations

### 1. Bunk Budget Calculation (Target Attendance $T$)
To find how many additional classes ($B$) can be skipped while maintaining attendance $\ge T$ (where $T = 0.75$, $0.85$, or $0.90$):

$$\text{Current Percentage } P = \frac{A}{C} \times 100$$

$$\text{Maximum Bunks } B = \left\lfloor \frac{A}{T} - C \right\rfloor$$

*Where $A$ is classes attended and $C$ is total classes conducted.*

---

### 2. Recovery Classes Required
If attendance falls below the target threshold ($P < T$), the number of consecutive attended classes ($R$) required to recover is:

$$\text{Recovery Classes } R = \left\lceil \frac{(T \times C) - A}{1 - T} \right\rceil$$

---

## 📁 Repository Structure

```
├── android/                     # Native Kotlin + Jetpack Compose Android App (v1.1.0)
│   ├── app/src/main/java/com/nmamit/attendance/
│   ├── app/build.gradle.kts
│   └── README.md                # Android architecture & build guide
├── docs/
│   └── screenshots/             # App screenshots used in documentation
├── public/
│   ├── css/style.css            # Responsive dark-mode styling & glassmorphism
│   ├── js/                      # Web modules (api, calendar, heatmap, simulator, wrapped)
│   ├── index.html               # Semantic HTML5 single-page application
│   ├── manifest.json            # PWA configuration & Web App Manifest
│   └── service-worker.js        # Asset caching & offline worker
├── server.js                    # Express backend proxy & crypto token engine
├── vercel.json                  # Vercel serverless deployment routing
└── package.json                 # Web project dependencies & scripts
```

---

## 🔌 Web API Endpoint Reference

| Method | Route | Description |
|---|---|---|
| `GET` | `/api/captcha` | Fetches a new base64 captcha image and returns an encrypted `captchaToken`. |
| `POST` | `/api/login` | Authenticates against the university portal using mobile number, password, and captcha. Returns an encrypted `sessionId`. |
| `GET` | `/api/attendance-summary` | Retrieves normalized semester subject totals, percentages, and attendance health. |
| `GET` | `/api/attendance-month?year=YYYY&month=MM` | Fetches day-by-day timetable and attendance logs for a specific calendar month. |
| `POST` | `/api/logout` | Clears the session state and invalidates tokens. |
| `GET` | `/api/session-check` | Validates session longevity and token authenticity. |

---

## 🚀 Local Development (Web App)

### Prerequisites
- **Node.js**: v18.0.0 or higher
- **npm**: v9.0.0 or higher

### Quick Start
```bash
# 1. Clone the repository
git clone https://github.com/Sujal-GS/NMAMIT-Attendance-Tracker.git
cd NMAMIT-Attendance-Tracker

# 2. Install dependencies
npm install

# 3. Start local development server
npm run dev

# 4. Open browser
# Navigate to http://localhost:3050
```

> For building and running the **Native Android App**, see [`android/README.md`](android/README.md).

---

## ☁️ Deployment to Vercel

The web application is architected natively for **Vercel Serverless Functions**:

1. Fork or push this repository to GitHub.
2. Import the project into [Vercel](https://vercel.com).
3. Set Framework Preset to **Other** (Root directory is default `./`).
4. Set Build Command to empty/default and Output Directory to `.` or leave empty.
5. Deploy! Vercel automatically deploys `server.js` using `@vercel/node`.

---

## 👨‍💻 Engineering Team

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <strong>Sujal G S</strong><br />
        <em>Dept. of Cyber Security</em><br />
        NMAM Institute of Technology, Nitte<br /><br />
        <a href="https://www.linkedin.com/in/sujal-g-s/">
          <img src="https://img.shields.io/badge/LinkedIn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white" alt="LinkedIn" />
        </a>
      </td>
      <td align="center" width="50%">
        <strong>Lakshminarayanan P S</strong><br />
        <em>Dept. of Cyber Security</em><br />
        NMAM Institute of Technology, Nitte<br /><br />
        <a href="https://www.linkedin.com/in/lakshminarayanan-p-s/">
          <img src="https://img.shields.io/badge/LinkedIn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white" alt="LinkedIn" />
        </a>
      </td>
    </tr>
  </table>
</div>

---

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
