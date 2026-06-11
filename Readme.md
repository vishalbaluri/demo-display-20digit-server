# Demo Display 20 Digit Server

Android application developed in Java for controlling and managing 20-digit digital display boards through an ESP32-based controller over Wi-Fi.

---

## Overview

Demo Display 20 Digit Server is designed to manage and update 20-digit electronic display boards in real time. The application provides an easy-to-use interface for sending character data, configuring display behavior, monitoring connectivity, and communicating directly with ESP32-powered display hardware.

The solution is suitable for industrial displays, information boards, queue systems, production monitoring displays, and custom LED display applications.

---

## Features

### User Authentication

* Secure application access
* Controlled display management

### 20-Digit Display Management

* Real-time display updates
* Character and numeric display support
* Multi-field display management
* Quick content modification

### Device Connectivity

* ESP32 connection monitoring
* Wi-Fi status verification
* Reliable communication handling

### Display Configuration

* Display parameter management
* Content refresh support
* Dynamic display updates

### Real-Time Communication

* HTTP communication with ESP32
* Instant display synchronization
* Fast data transmission

### Local Data Persistence

* SharedPreferences integration
* Automatic restoration of saved data
* Persistent user configurations

---

## Technology Stack

### Frontend

* Android XML Layouts
* Material Design Components

### Backend Logic

* Java

### Networking

* OkHttp / HTTP Communication

### Local Storage

* SharedPreferences

### Device Communication

* ESP32 Wi-Fi Controller

---

## Project Structure

```text
app/
├── src/main/java
│   ├── LoginActivity.java
│   ├── MainActivity.java
│   ├── SettingsActivity.java
│   └── Utility Classes
│
├── src/main/res
│   ├── layout
│   ├── drawable
│   ├── values
│   └── mipmap
│
├── AndroidManifest.xml
└── build.gradle.kts
```

---

## Requirements

* Android Studio
* Android SDK
* Java 8+
* ESP32 Device
* Wi-Fi Network

---

## Installation

### Clone Repository

```bash
git clone <repository-url>
```

### Open Project

1. Open Android Studio
2. Select **Open Existing Project**
3. Choose the project folder

### Build Project

```bash
./gradlew build
```

### Run Application

1. Connect an Android device or emulator
2. Click **Run** in Android Studio

---

## Usage

### Step 1

Launch the application.

### Step 2

Connect to the ESP32 Wi-Fi network.

### Step 3

Verify device connectivity status.

### Step 4

Enter character or numeric content for the display.

### Step 5

Configure display settings if required.

### Step 6

Send the data to the display board.

### Step 7

Verify updates on the connected 20-digit display.

### Step 8

Modify and resend content whenever needed.

---

## Permissions Used

* INTERNET
* ACCESS_NETWORK_STATE
* ACCESS_WIFI_STATE

---

## Key Functionalities

* 20-digit display management
* Real-time ESP32 communication
* Wi-Fi connectivity monitoring
* Display configuration support
* Local data persistence
* Dynamic content updates

---

## Future Enhancements

* Multiple display support
* Cloud synchronization
* Remote device monitoring
* Scheduled display updates
* Display templates and presets
* Advanced user management

---

## Security Notes

* Store device credentials securely.
* Avoid exposing production endpoints publicly.
* Use secure network configurations in production environments.

---

## Use Cases

* Industrial Information Displays
* Queue Management Systems
* Production Monitoring Boards
* Digital Signage Systems
* Information Display Panels
* Custom ESP32 Display Solutions

---

## Author

Developed for 20-Digit Digital Display Management System.
