# EstateIQ Mobile

**Property search that helps you decide, not just browse.**

EstateIQ Mobile is an offline-first Android application built with Java, Material Design 3, and MVVM architecture. It combines verified property discovery with an on-device lifestyle match engine, custom 2D Canvas fair-price visualization, transparent on-road cost breakdown, interactive EMI calculation, RERA portal verification, and an AI property concierge (**Sarthi**).

---

## Demo Video & Pre-built APK

- **App Demo Video:** [EstateIQ_App_Demo_Video.mp4](./EstateIQ_App_Demo_Video.mp4) *(34-second walkthrough from Login $\rightarrow$ Home Feed $\rightarrow$ Property Detail, Match Score, Fair Price Bar, RERA, Google Map & Live EMI $\rightarrow$ Search $\rightarrow$ Saved SQLite $\rightarrow$ Profile & Preferences $\rightarrow$ Sarthi AI Chat)*
- **Release APK:** [app/release/app-release.apk](./app/release/app-release.apk)

---

## Core Features

1. **Personalized Lifestyle Match Score (`55–99%`)**
   - Rule-based, transparent on-device scoring (`Starting score 50` + `Budget +20` + `City +15` + `BHK +10` + `Priority +5`) evaluated against buyer preferences stored in `EncryptedSharedPreferences`.
   - Displays plain-language match reasons and attribute chips (`Budget`, `Location`, `Space`, `Schools`, `Commute`, `Amenities`).
2. **Custom 2D Canvas Fair Price Bar (`FairPriceBarView`)**
   - Custom Android `View` overriding `onMeasure()` and `onDraw(Canvas)` to render the estimated market range (`estimatedLow` to `estimatedHigh`) and plot the asking-price indicator dot dynamically.
3. **Real Total On-Road Cost & Live EMI Calculator**
   - Computes statutory costs (**6% Stamp Duty**, **1% Registration**, **5% GST** for under-construction properties, and society/legal fees) alongside a live reducing-balance EMI calculator (`SeekBar` sliders for down payment & interest rate + `ChipGroup` for loan tenure).
4. **Built-in RERA Verification (`WebView`)**
   - Displays RERA verification status and registration ID with one-tap in-app `WebView` access to official state RERA portals.
5. **Offline-First Dual SQLite Persistence**
   - **`estateiq.db` (`FavoritesRepository`):** Local-first SQLite table for instant offline bookmarking with background server synchronization.
   - **`estateiq_cache.db` (`PropertyCacheHelper`):** Caches property feed JSON payloads in SQLite so the Home screen loads immediately even without internet access.
6. **Silent JWT Token Refresh (`ApiClient`)**
   - Thread-safe OkHttp `Interceptor` (`synchronized (REFRESH_LOCK)`) that intercepts HTTP `401 Unauthorized` responses, refreshes the access token using the stored refresh token, and transparently retries the original request.
7. **Sarthi AI Property Concierge (`ChatActivity`)**
   - Conversational property assistant supporting natural-language queries, quick suggestion chips, animated typing indicators, and inline clickable property cards.
8. **Side-by-Side Property Comparison & 4-Step Listing Wizard**
   - Compare up to 3 saved properties across price, price/sqft, area, BHK, livability, and RERA status (`CompareActivity`).
   - Role-based 4-step property publishing wizard (`ListPropertyActivity`) with camera capture (`ACTION_IMAGE_CAPTURE`) and SHA-256 image hashing.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & SDK** | Java 17, Android SDK (`minSdk 24`, `targetSdk 34`, `compileSdk 34`) |
| **Architecture** | MVVM (`ViewModel`, `LiveData`, Repository Pattern) |
| **UI & Graphics** | XML Layouts, Material Design 3, `ViewPager2`, `RecyclerView`, Custom 2D `Canvas` (`FairPriceBarView`, `ScoreBarView`) |
| **Local Storage** | SQLite (`SQLiteOpenHelper` — `estateiq.db` & `estateiq_cache.db`), Jetpack `EncryptedSharedPreferences` (`AES256_GCM`) |
| **Networking** | Retrofit 2, OkHttp 4 (`HttpLoggingInterceptor` + Custom Auth/Refresh Interceptors), Gson |
| **Maps & Media** | Google Maps SDK (`SupportMapFragment`), Glide Image Loader, Android Camera Intent (`MediaStore.ACTION_IMAGE_CAPTURE`) |

---

## Project Structure

