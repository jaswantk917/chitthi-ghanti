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
- **Live Jio Helpline Call Fixes (Tring++ 1.19)**:
  - *Bug 1 — Stuck on "Listening for menu options…"*: `CallAssist.start()` ran on `RecordingsProvider`'s Binder thread and called `Hearing.start()` directly, causing `SpeechRecognizer.createOnDeviceSpeechRecognizer()` to throw a main-thread exception swallowed by `runCatching`. Fixed `Hearing.start()` to always dispatch onto the main `Looper`, log startup/errors, and auto-restart on `onError`/`onEndOfSegmentedSession` when `keepAlive = true`.
  - *Bug 2 — Native `SIGSEGV` (`libonnxruntime.so`) on stop/mode-switch*: `CallAssist.stop()` closed `AudioSense`'s `OrtSession` on the Binder thread while `assist-audio` was mid-`OrtSession.run()`. Fixed by skipping `AudioSense` in IVR mode and strictly creating/using/closing it inside the `assist-audio` thread in Hold mode.
- **Hit-or-Miss IVR Accuracy Fixes (Tring 1.54 + Tring++ 1.20)**:
  - *Cause 1 — Gemini Nano Error 30 in Tring++*: `logcat -d` showed AICore blocking `Summarizer.ivrOptions()` with `ErrorCode 30: BACKGROUND_USE_BLOCKED` because Tring (`:app`) is in the foreground during calls while Tring++ runs in the background. Moved Nano IVR extraction into **foreground Tring** (`IvrNano.kt` + `CallAssistClient.kt`), merging live Nano labels with instant regex options and saving them back to Tring++'s `IvrCache` (`assist_save`).
  - *Cause 2 — Bilingual English/Hindi IVR prompts*: Added Android 14+ `EXTRA_ENABLE_LANGUAGE_SWITCH` (`en-IN`, `hi-IN`) to `Hearing.kt` for active-call assist, plus Devanagari-transliterated English digit & trigger patterns (`फॉर … प्रेस वन`, `प्रेस टू फॉर …`) in `IvrParser.kt`.


## 8. Tring `1.55` + Tring++ `1.21` — IVR Extraction Gaps, Card Overlap, and Photo Call-Waiting Takeover

### Symptoms observed on live JioHelpline (`1991`) call
1. **IVR menu card overlapped the `0:57` call timer** above `JioHelpline` once 5+ options and 2 lines of live transcript were visible.
2. **Gemini Nano never finished polishing IVR labels** (`logcat` showed `IvrNano` starting on EdgeTPU at `16:03:45.186` and getting cancelled 316 ms later with `Job was cancelled`, plus `ErrorCode 30` when backgrounded).
3. **Many spoken IVR options were missed and labels had leftover `"दबाएं ..."` prefixes** (`1:दबाएं जियो ओटीपी पास`, `2:नहीं जिओ प्राइम मेंबरशिप`).
4. **Photo-mode Call Waiting** was still a top banner over the dimmed active call (far from the thumb, hiding the incoming caller's photo/art, and leaving the active call's red End button live at the bottom-right).

### Fixes & design reasoning
- **Conflated foreground Gemini Nano worker** (`app/.../incall/CallAssistClient.kt`, `InCallActivity.kt`, `IvrNano.kt`):
  - *Why*: `scheduleNano()` previously cancelled `nanoJob` on every partial STT broadcast (~200–300 ms apart), aborting EdgeTPU inference before its ~1.5–2 s run could finish.
  - *Fix*: Replaced cancelling debounce with a conflated worker loop (`ensureNanoWorker`) that never cancels an in-flight `IvrNano.extract()` when partial words stream in; it batches briefly (650 ms, capped at ~1.8 s cadence during nonstop speech), bumps timeout to 5 s, logs extracted options, and tracks `InCallActivity` foreground state (`onResume`/`onPause`) so AICore is never called in background (`ErrorCode 30`) and pending transcripts flush automatically when returning to the call screen.
