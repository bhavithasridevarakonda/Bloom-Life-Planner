# Bloom – Life Planner

**Bloom** is a pastel-themed native Android productivity and wellness application designed to help students organize their academic schedules, manage daily tasks, track focus sessions, and maintain healthy habits.

Built as a **solo Android project** using Kotlin, Jetpack Compose, Material 3, Firebase Authentication, and Cloud Firestore.

The application combines academic planning, task management, an interactive focus timer, animated completion doodles, and customizable water-intake reminders in a calm, cozy interface.

---

##  Features

### 1. Google Authentication
- Google Sign-In using Android Credential Manager.
- Firebase Authentication.
- Secure user-specific data storage.
- Cloud Firestore synchronization.

### 2. Today Dashboard
- Personalized student dashboard.
- Weekly interactive calendar.
- Daily task progress tracking.
- Today's tasks with status filters.
- Upcoming task preview.
- Water reminder integration.

### 3. Planner & Task Management
- Create, edit, and delete tasks.
- Organize tasks by date.
- Categories: Biology, English, Mathematics, Art, Personal, General, and Other.
- Priority levels: Low, Medium, and High.
- Track completed and pending tasks.

### 4. Animated Completion Doodles
- Animated celebrations when completing tasks.
- Eight custom doodle designs:
  - Flower
  - Star
  - Heart
  - Cloud
  - Sprout
  - Butterfly
  - Sparkles
  - Daisy

### 5. Focus Timer
- Customizable focus duration.
- Quick presets: 15, 25, and 45 minutes.
- Interactive timer slider.
- Start, pause, and reset controls.
- Focus session tracking.
- Completion notifications.

### 6. Water Intake Reminders
- Customizable reminder intervals.
- Active reminder time window.
- Daily water intake counter.
- Enable/disable reminders.
- Notification preview.

### 7. Adaptive UI & Accessibility
- Bottom navigation for mobile screens.
- Navigation rail for wider screens.
- Material 3 design.
- Accessibility descriptions.
- Responsive layouts.

---

## Tech Stack

| Category | Technology |
|---|---|
| Language | Kotlin |
| Platform | Native Android |
| IDE | Android Studio |
| UI Framework | Jetpack Compose |
| Design System | Material Design 3 |
| Architecture | MVVM |
| Authentication | Firebase Authentication |
| Sign-In | Google Credential Manager |
| Database | Cloud Firestore |
| Local Storage | SharedPreferences |
| Notifications | Android NotificationManager |
| Background Scheduling | AlarmManager |
| Image Loading | Coil |
| Build System | Gradle Kotlin DSL |
| Testing | Firebase Rules Unit Testing, Node.js |

---

##  Project Structure

```text
Bloom-Life-Planner/
│
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   │
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt
│       │   │   │
│       │   │   ├── auth/
│       │   │   │   └── AuthHelper.kt
│       │   │   │
│       │   │   ├── data/
│       │   │   │   ├── BloomDateUtils.kt
│       │   │   │   ├── BloomModels.kt
│       │   │   │   ├── BloomRepository.kt
│       │   │   │   └── FirestoreErrorHandler.kt
│       │   │   │
│       │   │   ├── notifications/
│       │   │   │   ├── BloomNotifications.kt
│       │   │   │   ├── BloomReminderReceiver.kt
│       │   │   │   ├── BloomReminderScheduler.kt
│       │   │   │   └── WaterReminderPrefs.kt
│       │   │   │
│       │   │   ├── ui/
│       │   │   │   ├── components/
│       │   │   │   ├── screens/
│       │   │   │   └── theme/
│       │   │   │
│       │   │   └── viewmodel/
│       │   │       └── BloomViewModel.kt
│       │   │
│       │   └── res/
│       │       ├── drawable/
│       │       ├── font/
│       │       └── values/
│       │
│       ├── test/
│       └── androidTest/
│
├── gradle/
│   └── libs.versions.toml
│
├── public/
│   └── assets/
│       └── aistudio/
│
├── .env.example
├── .gitignore
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
│
├── firebase.json
├── firebase-blueprint.json
├── firestore.rules
├── firestore.test.js
├── metadata.json
│
└── README.md
```

---

##  Firebase Integration

Bloom uses Firebase for authentication and cloud database functionality.

**Firebase Authentication**
- Google Sign-In.
- User authentication.
- User-specific access.

**Cloud Firestore**
- Stores student tasks.
- Stores completed focus sessions.
- Synchronizes user data.
- Separates data using authenticated user IDs.

### Database Structure

```text
users/
  └── {userId}/
      ├── tasks/
      │   └── {taskId}
      │
      └── focus_sessions/
          └── {sessionId}
```

### Security
- Unauthenticated access is denied.
- Users can access only their own data.
- Field validation and key restrictions.
- Firestore security rules.
- Automated security rule tests.

---

##  Design & Color Palette

Bloom follows a soft pastel aesthetic with a focus on simplicity and comfortable usability.

| Color | Hex Code |
|---|---|
| Blush Pink | `#FCEAF2` |
| Lavender | `#F0E4FA` |
| Dusty Pink | `#E9A3C2` |
| Berry Rose | `#C45B8B` |
| Lavender Accent | `#DCC5F2` |
| Main Text | `#39313A` |
| Muted Text | `#7A6375` |

**Typography**
- Fraunces
- Nunito

---

##  Screenshots

Add your actual application screenshots here.

| Welcome Screen | Today Dashboard | Planner |
|---|---|---|
| Add screenshot | Add screenshot | Add screenshot |

| My Tasks | Focus Timer | Water Reminder |
|---|---|---|
| Add screenshot | Add screenshot | Add screenshot |

---

##  Installation & Setup

### Requirements
- Android Studio.
- JDK 11 or later.
- Android SDK.
- Firebase project.
- Internet connection.

### Step 1: Clone the repository

```bash
git clone YOUR_GITHUB_REPOSITORY_URL
```

### Step 2: Open the project

1. Open Android Studio.
2. Select Open Project.
3. Choose the cloned `Bloom-Life-Planner` folder.
4. Allow Gradle to synchronize dependencies.

### Step 3: Configure Firebase

1. Create a Firebase project.
2. Register your Android application.
3. Enable Firebase Authentication.
4. Enable Google Sign-In.
5. Enable Cloud Firestore.
6. Add your `google-services.json` file to the `app/` directory.
7. Configure the required SHA-1 fingerprint.

### Step 4: Run the application

Connect an Android device or start an emulator.

Run the application using Android Studio or execute:

```bash
./gradlew :app:assembleDebug
```

For Windows:

```bash
gradlew.bat :app:assembleDebug
```

---

## Testing

Bloom includes automated Firestore security rule testing.

Run the Firebase emulator and execute:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

Testing covers:
- Authentication restrictions.
- Task creation and modification.
- User data isolation.
- Invalid data rejection.
- Focus session security.

---

##  Project Objective

The objective of Bloom is to create a simple, student-friendly digital planner that brings academic productivity and personal wellness together in one Android application.

Instead of switching between multiple applications, students can manage their daily schedules, track their tasks, focus on studying, and maintain healthy habits in one place.

---

##  Development

**Project:** Bloom – Life Planner  
**Platform:** Android  
**Development:** Solo Project  
**Language:** Kotlin  
**Backend Services:** Firebase Authentication & Cloud Firestore

---

*Made with 🌸 and Kotlin.*
