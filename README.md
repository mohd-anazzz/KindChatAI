# KindChat AI 🤖💬

### AI-Powered Chat Application for Toxic Message Detection and Intelligent Rephrasing

KindChat AI is an intelligent chat application designed to encourage safe, respectful, and positive digital communication. It combines real-time messaging, AI-powered toxicity detection, and intelligent text rephrasing to help users communicate more responsibly.

The application uses **Android (Java)** for the mobile interface, **Firebase** for authentication and real-time messaging, and a **Python Flask backend with Google Gemini AI** for intelligent message analysis and content assistance.

---

## 📱 Screenshots

### Application Branding

![KindChat AI App Icon](screenshots/app-icon.png)

### Application Screens

| Login | Registration |
|---|---|
| ![Login Screen](screenshots/login.png) | ![Registration Screen](screenshots/register.png) |

| Chat Screen | Toxicity Detection |
|---|---|
| ![Chat Screen](screenshots/chat-screen.png) | ![Toxicity Detection](screenshots/toxicity-detection.png) |

| AI Rephrasing | Image Analysis |
|---|---|
| ![AI Rephrasing](screenshots/ai-rephrasing.png) | ![Image Analysis](screenshots/image-analysis.png) |

### Analytics Dashboard

![Analytics Dashboard](screenshots/analytics-dashboard.png)

---

## 🚀 Key Features

### 1. User Authentication
- Firebase Email and Password authentication.
- User registration and login.
- Forgot password functionality.
- Persistent authentication sessions.
- User profile information stored in Firebase Realtime Database.

### 2. Real-Time Chat
- Firebase-powered real-time messaging.
- Sender identification.
- Message synchronization.
- Separate message bubbles for sent and received messages.

### 3. AI-Powered Toxicity Detection
- Analyzes messages before sending.
- Identifies potentially harmful or offensive language.
- Classifies message severity.
- Displays warnings for flagged messages.
- Allows users to choose an available response action.

### 4. Intelligent AI Rephrasing
- Uses Google Gemini AI.
- Generates alternative versions of flagged messages.
- Supports multiple communication tones.
- Helps users express their thoughts more respectfully.

### 5. AI Image Analysis
- Upload images for AI-powered analysis.
- Generates image descriptions.
- Identifies objects and activities.
- Provides a safety assessment.

### 6. Voice Message Transcription
- Records audio using the Android application.
- Sends audio to the Flask backend.
- Converts speech into text using Gemini AI.
- Returns the transcription to the application.

### 7. OCR (Optical Character Recognition)
- Extracts text from images.
- Uses Google ML Kit Text Recognition.

### 8. Analytics Dashboard
- Total messages analyzed.
- Number of flagged messages.
- Flagged-message percentage.
- Severity distribution.

---

## 🛠️ Technology Stack

| Component | Technologies |
|---|---|
| Mobile Application | Android Studio, Java |
| UI Development | XML, Material Design |
| Authentication | Firebase Authentication |
| Real-Time Database | Firebase Realtime Database |
| Backend | Python, Flask |
| AI Integration | Google Gemini API |
| Toxicity Analysis | Python NLP and AI services |
| Image Analysis | Gemini AI |
| Audio Transcription | Gemini AI |
| OCR | Google ML Kit |
| API Communication | Retrofit, Gson |
| HTTP Backend Hosting | Render |
| Analytics Storage | SQLite |
| Testing | Pytest |

---

## 🏗️ System Architecture

```text
              KINDCHAT AI
                   |
          Android Application
               (Java)
                   |
       +-----------+-----------+
       |                       |
 Firebase Services        Flask Backend
       |                       |
 +-----+------+       +--------+---------+
 |            |       |        |         |
Authentication Database  Toxicity  Rephrase
                          Detection  Service
                                  |
                            Gemini AI
                                  |
                       +----------+----------+
                       |                     |
                  Image Analysis       Audio Transcription
                       |                     |
                       +----------+----------+
                                  |
                            Analytics
                             (SQLite)
```

### Application Workflow

