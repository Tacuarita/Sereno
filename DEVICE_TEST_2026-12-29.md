# Sereno 1.0 on Pixel 9a

Tested installed version code 1 on Android 17, 1080 × 2424, as the default Home app. Used ADB input, focus checks, in-memory screenshots and Android diagnostics. No APK rebuild or install. Local source references are investigation leads. Binary equivalence was not established.

## Reproducible issues

1. **Home clock nearly disappears.** Use System in light mode with wallpaper dim at 0% and a black area behind the top-left clock. The clock region (40,200) to (395,350) ranged from RGB 0 to 20 on every channel, giving at most 1.14 to 1 contrast. Dark mode gave 18.76 to 1. Returning to System reproduced the original value. Check HomeScreen.kt around line 274. The theme foreground and black shadow do not account for the wallpaper. Verify a fix on both black and white backgrounds.
2. **Wallpaper stays sharp with drawer blur enabled.** Open the five-column grid with labels off and tint at 75%. Compare the unobstructed wallpaper strip from (20,2130) to (1060,2280) after reopening the drawer at 24, 0 and 24 dp. All three raw RGB crops had the same SHA-256 prefix `9af9fe1e012e87c3`. Android reported blur enabled. Check MainActivity.kt around lines 207 and 609 for window blur versus the Compose home layer. This test isolates wallpaper, not widgets or shortcuts.
3. **Keyboard covers Settings.** Start with auto-open keyboard off. Open a fresh drawer, use its overflow menu to enter Settings, scroll and enable auto-open. Twice the search keyboard appeared immediately over Settings with no visible search field. Reopening Settings with the option already on did not reproduce it. Check AppDrawerSheet.kt around line 125 for focus requests while another sheet is visible. Verify focus is requested only when the drawer becomes visible to the user.

## Performance and stability

Android gfxinfo increased from 3992 frames and 466 janky frames to 4227 and 508 during three swipe-up and Home cycles. That is 42 of 235 frames (17.9%). This small sample includes transitions. Profile separately before attributing the delay to a particular component. No observed crash or hang, no package match in the sampled crash log, and the most recent exit records showed package updates.

## Functional checks

- Drawer opened and dismissed by gesture. Grid, A–Z sections, scrolling, labels, search, empty results, keyboard launch of Calculator and Home dismissal worked.
- Home menu, uppercase app picker search, pin, launch, move, confirm, return and remove worked. Rename dialog opened and cancelled. Delta icon previews and icon search worked.
- Widget search, external analogue clock configuration, placement, vertical resize, move and removal worked.
- System and Dark themes switched. Settings opened from home and drawer. Swipe down opened the notification shade and Back dismissed it. No notification content inspected.
- Restored System, Grid, 24 dp blur, labels off, auto-open off and double-tap lock enabled. Removed temporary shortcut and widget and verified the original visible home layout.

## Remaining coverage

No hidden-app inspection, authentication, notification access changes, device locking, uninstall, personal photo selection or wallpaper replacement. Did not verify saved rename or icon overrides, recent apps, every slider or grid combination, third-party widget compatibility beyond the clock, reboot persistence, rotation or other devices.
