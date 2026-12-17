# iLife – Personal Productivity and Lifestyle Manager

**Module:** ITS62204 – Mobile Applications Development  
**Assessment:** Assessment 2 
**Institution:** Taylor's University  
**Platform:** Android  
**Programming Language:** Java

## 1. Project Overview

iLife is an Android mobile application designed to help university students
and young working adults manage their academic responsibilities, work
commitments, finances and personal well-being within a single application.

The application supports United Nations Sustainable Development Goal 8
(SDG 8) – Decent Work and Economic Growth, by encouraging productive
work habits, financial awareness and sustainable work-life balance.

## 2. Application Features

| Module | Description |
|---|---|
| Home Dashboard | Displays daily tasks, weekly schedules and financial summaries. |
| Task Manager | Supports creating, viewing, editing, deleting, searching and filtering tasks and projects. |
| Calendar | Displays scheduled tasks and deadlines through weekly grid and timeline views. |
| Work Tracker | Records working hours, hourly rates and automatically calculates earnings. |
| Finance Tracker | Manages income, expenses, transaction categories and current balances. |
| Personal Wellness | Provides daily mood, hydration and sleep tracking, reflection diaries, overload detection and ambient audio. |

Additional features include:

- Custom application icon and animated splash screen.
- Shared navigation drawer.
- Persistent local data storage.
- Input validation and deletion confirmation.
- Responsive user interface layouts.

## 3. Technologies Used

| Technology | Purpose |
|---|---|
| Android Studio | Application development environment |
| Java | Application logic and functionality |
| XML | User interface layouts and resources |
| SQLite | Persistent local database storage |
| MediaPlayer | Ambient audio playback |
| AndroidX | Android application components |
| Material Design Components | User interface elements |
| Gradle | Build configuration and dependency management |
| Git and GitHub | Version control and team collaboration |

### Advanced Android Techniques

#### SQLite Database

The application uses SQLiteOpenHelper through DatabaseHelper.java to
manage local data storage and database operations.

Create, Read, Update and Delete (CRUD) operations are implemented for
tasks, financial transactions and work records.

#### Multimedia

The Personal Wellness module uses Android's MediaPlayer API to provide
looping ambient audio, including Rain, Forest and Waves.

Audio resources are stored locally, allowing playback without an
internet connection.

## 4. System Requirements

| Requirement | Specification |
|---|---|
| IDE | Android Studio compatible with AGP 9.4.1 |
| Gradle JDK | JDK 25 |
| Minimum Android SDK | API 26 (Android 8.0) |
| Compile SDK | API 37 |
| Target SDK | API 37 |
| Gradle Version | 9.6.0 |
| Android Gradle Plugin | 9.4.1 |
| Application ID | com.example.ilife |

An internet connection is required during the initial Gradle sync to
download project dependencies.

## 5. Project Structure

```text
iLife/
├── android/
│   ├── app/
│   │   ├── src/main/
│   │   │   ├── java/com/example/ilife/
│   │   │   │   ├── BaseDrawerActivity.java
│   │   │   │   ├── HomeActivity.java
│   │   │   │   ├── TasksActivity.java
│   │   │   │   ├── CalendarActivity.java
│   │   │   │   ├── CalendarWidgetHelper.java
│   │   │   │   ├── WorkActivity.java
│   │   │   │   ├── FinancesActivity.java
│   │   │   │   ├── WellnessActivity.java
│   │   │   │   ├── DatabaseHelper.java
│   │   │   │   ├── OverloadDetector.java
│   │   │   │   └── AmbientSoundManager.java
│   │   │   ├── res/
│   │   │   │   ├── drawable/
│   │   │   │   ├── layout/
│   │   │   │   ├── menu/
│   │   │   │   ├── raw/
│   │   │   │   └── values/
│   │   │   └── AndroidManifest.xml
│   │   └── build.gradle
│   ├── gradle/
│   ├── build.gradle
│   ├── settings.gradle
│   └── variables.gradle
├── src/
├── public/
└── README.md
```

The `android/` directory contains the native Android application.

The `src/` and `public/` directories contain the original React web
prototype, which was used as a design reference during development.
These directories are not required to run the Android application.