1. A user registers or logs in through Firebase Authentication.
2. Users exchange messages through Firebase Realtime Database.
3. Messages are submitted to the Flask backend for moderation.
4. The backend analyzes the message and returns its toxicity assessment.
5. If a message is flagged, the application provides the available warning and rephrasing actions.
6. Gemini AI generates alternative text when rephrasing is requested.
7. Moderation events are recorded for analytics.

---

## 📂 Project Structure

```text
KindChatAI/
│
├── android-app/
│   ├── app/
│   │   ├── src/main/
│   │   │   ├── java/com/example/aichatapp/
│   │   │   │   ├── MainActivity.java
│   │   │   │   ├── LoginActivity.java
│   │   │   │   ├── RegisterActivity.java
│   │   │   │   ├── ForgotPasswordActivity.java
│   │   │   │   ├── AnalyticsActivity.java
│   │   │   │   ├── Message.java
│   │   │   │   ├── MessageAdapter.java
│   │   │   │   ├── AudioRecorder.java
│   │   │   │   └── network/
│   │   │   │
│   │   │   ├── res/
│   │   │   └── AndroidManifest.xml
│   │   │
│   │   └── build.gradle.kts
│   │
│   └── settings.gradle.kts
│
├── backend/
│   ├── app/
│   │   ├── api/
│   │   │   └── routes.py
│   │   ├── core/
│   │   │   ├── config.py
│   │   │   ├── limiter.py
│   │   │   ├── logging_config.py
│   │   │   └── validation.py
│   │   └── services/
│   │       ├── analytics_service.py
│   │       ├── toxicity_service.py
│   │       ├── rephrase_service.py
│   │       ├── image_analysis_service.py
│   │       └── audio_transcription_service.py
│   │
│   ├── tests/
│   ├── requirements.txt
│   ├── run.py
│   ├── Procfile
│   └── .env.example
│
├── docs/
│   ├── api.md
│   ├── architecture.md
│   └── openapi.yaml
│
├── screenshots/
│
├── .gitignore
└── README.md
```

---

## ⚙️ Installation and Setup

### Prerequisites

Install the following:

- Android Studio
- JDK 11 or compatible configured Gradle toolchain
- Python 3.10 or later
- Git
- A Google account
- Firebase project
- Google Gemini API key

### 1. Clone the Repository

```bash
git clone https://github.com/mohd-anazzz/KindChatAI.git
cd KindChatAI
```

### 2. Android Application Setup

1. Open Android Studio.
2. Select **Open**.
3. Choose the `android-app` directory.
4. Allow Gradle synchronization to complete.
5. Configure the Firebase project as explained below.
6. Run the application on an emulator or Android device.

### 3. Firebase Setup

KindChat AI uses Firebase Authentication and Firebase Realtime Database.

#### Create a Firebase Project