- **Indian IVR shorthand lists & STT noise resilience** (`recorder/.../IvrParser.kt`, `CallAssist.kt`):
  - *Why*: Indian IVRs routinely list multiple options with only one verb at the end or start (`"बैलेंस के लिए 1, डेटा के लिए 2, रिचार्ज के लिए 3 दबाएं"` or `"Press 1 for English, 2 for Hindi, 3 for Tamil"`), use `"तो 9 दबाएं"` / `"हेतु"` / `"दबाए"`, and `hi-IN` STT produces variants like `नो` for `नौ`. Also, `CallAssist` was writing `IvrCache` on every 100 ms partial callback.
  - *Fix*: Added Hindi shorthand list scanning (`के लिए <digit>` with unit lookahead so `"28 दिन के लिए 299 रुपये"` is never misparsed), flexible Hindi reverse/forward triggers, English shorthand continuations, `PREV_TRIGGER_CUT` in `tailClause()` to strip leftover `"दबाएं"` prefixes, `wordCursor` guard after recognizer restarts, and change-deduped `IvrCache.save()` / logging.
- **Headroom-capped scrollable IVR card** (`app/.../ui/incall/PhotoPage.kt`, `CallAssistUi.kt`):
  - *Why*: Unbounded `IvrMenuCard` collided with `Status` (`0:57`) above the caller name.
  - *Fix*: Measured exact `contentTopPx` in `PhotoPage`'s `Layout` and passed `assistHeadroom` as `maxHeight` into `CallAssistCard`, wrapping the `FlowRow` in a vertically scrollable container with a subtle bottom fade when more options scroll below.
- **Full-stage Photo-mode Call Waiting Takeover** (`app/.../ui/incall/PhotoPage.kt`):
  - *Why*: A top card kept the active caller huge in the center and left their red End button in the thumb zone, while hiding the incoming caller's photo.
  - *Fix*: Switched `PhotoPage` cleanly via `AnimatedContent(targetState = incoming != null)` to `PhotoWaitingTakeover`: the incoming caller's own `CallArt`/`Photo` and `PhotoTheme` fill the stage, the ongoing call stays visible in a calm top `"On call · Name · Will hold"` pill, and `End current & answer`, `Decline`, and `Hold & answer` (with `spotlit` rim) sit right in the thumb zone.

## 9. Tring++ (`1.21`) — UI/UX Overhaul, Player Lifecycle & Features

- **Playback lifecycle & controls** (`recorder/.../RecordingsActivity.kt`): Switched `MediaPlayer.prepare()` to `prepareAsync()`, added `AudioFocusRequest` (`AUDIOFOCUS_GAIN_TRANSIENT`) with focus-loss auto-pause, `ON_PAUSE` lifecycle auto-pause, `-10s`/`+10s` skip buttons, and `1x`/`1.25x`/`1.5x`/`2x` speed cycling (applied only while playing so paused audio never auto-starts).
- **CallerHears & ScreenActivity fixes** (`CallerHears.kt`, `ScreenActivity.kt`): Added `DisposableEffect` cleanup to stop rehearsal audio on exit; added `setShowWhenLocked(true)` + `setTurnScreenOn(true)` and green `Pick up` / red `Hang up` buttons on the live screening screen.
- **List, Detail & Settings M3 Expressive parity** (`RecordingsActivity.kt`, `Looks.kt`, `SetupActivity.kt`, `CallSearch.kt`, `UiPrefs.kt`, `Recordings.kt`):
  - Grouped day-block cards (`surfaceContainerLow`, 24 dp outer / 4 dp inner corners), removed press-scale squish on `RecordingRow`, added cached real contact photos (`ContactPhotos`), and subtle call-direction metadata (`You called` / `Picked up` / `Screened` / `Message`).
  - Added full-text search across names, summaries, and transcripts + horizontal filter chips (`All`, `Messages`, `Screened`, `Long`) with empty-search recovery.
  - Detail screen: `"Card >"` contact affordance, summary Copy button, Share menu (`Share audio (.m4a)` vs `Share summary & transcript`), and tappable `SpokenMinute` timestamp pills that seek & highlight the active minute.
  - Settings: pinned blurred top bar (`edgeBlur`), full-row clickable toggles, `"Call assist"` section (master switch, live readiness, saved IVR menu count & clear), `"AMOLED black"` toggle, storage used, and `Tring++` version.


