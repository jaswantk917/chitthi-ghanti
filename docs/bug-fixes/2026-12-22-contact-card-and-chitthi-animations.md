# Session Bug Fixes & UI Decisions — 2026-12-22

## 1. Removed Chitthi Messages List Tap & Hero Animation
- **Changes**:
  - Deleted `ChatFace.kt` and `ChatFaceTest.kt`.
  - Removed `ChatFace.start(...)`, `ChatFace.key` hiding, and `pressScale(interaction)` from `ConversationRow` in `InboxScreen.kt` (restoring standard Material ripple feedback via `combinedClickable`).
  - Removed `FaceLanding`, `FlyingFace`, and `ChatFace.key` hiding from `ThreadScreen.kt`.
- **Why**:
  - Tapping a message row squished the entire full-width row inward with low-damping bounce (`0.45f`) while ripping the avatar out of the row to fly diagonally across a horizontally sliding screen (`ThreadScreen`). Removing both leaves a clean ripple + standard horizontal page slide.

## 2. Contact Card Dismiss Animation Fixes
- **Bug A — Second Popup re-hiding the face & double-blink on dismiss**:
  - *Cause*: In `ContactCard.kt`, `onDismissRequest` mounted a second Activity-level `TripPicture` (`flownOut = true`) even when `trip.isHome()` was already true, and `TripPicture`'s `LaunchedEffect(Unit)` unconditionally called `CardOrigin.leave(trip.key)` two frames later, blinking the real face off and on again.
  - *Fix*: Added `leaveOrigin: Boolean = true` to `TripPicture` (`flownOut` passes `false`), and added `finishHome(sheetGone)` + `landedHome` on `CardTrip`. When the photo finishes flying home before the sheet finishes hiding, `CardOrigin.back(key)` reveals the real face behind the closing sheet while keeping `TripPicture` anchored above the sheet until `onDismissRequest` closes in one clean frame (no second popup, no closing sheet covering the face).
- **Bug B — False-trigger yoyo & stale velocity on small drags / list scrolls**:
  - *Cause*: `pointerInput` set `letGoAt` on every finger release (even plain list scrolls inside the card), and `falling()` fired on `offset() > letGoAt + 1f`, causing small non-dismiss drags or 2 px bounce-backs to detach the photo and yank it back.
  - *Fix*: Only record `letGoAt` when the sheet was actually pulled past `rest + 8f`; require `offset() > letGoAt + 2f && (offset() - rest) > 80f` for `falling()`; prevent stray touches from cancelling `flyHome` once `sheet.targetValue == SheetValue.Hidden` or `!sheetUp`; and handle fast dismisses where `onDismissRequest` arrives before `Leg.Home`.
