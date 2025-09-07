TungTV - Android TV Video Streamer

<div align="center">

https://img.shields.io/badge/Android-Android%20TV-green?logo=android https://img.shields.io/badge/min%20SDK-21%2B-brightgreen https://img.shields.io/badge/license-MIT-blue https://img.shields.io/badge/GitHub-Open%20Source-success

Seamless Video Streaming from Mobile to Television

</div>

📱 Overview

TungTV is a high-performance Android TV application that enables wireless video streaming from your mobile device to your television. Utilizing WiFi Direct technology, it provides smooth, low-latency video playback without the need for external hardware or internet connection.

✨ Key Features

· 📺 Smart TV Integration: Optimized for Android TV with Leanback UI
· ⚡ Instant Streaming: Direct WiFi connection for minimal latency
· 🎭 Universal Format Support: Plays most video formats seamlessly
· 🔒 Local Network Only: No internet required - completely offline operation
· 📱 Easy File Selection: Intuitive interface for browsing and selecting videos
· 🌐 Auto-Discovery: Automatically detects compatible devices on network

🛠 Technical Specifications

· Platform: Android TV (Minimum SDK 21)
· Architecture: Client-Server model
· Streaming Protocol: HTTP Live Streaming (HLS)
· Video Codecs: H.264, H.265, VP9, MPEG-4
· Audio Codecs: AAC, MP3, AC-3
· Network: WiFi Direct/WiFi LAN

🚀 How It Works

1. Select Video: Choose any video file from your device storage
2. Auto-Connect: App automatically discovers your Android TV
3. Stream: Video streams instantly to your television
4. Control: Use your phone as a remote control during playback

📥 Installation

For End Users:

Download the latest APK from Releases and install on your Android TV.

For Developers:

```bash
git clone https://github.com/jetbabareal/TungTV.git
cd TungTV
# Open in Android Studio and build
```

🏗 Architecture

```
Mobile Device (Server) → WiFi Network → Android TV (Client)
```

· Server Component: Handles video encoding and streaming
· Client Component: Receives and decodes video stream
· Network Layer: Manages device discovery and connection

🔧 Requirements

· Android TV device (Android 5.0+)
· WiFi network (both devices on same network)
· Video files stored on mobile device

📊 Performance

· Latency: <200ms
· Resolution Support: Up to 4K UHD
· Bitrate: Adaptive up to 20Mbps
· Buffer Time: <2 seconds

🤝 Contributing

We welcome contributions! Please feel free to submit pull requests, report bugs, or suggest new features.

📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

🆘 Support

Having issues?

1. Check that both devices are on the same WiFi network
2. Ensure your Android TV supports the video format
3. Verify storage permissions are granted

Create an issue on GitHub for technical support.

---

<div align="center">

Experience big-screen entertainment without cables or complexity

[⭐ Star this repo] | [📱 Download APK] | [🐛 Report Issues]

</div>
