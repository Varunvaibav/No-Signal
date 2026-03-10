# Smart Music Player 🎧✨

A modern, high-performance Android music application that leverages the power of **Google Gemini AI** to transform your local music library into an intelligently curated experience.

![App Preview](https://github.com/user-attachments/assets/uploaded_image_1764324826774.png)

## 🚀 Vision
Most music players only play what you have. This Smart Music Player *understands* what you have. By combining the reliability of offline playback with the intelligence of LLMs, it provides a "streaming-class" curation experience for your own local files.

## ✨ Features

### 🧠 Intelligent AI Core (Google Gemini)
- **Deep Metadata Analysis**: Automatically classifies your library by mood, sub-genre, energy level, and more.
- **AI Playlist Generation**: Creates themed playlists based on your entire collection (e.g., "70s Road Trip" or "Melancholic Rain").
- **Local Smart Engine**: After initial AI analysis, the app can generate dozens of fresh playlists instantly without further API calls.
- **ID3 Tag Correction**: Fixes missing or incorrect artist and title information automatically.

### 🎵 Premium Playback
- **Media3 Framework**: Seamless background playback, lock screen controls, and system-wide integration.
- **High Performance**: Optimized for large libraries with thousands of songs.
- **Sleep Timer**: Built-in timer for late-night listening.
- **Gapless Playback**: Smooth transitions between tracks.

### 📊 Insights & Stats
- **Playback Analytics**: Detailed statistics on your listening time and play counts.
- **Most Played Tracking**: Automatically identifies your favorite tracks.
- **For You Section**: Daily recommendations based on your habits and library metadata.

### 🎨 Modern UI/UX
- **Jetpack Compose UI**: Smooth, native performance with elegant animations.
- **Glassmorphism Aesthetic**: Modern design with vibrant gradients and glass-like surfaces.
- **Smart Dashboard**: A dedicated view to monitor AI tasks and library health.

## 🛠 Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose (Material 3)
- **Playback**: Jetpack Media3
- **Database**: Room (with Migrations)
- **Networking**: Retrofit & OKHttp
- **AI**: Google Generative AI SDK (Gemini)
- **DI**: Hilt (Dependency Injection)
- **Coroutines**: Structured concurrency for all async tasks
- **Security**: EncryptedSharedPreferences for API key management

## 📦 Getting Started

### Prerequisites
- Android Studio Ladybug or newer.
- A Google Gemini API Key (available for free from [Google AI Studio](https://aistudio.google.com/)).

### Installation
1. Clone the repository.
2. Open the project in Android Studio.
3. Add your Gemini API Key in the **Settings** screen within the app.
4. Run the "Analyze Library" action in the Smart Library menu to begin the magic.

## 🛡 Privacy & Security
- All audio processing is done locally on the device.
- Only song metadata (Artist, Title, Album) is sent to the Gemini API for analysis.
- Your API key is stored securely using Android's EncryptedSharedPreferences.

## 🤝 Contributing
Contributions are welcome! Whether it's a bug fix, new feature, or documentation improvement, please feel free to open a PR.

---
*Built with ❤️ for music lovers who believe their local files deserve better.*
