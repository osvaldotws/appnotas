# Build Instructions & Troubleshooting

## Issue Encountered

The initial build failed because Gradle 9.0.0 was downloaded but was incompatible with the older plugin versions configured in the project.

## Solution Applied

The following updates were made to ensure compatibility with modern Gradle versions:

### 1. Updated Plugin Versions (build.gradle.kts)
```kotlin
plugins {
    id("com.android.application") version "8.9.0" apply false
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
    id("com.google.devtools.ksp") version "2.1.0-1.0.29" apply false
}
```

### 2. Updated Kotlin Configuration (app/build.gradle.kts)
Changed from deprecated `kotlinOptions` to new Kotlin DSL:
```kotlin
kotlin {
    jvmToolchain(17)
}
```

### 3. Updated Dependencies
All dependencies updated to latest compatible versions:
- AndroidX Core: 1.13.1
- AppCompat: 1.7.0
- Material: 1.12.0
- Lifecycle: 2.8.6
- Coroutines: 1.9.0
- Gson: 2.11.0

## Building the Project

### Option 1: Using Android Studio (Recommended)
1. Open Android Studio
2. File → Open → Select the NoteTakingApp folder
3. Wait for Gradle sync to complete
4. Click Build → Make Project
5. Run on emulator or device

### Option 2: Using Command Line

**On Windows:**
```bash
cd c:\Users\osval\Desktop\app\NoteTakingApp

# Clean build
gradlew.bat clean

# Build debug APK
gradlew.bat assembleDebug

# Install on connected device
gradlew.bat installDebug
```

**If gradlew.bat doesn't exist, use installed Gradle:**
```bash
cd c:\Users\osval\Desktop\app\NoteTakingApp
C:\Gradle\bin\gradle.bat clean
C:\Gradle\bin\gradle.bat assembleDebug
```

### Option 3: Generate Wrapper First
```bash
cd c:\Users\osval\Desktop\app\NoteTakingApp
C:\Gradle\bin\gradle.bat wrapper --gradle-version 8.9
gradlew.bat build
```

## Common Issues & Solutions

### Issue 1: "Timeout waiting to lock file hash cache"
**Solution:** Kill all Java/Gradle processes and try again
```bash
# Windows - Task Manager → End all java.exe processes
# Or use command line:
taskkill /F /IM java.exe
```

### Issue 2: "Gradle Daemon could not be started"
**Solution:** Use --no-daemon flag
```bash
gradlew.bat build --no-daemon
```

### Issue 3: SDK Not Found
**Solution:** Create/edit local.properties with your Android SDK path
```properties
sdk.dir=C\:\\Users\\YourUsername\\AppData\\Local\\Android\\Sdk
```

### Issue 4: JDK Version Mismatch
**Solution:** Ensure you're using JDK 17 or higher
- Check: `java -version`
- Set JAVA_HOME environment variable if needed

## Build Outputs

After successful build, find outputs at:
- **Debug APK:** `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK:** `app/build/outputs/apk/release/app-release-unsigned.apk`

## System Requirements

- **Java:** JDK 17 or higher
- **Gradle:** 8.9+ (or 9.x with updated plugins)
- **Android SDK:** API 24-34
- **Android Studio:** Arctic Fox or later (recommended)
- **RAM:** Minimum 4GB (8GB recommended)
- **Disk Space:** ~2GB for project + dependencies

## First Build Tips

1. **First build takes longer** - Gradle downloads all dependencies (~500MB-1GB)
2. **Use stable internet connection** - Required for downloading dependencies
3. **Check Android SDK installation** - Ensure required SDK platforms are installed
4. **Accept licenses** - You may need to accept Android SDK licenses

## Verifying the Build

After successful build:
1. Check for `BUILD SUCCESSFUL` message
2. Verify APK exists in `app/build/outputs/apk/debug/`
3. Install on device/emulator to test

## Next Steps After Build

1. Run the app on an emulator or physical device
2. Test all features (create, edit, delete notes)
3. Test export/import functionality
4. Customize colors/themes in res/values/colors.xml
5. Add app icons in res/mipmap directories

## Getting Help

If you encounter other build issues:
1. Check the full error message carefully
2. Try `gradlew.bat clean` before rebuilding
3. Invalidate Android Studio caches: File → Invalidate Caches / Restart
4. Check that all paths in local.properties are correct
5. Ensure Android SDK Build-Tools are installed
