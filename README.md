<p align="center">
  <img src="https://raw.githubusercontent.com/jetbabareal/TungTV/refs/heads/main/app/src/main/res/drawable/ic_launcher.png" alt="TungTV Banner" width="700"/>
</p>

<h1 align="center">TungTV - Android TV Video Streamer</h1>

<p align="center">
  <strong>Stream your video library directly to your Android TV over your local WiFi network. No internet, no hassle.</strong>
</p>

<p align="center">
    <a href="https://github.com/jetbabareal/TungTV/releases/latest">
      <img src="https://img.shields.io/github/v/release/jetbabareal/TungTV?label=Latest%20Version&style=for-the-badge" alt="Latest Version">
    </a>
    <a href="https://opensource.org/licenses/MIT">
      <img src="https://img.shields.io/badge/License-MIT-yellow.svg?style=for-the-badge" alt="License: MIT">
    </a>
    <img src="https://img.shields.io/badge/API-21%2B-brightgreen.svg?style=for-the-badge" alt="API 21+">
</p>

<p align="center">
  <a href="#-key-features">Features</a> •
  <a href="#-getting-started">Installation</a> •
  <a href="#-how-it-works">How It Works</a> •
  <a href="#-technical-details">Technical Details</a> •
  <a href="#-license">License</a>
</p>

---

## 📥 Download

Click the button below to download the latest APK file directly.

<p align="center">
  <a href="https://github.com/jetbabareal/TungTV/releases/download/v1.0/TungTV.1.0.apk">
    <img src="https://img.shields.io/badge/Download-TungTV_v1.0.apk-blue?style=for-the-badge&logo=android" alt="Download APK">
  </a>
</p>

---

## ✨ Key Features

TungTV is designed to be a simple, powerful, and private way to enjoy your media on the big screen.

-   **📺 Native Android TV App**: A user interface built from the ground up for easy navigation with a D-Pad remote (Minimum SDK 21).
-   **📡 Stream Over WiFi**: Play video files from any device on your local network without needing to transfer them first.
-   **🌐 No Internet Required**: Operates entirely on your local network. Your media and your viewing habits stay private.
-   **🎬 Wide Format Support**: Natively supports a variety of popular video containers like `.mp4`, `.mkv`, and `.avi`.
-   **🔎 Automatic Discovery**: Automatically scans and discovers available media servers or stream sources on your network.
-   **🛋️ User-Friendly Interface**: A clean, intuitive layout that makes browsing and playing your content effortless.

## 🚀 Getting Started

Follow these simple steps to install TungTV on your Android TV or set-top box.

1.  **Download the APK**
    -   Download the `TungTV.1.0.apk` file from the [download button](#-download) above or the official [Releases page](https://github.com/jetbabareal/TungTV/releases).

2.  **Transfer the APK to Your TV**
    -   The easiest way is to use a USB flash drive. Alternatively, you can use an app like "Send files to TV" to transfer it wirelessly.

3.  **Enable Unknown Sources**
    -   On your Android TV, go to `Settings > Security & Restrictions`.
    -   Find the "Unknown sources" option and enable it. This allows you to install apps from outside the Google Play Store.

4.  **Install the Application**
    -   Open a file manager app on your Android TV (like "File Commander" or "X-plore").
    -   Navigate to where you saved the `.apk` file and select it to begin the installation.
    -   Once installed, you'll find TungTV in your app drawer!

## ⚙️ How It Works

TungTV operates on a robust client-server architecture. The Android TV application acts as the **client**. It discovers video streams made available by a **server** on your local network.

It utilizes the **HTTP Live Streaming (HLS)** protocol, which breaks the video into small chunks. This ensures a smooth, adaptive, and buffer-free playback experience, even over a wireless connection.

## 🛠️ Technical Details

Here's a look under the hood at the technologies that power TungTV.

| Component            | Details                               |
| -------------------- | ------------------------------------- |
| **Architecture**     | Client-Server                         |
| **Streaming Protocol**| HTTP Live Streaming (HLS)             |
| **Supported Video**  | H.264 (AVC), H.265 (HEVC), VP9, MPEG-4  |
| **Supported Audio**  | AAC, MP3, AC-3 (Dolby Digital)        |

## 📄 License

This project is licensed under the MIT License. See the [LICENSE.md](LICENSE.md) file for details.

---
<p align="center">
  <small>Made with ❤️ for a better media experience.</small>
</p>