## 6. Installation and Setup

### Step 1 – Download the Project

Clone the GitHub repository using the following command:

```bash
git clone https://github.com/MartiniBocch/iLife.git
```

Alternatively, download and extract the submitted source code ZIP file.

### Step 2 – Open the Project

1. Launch Android Studio.
2. Select **File > Open**.
3. Locate the extracted or cloned project folder.
4. Select the **android** subfolder.
5. Click **Open**.

Ensure that the Android project folder is selected instead of the
outer repository folder.

### Step 3 – Configure the Android SDK

1. Open **Tools > SDK Manager**.
2. Install Android SDK Platform 37.
3. Ensure Android SDK Platform-Tools and Build-Tools are installed.
4. Click **Apply** to complete the installation.

### Step 4 – Synchronise Gradle

1. Allow Android Studio to download the required dependencies.
2. Select **File > Sync Project with Gradle Files** if required.
3. Wait until Gradle synchronisation completes successfully.

The project includes the Gradle Wrapper and JVM configuration.
Ensure JDK 25 is available if automatic provisioning fails.

## 7. Running the Application

### Option A – Android Emulator

1. Open **Tools > Device Manager**.
2. Select **Create Virtual Device**.
3. Choose a smartphone device, such as Pixel 8 Pro.
4. Select an Android system image running API 26 or above.
5. Complete the virtual device setup.
6. Launch the emulator.
7. Select the **app** run configuration in Android Studio.
8. Click the green **Run** button.

The application should launch with the iLife splash screen, followed
by the Home Dashboard.

### Option B – Physical Android Device

1. Enable Developer Options on the Android device.
2. Enable USB Debugging.
3. Connect the device to the computer using a USB cable.
4. Accept the USB debugging authorisation prompt.
5. Select the connected device in Android Studio.
6. Click **Run**.

The device must support Android 8.0 (API 26) or above.

## 8. Building the APK

The application can be compiled using the Gradle Wrapper.

Open a terminal inside the `android/` directory and execute the
appropriate command.

### Windows

```powershell
.\gradlew.bat :app:assembleDebug
```

### macOS / Linux

```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

After a successful build, the signed debug APK will be generated at:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

The APK can be installed directly onto a compatible Android device
or dragged into a running Android emulator.

## 9. Database Configuration

iLife uses a local SQLite database named `iLife.db`.

| Table | Purpose |
|---|---|
| tasks | Task details, deadlines, priorities and completion status |
| finances | Income and expense transactions |
| work_logs | Working hours, hourly rates and shift records |
| wellness_logs | Daily wellness check-ins and diary entries |

The database is automatically created when first accessed.

No external database server, manual SQL configuration, API keys or
user registration are required for the core application features.

Records are stored locally and remain available after the application
is closed and reopened.

## 10. Testing

The following areas can be tested using an Android emulator or
compatible physical device:

- Application launch and navigation.
- Task creation, editing, deletion and completion.
- Task searching, filtering and calendar integration.
- Income and expense calculations.
- Working hours and earnings calculations.
- Wellness check-ins and overload detection.
- Ambient audio playback.
- Invalid input handling.
- Deletion confirmation.
- Data persistence.
- Responsiveness across different screen sizes.

Detailed test cases and execution evidence are documented in the
Assessment 2 report and accompanying test evidence package.

## 11. Group Contributions

| Member | Name | Student ID | Responsibilities |
|---|---|---|---|
| Member 1 | Jennifer Karina Martini Bocchino | 0397376 | Project setup, Home Dashboard, Calendar, database architecture and integration |
| Member 2 | Hayley Chan Li Qing | 0375680 | Task Manager, overall UI/UX design, splash screen and application icon |
| Member 3 | Aishath Aika Mohamed | 0363082 | Finance Tracker, Work Tracker and earnings calculations |
| Member 4 | Howard Tan Jun Hao | 0374710 | Personal Wellness, overload detection, multimedia and formal testing |

## 12. GitHub Repository

https://github.com/MartiniBocch/iLife

The project was developed collaboratively using Git feature branches,
pull requests and incremental commits.
