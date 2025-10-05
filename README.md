# Budget App - Android Expense Tracker

A modern Android expense tracking application built with Kotlin that demonstrates industry-standard mobile development practices. This app serves as a comprehensive learning project showcasing OCR technology, local database management, data visualization, and camera integration in Android development.

## 📱 Features

### Core Functionality
- **Receipt Scanning**: Capture receipts using device camera with automatic text extraction
- **Smart OCR Processing**: ML Kit-powered text recognition with intelligent data parsing
- **Expense Management**: Add, view, edit, and delete expense records
- **Local Data Storage**: Offline-first approach using Room database
- **Analytics Dashboard**: Visual expense tracking with interactive charts
- **Image Storage**: Local receipt image storage and retrieval

### Advanced Capabilities
- **Intelligent Receipt Analysis**: Automatic detection of totals, items, and store information
- **Smart Suggestions**: AI-powered expense categorization and description suggestions
- **Receipt Text Extraction**: Full OCR text display with copy functionality
- **Date Range Analytics**: Filter expenses by time periods
- **Responsive UI**: Modern Material Design with smooth animations

## 🏗️ Architecture

This application follows **MVVM (Model-View-ViewModel)** architecture pattern with Repository pattern for clean separation of concerns:
## 
## 
```
├── data/
│ ├── database/ # Room database implementation
│ │ ├── entities/ # Data entities
│ │ ├── dao/ # Data Access Objects
│ │ └── converters/ # Type converters
│ └── repository/ # Repository pattern implementation
├── ui/ # User Interface layers
│ ├── addexpense/ # Add expense feature
│ ├── expenses/ # Expense list feature
│ ├── expensedetail/ # Expense detail feature
│ └── analytics/ # Analytics dashboard
└── utils/ # Utility classes
├── OCRService # OCR processing service
└── ImageUtils # Image handling utilities
```
## 
## 
## 🛠️ Technology Stack

### Core Android Components
- **Language**: Kotlin 100%
- **UI**: View Binding + Material Design Components
- **Architecture**: MVVM + Repository Pattern
- **Lifecycle Management**: Android Architecture Components

### Key Libraries & Dependencies


```kotlin
// Database & Persistence
implementation("androidx.room:room-runtime:2.6.1") // https://developer.android.com/jetpack/androidx/releases/room
implementation("androidx.room:room-ktx:2.6.1") // https://developer.android.com/training/data-storage/room
ksp("androidx.room:room-compiler:2.6.1") // https://developer.android.com/training/data-storage/room/defining-data

// Camera & Image Processing
implementation("androidx.camera:camera-core:1.3.4") // https://developer.android.com/jetpack/androidx/releases/camera
implementation("androidx.camera:camera-camera2:1.3.4") // https://developer.android.com/training/camerax
implementation("androidx.camera:camera-lifecycle:1.3.4") // https://developer.android.com/training/camerax/architecture
implementation("androidx.camera:camera-view:1.3.4") // https://developer.android.com/training/camerax/preview
implementation("com.github.bumptech.glide:glide:4.16.0") // https://bumptech.github.io/glide/

// OCR & Machine Learning
implementation("com.google.mlkit:text-recognition:16.0.0") // https://developers.google.com/ml-kit/vision/text-recognition/android
implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.0") // https://developers.google.com/ml-kit/vision/text-recognition

// Data Visualization
implementation("com.github.PhilJay:MPAndroidChart:v3.1.0") // https://github.com/PhilJay/MPAndroidChart

// Asynchronous Programming
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1") // https://kotlinlang.org/docs/coroutines-overview.html
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1") // https://kotlin.github.io/kotlinx.coroutines/kotlinx-coroutines-play-services/

```
## 🚀 Getting Started

### Prerequisites
- Android Studio **Hedgehog | 2023.1.1** or newer  
- Android SDK **API 24+ (Android 7.0)**  
- Kotlin **1.9.0+**  
- Device with camera capability  

### Installation
1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/budget-app-android.git
   cd budget-app-android

2. **Open in Android Studio**

- Select Open an existing project
- Navigate to the cloned directory

3. **Sync Project**

- Let Gradle sync dependencies
- Ensure all required SDKs are installed

4.  **Run the Application**

- Connect an Android device or start an emulator
- Click the Run button or press Shift + F10















