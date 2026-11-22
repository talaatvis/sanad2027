# Sanad demo - scan -> match prescription -> alarm (Android, Java)

Single case: photo of a medicine package -> on-device OCR (ML Kit) -> name + strength matched against the
`prescription` SQLite table -> "matched / mismatch / not prescribed / not sure" (shown + spoken) -> set dose alarm.

## Build the installable APK
1. Install Android Studio (JDK 17 is bundled). File > Open > this folder; let Gradle sync.
2. Build > Build APK(s)  ->  app/build/outputs/apk/debug/app-debug.apk
   (or with a Gradle install: `gradle assembleDebug`)
3. Copy the APK to the phone (Android 8+), allow "install unknown apps", install, or press Run with USB debugging.

## Demo script (use a real box or any screen showing the text)
- "Atorvastatin 20 mg"  -> green MATCH, dose + schedule, tap "Taken - remind me" (or the 20-second test alarm)
- "Atorvastatin 40 mg"  -> red strength mismatch
- "Panadol 500 mg" / "Ibuprofen 400 mg" -> recognized, not in prescription
- blurry photo -> "I am not sure" (rescan, never a guess)

## Where to change data
`Db.java` seeds the simulated patient/prescriptions. `Matcher.java` holds the decision rules.
Prototype only: not a medical device; uses simulated prescription data.

## No Android Studio? Build the APK free on GitHub
1. Create a free GitHub repo and push this folder (the `.github/workflows/build.yml` file is included).
2. Open the repo > Actions > "Build APK" > wait ~5 min > download artifact `sanad-demo-apk`.
3. Unzip, send `app-debug.apk` to the phone, install.
