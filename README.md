# 🎥 RecBolt — Modern Android Screen Recorder

> A professional-grade Android screen recording application built with modern Android development practices, Jetpack Compose, and Material 3.  
> RecBolt delivers high-quality screen capture, audio recording, customizable recording controls, and a polished user experience optimized for performance and usability.

---

## ✨ Highlights

- 📱 Modern Material 3 UI
- 🎬 High-quality screen recording
- 🎤 Microphone & internal audio capture
- ⚡ Floating control bubble
- 🎛 Quick Settings tile integration
- 📂 Built-in recordings manager
- 🚀 Optimized performance with Media APIs
- 🧩 Built entirely using Jetpack Compose

---

# 🚀 Features

## 🎥 High-Quality Screen Recording

Capture crystal-clear recordings with support for multiple resolutions:

- Native Resolution
- 1080p Full HD
- 720p HD
- 480p SD

Powered by Android's `MediaProjection` and `MediaCodec` APIs for efficient and smooth recording performance.

---

## 🔊 Flexible Audio Recording

Choose how audio should be captured:

- 🎤 Microphone Audio
- 🔈 Internal/System Audio *(Android 10+)*
- 🔇 Mute Recording

Supports simultaneous screen and audio capture for tutorials, gameplay, presentations, and demonstrations.

---

## ⚡ Floating Recording Controls

Control recordings from anywhere using a customizable floating overlay bubble.

### Features
- Start/Stop Recording
- Pause/Resume
- Quick access controls
- Minimal and non-intrusive design

Uses Android overlay APIs for seamless multitasking.

---

## 🎛 Quick Settings Tile Support

Start or stop recording instantly from the device’s Quick Settings panel without opening the application.

---

## ⚙️ Advanced Recording Configuration

Customize recording performance and output quality:

### Video Codec Support
- H.264 (AVC)
- H.265 (HEVC)

### Adjustable Parameters
- FPS Configuration
- Bitrate Control *(up to 24 Mbps)*
- Orientation Modes:
    - Auto
    - Portrait
    - Landscape

---

## 📂 Built-In Recordings Library

Manage all recordings directly inside the application.

### Library Features
- View recordings
- Play videos instantly
- Delete recordings
- Organized media browsing
- Video thumbnail previews

---

## 🎨 Modern Android UI

Built completely with:

- Jetpack Compose
- Material 3
- Responsive layouts
- Smooth animations
- Dynamic theming

Designed with a clean, modern, production-ready interface.

---

# 🏗 Architecture

RecBolt follows modern Android architecture principles for scalability, maintainability, and performance.

## Architecture Pattern
- MVVM (Model-View-ViewModel)

## Core Components
- ViewModels
- State Management
- Repository Layer
- Compose Navigation
- Lifecycle-aware components

---

# 🛠 Tech Stack

| Category | Technology |
|---|---|
| Language | Kotlin |
| UI Framework | Jetpack Compose |
| Design System | Material 3 |
| Architecture | MVVM |
| Media Playback | Media3 (ExoPlayer) |
| Screen Recording | MediaProjection API |
| Video Encoding | MediaCodec |
| Storage | Jetpack DataStore |
| Navigation | Compose Navigation |
| Image Loading | Coil |
| Concurrency | Kotlin Coroutines |

---

# 📋 Requirements

## Minimum Requirements
- Android 5.0 (API 21)+
- Android 10+ for internal audio recording

---

# 🔒 Permissions Used

| Permission | Purpose |
|---|---|
| `RECORD_AUDIO` | Capture microphone audio |
| `POST_NOTIFICATIONS` | Recording notifications (Android 13+) |
| `SYSTEM_ALERT_WINDOW` | Floating control bubble |
| `READ_MEDIA_VIDEO` | Access recordings |
| `READ_EXTERNAL_STORAGE` | Compatibility for older Android versions |

---

# 📂 Project Structure

```bash
RecBolt/
│
├── app/
│   ├── ui/                # Compose UI screens/components
│   ├── recorder/          # Recording engine & services
│   ├── player/            # Video playback logic
│   ├── data/              # DataStore & repositories
│   ├── models/            # Data models
│   ├── utils/             # Utility/helper classes
│   └── services/          # Foreground & overlay services
│
├── gradle/
└── README.md
```

---

# 🚀 Getting Started

## 1️⃣ Clone the Repository

```bash
git clone https://github.com/yourusername/RecBolt.git
```

---

## 2️⃣ Open in Android Studio

- Launch Android Studio
- Select **Open Project**
- Choose the cloned repository folder

---

## 3️⃣ Build the Project

```bash
./gradlew assembleDebug
```

Or simply use:

```text
Build → Make Project
```

---

# 📱 Usage

## Start Recording

1. Launch RecBolt
2. Grant required permissions
3. Configure recording settings
4. Tap **Start Recording**
5. Use floating controls if enabled

---

## Access Recordings

- Open the **Library** section
- View recorded videos
- Play, manage, or delete recordings

---

# ⚡ Performance Optimizations

RecBolt is optimized for:
- Low memory usage
- Efficient encoding
- Smooth recording performance
- Responsive Compose UI rendering

### Recommended
- Use HEVC (H.265) for smaller file sizes
- Use higher bitrate for professional-quality recordings
- Enable hardware acceleration when available

---

# 🧠 Future Enhancements

Planned upcoming features:

- ✂️ Built-in video editor
- ☁️ Cloud backup support
- 📡 Live streaming integration
- 🖼 Facecam overlay
- 🎙 Noise suppression
- 🌙 AMOLED optimized themes
- 🧩 Plugin support

---

# 🤝 Contributing

Contributions are welcome!

## Steps

1. Fork the repository

2. Create a feature branch

```bash
git checkout -b feature/amazing-feature
```

3. Commit your changes

```bash
git commit -m "Add amazing feature"
```

4. Push the branch

```bash
git push origin feature/amazing-feature
```

5. Open a Pull Request

---

# 📄 License

This project is licensed under the MIT License.

```text
MIT License © 2026 RecBolt
```

---

# ⭐ Support

If you like this project:

- Give it a ⭐ on GitHub
- Share it with others
- Contribute improvements

---

# 👨‍💻 About RecBolt

**RecBolt** is designed as a modern, feature-rich, and production-ready Android screen recorder focused on performance, usability, and clean architecture.  
The project demonstrates advanced Android development concepts including MediaProjection, MediaCodec, foreground services, overlay windows, modern UI design, and scalable app architecture.