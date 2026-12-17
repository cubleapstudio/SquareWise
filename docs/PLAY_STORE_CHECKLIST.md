# Google Play Store Release Checklist — Chess Cub: Animated Board

## 1. Signing & Build Artifacts
- [ ] Generate an upload keystore **outside** the Git repository:
  ```bash
  keytool -genkey -v -keystore ~/chesscub-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias chesscub
  ```
- [ ] Configure `signingConfigs.release` in `app/build.gradle.kts` reading from a local `keystore.properties` (already ignored in `.gitignore`).
- [ ] Build signed release AAB:
  ```bash
  ./gradlew :core:engine:test :app:testDebugUnitTest :app:bundleRelease
  ```

## 2. Google Play Billing (Live Integration)
- [ ] Create one-time Managed Product in Play Console: `kingdom_pass_lifetime`.
- [ ] Set pricing: **₹249–₹299** (India) and **\$7.99–\$9.99** (Tier-1 US/UK/EU).
- [ ] Add `com.android.billingclient:billing-ktx` and swap `LocalPlayBillingPreview` in `Navigation.kt` for the live `BillingClient` implementation (with `PendingPurchasesParams` enabled and 3-day acknowledgement).

## 3. Families Policy & Data Safety
- [ ] **Target Audience:** Ages 5 and under, 6–8, 9–12, 13+ (Families-compliant).
- [ ] **Data Safety Form:** Declare *No data collected* and *No data shared*.
- [ ] **Privacy Policy:** Host `docs/privacy-policy.html` (e.g., GitHub Pages) and paste URL in Play Console.
- [ ] **Ads Declaration:** *No, my app does not contain ads.*
- [ ] **Content Rating (IARC):** Complete questionnaire → Expected **Everyone / PEGI 3 / U/A**.

## 4. Store Listing Assets
- **Title (25/30 chars):** `Chess Cub: Animated Board`
- **Icon:** `app/src/main/res/drawable-nodpi/ic_launcher_art.png` (export 512×512 PNG for Play Console).
- **Screenshots:** Capture Portrait & Landscape from `small_phone` / `S25 Ultra` and `medium_tablet` (Home, Cub Academy 4×4, Pass & Play with Safety Coach, Capture Theatre Elephant stomp).
- **Promo Video (30s):** Open with the Armored Elephant trampling a Soldier Pawn (`POOF!`), followed by Visual Safety Coach and Cub Academy.
