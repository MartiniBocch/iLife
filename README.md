# iLife — Android (Java) & Web Prototype Repository

Welcome to the **iLife** repository! This project consolidates task/assignment planning, work/shift income tracking, lifestyle & mood monitoring, and proactive burnout/overload alerts into a single unified Android application built for students and young working adults (aligned with **UN SDG 8: Decent Work and Economic Growth**).

---

## 1. Understanding the Repository Structure (Why are Web and Android together?)

You will notice both **React/Vite** files and an **`android/`** folder in the root directory. Here is how they relate so nobody gets confused:

```text
iLife/
├── android/                     <-- PRIMARY WORKSPACE: Native Android Studio / Java project
│   └── app/src/
│       ├── main/
│       │   ├── java/com/.../    <-- All Java Activities, Fragments, Models, SQLite DAOs & Rules
│       │   └── res/             <-- XML layouts, colors, strings, drawables, menus
│       └── test/ & androidTest/ <-- Unit & UI tests (Member 4)
├── src/                         <-- REFERENCE ONLY: Original React prototype (pages & entities)
│   ├── entities/                <-- Reference data schemas (Task.js, Finance.js, HealthLog.js, etc.)
│   └── pages/                   <-- Reference UI flows (Home, Tasks, Finances, Work, Cycle, etc.)
├── public/                      <-- Static web assets (reference only)
├── capacitor.config.json        <-- Capacitor bridge config (created when wrapping the web build)
├── package.json                 <-- Web prototype dependencies (do NOT edit unless updating web demo)
└── vite.config.js               <-- Web bundler config
```

### Important Rule: Web (`src/`) vs. Native Android (`android/`)
* **`src/` (React/Vite)** is our **UI & data-model reference prototype**. You can inspect `src/entities/*.js` to see what fields each database table needs, and `src/pages/*.jsx` to see how each screen flows.
* **`android/`** is where we build our **native Java + XML + SQLite Android application**.
* **How to open the project:** Open the **`iLife/android/`** folder directly inside **Android Studio** (or work inside `android/` in VS Code with Gradle). Do **not** commit build outputs (`android/build/`, `dist/`, `node_modules/`).

---

## 2. Team Roles & Folder Ownership

To prevent merge conflicts on GitHub, each team member owns specific packages and XML layouts inside `android/app/src/`:

### Member 1 (Project Lead): Core Architecture, Dashboard, SQLite & Integration
* **Responsibilities:** Base `MainActivity` & bottom navigation, SQLite database setup (`SQLiteOpenHelper`), unified Dashboard (`Home`), and PR reviews/merges.
* **Primary Folders:**
  * `android/app/src/main/java/.../data/` (`DatabaseHelper.java`, table schemas, shared CRUD helpers)
  * `android/app/src/main/java/.../ui/dashboard/`
  * `android/app/src/main/res/layout/activity_main.xml` & `fragment_dashboard.xml`

### Member 2: Task Manager + Overall UI/UX Design
* **Responsibilities:** Task & project management (create, edit, search, filter by *Projects / In Progress / Completed*, deadlines, priorities) and consistent app-wide styling/themes.
* **Reference Files:** `src/pages/Tasks.jsx`, `src/pages/Education.jsx`, `src/entities/Task.js`, `src/entities/Project.js`
* **Primary Folders:**
  * `android/app/src/main/java/.../model/Task.java` (and `Project.java`)
  * `android/app/src/main/java/.../ui/tasks/` (Task screen Activity/Fragment, `TaskAdapter`, Add/Edit Task dialog/form)
  * `android/app/src/main/res/layout/` (task layouts & item cards)
  * `android/app/src/main/res/values/` (`colors.xml`, `themes.xml`, `dimens.xml`, `styles.xml`)

### Member 3: Finance Tracker + Work / Shift Tracker
* **Responsibilities:** Expense & income logging (RM currency), balance/income/outcome summaries, transaction categories/filters, and part-time/gig shift & earnings logging (`WorkLog`).
* **Reference Files:** `src/pages/Finances.jsx`, `src/pages/Work.jsx`, `src/entities/Finance.js`, `src/entities/WorkLog.js`
* **Primary Folders:**
  * `android/app/src/main/java/.../model/Finance.java` & `WorkLog.java`
  * `android/app/src/main/java/.../ui/finance/` (Finance Tracker screen, `TransactionAdapter`, Add Transaction & Shift Logger flows)
  * `android/app/src/main/res/layout/` (finance & work/shift layouts and transaction list items)

### Member 4: Wellness, Overload Insights & Formal Testing
* **Responsibilities:** Lifestyle & daily wellness check-ins (sleep, hydration, steps/activity, mood & energy), rule-based overload/burnout detection (e.g., `< 6h` sleep on 3+ nights with 2+ deadlines, schedule conflicts, rest alerts), and all formal unit/UI testing.
* **Reference Files:** `src/pages/Personal.jsx`, `src/pages/Cycle.jsx`, `src/entities/HealthLog.js`, `src/entities/DiaryLog.js`, `src/entities/BreathingLog.js`
* **Primary Folders:**
  * `android/app/src/main/java/.../model/HealthLog.java` (and mood/lifestyle models)
  * `android/app/src/main/java/.../ui/lifestyle/` & `.../ui/analytics/`
  * `android/app/src/main/java/.../logic/` (`OverloadEvaluator.java`, rest/conflict rule engine & notifications)
  * `android/app/src/test/` & `android/app/src/androidTest/` (JUnit & Espresso test suites)

---

## 3. Shared Files Protocol (Read Before Editing!)

Certain files are shared across all features. **Coordinate in the group chat before modifying these:**
1. **`DatabaseHelper.java` / SQLite Schema (`.../data/`)** — If you need a new table or column for your feature, announce it first and bump the database version cleanly so no one's local app crashes on schema mismatch.
2. **`AndroidManifest.xml`** — Whenever you add a new `Activity` or permission (notifications, alarms, etc.).
3. **`strings.xml`, `colors.xml`, `bottom_nav_menu.xml`** — Always append new entries at the bottom rather than rewriting existing keys.

---

## 4. GitHub Collaboration Workflow

Never push directly to `main`. Follow this workflow for every task:

1. **Sync before starting:**
   ```bash
   git checkout main
   git pull origin main
   ```
2. **Create a feature branch named after your module:**
   ```bash
   git checkout -b feat/task-manager      # branch for Member 2 example
   git checkout -b feat/finance-tracker   # branch for Member 3 example
   git checkout -b feat/wellness-insights # branch for Member 4 example
   ```
3. **Commit small, clear changes:**
   ```bash
   git add android/
   git commit -m "feat(tasks): add SQLite CRUD and RecyclerView adapter"
   ```
4. **Push and open a Pull Request (PR):**
   ```bash
   git push -u origin feat/your-branch-name
   ```
   Open a PR into `main` on GitHub, briefly describe what you built/tested, and request a review before merging.

---

## 5. Getting Started Locally

1. Clone the repository:
   ```bash
   git clone https://github.com/MartiniBocch/iLife.git
   cd iLife
   ```
2. Open **Android Studio** -> **Open** -> select the **`iLife/android`** subfolder (not the outer `iLife` root folder).
3. Wait for Gradle sync to finish, then run the app on an Android Emulator or physical device (`API 24+`).
4. *(Optional)* To view the original React web prototype for UI/data reference:
   ```bash
   npm install
   npm run dev
   ```