# Blockism Reply Assist (Android, v0.2: free, no backend)

## Get an installable APK without Android Studio (from a phone or PC)
1. Make a free GitHub account and a new repository.
2. Upload everything in this folder, including the hidden `.github/workflows/build-apk.yml`.
   (If the web upload skips it: Add file > Create new file, name it `.github/workflows/build-apk.yml`, paste the contents.)
3. Open the Actions tab > "Build APK" > Run workflow. Wait about 5-10 minutes.
4. Open the finished run, download the artifact "BlockismReplyAssist-APK", unzip it, and install app-debug.apk
   (allow "Install unknown apps" when asked). It is a debug-signed build, fine for personal use and testing.

The workflow downloads sherpa-onnx v1.12.23 (native libs + Kotlin API) automatically. Untested here: if the build fails, the log
shows why (most likely a small API difference in the sherpa-onnx Kotlin files; adjust PiperPlayer.kt).

## Android Studio instead
Open the folder, then add sherpa-onnx yourself: put its jniLibs/arm64-v8a/*.so in app/src/main/jniLibs/ and copy
sherpa-onnx/kotlin-api/*.kt into app/src/main/java/com/k2fsa/sherpa/onnx/ (same version tag as in the workflow).

## Using it
1. Open the app: enable the keyboard, allow notification access.
2. Section 4: Load voice list, pick a language, Download (tens of MB each, needs Wi-Fi), Test.
3. In any chat, switch to the keyboard, tap Suggest, pick a voice (Phone or Piper), tap a reply to type it,
   🔊 to hear it, 🎤 to share it as an audio file into the chat.

## Notes
- Piper voices come from the public k2-fsa/sherpa-onnx "tts-models" release; each has its own license, so check before publishing.
- The AI key is stored unencrypted for now; move to EncryptedSharedPreferences before release.
- Google Play needs a release-signed build, a privacy policy and a prominent notification-access disclosure.
