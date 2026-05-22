# PathPace

PathPace is a production-ready, visually polished social fitness tracking app for walking and cycling. It pairs a Jetpack Compose Android client with a Node.js/Express backend and uses the Gemini API to generate personalized training insights.

## Features

- Real-time GPS tracking simulation for walks and rides
- Interactive card-based activity UI
- Social feed for sharing activities with friends
- Gamified achievements and challenges
- Safety SOS tools
- AI-powered training insights via Gemini
- Web dashboard for monitoring backend activity

## Project Structure

```
pathpace/
├── app/         # Android client (Kotlin, Jetpack Compose)
│   └── src/main/java/com/example/
│       ├── data/         # API, local DB, models, repository
│       └── ui/           # Screens, theme, view models
├── backend/     # Node.js/Express REST API + dashboard
│   ├── server.js
│   ├── database.js
│   ├── data/    # JSON-backed storage (users, activities, challenges)
│   └── public/  # Web dashboard
└── build.gradle.kts
```

## Tech Stack

**Android client**
- Kotlin, Jetpack Compose
- Retrofit for API calls
- Gemini API for AI insights
- Material 3 theming

**Backend**
- Node.js + Express
- JWT auth (with `User-Id` header fallback)
- bcryptjs for password hashing
- JSON file storage

## Getting Started

### Prerequisites

- JDK 17+ and Android Studio (for the app)
- Node.js 18+ (for the backend)
- A Gemini API key

### Configure environment

Copy `.env.example` to `.env` and provide your Gemini API key:

```bash
cp .env.example .env
# Edit .env and set GEMINI_API_KEY
```

### Run the backend

```bash
cd backend
npm install
npm start
```

The API and dashboard will be available at `http://localhost:5000`.

### Build and run the Android app

Open the project root in Android Studio and run the `app` configuration on an emulator or device. To build from the command line:

```bash
./gradlew :app:assembleDebug
```

When using the Android emulator, the backend is reachable at `http://10.0.2.2:5000`.

## Backend API

The backend exposes REST endpoints for authentication, activities, social feed, and challenges. Requests can be authenticated either with a standard `Authorization: Bearer <token>` header or with a `User-Id` header for simpler client integrations.

## License

Private project — all rights reserved.