```text
EstateIQ-Mobile/
├── app/
│   ├── build.gradle                         # App-level dependencies & SDK configuration
│   ├── release/app-release.apk              # Pre-built signed release APK
│   └── src/main/
│       ├── AndroidManifest.xml              # App permissions, activities & metadata
│       ├── java/com/estateiq/mobile/
│       │   ├── auth/SessionManager.java     # EncryptedSharedPreferences session & preferences store
│       │   ├── chat/                        # ChatAdapter & ChatMessage model
│       │   ├── db/                          # FavoritesRepository (estateiq.db) & PropertyCacheHelper (estateiq_cache.db)
│       │   ├── listproperty/                # 4-step listing wizard fragments & shared ListPropertyViewModel
│       │   ├── model/Property.java          # Core domain model & inner classes (Specs, Scores, AiMatch, NearbyPlace)
│       │   ├── network/                     # ApiClient (Retrofit + 401 refresh interceptor) & ApiService endpoints
│       │   ├── ui/                          # MainActivity, Login/Register, HomeFragment, PropertyDetailActivity, FairPriceBarView
│       │   ├── util/                        # EstateIQNotificationManager (NotificationChannels)
│       │   ├── viewmodel/                   # PropertyListViewModel, SearchViewModel, PropertyDetailViewModel
│       │   ├── views/VerifyBannerView.java  # Custom verification status banner
│       │   ├── ChatActivity.java            # Sarthi AI Concierge screen
│       │   ├── CompareActivity.java         # Side-by-side property comparison screen
│       │   ├── ListPropertyActivity.java    # 4-step property listing host activity
│       │   ├── ScheduleVisitActivity.java   # DatePicker & TimePicker visit booking screen
│       │   └── WebViewActivity.java         # In-app RERA verification portal browser
│       └── res/                             # XML layouts, vector drawables, animations & Material themes
├── build.gradle                             # Root Gradle configuration
├── settings.gradle                          # Project module settings
├── gradlew / gradlew.bat                    # Gradle Wrapper scripts
└── EstateIQ_App_Demo_Video.mp4              # Full app screen recording walkthrough
```

---

## How to Run the App

### Prerequisites
- **Android Studio:** Iguana (2023.2.1) or newer
- **JDK:** Java 17 (bundled with Android Studio)
- **Android SDK:** API Level 34 installed via SDK Manager
- **Device:** Android Emulator (Pixel 6 / Pixel 8 with Google Play Services, API 24+) or a physical Android device (`Android 7.0+`)

---

### Option 1: Run via Android Studio (Recommended)

1. **Clone the repository:**
   ```bash
   git clone https://github.com/iron-madrid/EstateIQ-Mobile.git
   cd EstateIQ-Mobile
   ```
2. **Open in Android Studio:**
   - Launch Android Studio $\rightarrow$ **Open** $\rightarrow$ select the `EstateIQ-Mobile` folder.
   - Wait for **Gradle Sync** to finish automatically.
3. **Configure Backend API Connection (Optional for Offline Mode):**
   - By default, [`ApiClient.java`](./app/src/main/java/com/estateiq/mobile/network/ApiClient.java) points to `http://10.0.2.2:5000/` (which routes the Android Emulator directly to `localhost:5000` on your host machine).
   - If running the backend server locally, start the Node.js/Express server on port `5000`:
     ```bash
     npm install
     npm run dev
     ```
   - *Note:* If the backend server is not running, you can tap **"Continue as Guest"** on the Login screen and the app will run using its offline SQLite cache and fallback dataset.
4. **Launch on Emulator or Physical Device:**
   - Select your target emulator (e.g., `Pixel 8 API 34`) in the top toolbar and click **Run (`Shift + F10`)**.

---

### Option 2: Build & Install via Command Line (Gradle Wrapper)

```bash
# 1. Build the Debug APK
./gradlew assembleDebug        # macOS / Linux
.\gradlew.bat assembleDebug    # Windows PowerShell

# 2. Install directly onto a running emulator or connected USB device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

### Option 3: Install the Pre-built Release APK Directly

If you just want to install and test the app on an emulator or phone without building from source:

```bash
adb install -r app/release/app-release.apk
```

---

## Demo Credentials

When connected to the local backend server (`http://10.0.2.2:5000`):
- **Email:** `pulkit@estateiq.in`
- **Password:** `Password123`
- **Guest Mode:** Tap **"Continue as Guest"** on the login screen to browse properties, test the EMI calculator, save favorites to SQLite, and compare listings without signing in.