## 10. Tring `1.56` — Preventing Gemini Nano IVR Hallucinations

- **Symptom**: On live ICICI Bank (`18001080`) call (`"good afternoon welcome to ICICI Bank phone banking for English Chris one Hin..."`), Gemini Nano extracted `1 English` + `2 Hindi` accurately, then autocompleted an imaginary Indian-language menu (`3 Hinglish`, `4 Tamil`, `5 Telugu`, `6 Marathi`, `7 Gujarati`, `8 Bengali`, `9 Talk to agent`, `* Repeat menu`), parroting `"Hinglish"` and few-shot digits (`9`, `*`) from its system prompt.
- **Fix & why** (`app/.../incall/IvrNano.kt`, `IvrNanoTest.kt`):
  - **Hard digit-grounding filter** (`isDigitGrounded(digit, transcript)`): rejects any Nano option whose digit does not appear in the live transcript as a standalone numeral (not inside a phone number like `18001080`) or spoken EN/HI/Hinglish/Devanagari digit word. Even if Nano tries to autocomplete extra options, ungrounded digits are mathematically impossible to surface or cache.
  - **Zero-example greedy prompt**: removed the 6-item few-shot example and language names from `SystemInstruction`, set `temperature = 0.0f` and `topK = 1` for deterministic extraction only.


## 11. Tring `1.57` + Tring++ `1.22` — Real-Audio Pixel 9 IVR Benchmark & Fixes

- **Methodology**: Built on-device real-audio benchmark harnesses (`IvrLiveAudioTest` in `:app` and `ShrutiIvrBenchmarkTest` in `:recorder`) and streamed real ICICI Bank (`18001080`) and JioHelpline PCM audio through Pixel 9's live on-device `SpeechRecognizer`, `Shruti`, `IvrParser`, and foreground `IvrNano` (EdgeTPU).
- **Root causes caught directly from real Pixel 9 audio**:
  1. **Hindi reverse-clause label slicing bug** (`IvrParser.kt`): `tidyLabel()` previously took `words.take(5)` from the *front* of the preceding 220-char clause, grabbing earlier greetings/disclaimers (`"रॉफ्टवेयर वेल्ट अब जो ipipir"`, `"Icr bank phone..."`) instead of the option words right before `"के लिए <digit> दबाएं"`. Fixed with `fromEnd = true` for reverse triggers (slices the last 72 chars / last 5 words before the trigger).
  2. **Indian-accented `"press"` STT mishearing** (`IvrParser.kt`): Pixel 9's `SpeechRecognizer` consistently transcribed `"press 1"` as `"Chris 1"` / `"chrish 1"` / `"क्रिस वन"`. Added `chris|chrish|क्रिस` to `EN_FOR_PRESS` / `DEV_EN_FOR_PRESS` when immediately followed by a digit, plus `dabaen`/`टपाएँ`/`तबाएँ`/`स्टार्ट` variants.
  3. **Gemini Nano degenerate loops & literal `KEY` quirk** (`IvrNano.kt`): Greedy `temp=0, topK=1` with `0-9, *, #` in the prompt caused `1|Option … #|Option` loops; `KEY|...` caused literal `KEY|Balance`. Fixed with `temp=0.2f, topK=8`, explicit `<digit>` format rule, placeholder-label filter (`Option`, `Key`, `Menu`, etc.), and a batch circuit-breaker (discards any batch with >= 3 repeated labels or >= 3 ungrounded digits exceeding 50% of output).
  4. **Verified live on Pixel 9 EdgeTPU** (`verifyLiveGeminiNanoOnRealCapturedTranscripts`): 5/5 real transcripts passed with 0 hallucinations (`icici_en_hi_chrish` → `1:English, 2:Hindi`; `icici_main_menu` → `0:Block UPI ID, *:Check Application Status, 1:Bank Account, 2:Credit/Prepaid Card`; `jio_promo_no_menu` → `NONE`; `jio_menu_shorthand` → `1:Balance, 2:Data Packs, 3:Plan Activation, 6:JioTunes, 9:Customer Care`).