1. Visit [Firebase Console](https://console.firebase.google.com/).
2. Create a new Firebase project.
3. Add an Android application.
4. Use the Android package name:

```text
com.example.aichatapp
```

5. Download `google-services.json`.
6. Place it inside:

```text
android-app/app/google-services.json
```

7. Ensure the Google Services Gradle plugin is configured in the Android project.

#### Enable Firebase Authentication

1. Open Firebase Console.
2. Select **Authentication**.
3. Open **Sign-in method**.
4. Enable **Email/Password**.
5. Save the configuration.

#### Configure Firebase Realtime Database

1. Open **Realtime Database** in Firebase Console.
2. Create a database.
3. Configure database rules.
4. Ensure authenticated users can access only the data permitted by your application's security rules.

Example starting rules:

```json
{
  "rules": {
    "users": {
      "$uid": {
        ".read": "auth != null && auth.uid == $uid",
        ".write": "auth != null && auth.uid == $uid"
      }
    },
    "messages": {
      ".read": "auth != null",
      "$messageId": {
        ".write": "auth != null && newData.child('senderUid').val() == auth.uid"
      }
    }
  }
}
```

**Security note:** These are starting rules for the current message structure, not a complete production authorization policy. In particular, harden message updates and deletions, validate message fields, and restrict reads to the intended conversations or groups before production use.

**Important:** Never commit service-account private keys or other administrative credentials to GitHub. Protect your Firebase database with security rules.

### 4. Backend Setup

Navigate to the backend folder:

```bash
cd backend
```

Create a virtual environment:

```bash
python -m venv .venv
```

Activate it on Windows:

```powershell
.venv\Scripts\Activate.ps1
```

Install dependencies:

```bash
pip install -r requirements.txt
```

### 5. Gemini API Configuration

Create a `.env` file inside the backend directory.

```text
backend/.env
```

Use the variable names and settings defined in `.env.example` and `app/core/config.py`.

For example, if your configuration uses these names:

```env
GEMINI_API_KEY=your_gemini_api_key
GEMINI_MODEL=your_configured_model
```

Obtain a Gemini API key from [Google AI Studio](https://aistudio.google.com/).

**Never upload `.env` or your real API key to GitHub.**

### 6. Run the Backend

From the `backend` directory:

```bash
python run.py
```

The local development server is expected to run at:

```text
http://127.0.0.1:5000
```

### 7. Android Backend Configuration

The Android application uses the backend URL configured in:

```text
android-app/app/src/main/java/com/example/aichatapp/network/ApiConfig.java
```

For the deployed backend, configure:

```java
public static final String BASE_URL =
        "https://ai-toxic-server.onrender.com/";
```

For local Android emulator testing, the local backend address is:

```text
http://10.0.2.2:5000/
```

---

## 🌐 Backend API Endpoints

Base URL:

```text
https://ai-toxic-server.onrender.com/api/v1
```

| Method | Endpoint | Description |
|---|---|---|
| GET | `/health` | Backend health check |
| POST | `/moderation/analyze` | Analyze message toxicity |
| POST | `/ai/rephrase` | Generate alternative message wording |
| GET | `/analytics/summary` | Retrieve moderation analytics |
| POST | `/image/analyze` | Analyze uploaded images |
| POST | `/audio/transcribe` | Transcribe uploaded audio |

### Health Check

```http
GET /api/v1/health
```

Example response:

```json
{
  "api_version": "v1",
  "service": "kindchat-backend",
  "status": "healthy",
  "success": true
}
```

---

## ☁️ Backend Deployment

The Flask backend is deployed using [Render](https://render.com/).

Deployment configuration:

| Setting | Value |
|---|---|
| Runtime | Python 3 |
| Root Directory | `backend` |
| Build Command | `pip install -r requirements.txt` |
| Start Command | `gunicorn run:app` (if `run.py` exposes `app` and Gunicorn is installed) |

Configure backend environment variables in Render's Environment settings.

**Note:** Configure persistent storage for SQLite analytics data if it must survive service restarts and redeployments.

---

## 🧪 Testing

Run backend tests:

```bash
cd backend
pytest -v
```

Test the deployed health endpoint:

```text
https://ai-toxic-server.onrender.com/api/v1/health
```

---

## 🔐 Security Considerations

- Gemini API keys are stored in backend environment variables.
- Firebase Authentication is used for user authentication.
- Firebase Realtime Database security rules control access to stored data.
- Backend endpoints use input validation and request rate limiting.
- HTTPS is used for communication with the deployed backend.
- Never commit private credentials, `.env` files, or administrative Firebase keys.
- Administrative analytics operations must require server-verified authorization.

---

## 🔮 Future Enhancements

- Administrator-only analytics management.
- Enhanced conversation-level authorization.
- Improved toxicity classification.
- Multilingual toxicity detection.
- Additional AI communication tones.
- Push notifications.
- Expanded moderation analytics.
- Production-grade persistent database storage.

---

## 👨‍💻 Author

**Mohamed Anas**

Computer Science and Engineering

### Project

**KindChat AI — AI-Powered Chat Application for Toxic Message Detection and Intelligent Rephrasing**

---

## 📄 License

This project is currently available for educational and portfolio demonstration purposes. Add a formal open-source license before granting broader reuse rights.

---

## ⭐ Support

If you find this project interesting, consider giving the repository a star on GitHub!

**Repository:** [KindChatAI](https://github.com/mohd-anazzz/KindChatAI)