- **Bug C — Velocity & `lead` double-count hop on swipe-down dismiss**:
  - *Cause*: Sampling during finger drag multiplied wall-clock drag speed by `MotionDurationScale` (4× too fast on slow-mo, shooting off screen), and passing `lead` on top of `left = shape()` double-counted the frame's movement (`74 + 74 = 148 px`).
  - *Fix*: Keep sampling strictly on `!trip.held` (the sheet's own `MotionDurationScale`-scaled animation frames), pass `Offset.Zero` for `lead` since `left` already reflects the current frame, and cap extreme fling speeds at `9_000f px/s`.
- **Bug D — Live face tracking during post-dismiss list scroll**:
  - *Cause*: `CardOrigin` stored only a frozen `Rect`, so scrolling the list while the photo finished flying home landed it on empty space.
  - *Fix*: Store `LayoutCoordinates?` inside `CardOrigin.Origin` and read `liveRect()` when still attached, falling back to the captured `Rect` if scrolled off screen.

## 3. Low-Res Contact Photo (`CallArt.Small`) Transition Fix
- **Cause**: Contacts without a sharp (`>= 480 px`) photo used `MadeTop` inside `TripPicture` and inside the pinned bar. That re-ran `.blur(56.dp)` on every layout resize frame during flight, drew a 56%-width scalloped cookie shifted up to `0.42f` height (mismatching the 100%-fill circular `Avatar` in the list and the 40 dp pinned bar circle), and caused double-face ghosting.
- **Fix**: Split `CallArt.Small` in `ContactCard.kt` into two layers:
  1. A fixed-size blurred wash backdrop (`fillMaxWidth() × BLOOM_HEIGHT`, blurred once, never resized) that smoothly fades in/out on open, bar collapse, and dismiss.
  2. A crisp circular medallion (`drawnMedallionInBar`) that transitions 1:1 as a pure circle (`shade = 0f, round = true`) between the 48 dp list face, the 173 dp hero medallion, and the 40 dp pinned bar avatar. `TripPicture` renders only the crisp `Image` for `CallArt.Small`.

## 4. Contact Card UI & Blur Header Improvements
- **Changes**:
  - Matched `ModalBottomSheet` top corners (`28.dp`), `Bloom`, and `inBar(0f)` corner radius (`28.dp`) and deepened the bottom fade to full `surface` (`1f` alpha) to eliminate the corner sliver and bottom seam.
  - Added a subtle top drag pill that fades out on collapse and hides immediately on dismiss.
  - Dropped `shadowElevation` and `tonalElevation` on the pinned bar and switched to Tring's `edgeBlur` + translucent vertical gradient with a 14 dp fade tail below `HEADER` (matching Ghanti/Chitthi/Tring++), wiring `LocalBlur` through `CardHost` for Chitthi too.
  - Styled Birthday as a `tertiaryContainer` pill; paired last-talk and best-time metadata with subtle icons.
  - Placed Call + Text side-by-side when WhatsApp isn't present (saving vertical height so more sits above the fold); tightened horizontal padding + ellipsis so WhatsApp labels don't clip on 360 dp phones.
  - Put single and multiple phone numbers in consistent `surfaceContainerHigh` rounded cards with 1-tap Copy icon buttons.
  - Grouped `Texts`, `History` (with distinct tonal circular direction badges for Outgoing, Incoming, and Missed), and `Open in Contacts` into the same Material 3 Expressive rounded-block rhythm.

## Verification
- Unit tests (`:app:testDebugUnitTest`): all passing, including 4 new tests in `CardTripTest` (`smallDragOrTinyBounceDoesNotTriggerFalling`, `finishHomeRevealsFaceLingersAndStopsFlying`, `liveFaceTracksMovedOriginWhileFlyingHome`, `lowResPhotoMedallionMorphsIntoExactBarCircle`).
- Device tests on Realme (`RMX3782`): all passing across `CardCloseTest` (including new 4× slow-motion `lowResPhotoFliesCleanlyInAndBack`, `letGoOnItsWayDown`, `backFromTheBar`), `CardFlightTest`, `ContactCardTest` (10/10), `ContactCardInChitthiTest` (2/2), and `InboxTabsScreenTest` (3/3), with visual screenshot inspection across light, dark, and AMOLED black states.

## 5. Ignore Calls Feature (Off / Always / Schedule)
- **Model & Storage** (`IgnoreRule.kt`, `Prefs.kt`):
  - Added `IgnoreRule.Always` and `IgnoreRule.Schedule(days, allDay, startMin, endMin)` persisted in `ghanti_ignore_rules` keyed by `DeliveryRules.last10(number)`.
  - `Schedule.isActive(...)` supports same-day windows `[start, end)`, all-day schedules, and overnight windows (`start > end`, e.g. `10 pm – 8 am` or Mon–Fri `6 pm – 9 am` spilling cleanly into the next morning).
- **Screening Integration** (`Screener.kt`):
  - Checked right after hard `BlockRules` and before `DeliveryRules.decide(...)`, so an ignored contact's calls always silence without breaking through on repeat calls or DND, log `Outcome(rang = false)` (showing `NotificationsOff` + `"Silenced"` in Recents and silent notifications), and notify Tring++ (`ScreenHandoff.silenced`) so voicemail skips them.
- **Contact Card UI** (`ContactCard.kt`, `CardHost.kt`, `MainActivity.kt`, `CardActions.kt`):
  - Added `IgnoreCallsRow` inside `"Tring for <Name>"` using Ghanti's `SpringSegments` (`Off` / `Always` / `Schedule`), expandable schedule editor with 4 one-tap presets (`At night`, `Work hours`, `After work`, `Weekends`), 7 circular day pills (`M T W T F S S`, keeping at least 1 day active), `All day` toggle, tappable `From`/`To` time chips backed by Material 3 `TimePicker` (with `"next day"` cue on overnight ranges), live `"Quiet now"` pill, and plain-English summary line.
  - Added an active status pill (`"Calls ignored"` / `"Ignored today"` / `"Ignored until …"`) under the contact's name whenever they are currently being ignored.
- **Verification**:
  - Added `IgnoreRuleTest` (6 unit tests covering `Always`, work-hour boundaries, overnight spillover, all-day weekends, encode/decode round-trips, and summaries) and `ContactCardTest#callsCanBeIgnoredAlwaysOrOnASchedule` on the Realme (`RMX3782`), visually verified in screenshots.

## 6. Photo-Mode Call Waiting UI Redesign
- **Cause**: On the Photo call screen (`PhotoPage.kt`), a ringing second call reused the slim 64 dp `OtherCall` pill pinned at the very top of a 400 dp full-bleed photo in the active caller's own `PhotoTheme` `primaryContainer` hue, with two icon-only 48 dp circles (no labels or content descriptions) while the active caller's 52 sp name, bright pills, and 150 dp red End button remained at 100% brightness below. At a glance it looked like a passive status chip or blended into the photo's palette.
- **Fix**:
  - **Full-page focus shift** (`PhotoPage.kt`): When a second call is ringing (`Phase.Ringing`), the active caller's hero photo desaturates (`0.28f`) and dims further (`0.72f` light / `0.78f` dark, keeping status bar icons legible), and the active caller's bottom name/controls smoothly step back to `0.52f` alpha (still readable and interactive, never labelled `"On hold"`).
  - **Dedicated `WaitingCallCard`** (`PhotoPage.kt`): Enters on a Material spatial spring (`slideInVertically + fadeIn + scaleIn`) with a high-contrast surface (`surfaceContainerLowest` in light, `surfaceContainerHigh` in dark), a subtle top green wash, a steady luminous `AnswerGreen` rim plus sweeping `spotlit` beam (`Spotlit.kt`), a pulsing green `"Also calling"` live badge, a `52.dp` avatar with an expanding ringing ripple and delivery/ride hint support, bold caller name/number (plus delivery/ride guess line when present), and full-width 52 dp **`Decline`** (red) and **`Hold & answer`** (green, gently bobbing handset) pills.
  - **Calm held-call state & Classic improvements** (`PhotoPage.kt`, `InCallScreen.kt`, `Spotlit.kt`): Once a second call is `Phase.Holding`, `AnimatedContent` transitions smoothly to the compact `OtherCall` pill with a subtle `outlineVariant` border so it stays crisp over bright photos without stealing focus. `OtherCall` also gained `AvatarHint`, proper `"Decline"`/`"Answer"` accessibility labels, resting rim, and gentle Answer bob for Classic mode.
- **Verification**:
  - Updated `PhotoCallScreenTest#aSecondCallWaitsOverThePhoto` (verifying no text clipping and zero overlap with the active caller) and added 3 new device tests (`aSecondCallAtNightWithADeliveryGuess`, `aSecondCallFromASavedContactOnANarrowPhone`, `aHeldSecondCallStaysACalmPill`). All 12 tests (`PhotoCallScreenTest` call-waiting cases + full `InCallScreenTest`) passed on the Realme (`RMX3782`), with light, dark+blur+delivery, 360 dp narrow, and held-call screenshots visually inspected.

## 7. Hold for Me & IVR Menu Organizer (Lean Stack)
- **Design & Model Decisions**:
  - Avoided heavy in-call LLMs (~550 MB RAM) and worked around AICore's `BACKGROUND_USE_BLOCKED` (Error 30) on Gemini Nano by building a ~2.1 MB total local pipeline on Tring++'s existing `onnxruntime-android` + on-device `SpeechRecognizer`.
  - **Trained 4 KB Hold-for-Me Classifier** (`recorder/tools/train_hold_classifier.py`, `assets/hold/classifier.bin`, `HoldClassifier.kt`): FNV-1a 32-bit hashed char 3–4 grams + word 1–2 grams, L2-normalized int8 logistic regression (4,112 bytes, <0.1 ms, 30/30 held-out accuracy across English, Devanagari Hindi, and Hinglish) paired with a shingle Jaccard repetition filter (`>= 0.55`) to catch any company's unique recorded loop while screen-locked or in the background.
  - **Audio State Detector** (`AudioSense.kt`, `assets/hold/silero_vad.onnx` 2.1 MB MIT): Uses Silero VAD v5 (`[1, 576]` + `[2, 1, 128]` RNN state) + RMS floors to classify live 16 kHz downlink into `Silence`, `HoldMusic`, or `Speech`.
  - **Streaming IVR Parser & Cache** (`IvrParser.kt`, `Summarizer.kt`): Zero-latency streaming parser for English, Hindi, and Hinglish tuned against a real ICICI Bank (`18001080`) recording — uses sequential trigger scanning so unpunctuated STT streams parse every consecutive option cleanly, trims 150+ char Indian IVR clauses to concise lead subjects, handles Hindi `दोहराने` / `पिछले मेन्यू` / `शून्य` / `स्टार` / `हैश`, optionally polishes labels with foreground Gemini Nano (`Summarizer.ivrOptions`), and caches discovered `(number, path)` menus locally in `ivr_menus.json`.
  - **Active-Call Downlink & Play-Safe Bridge** (`IScreenShell.aidl`, `ShellService.kt`, `CallAssist.kt`, `RecordingsProvider.kt`, `CallAssistClient.kt`, `CallAssistUi.kt`, `InCallScreen.kt`, `PhotoPage.kt`): Added `tapDownlink()` / `stopDownlink()` in `ShellService` for `MODE_IN_CALL` remote-only capture; Tring (`:app`) carries zero Shizuku/hidden-API/recorder-link strings and only surfaces `IVR menu` / `Hold for me` pills when the companion reports `assist_status` ready.
- **Verification**:
  - All `:recorder` (`HoldClassifierTest`, `IvrParserTest` including real unpunctuated ICICI Bank Hindi stream) and `:app` unit tests pass.
  - Pixel 9 (`54231VDAQ000CT`): `AudioSenseTest` 2/2 passed (real Silero VAD v5 ONNX cleanly separated Silence, hold-music chord, and Hindi TTS speech; `HoldClassifier.bin` loaded & scored cleanly) and `PhotoCallScreenTest` 3/3 passed (`photo-ivr-menu-dark`, `photo-hold-human-ready`, `photo-second-call`) with screenshots visually verified; debug test APKs uninstalled and lock released. Pulled private audio recordings deleted from scratch.