## 12. Tring `1.58` — Face-Centered Photo-Mode Dialing Aura

- **Symptom**: While placing an outgoing call (`Phase.Dialing`) in Photo mode, the screen looked nearly identical to an active call (quiet `"Calling…"` text + subtle 3.5% photo breath), making it hard to tell at a glance whether the call was still ringing or connected.
- **Fix & why** (`app/.../ui/incall/CapSpot.kt`, `CapSpotTest.kt`, `PhotoPage.kt`, `PhotoCallScreenTest.kt`):
  - Extended Tring's zero-dependency on-device `FaceDetector` helper (`CapSpots.findFace` + `CapSpots.placeFace`) to detect the caller's actual face center & halo radius inside the `ContentScale.Crop` square hero, falling back cleanly to a centered halo `(0.5, 0.42)` when no face is found or on made art.
  - Added lightweight GPU `DialingAura` overlay above `Hero` (three staggered concentric sonar rings + soft breathing radial sheen radiating from the detected face/center halo, without re-blurring the photo layer).
  - Softened photo saturation to `0.76f` while dialing and added a crisp `connectBloom` transition (`520 ms`) when `Phase.Dialing` becomes `Phase.Active`, while keeping the clean `"Calling…"` status text (no extra pill box).
  - Verified on Realme in light & dark+blur modes plus unit tests for `CapSpots.placeFace`.


## 13. Tring `1.59` + Tring++ `1.23` — Onboarding Overhaul, Alt-Store Tring Links, 2-Pill Live Call Notification & Compose `2026.12.00`

- **Onboarding overhaul (Tring `:app` + Tring++ `:recorder`)**:
  - **Ghanti (`GhantiWelcome.kt`, `ghanti/MainActivity.kt`)**: Replaced the sparse single-screen welcome with a 3-step M3 Expressive flow — (1) morphing hero + `"Swiggy delivery"` badge + 3 value cards, (2) interactive side-by-side live `Photo` vs `Classic` call-screen picker, (3) interactive checklist (`Default phone app`, `Phone & contacts`, `Smart call screening`, `Delivery & ride detection`) with pinned bottom CTA always clear of the nav bar and auto-skip for existing users (`setup.isPhoneApp == true`).
  - **Chitthi (`WelcomeScreen.kt`, `chitthi/MainActivity.kt`)**: Replaced with a 2-step M3 Expressive flow — (1) morphing hero + `OTPs · 1-tap copy` / `Banks & bills` / `Promos tucked away` chips + 3 cards, (2) live `Default SMS app` + `Contacts & notifications` checklist with auto-skip for existing ready users.
  - **Tring++ alt-store onboarding (`TringLink.kt`, `OnboardingScreen.kt`, `RecordingsActivity.kt`, `SetupActivity.kt`)**: Added a 4-step flow built for Obtainium / F-Droid / IzzyOnDroid / GitHub installs: (1) Welcome, (2) **`Requires Tring`** with live package detection, explicit **`Install Tring on Google Play`** (`market://` + Play web fallback) and **`GitHub APK`** buttons (or celebratory `Tring is connected` + `Open` when already installed), (3) live recording checklist (Mic, Notifications, Contacts, Accessibility) plus an Android 13+ sideload **`Accessibility greyed out?`** 3-tap Restricted Settings helper with `Open App info`, and (4) optional Shizuku AI call-assist step. Also added a `Tring phone app` card at the top of Settings + a `"Setup guide"` replay row under `More`.
  - **Real-device visual fixes caught on Pixel 9**: Moved `Required`/`Recommended`/`Optional` badges to a dedicated 1-line eyebrow above each checklist title (fixing vertical letter-by-letter wrapping), moved the `"Swiggy delivery"` pill below the hero (fixing 2-line wrap), tightened vertical density + added bottom scroll fade scrims so content never clips above pinned CTAs, and updated copy from `"Works best with Tring"` → `"Requires Tring"`.
