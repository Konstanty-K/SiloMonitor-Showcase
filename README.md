# SiloMonitor Showcase 🌾📱

> **Mobile Apps course project (Automation and Robotics, Poznań University of Technology). An offline-first Android (Jetpack Compose) & Python (FastAPI) system for grain silo telemetry. Features MVVM, Room DB, Retrofit, and ML Kit. A demonstration of full-stack IoT architecture.**

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-0095D5?&style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Compose-4285F4?style=for-the-badge&logo=android&logoColor=white)
![Python](https://img.shields.io/badge/Python-FFD43B?style=for-the-badge&logo=python&logoColor=blue)
![FastAPI](https://img.shields.io/badge/FastAPI-005571?style=for-the-badge&logo=fastapi)

## 🎓 Academic Context
This project was developed as the final assignment for the Mobile Applications course at **Poznań University of Technology** (Faculty of Control, Robotics and Electrical Engineering). 
* **Final Grade:** 5.0 (100% max score)
* **Goal:** Design and implement a robust, production-ready mobile architecture for an IoT hardware ecosystem.

---

## 📸 App Preview

*(Upload your screenshots to GitHub and replace these placeholder links!)*

<div align="center">
  <img src="link_to_your_dashboard_screenshot.jpg" width="250" alt="Dashboard Screen"/>
  <img src="link_to_your_qr_scanner_screenshot.jpg" width="250" alt="QR Scanner Screen"/>
  <img src="link_to_your_dark_mode_screenshot.jpg" width="250" alt="Dark Mode Screen"/>
</div>

---

## 🚀 Key Features & Architecture

This repository highlights the core engineering challenges solved during development:

* **Offline-First Architecture:** The app is fully functional without an internet connection. It utilizes a local **Room (SQLite)** database as the single source of truth. Background coroutines synchronize local data with the cloud via **Retrofit** only when a network is available, preventing UI blocking and data race conditions.
* **Hardware Provisioning via AI:** Instead of manual data entry, the system uses **Google ML Kit** and **CameraX** to scan QR tags on physical MCU (Microcontroller Unit) stations, instantly decoding JSON payloads to configure the network.
* **Modern UI/UX:** Built entirely with **Jetpack Compose**. Features dynamic state hoisting, custom vector icons drawn on `Canvas`, seamless Dark/Light mode, and instant i18n (Polish/English) switching via `AppCompatDelegate`.
* **Clean Architecture:** Strict adherence to the **MVVM** (Model-View-ViewModel) pattern, ensuring separation of concerns and testability.

## 💻 Tech Stack Highlights

**Frontend (Android):**
* Kotlin
* Jetpack Compose (UI)
* Coroutines & Flow (Asynchronous programming)
* Room (Local Database)
* Retrofit2 & Gson (REST API Communication)
* CameraX & Google ML Kit (Vision/QR)
* Coil (Asynchronous Image/GIF loading)

**Backend (API):**
* Python 3.9+
* FastAPI (Asynchronous REST API)
* Uvicorn

---

## 📂 Repository Structure (Showcase)

*Note: As this project is intended for future commercialization, this repository serves as a technical showcase. The full proprietary codebase and hardware PCB schematics are kept private.*

The `src_highlights/` directory contains selected, unmodified source files demonstrating code quality and architectural decisions:
1. `SiloViewModel.kt` - Demonstrates state management, coroutines, and dependency injection.
2. `SiloDao.kt` / `AppDatabase.kt` - Demonstrates local database schema and offline-first queries.
3. `DashboardScreen.kt` - Demonstrates modern declarative UI building with Jetpack Compose.

---

## 📄 License
**Copyright (c) 2026 Konstanty Kaszubski. All Rights Reserved.**

This is a proprietary showcase. The code snippets and architecture described in this repository may not be copied, distributed, modified, or used for commercial purposes without explicit permission from the author.
