# SubWise — Subscription Management System

## 1. Project Overview

SubWise is a Java-based subscription management application developed under Track 8: Fintech & Personal Finance.

It helps users manage recurring subscriptions, monitor monthly spending, set budgets, receive renewal reminders, and obtain AI-powered money-saving recommendations.

**UN Sustainable Development Goal:** SDG 12 — Responsible Consumption and Production.

## 2. Technologies Used

- Java
- Java Swing (GUI)
- Java arrays and object-oriented programming
- Text-file storage
- ILMU AI API
- Java HttpURLConnection

## 3. Requirements

- Java Development Kit (JDK) installed.
- Internet connection for the external AI feature.
- ILMU AI API key for AI explanations.

## 4. Project Structure

- `src/` — Java source code.
- `assets/` — Application icons and assets.
- `data/` — Alternative subscription plan catalogue.
- `config.example.txt` — Example API configuration.

## 5. AI Configuration

1. Copy `config.example.txt` and name the copy `config.txt`.
2. Insert your own ILMU AI API key into `config.txt`.
3. Keep `config.txt` in the project root directory.
4. Never upload or share your actual API key.

If the AI service is unavailable, SubWise provides fallback handling so the application can continue running.

## 6. How to Compile and Run

Open Terminal in the project directory.

Compile:

```bash
mkdir -p out
javac -d out $(find src -name "*.java")
```

Copy assets:

```bash
cp -r assets out/
```

Run:

```bash
java -cp out subwise.Main
```

## 7. Data Storage

SubWise stores subscription and budget information in text files under the user's `.subwise` directory.

AI responses are logged in `ai_log.txt` in the project directory.

## 8. Main Features

- Add and remove subscriptions.
- Monthly and yearly billing cycles.
- Monthly spending dashboard.
- Budget management.
- Upcoming renewal tracking.
- Desktop renewal notifications.
- AI-powered subscription recommendations.
- Text-file data persistence.