- **Live call notification fix (`CallNotifications.kt`, `CallActionReceiver.kt`, `call_speaker_off.xml`)**:
  - **Root cause (verified in Android 37 `Notification.java`)**: `CallStyle.forOngoingCall` forces `setEvenlyDividedMode(true)`, forces `STYLE_ICON_AND_TEXT` on every button, and drops any action with an empty/blank title. Putting 3 pills (`Hang up`, `Mute`/`Unmute`, `Speaker`/`Speaker off`) in one ~348dp row left only ~50dp for text per pill, clipping labels on Pixel 9. Additionally, the previous `Mute` icon was inverted (`call_mic` when muted, `call_mic_off` when live) and `Speaker` always reused `call_speaker`.
  - **Fix & why**: Reduced the ongoing notification to **2 pills (`Hang up` + `Speaker`)** so each pill gets ~170dp with zero truncation. Added distinct speaker-off (`call_speaker_off`, quiet cone) vs speaker-on (`call_speaker`, full waves) icons, lit up the active `"Speaker on"` pill via `ForegroundColorSpan` (supported natively by `CallStyle.resolveEmphasisColors`), added a live status subtitle (`"Muted"`, `"Speaker"`, `"Muted · Speaker"`, `"Bluetooth"` / BT device name, `"Headphones"`), and updated `CallActionReceiver.SPEAKER` to return to Bluetooth when turning speaker off if a BT device is connected.
- **Compose upgrade (`gradle/libs.versions.toml`)**: Upgraded from `compose-bom-beta:2026.10.00` to stable `androidx.compose:compose-bom:2026.12.00` (Compose UI `1.13.1` + Material 3 `1.5.0` stable).


## 14. Tring `1.60` — Fix Speaker-Off Auto-Routing to Background-Connected Smartwatch

- **Symptom**: With a smartwatch (e.g. Samsung Galaxy Watch 8) connected over Bluetooth HFP in the background, turning Speaker off from the live call notification routed call audio to the watch instead of returning to the phone earpiece.
- **Root cause**: `CallActionReceiver.SPEAKER` checked `supportedRouteMask and ROUTE_BLUETOOTH != 0`, which is true whenever any HFP device (including a watch on your wrist) is paired, regardless of whether Bluetooth was actually in use for the call.
- **Fix & why** (`Calls.kt`, `CallActionReceiver.kt`, `InCallScreen.kt`): Track `previousNonSpeakerRoute` inside `Calls.setAudio()` (defaulting to `ROUTE_WIRED_OR_EARPIECE` and resetting when calls end). `Calls.returnFromSpeakerRoute(audio)` only returns to `ROUTE_BLUETOOTH` if the call was actively using Bluetooth right before switching to speaker; otherwise it always returns to `ROUTE_WIRED_OR_EARPIECE`.


## 15. Tring `1.61` — Contact Photo Loading Indicators & Looser Low-Res Threshold

- **Symptoms**:
  1. Tapping a contact image in Ghanti or Chitthi showed nothing while `DISPLAY_PHOTO`, contacts/call-log (`CardHost`), WhatsApp lookup, and recent SMS (`CardTexts`) loaded — making the tap feel stuck. Contacts that only had a 96 px thumbnail also didn't show feedback while fetching their high-res photo from Play Services.
  2. `PhotoColors.MIN_SIDE = 480` was overly strict, classifying many normal 200–450 px synced contact photos as low-res (`CallArt.Small` medallion) instead of full-bleed `CallArt.Photo`.
