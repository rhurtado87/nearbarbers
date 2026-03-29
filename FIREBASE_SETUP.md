# Instructions for google-services.json

## Where to Get google-services.json

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Create a new project called "NearBarbers"
3. Add an Android app with:
   - Package name: `com.nearbarbers.app`
   - App name: `NearBarbers`
   - Debug signing certificate SHA-1: (Get from Android Studio or `./gradlew signingReport`)
4. Click "Download google-services.json"
5. Move the file to `app/google-services.json`

## Important Notes

- **DO NOT** commit google-services.json to version control
- Add it to .gitignore
- Each team member should have their own copy
- Production and development may need separate Firebase projects

## Alternative: Android Studio Auto-Setup

1. In Android Studio: Tools → Firebase
2. Select "Authentication"
3. Click "Get Started"
4. Follow the wizard to connect Firebase
5. This will automatically create and download google-services.json

## After Placement

Once you have the file in place:
```bash
./gradlew clean build
```

This will compile the Firebase configuration into your app.
