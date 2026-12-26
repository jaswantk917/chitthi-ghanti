# Session Bug Fixes — 2026-12-26 (`v1.68`)

## 1. Predictive-Back Popup Crash (`androidx.navigationevent:1.1.0` -> `1.2.0`)
- **Incident timeline**:
  - `10:44:47` — Incoming call (`TC@124`) active in `GhantiInCallService`.
  - `10:47:59.633` — While in `chitthi.MainActivity`, a Compose `Popup` (`Pop-up window`, `TYPE_APPLICATION_SUB_PANEL`, e.g. `DropdownMenu`) opened and registered a predictive-back animation callback (`PRIORITY_OVERLAY = 1000000`).
  - `10:48:00.553` — Predictive back gesture started on that popup (`CoreBackPreview: startBackNavigation`, `currentFocus=Window{bf9373 u0 Pop-up window}`).
  - `10:48:00.846–0.848` — The popup dismissed and detached mid-gesture (`ShellBackPreview: Navigation window gone.`).
  - `10:48:00.860` — Android's `BackProgressAnimator` delivered one more `onBackProgressed` frame on `Choreographer` after `OnBackInvokedOverlayInput` was already removed from its `NavigationEventDispatcher`, hitting `checkNotNull(dispatcher)` and crashing the `chitthighanti` process with `IllegalStateException`.
  - `10:48:00.865–1.139` — Because Chitthi and Ghanti share one process, Android force-finished both `chitthi.MainActivity` and `ghanti.MainActivity`, unbound `GhantiInCallService` (~3m13s into the call), and fell back to Google Dialer (`com.google.android.dialer`).
- **Root cause**:
  - Upstream race condition in `androidx.navigationevent:navigationevent:1.1.0`, pulled in transitively by `androidx.compose.ui:ui-android:1.13.1` via `composeBom = "2026.12.00"`.
- **Fix**:
  - Pinned `androidx.navigationevent:navigationevent` to **`1.2.0`** in `gradle/libs.versions.toml` and `app/build.gradle.kts` (and applied the same pin in `tring-recorder` `v1.27`).
  - Verified via `javap -c` on `navigationevent-android-1.2.0` that `NavigationEventInput.dispatchOnBackProgressed` (and `Cancelled`/`Completed`/forward counterparts) now returns early when `currentDispatcher == null` instead of throwing `IllegalStateException`.

## 2. Recents Faces / Favourites Disappearing on Filter Select → Deselect
- **Cause** (`HomeScreen.kt`):
  1. `item(key = FACES_KEY)` was conditionally omitted from `LazyColumn` whenever `filter != RecentsFilter.All` (or `visible.isEmpty()`), allowing `LazyListState` to re-anchor onto a filtered call row. When the filter cleared, `FACES_KEY` re-inserted *above* the anchored item (while `onToggleFilters`/`BackHandler` did not scroll back to `0`, and `onFilterChange` called `scrollToItem(0)` before recomposition), scrolling the faces row off-screen above the viewport.
  2. `numberOf` / `held[0]` was derived from the filtered `visible` list rather than the unfiltered `All` list, invalidating `measured`/`shown` on every filter toggle while `firstVisibleItemIndex != 0` blocked re-measurement.
- **Fix** (`HomeScreen.kt`, `RecentsFacesTest.kt`):
  - Keep `item(key = FACES_KEY)` permanently in `LazyColumn` (whenever `recents.isNotEmpty()`) and collapse/expand it smoothly via `AnimatedVisibility(visible = showFaces && ...)`.
  - Key `numberOf` / `measured` on `unfilteredVisible` (and preserve `measured` across filter toggles when the unfiltered list and dimensions haven't changed, guarding re-measurement against stale filtered layout).
  - Add `LaunchedEffect(filter)` in `HomeBody` to scroll `recentsList` back to index `0` (and reveal a collapsed header) uniformly across all filter paths (chip toggle, clear `X` button, `BackHandler`, and empty-state actions), plus `LaunchedEffect(query)` in `ContactsPage` so clearing contact search keeps `Favorites` at the top.
  - Added regression test `RecentsFacesTest#selectingAndClearingFilterKeepsFaces`.