- **Fix & why** (`CallPhoto.kt`, `FullPhotos.kt`, `ContactCard.kt`, `CardHost.kt`, `FullPhotosTest.kt`, `ContactCardTest.kt`):
  - **Looser threshold**: Lowered `PhotoColors.MIN_SIDE` from `480` → `200` (with pure `PhotoColors.isSharp(w, h)` unit-tested for `96`/`128`/`199` vs `200`/`256`/`360`/`512`) so tiny Android thumbnails (96–128 px) stay in the medallion while normal synced photos show full-bleed.
  - **Faster open + loading pill**: Parallelized `ContactCard`'s IO reads (`coroutineScope { async { ... } }`) and added `CardLoadingOverlay` (shown after a 100 ms grace delay in both `ContactCard` and Chitthi's `CardHost`, with crisp light/dark surface pill + M3 Expressive `LoadingIndicator`, dismissible on tap/Back).
  - **Live high-res photo sync**: Added `FullPhotos.askForContact(context, contactId)` + `CallPhotos.reload(context, uri)` and a `ContentObserver` inside `ContactCard` when opening a `CallArt.Small` contact — shows a quiet `"Loading full photo…"` M3 Expressive pill in the hero and upgrades smoothly to full-bleed the moment Play Services writes `DISPLAY_PHOTO`.


---

## 2026-12-23 — Contact Card Second-Tap Swallow, Stuck Duplicate Avatar Popup & WhatsApp Button Truncation (`v1.62`)

### Symptoms (captured on Pixel 9 video + screenshot)
1. **Opens only on second tap after dismissing:** Closing a contact card (Back swipe) and tapping the same contact within the ~600–900 ms spring tail of `TripPicture` flying home did nothing on tap 1; tap 2 opened it.
2. **Frozen duplicate profile pic + clicks permanently dead:** Tapping a *different* contact while the previous card's fly-home popup was still finishing froze a duplicate circular avatar over the list (while the real row scrolled underneath) and prevented any contact card from opening again until app restart.
3. **Truncated WhatsApp action buttons:** Inside `ContactCard`, `"WhatsApp call"` and `"WhatsApp chat"` truncated to `"WhatsAp..."` and `"WhatsApp ..."`.

### Root Cause
1. In `ghanti/MainActivity.kt`, `openContact(id)` simply assigned `card = id` without a monotonic open token and without `key(...)`. In `ContactCard.kt`, `sheetUp`, `flownOut`, and `ModalBottomSheetState` were remembered without keying by `contact.id`.
2. While a card was in its post-dismiss fly-home phase (`sheetUp = false`, `flownOut = true`, `trip.flyHome()` still settling before calling `onDismiss()`):
   - Tapping the **same** contact assigned `card = id` (same value → no recomposition), and moments later the finishing `onDismiss()` cleared `card = null`, swallowing tap 1.
   - Tapping a **different** contact changed `card` from `id1` to `id2` while `ContactCard` reused the existing composition slot: `sheetUp` stayed `false` (so `ModalBottomSheet` never mounted for the new contact!) and `flownOut` stayed `true` (mounting a `TripPicture` popup with `leaveOrigin = false` whose `trip.flyIn()` hung forever waiting for `sheet` to rest — freezing a duplicate avatar over the scrollable list and locking out all subsequent card opens!).
3. `"WhatsApp call"` / `"WhatsApp chat"` exceeded half-row pill width with icon + 12 dp padding.

### Fix & Decisions
- **Monotonic open-token (`cardToken`) + `key(id, token)`** in both `ghanti/MainActivity.kt` and `chitthi/MainActivity.kt`, with guarded `onDismiss = { if (cardToken == token) card = null }`. Every tap (same or different contact) immediately disposes any in-flight fly-home popup (`DisposableEffect` calls `CardOrigin.back(trip.key)` cleanly) and mounts a fresh `ContactCard`, while a stale dismiss callback can never clear a newly opened card.
- **Defense-in-depth inside `ContactCard.kt`:** Wrapped `ContactCard` body in `key(contact.id)`, keyed `sheetUp`/`flownOut`/`dismissing` on `contact.id`, guarded `onDismissRequest` against duplicate triggers, bounded the fly-home wait to `withTimeoutOrNull(1_200)`, and unconditionally called `CardOrigin.back(trip.key)` + `onDismiss()` in `finally`.
- **Clean WhatsApp labels:** Shortened the two `Way` labels to `"WhatsApp"` (paired with their distinct voice/chat icons and full accessibility `contentDescription = "WhatsApp call"` / `"WhatsApp chat"`) so they never ellipsize.
- **Regression test:** Added `ContactCardTest#switchingContactDuringDismissMountsFreshSheetWithoutStuckPopup`.
