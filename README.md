# Pinnacle Launcher

A personal Android home screen in the spirit of Nova Launcher, with a glass look, and no ads or AI.
No third-party libraries and no network access.

## Version 0.2.1
- Home pages with a configurable grid, dock (hide it, no background, glass bar, or a glass sheet from the bottom).
- App drawer in swipeable pages (alphabetical, left to right), configurable columns and rows, most-used apps pinned in the first row.
- Category tabs in the drawer (hold an app and let go to choose its category; keep it in the main list or only in the category).
- Search and Play Store buttons at the top of the drawer.
- Icon packs (ADW/Nova/Apex format), chosen separately for the desktop/dock and the drawer.
- Names under icons: on/off, size and bold, separately for the desktop and drawer.
- Gestures: swipe up = drawer, swipe down = notifications, double tap = lock screen, two-finger swipe up = settings,
  hold = page previews (+ / −), pinch outward = recent apps. Lock, notifications and recents need the accessibility switch.
- Settings in pages, like Nova.

## Coming next
Landscape, and restoring widgets beyond tap-to-choose markers.


## 0.2.1
- Less lag (non-debuggable build, lazy drawer pages, bigger icon cache)
- Desktop is hidden while the drawer is open (wallpaper only)
- Gestures page explains "Allow restricted settings" for sideloaded apps
- Dragging an app out of the drawer starts after 12dp and closes the drawer; errors show a message

## 0.2.2
- Dock: drop onto any slot; dropping on an occupied slot swaps the icons

## 0.2.3
- Fixed phantom dock icons (non-launchable apps saved as blank icons filled slots and caused "dock is full")

## 0.3.0
- Folders on the desktop: drop an app on another app (aim at the middle of it) to make a folder; drop on a folder to add;
  tap to open, rename at the top, hold an app inside to take it out.
- Settings > Import a Nova backup: reads a .novabackup (home pages, dock, drawer tabs/groups, grid, icon pack, label sizes).
  Widgets are not restored; add them again.
- Desktop grid can now be up to 9 rows.

## 0.4.0
- Icon size separately for desktop, dock and app drawer (40-200%), each slider has a box for an exact number (all sliders do).
- No folders in the dock any more (the dock just swaps icons).
- App drawer folders (like Nova): shown at the top of the Apps list, tap to open a dark panel. New categories can be a tab or a folder;
  a Nova import brings its drawer folders over as folders.
- Nova import marks each widget with a tap-to-choose marker (named after the widget) at its old position and size.

## 0.5.0
- Widgets: hold one and let go without moving to get Resize / Edit widget / Remove. Resize shows a frame with dots to drag
  (whole cells, only into free space); tap outside or press back to finish. Widget markers can be resized the same way.
- An icon pack icon that comes out see-through now falls back to the app's own icon (and then Android's default icon).
- Drawer: the most used apps are always the first row, then folders, then the rest (apps inside folders count too).
- Drawer swipes: icons are prepared in the background and four pages ahead, so the first swipe to a page is smooth.
- Dragging: a big widget's ghost is shown smaller, a failed drop always says "No room there", and a drag that somehow
  never ended is cancelled by the next touch or when the launcher is left.

## 0.5.1
- Widgets are picked up after a longer hold (default 800 ms, setting under Home screen) and only if the finger stays still.

## 0.6.0
- Backup & restore (Settings): backup location with Browse (phone's file picker; cloud folders work if the app is installed),
  Export now, Import a Pinnacle Launcher backup, automatic backup (daily/weekly), Nova import, Reset (asks "Are you sure?").
  Files are named Glass_Launcher_Backup_<date>_<time>.json. First run offers Import Previous Backup / New setup / Nova import.
- Desktop grid up to 10 columns x 14 rows.
- Drawer search opens the keyboard straight away.
- Widget resize shows the new size live; tap outside the frame to save.
- Empty icon-pack tiles are replaced by the app's own icon.
- Drawer folders grow out of their icon and fold back into it.
- Dock pages: 1-5, swipe between them, optional dots, Infinite swipe or fixed pages. Nova dock pages are imported.

## 0.6.1
- Settings > Home screen > Widget corners: sets the corner radius the launcher offers to widgets (default: slightly rounded).

## 0.6.2
- Fixed a slow page swipe starting on a widget picking the widget up (the hold timer was not stopped when the swipe began).
- Settings > Home screen > Lock widgets: a hold never drags a widget, it opens the menu.
- Resize handles sit inside the frame and are excluded from the back gesture, so widgets at the screen edge can be resized.

## 0.7.0
- Gestures settings now lists the same gestures as Nova: swipe up / down / left / right, double tap, double tap + swipe up / down,
  two finger swipe up / down, pinch in / out, two finger rotation (both ways) and the Home button. Tap one to choose its action.
- Action picker with three tabs like Nova's: LAUNCHER (None, App drawer, Expand notifications, Expand quick settings, Recent apps,
  Screen lock, Drawer search, Assistant, Toggle notification bar, Toggle dock, Default page, Jump to page, Desktop previews,
  Pinnacle Launcher settings, Power menu, Take screenshot), APPS (open any app) and SHORTCUTS (any app's shortcut, e.g. a contact or a call).
- Swipe left / right act on the last / first page, where there is no further page. Home button acts when already on the default page.
- Home settings: Default page (where Home returns to).
- Importing a Nova backup now brings its gesture actions over.

## 0.7.1
- App menu in the drawer (hold an app and let go without moving) and in drawer search (hold a result): Pin to desktop,
  Pin to dock (first free dock slot on any dock page; "Unable to pin, dock is full" if there is none), Categories, App info, Uninstall.

## 0.8.0
- App menu (hold an app in the drawer or in search, let go without moving): app shortcuts at the top (e.g. Camera > Selfie),
  Pin to desktop, Pin to dock, Unpin from desktop / dock (only when pinned), Add to folder or tab (one tap; More options opens the
  full category dialog), Rename, Change icon (normal / the app's own / pick from an icon pack with search / pick a picture),
  Hide from drawer, Share app, App info, Uninstall.
- Settings > App drawer > Hidden apps: choose which apps are hidden, and bring them back.
- Widgets are never picked up in under 1 second (hold time setting is now 1-3 seconds, default 1); a light buzz tells you it picked up.
- Widget corner radius is now a slider (0-40 dp, default 16 like Nova) that cuts every widget to that radius.
  It replaces the old "Widget corners" choice, which did nothing for widgets that draw their own corners.

## 0.8.1
- New drawer search: a tall, rounded glass panel with a pill-shaped search field (clear button, fade-in), bigger icons, ripple on touch,
  the matching letters highlighted, matches at the start of a name first, and a count. With nothing typed it shows your most used apps.
  If nothing matches it offers "Search the Play Store". A button in the field (or Settings > App drawer > Search) switches the results
  between a list and a grid of icons with names. Tap outside the panel to close it.

## 0.8.2
- Fixed widgets being picked up in the middle of a page swipe. The hold timer sat inside the widget, and a widget that does not
  use touches (like the 1x1 light buttons) never gets told when the home screen takes a swipe over, so the timer ran on and
  picked the widget up about a second later. The timer now lives in the home screen, which sees every touch, and stops the moment
  the finger moves.

## 0.8.3
- Fixed "Dock is full" when only the first dock page was full: the free-space check ignored which dock page an icon was on, so every
  dock page counted as one. It now looks at each page separately (this also fixes dropping or pinning onto a later dock page).

## 0.9.0
- Dock position: Settings > Dock > Position, "Distance from the bottom" (-60 to +60 dp, 0 is the old position; negative lowers the dock).
- Long-pressing the home screen now slides up a dark glass tray from the bottom instead of floating buttons. The page − and +
  buttons sit at its top; Widgets, Wallpaper and Settings are list rows.
- Liquid-glass buttons (clear tinted body, inner glow, bright rim at opposite corners). Settings > Look & feel > Buttons chooses
  Rounded rectangle or Pill. Used for the − / + page buttons and the buttons in settings.
- Settings tidied: Home screen, Widgets (new), Dock, App drawer, Search & hidden apps (new), Look & feel, Gestures, Backup & restore,
  About. Titles are bold. "Make Pinnacle Launcher my home app" is at the bottom and hidden once it is the default home app.
- Widget corners: the radius is now also applied to the widget's own background view, which is what draws the square corners on
  widgets such as Sony Digital Clock & Weather (untested on a device).

## 0.9.1
- Typing a value in a settings box and pressing Enter/Done now saves it and closes the keyboard, and the cursor stays in that box
  instead of jumping to the next one. Tap another box to change it.

## 0.9.2
- Fixed two-finger gestures acting like one finger. The one-finger swipe (drawer / notifications) fired after only ~24 dp of
  movement, before the two-finger gesture was recognised. Now, the moment a second finger lands, the one-finger swipe is cancelled
  and the touch belongs to the two-finger gestures (swipe up/down, pinch, rotate). If no two-finger gesture is set, two fingers
  pass through to widgets as before.

## 0.10.0
- Hidden apps section: an eye icon at the top right of the app drawer (beside Search and Play Store) opens the apps you have hidden, in
  a list or icon grid like the search results. It asks for your fingerprint, face or screen lock every time, and the panel blocks
  screenshots. Hold an app in it and choose "Show in drawer" to bring it back.
- Settings > Search & hidden apps > "Enable hidden apps": when off, the eye icon and the "Hide from drawer" option disappear
  (apps already hidden stay hidden). The "Choose apps to hide" list in settings also asks for the unlock now.
- A screen lock must be set on the phone, otherwise hidden apps cannot be opened (a message says so).

## 0.11.0
- Add a widget: now a glass panel with a search box at the top (matches app and widget names). With the box empty, the widgets you
  added most recently are listed first under "Recently added". Each row shows the widget's icon and its size in cells.
- Edit tray (the panel that slides up when you hold the home screen): Settings > Home screen > Edit tray has its own tint colour and
  opacity. The app drawer has its own tint colour too (Settings > App drawer > Background); until you pick one it keeps using the
  Glass tint from Look & feel.
- New colour chooser: a colour wheel (angle = hue, distance from the centre = saturation), saturation and brightness sliders,
  the hex code in a box, and glass Copy / Paste buttons. Paste accepts #RRGGBB, RRGGBB, #RGB and #AARRGGBB.
- Backups include every setting, including the new ones, the recent widget list, hidden apps, renamed apps and icon choices, and now
  also pictures chosen as app icons (stored inside the backup file).

## 0.12.0
- Folders redrawn like an app library: a large frosted glass tile with a soft shadow and a bright rim, four big icons inside (with
  more than four apps, the last slot holds a small cluster of the next ones). Open folders sit on a rounded glass panel with a bold
  title.
- Themes (Settings > Themes): Liquid Glass, Classic, Frosted, Dark Glass and Aurora. A theme sets glass colours and opacity, dark
  mode, accent colour, button style, icon shape, icon glass finish and the settings screen's own colours. Layout, icons and gestures
  are untouched.
- Look & feel: Dark mode (deeper glass on folders, buttons, panels, dock, drawer, tray and settings), Accent colour (five gradient
  presets or any colour), a picture shape picker (Original, Circle, Squircle, Rounded, Square) and "Glass finish on icons".
- Settings screen restyled: gradient background and glass cards with a background colour, tint and opacity of their own
  (Look & feel > Settings screen); accent-coloured headings, sliders and switches.

## 0.12.1
- App drawer: icons and names are now centred in their cell instead of sitting at its top, so the pinned (most used) row is no longer
  tight against the line under the tabs, and the spacing above the first row, between rows and around the divider is even.

## 0.12.2 (performance)
- Widgets keep their view between redraws instead of being made again each time (no blank flash, less work, less battery from
  re-binding).
- The app drawer is only rebuilt when something it shows has changed (apps, names, icons, categories, usage, settings).
- App installs / updates / removals are batched (one reload after a burst) and the app list is read off the main thread.
- Icon cache is limited by memory (about 48 MB at most) instead of a count of 700 icons, which could use far more.
- The accessibility service no longer subscribes to window-change events, so it is not woken every time any app changes window
  (global actions such as lock screen and notifications do not need events).
- Drawer and desktop fade/slide animations run on a hardware layer.
- Smaller things: sorting the app list no longer lowercases every label on every comparison; checking that desktop apps still
  exist uses the loaded app list instead of asking Android about each one; widget corner clipping no longer searches the
  widget's views on every update.

## 0.13.0
All of the additions are optional and off by default unless noted.
- Settings layout: opening a section puts its name at the top, its settings scroll beneath it, and a glass Back button (using your
  button style) stays at the bottom of the screen.
- Dark mode is now Off / On / Follow the system / Schedule (pick the start and end times). The Themes page and Look & feel both
  have it.
- Accent colour can follow your wallpaper (Android 8.1+).
- Themed glass icons (Android 13+): apps that provide a single-colour icon are drawn as a clear frosted glass tile with a light rim
  and the symbol on it (symbol colour selectable). Apps without one keep their normal icon.
- Themes page: each theme shows a small preview of a home screen, and there is a Personal style section (dark mode, accent, icons)
  so a theme can be tweaked straight away.
- Home: "Dim the wallpaper" slider. App drawer: "Blur strength" slider.
- About > Support: the launcher can record its own crashes and errors to a short log on the phone; copy, share or clear it. It is
  never sent anywhere on its own.

## 0.14.0
Every addition is optional and off (or unchanged) until you turn it on.
- Home > Moving between pages: Slide (as before), Fade, Zoom out, Cube or Tilt while you swipe between pages.
- Home > Icon actions: swipe up on an app for its menu (or on a folder to open it). Swiping up from empty space still runs your
  Swipe up gesture.
- Home > Notification dots: a dot on icons (desktop, dock, folders and the drawer) whose app has notifications. It needs notification
  access (the launcher only counts notifications per app and never reads them; ongoing ones such as music players do not count).
  On Android 13+ you may need App info > menu > Allow restricted settings first.
- App drawer: order of apps (A to Z, Z to A, newest installs first, most used first), an A-Z strip down the right edge (touch or
  slide to jump), "swipe past the last page to change tab", and an adjustable space above the icons.
- Search: how many suggested apps appear before you type (0 to 24) and an optional "Search the web for ..." row.
- Backup: "Share a backup..." opens the share sheet with a fresh backup file (Drive, email, anywhere) without picking a folder.
- Build: the GitHub workflow now caches Gradle's downloads, so later builds are quicker. This file must be pasted into
  .github/workflows/build-apk.yml on github.com by hand.

## 0.14.1
- Look & feel > Icons: "Tint the glass" for the themed glass icons, with a colour (default sapphire blue) and a strength slider. The
  colour shows through the frosted tile from the top left and fades across it. Off by default.

## 0.14.2
- Themed glass icons: if an app's own icon has no single-colour layer, the launcher now also asks Android's launcher service for it
  (the route the stock launcher uses). Look & feel > Icons gains "Check which apps have themed icons", which reports how many
  apps can be themed and what is set (shape, icon packs) so it is clear why icons do or do not change.

## 0.14.3
- Themed glass icons: a new choice for apps that have no single-colour icon (Look & feel > Icons): keep their own icon (as
  before), put their own icon small on a glass tile, or make a white silhouette of their icon on a glass tile. A silhouette is
  only used where the icon's foreground reduces to a clean shape; otherwise the small icon on glass is used.

## 0.14.4
- "Glass icons (themed)" is now a choice in the Icon packs list (Look & feel), picked separately for the desktop/dock and for the
  app drawer, alongside "System icons" and any installed icon pack. The tint, symbol colour and "apps with no single-colour icon"
  choices apply to it. The old switch is now "Themed glass icons for system icons".

## 0.14.5
- Apps with no single-colour icon: a fourth choice, "A greyscale version of their icon on a glass tile". Each colour of the
  icon's foreground becomes a shade of grey (kept light enough to read on frosted glass), so the design stays recognisable.
  Icons that cannot be reduced to a clean logo are shrunk onto the glass whole, also in grey.

## 0.15.0
- Glass icons redrawn closer to the iOS 26 ones: a clearer, lighter frosted tile with soft diffused light (a blurred look rather
  than a flat tint), a brighter double rim and symbols that fade from white to a cool light grey. Greyscale icons are lighter.
- New theme "iOS-Like": light frosted glass icons (the launcher's own glass icon set on the desktop and in the drawer, greyscale
  for apps with no single-colour icon), light frosted folders and panels, pill buttons, a pale glass dock and a teal-blue
  settings screen with light glass cards. Needs Android 13+ for the themed icons; on older Android it uses the glass finish.
- Look & feel > Panels and folders: "Light frosted panels and folders (iOS style)" can be switched on without the theme. Folder
  icons use the same frosted tile as the glass icons.

## 0.15.1
- Greyscale icons: an icon that is mostly dark (Protect Scotland, Remote Fingerprint Unlock, the Rolex watch face and the like) has
  its colours inverted first and is then turned to grey, so it no longer disappears as dark grey on the frosted glass.

## 0.15.2
- Greyscale icons: the "mostly dark" test now also catches icons where a large part (30% or more) is dark, such as Protect Scotland's
  dark NHS badge on a light square, so they are inverted before the greyscale step too.

## 0.15.3
- Glass icons: a symbol can no longer spill outside its tile (Sygic, Translate), and an app whose single-colour icon is just a
  solid block (Snap Setup, TAG Heuer Carrera) now gets the greyscale fallback instead of a blank square.

## 0.16.0
- Faster glass icons: the frosted body of a tile (frost, tint and rims) is drawn once per size and reused by every icon, and an icon
  layer is measured with one drawing instead of two or three.
- Faster start-up and settings changes: app names are remembered between reloads of the app list (only re-read when an app is
  installed, updated or removed), so changing a setting no longer re-reads every app's name from its package.

## 0.16.1
- "Make Pinnacle Launcher my home app" (shown on the main settings page until it is the default) now opens Android's own
  "make this your home app" question, so it takes one tap and a confirm. It falls back to the Home app settings screen if
  Android does not offer that question.

## 0.16.2
- Faster start after a reboot: the launcher's own start-up took about 1.6 seconds on a cold start, much of it reading every app's
  name from its package. The names are now remembered between runs (and checked against the packages in the background, with the
  screen refreshed only if one changed), so a cold start does not repeat that work.

## 0.17.0
- New icon set "iOS Clear" (Look & feel > Icon packs, for the home screen and dock and for the app drawer separately; Android 13+).
  Based on iOS 26's Clear look: the tile is much more see-through than the frosted "Glass icons (themed)" ones, the wallpaper shows
  through, the edge is one crisp bright line that fades round the tile, light gathers just inside it, and the symbol is white with a
  little transparency. It uses the same single-colour icons, the same fallback choice for apps without one, and the same tint option.

## 0.17.1
- iOS Clear: tiles are slightly smoky towards the bottom so they read on both light and dark wallpapers, the symbol fades to a
  cooler grey, and folders use the same clear tile (with the small icons inside it) when the iOS Clear icon set is chosen.

## 0.17.2
- Look & feel > Settings screen: "See the wallpaper through the settings" lets your wallpaper show behind the settings (never the
  home screen, which stays hidden). "Background strength" sets how much of the background colour covers it (lower shows more of
  the wallpaper), and "Wallpaper blur" blurs it (Android 12 or newer; battery saver switches blur off).

## 0.17.3
- The wallpaper chooser (edit tray > Wallpaper) is now a glass panel in the launcher's style, over a see-through dim, listing the
  apps that can set the wallpaper. Android's own chooser is a dark system sheet that cannot be restyled; it is still used as a
  fallback if no app is found.

## 0.17.4
- One look for every settings page: a page that was already open (the main page, say) now redraws itself when you change the settings
  background, glass, dark mode or accent on another page, instead of keeping the old background (which is why the main page
  could look different from Look & feel).
- With "See the wallpaper through the settings" on, cards get a soft dark base under the glass, and headings, notes and subtitles are
  brighter with a faint shadow, so text stays readable over any wallpaper (the main page's subtitles were hard to read).

## 0.17.5
- Faster start after a reboot: drawn icons are now also kept as small pictures in the app's cache, so a cold start reads them back
  instead of drawing every home screen, dock and drawer icon again. A picture is used only while the app (or icon pack) has not been
  updated and the icon settings are the same; they are written in the background, old versions' pictures are removed, and the
  folder is kept under about 30 MB. Android may empty a cache folder at any time; the icons are then simply drawn again.

## 0.18.0
- **Favourites tray.** A small chevron sits just above the page dots in the middle of the screen. Touch and hold it (about 0.6 s, with a
  ring filling round it) and a glass tray rises with a grid of shortcuts; an ordinary swipe up for the drawer never opens it.
  Empty slots show a +; tapping one opens a search like the drawer's (most used apps first), with Settings, Wi-Fi, Bluetooth,
  Screenshot, Lock screen and other shortcuts alongside the apps. Hold a shortcut and a Remove button appears above the tray; the
  chevron at the top of the tray closes it. Settings > Favourites tray sets the hold time, columns, rows and names, and Gestures
  can open the tray too.
- **Battery ring.** A glowing ring round the front camera, found from the screen's cut-out, starting at the top and running
  counter-clockwise: red, orange, yellow, green, with a full battery as the whole ring. While charging, ripples spread outward from it.
  Settings > Battery ring has the gap from the lens, thickness, glow, nudge left/right/up/down, a one-colour style, and "Also show it
  over other apps" (draws it from the accessibility service, which never reads the screen).
- Both are new and have not been tried on a real phone yet.

## 0.18.1
- Battery ring: sits right against the camera hole now. Android reports a box for the camera that is bigger than the hole, which
  pushed the ring about 14 dp too far out; there is a new "Camera hole size" setting (20 dp to start with, 0 = use what Android
  reports), the gap can go slightly negative, and the ring is a little thicker (4 dp).

## 0.18.2
- Favourites tray: it is only as tall as it needs to be. It starts as one row; shortcuts sit packed from the first slot, and once a row
  is full a new row appears with a + in its first slot (up to the "Most rows" setting). Removing a shortcut closes the gap.

## 0.18.3
- Battery ring settings: a preview at the top of the page that changes live while you move a slider (and for every other setting on the
  page), with a "preview charge" slider and a "preview it charging" switch to see the colours and the ripples. The real ring on the
  home screen still updates when you go back; if it is shown over other apps it follows the sliders as you move them.

## 0.18.4
- Battery ring: it now stops exactly at the battery level (50% = halfway round, counter-clockwise from the top). The straight line
  running up from the ring, and the green blob at its start, are gone; they came from the colour wheel wrapping round at the top.
  The colours still follow the position (low charge stays red); a full ring blends smoothly back to red at the top.

## 0.19.0
- Battery ring: new "Where the ring starts" setting (-180 to 180 degrees, 0 = straight above the camera, positive = clockwise) and a
  "Ripple speed" setting (25% to 300%). The glow is only drawn outside the ring now, never inside it. The rounded ends of the line no
  longer stick out past the start point and the battery level, so the ring starts dead centre above the camera.
- Favourites tray: fixed it filling the whole screen (empty slots were being measured as full-height). It now sits just above the dock,
  fades in as it rises, is only as wide and tall as its shortcuts, and no longer dims the screen; tap anywhere else to close it.
  New settings: "Shortcut size" (50-150%) and "Starting rows" (1 by default); it still adds a row with a + once the last one is full, up to
  "Most rows".
- Adding a shortcut: the tray tucks away while the picker (the same size and look as the app drawer search) is open and comes back
  afterwards with the new shortcut in place.

## 0.19.1
- The page dots on the desktop are gone by default and the favourites handle (the arrow) now sits where they were, just above the dock.
  Home settings has a "Show page dots on the desktop" switch to bring them back (the handle then moves back above them).

## 0.19.2
- Favourites tray: the close arrow is now a round tab on the top edge of the panel, the same size and look as the arrow that opens the
  tray (pointing down), instead of a strip above the shortcuts. The panel is a little slimmer for it.

## 0.19.3
- Favourites tray: the up arrow that opens the tray hides while the tray is open and comes back when it closes. The tray is much denser
  now, so the icons and names on the desktop behind it no longer show through, and it sits clear above the handle's spot.

## 0.19.4
- Favourites tray: "Rows available" (was "Most rows") now goes up to 8, and "Starting rows" too. When every row is full the tray stops
  growing; raise "Rows available" and the next row appears with a + in its first slot.

## 0.19.5
- Battery ring settings: the preview (with its charge slider and "preview it charging" switch) is pinned under the title and stays in
  view; only the settings below it scroll, so you can watch the ring change as you move the sliders.

## 0.19.6
- Battery ring: "How far the ripples reach" setting (8 to 90 dp, 26 by default). The preview grows to leave room for long ripples.

## 0.20.0
- Battery ring: a new "Water" look for the charging ripples (now the default): each wave has a tinted body, a crest lit from the top
  left and a shaded trough, so it reads like a ripple spreading over water. "Plain rings" brings back the old look. It is drawn on top,
  it does not bend what is behind it.
- "Energy crackle on the ripples" (0-100%, 35 by default, 0 = off): now and then a short, faint, jagged spark flickers along one of the
  waves at a random spot, about one a second at the default. Works with either look.

## 0.20.1
- Battery ring: the crackle is now an electric discharge. A thin, faint line with a bright head and a fading tail crawls along the ripple
  lines, following the wave's circle, shimmering as it goes, with a small fork here and there. New "how visible" slider (0-100%, 35 by
  default) makes it more transparent; "how often" is the old slider.

## 0.20.2
- Electric discharge: it has its own glow now (a soft halo in the ring's colour round the thin line), starts at a random spot and runs in a
  random direction, and only happens on the middle ripple. The "how often" slider is now "chance of one" (0 = never).

## 0.21.0
- Battery ring: lightning spikes. Now and then a thin bolt, white-hot at the camera and pale blue further out with a slight glow, leaps
  from the camera hole to a random distance in a random direction and fades as it reaches out. The ripples act like slightly conductive
  rings: each one it crosses kicks it sideways, a little differently every time, sometimes forking it, and the kinks slide along the bolt
  as the ripples move out. Two settings: "chance of one" (25% by default, 0 = never) and "how visible" (60%). They only appear while the
  ripples are showing.

## 0.22.0
- Settings are grouped better: "Themes & look" now holds the themes and, behind it, Look & feel; "Home screen" holds Dock, Favourites tray
  and Battery ring above the grid and page settings. The main menu is shorter (Themes & look, Home screen, Widgets, App drawer, Search
  & hidden apps, Gestures, Backup & restore, About).
- Battery use: the battery ring draws itself (track, glow and line) once into a bitmap and only copies it while the ripples animate,
  instead of redrawing the blurred glow every frame. The ripples run at about 30 frames a second (half the work on a 120 Hz screen),
  stop the moment the screen turns off, and stand still in battery saver. The lightning and discharge no longer allocate memory on every
  frame. When the phone is not charging there is no animation at all, so the ring costs nothing but the one-off draw.

## 0.23.0
- Battery ring: four more charging animations besides the water ripples, chosen under "Charging animation" in the Battery ring settings:
  Comets (two comets with long tails chase each other round the ring), Breathing glow (the ring and a halo swell and fade like a slow
  breath), Energy flow (bright bands run along the filled part of the ring into its tip, which pulses) and Embers (glowing specks drift
  off the ring and fade, each time from a new random spot). A sixth choice picks one of the five at random each time the phone starts
  charging. Speed, reach and glow settings apply to all of them; the ripple look, electric discharge and lightning belong to the ripples.
  The old "Ripples while charging" switch is now "Animate while charging" and turns all of them off.

## 0.23.1
- Lighter on the CPU and battery: the favourites picker reuses its rows as you scroll instead of building new ones each time, and the
  round icons for shortcuts (Wi-Fi, Settings and so on) are drawn once and kept. The battery ring over other apps only asks Android to
  move or resize its window when it has actually changed.

## 0.23.2
- Tilt page effect: the page you are leaving now fades out completely by the halfway point of the swipe, and only then does the next page
  fade in, so the two are never on screen together.

## 0.27.0
- Removed the experimental Recent apps screen and its previews, and the extra permissions they needed. Everything else is as in 0.23.2.
- Kept one fix from the beta: the desktop pages now always start below the status bar's real height, unless you have hidden the status bar
  yourself with the "Toggle status bar" gesture.

## 0.28.0
- Haptic feedback (Settings > Haptic feedback): a vibration when the favourites open, the app drawer opens, the notification tray is opened by
  a launcher gesture, or the launcher menu opens with a long press on the desktop. Each can be switched off and has its own pattern
  (short burst, double tap, triple tap, long buzz, heartbeat, rising, tick), strength and pulse length, with a Play button to try it.
  The default for all four is a short burst. The old fixed long-press vibrations were replaced by these.
- Three favourites styles (Settings > Favourites): the tray as before, a new arc, and a new side panel. The arc grows out of the chevron
  above the dock, fades towards its ends, turns when you swipe along it and vanishes when you pick something. The panel waits outside
  the left or right edge with a translucent half-round handle (side, height and handle size are settings); swipe the handle in to pull it out.
- One Favourites list for all three styles, with its own page (add, remove, reorder). Whatever was in the old tray is already in it.
- Each style has its own icon size, names on or off, and name size, weight and colour.

## 0.28.1
- Favourites arc: names with several words are stacked one word to a line instead of being cut short with "...".
- Favourites arc: new Spacing, Arc angle and Arc radius settings, and a picture at the top of the Favourites page that follows every change
  (two faint lines for the top and bottom of the arc, example icons with the same size, spacing, fade and names, drawn smaller when the real arc is bigger than the screen).
- Favourites arc: it now goes round. Swipe past the last shortcut and the list carries on from the first.

## 0.29.0
- Favourites now has its own section in the main settings (it was inside Home screen).
- App drawer: a Direction choice. Pages (as before) or Vertical, one long list that scrolls up and down. Vertical has its own icon size,
  columns, rows on screen at once, and name settings. Pull down from the top to close it; the A-Z strip, category tabs and pinned most-used row all work.
- "Pin the most used apps in the first row" stays an option for both directions.
- Themes: the six glass looks now sit under a single Glass entry, which opens a page of them.

## 0.30.0
- Background colours (new section in the main settings): colour wheel, lightness and opacity for the dock, page tray, app drawer, favourites,
  pop-up windows, folders and these settings screens. The colour chooser has a new Opacity slider (and "Brightness" is now called Lightness).
- Icon style (Themes > Icon style): Glass (as before), Dark mode icons or Light mode icons. Each puts every icon on a tile in your colour,
  lightness and opacity, turns the artwork to greys and tints them with an overlay colour. A live row of example icons follows every change.
  Choosing a Glass style goes back to the glass icons.
- 3D icons: gives the colours inside each icon depth (darker colours at the back, lighter in front, lit from the top left), with an Inverse option
  and a Depth slider. Works with every icon style.

## 0.30.1
- Fixed the vertical app drawer drawing its rows squashed to a sliver: the long grid now keeps its full height inside the scrolling list.

## 0.30.2
- Dark and light mode icons now follow the icon shape chosen in Look & feel instead of always using a rounded square. With "Original" they take
  the shape your phone gives its own icons.

## 0.30.3
- The colour chooser now has a number box beside every slider, and a new Hue slider: type Hue (0-359), Saturation, Lightness and Opacity directly,
  as well as the hex code.

## 0.30.4
- Icon style is now one three-way choice on the Themes page: Glass, Dark mode icons or Light mode icons. The separate "Icon style" page is gone.
- The Glass card (six styles) and the glass icon options (glass finish, themed icons, tint, fallbacks) only show when Glass is chosen. Dark and
  Light show their tile and overlay colours instead.
- The icon shape and 3D icons apply to all three styles.
- Dark and light icons cached by earlier builds are cleared, so the chosen shape is drawn everywhere.

## 0.30.5
- Undo button at the bottom of every settings page. It rolls back the last change made on any settings page; settings changed together (such as
  applying a theme) or a slider being dragged count as one change. Up to 40 steps while the launcher is running.
- Icon packs moved into Themes & look: "Icon pack" is now a fourth Icon style (Glass, Dark mode, Light mode, Icon pack). Choosing it shows the
  Desktop and dock pack and the App drawer pack. Packs only apply under that style (Glass keeps its own themed sets); the Icon packs section in
  Look & feel is gone.

## 0.30.6
- Battery ring: a new option beside the animation choice sets which way the Comets run, counter-clockwise (as before) or clockwise.

## 0.30.7
- New icon shape "Trapezoid" in the icon shape row. It works with every icon style.

## 0.30.8
- The Trapezoid shape is now a square with slanted sides: the top is pushed to the right and the bottom to the left, with softened corners.

## 0.30.9
- App drawer settings: "Direction" is now "Orientation".
- The A-Z strip in the app drawer now bulges under your finger: the held letter swells and leans out, and the letters above and below shrink back to normal size.
- Settings pages stay scrolled to where you were when a setting changes (they used to jump back to the top).
- Settings menu reordered: Themes & look, Home screen, App drawer, Widgets, Favourites, Gestures, Haptic feedback, Backup & restore, Language, About.
  "Background colours" is now inside Themes & look, and "Search & hidden apps" inside App drawer.
- New Language page that saves your choice of the 12 languages; the translations themselves come in a later version.

## 0.30.10
- Language: the default is now "Follow the phone's language". The launcher uses your phone's language when it is one of the 12 supported ones, and English
  otherwise; the Language page shows which one is in use. (Translations themselves still to come.)

## 0.30.11
- Settings menu: Home screen, App drawer, Widgets, Themes & look, Gestures, Haptic feedback, Backup & restore, Language, About. Favourites is now an entry
  at the top of the Home screen settings.

## 0.31.0
- Settings search: a search box at the top of the main settings page. Type a word and tap a result to jump straight to that page, scrolled to the option, which
  blinks so you can spot it. It looks through option names, headings, descriptions and the choices inside drop-downs.
- App drawer order: new "Oldest installs first" beside "Newest installs first" (the order can also be A to Z, Z to A or most used).
- Notification badges: a style choice of Dot, Highlighted (a glow round the icon) or Numbered (how many notifications), under Home screen.
- Folder styles: Grid, Stacked fan (up to three icons overlapped like cards) or Large preview (first app big, three small beneath), under Home screen.

## 0.32.0
- Notification badges: "Highlighted" now pulses (the glow swells and fades while the icon swells and shrinks with it), and there is a new "Pulsing icon" style
  where only the icon pulses. Speed, how much the icon changes in size and how far the glow spreads are adjustable, with a live sample on the page.
- Per-app icon tint: hold an app, then "Tint icon" to blend a colour of your choice over its icon. The opacity in the colour chooser is the strength.
  "Remove icon tint" puts it back.
- Wallpaper page (Home screen > Wallpaper): a Parallax slider that slides the wallpaper as you swipe between pages, and an option to use a different
  picture on each page, fading into each other as you swipe.

## 0.32.1
- Settings search: a round X on the right of the search box clears what you typed, and the back button or back swipe clears the search first (it only
  leaves the settings when the search is already empty).

## 0.32.2
- Parallax now works with an ordinary still wallpaper. Before, the launcher only asked Android to slide the wallpaper, which does nothing for a picture that is
  not wider than the screen. Now, with parallax above 0, the launcher draws the wallpaper picture itself, a little wider than the screen, and slides it as you swipe
  between pages. It tries to read your current wallpaper; if Android does not allow that, choose the picture yourself under Wallpaper > Parallax picture.

## 0.32.3
- Wallpaper chooser (hold the desktop > Wallpaper): the phone's own wallpaper chooser and Live wallpapers are now pinned first, as in the stock launcher, followed
  by "More wallpaper apps". Icon pack apps are left out of that list because they tend to register as wallpaper apps without having wallpapers to give; a line at the bottom
  shows them as well.

## 0.32.4
- Tilt parallax: the wallpaper (or the page pictures) now moves as you tilt the phone, using the motion sensor only while the home screen is showing. Settings: Home screen >
  Wallpaper > Tilt parallax, with a "Reverse the tilt direction" switch. Whatever angle you hold the phone at counts as straight, so it follows you if you change position.
- Zoom: draws the picture larger than the screen to give it room to move (100-200%, 115% by default); a picture that is not the shape of the screen already has room. The old
  slider is now called "Swipe parallax".

## 0.32.5
- Live parallax preview at the top of Home screen > Wallpaper: a small phone screen with your wallpaper picture and a few icons that stay put. It moves with the real tilt of the
  phone, or with a finger dragged over it, sways by itself to show the swipe effect, and follows the Tilt, Swipe and Zoom sliders as they are moved. If no picture can be read
  it shows a sample picture.

## 0.32.6
- Wallpaper chooser: a second "Live wallpapers" entry under "More wallpaper apps" (another app offering the same thing) is no longer listed, and apps with the same name are shown
  once. The panel is now as solid as the favourites tray and the screen behind it is dimmer, so desktop labels no longer show through.

## 0.32.7
- A wallpaper chosen in Android's own chooser now shows on the home screen: a parallax picture chosen earlier in the launcher used to keep covering it (the new wallpaper only showed
  behind the settings). The launcher now notices the phone's wallpaper changing and forgets that old parallax picture, and checks again whenever the home screen comes back into view.
- "Wallpaper" in Home screen settings is now called "Wallpaper Settings" (the desktop long-press menu keeps "Wallpaper").

## 0.32.8
- The desktop long-press menu says "Wallpaper" again; only the Wallpaper entry in the launcher's settings is called "Wallpaper Settings".

## 0.32.9
- Tilt parallax now has two sliders in Home screen > Wallpaper Settings: "Sideways tilt parallax" and "Up and down tilt parallax" (the up and down one follows the sideways one until you move it).
- Sideways movement now responds to turning the phone left and right about its upright axis as well as rolling it from side to side, using the phone's gyroscope-based rotation sensor (turning
  cannot be felt through gravity, which is all the old version used). The live preview follows both sliders. If the sideways direction feels the wrong way round, "Reverse the tilt direction" flips both.

## 0.32.10
- Tilt parallax is ten times gentler at every slider setting (the sideways and up-and-down sliders both). Swipe parallax is unchanged.

## 0.32.11
- The wallpaper chooser opened by holding the desktop now has a Parallax section under the pinned choices: Sideways tilt, Up and down tilt, Swipe and Zoom sliders, the same settings as in
  Wallpaper Settings. They take effect straight away on the desktop behind the chooser.

## 0.32.12
- Wallpaper diagnostics: the launcher now writes what it draws behind the desktop (and the phone's wallpaper ids) to logcat under the tag GlassWall. `adb logcat -s GlassWall` shows it.

## 0.32.13
- Home screen preview for the phone's wallpaper app: Google's "Wallpaper and style" (and the gallery's wallpaper preview) asks the home app for a picture of the home screen to show over the
  wallpaper being chosen, and used to show a black panel because this launcher did not answer. The launcher now keeps a snapshot of your desktop (without the wallpaper; taken whenever it
  goes into the background) and hands it over. Logcat tag GlassPreview shows each request.

## 0.32.14
- The desktop wallpaper chooser has a new first choice, "Photo": the launcher's own chooser for a picture. Pick a photo and see it on a lock screen preview (clock and date drawn on, so
  only approximate) and a home screen preview (a snapshot of your real desktop on top), drag either preview to move the picture and use the slider to zoom. Tick where it goes (home
  screen, lock screen, or both) and whether it is also kept for the launcher's parallax; if parallax was off it is switched on at a gentle tilt amount. Android's own chooser is still
  there for live wallpapers, and cannot show the home screen of a launcher that is not a system app. Adds the "set wallpaper" permission.

## 0.32.15
- The Photo wallpaper chooser now has the parallax sliders (Sideways tilt, Up and down tilt, Swipe, Zoom) under its tick boxes, the same settings as Wallpaper Settings. Tilt is gentle by
  design (since 0.32.10), and a picture close to the shape of the screen has little spare room to move in, so a second photo could seem not to move: raise Zoom to give it room.

## 0.32.16
- The Photo wallpaper chooser now opens the file picker in folder view, starting in the folder the last photo came from (Pictures the first time). "Choose from the photo gallery" is still there
  for the date-ordered photo grid.

## 0.32.17
- Tilt parallax no longer "hits a wall": the picture used to reach its full movement after only about 14 degrees of tilt and then stop while the phone was still turning. The movement now
  carries on over about 60 degrees, with the same amount of movement per degree as before (so the sliders feel the same for small tilts).

## 0.32.18
- Smoother tilt parallax: the movement is now driven by one sensor (the phone's gyroscope-based rotation sensor) instead of two sensors that could disagree about where the phone is, which made the
  picture jump between positions. Sideways follows turning the phone about its upright axis (rolling it like a steering wheel is no longer mixed in, as the two fought each other); up and down follows leaning
  it forwards and back. Phones without that sensor fall back to the accelerometer alone. A little more smoothing too.

## 0.33.0
- New **Profiles** page in Settings: Work, Weekend and Night Mode. Each can switch on by itself (From/Until times, chosen days; overnight windows such as 22:00-06:00 work; Night Mode wins over Work, Work over Weekend) or you can pick one by hand under "Current profile". Each profile can force dark mode on or off while it is on. A small pill at the top of the desktop says which profile is on (tap it to open the page; can be turned off).
- **Work mode**: choose "work apps" and they get their own row at the top of the app drawer (one row, as many apps as the drawer has columns); optionally show them in other profiles too.
- **Night Mode**: dark by default, with a dimming layer over the launcher (0-80%) in black, warm amber, red or deep blue.
- Profile changes are picked up by a wake-up timer so the launcher is ready when you next open it, and the clock is checked while it is open.
- New icon style **"Dark at night, light by day"**: dark icons while dark mode is on (including Night Mode and schedules), light icons otherwise, with the colours of each set separately.
- The wallpaper chooser from the desktop now offers only **Photo** and **Live wallpapers**.
- Every slider in the wallpaper choosers (parallax amounts, Zoom) now has a number box to type the value into, like the ones in Settings.

## 0.34.0
- **Settings in 12 languages**: French, German, Spanish, Italian, Portuguese, Dutch, Polish, Turkish, Russian, Japanese, Korean and Chinese (Simplified), chosen on the Language page or following the phone's language. Only the Settings screens are translated so far; anything without a translation (and a few text fragments built while running) stays in English. Translations live in `assets/tr/<code>.txt`, keyed by the English text in `assets/tr/en.txt`.
- **Follow system Modes / routines** in each profile (Work, Weekend, Night Mode): the profile also switches on while one of your phone's Modes (Bedtime, Driving, Do Not Disturb...) is on and silencing the phone. Android only tells the launcher that a Mode is on, not which one, and a Mode that silences nothing cannot be seen. It is checked when the launcher opens and while it is showing.

## 0.34.1
- A gesture that was set to an action which no longer exists (for example the old experimental recents, which showed as "grecents") is now reset to **None** automatically, and stays reset. This applies to any removed action, now or in future.

## 0.34.2 (optimisation)
- Profile schedules are cheaper to work out: the "when does the profile next change" check used to step through every minute of the next week on every clock tick and every time the launcher was opened; it now looks only at the From/Until times and midnight. Android is only asked about the phone's Modes when a profile follows them and no higher-priority profile has already won.
- Notification glow on icons no longer makes new arrays and shapes on every frame of its pulse.
- The build now removes unused code and optimises the rest (names are kept so the debug log is still readable). The app is a little smaller and starts a little faster.

## 0.34.3
- A swipe up that starts on the little chevron above the dock now runs your **Swipe up** gesture (the app drawer by default). Before, the chevron swallowed the touch, so swiping up from the bottom centre did nothing; holding it still opens the favourites tray as before.

## 0.35.0
- **Settings regrouped** so related options sit together. The main page now has five groups:
  - **Layout**: Home screen, Dock, Favourites, App drawer, Widgets (Dock and Favourites moved up from inside Home screen).
  - **Look**: Themes & look, Icons (new page), Background colours, Wallpaper Settings.
  - **Behaviour**: Gestures, Profiles, Notification badges (new page), Haptic feedback.
  - **Extras**: Battery ring.
  - **This app**: Backup & restore, Language, About.
- The old **Look & feel** page is gone; its options moved: dark mode, accent colour, glass tint, buttons and light frosted panels are under **Themes & look**; icon shape, glass finish, 3D and name colour are under **Icons** with the icon style; the settings-screen wallpaper options joined the other settings-screen colours under **Background colours**.
- **Dim the wallpaper** moved to Wallpaper Settings. **Swipe up on an icon for its menu** moved to Gestures. The duplicate **Edit tray** colours were removed from Home screen (they are still under Background colours > Page tray).
- Translations updated for the new group names and page descriptions.

## 0.36.0

- **Settings main page**: flat grouped list with a round icon, a title and a summary per row, like other launchers (Layout, Look, Behaviour, Extras, This app).
- **Screen lock without accessibility**: an optional device admin that can only lock the screen. Choose it, or the accessibility switch, under Gestures > Screen lock. The double-tap lock uses whichever is on.
- **Welcome guide**: shown once on a fresh install (never on an update), reopen it from Settings > This app. It covers making the launcher the home app, notification access for badges, and the screen lock / accessibility choice with a plain statement of what the accessibility service does.
- New text in this version is English only until translated.

## 0.37.0

- **Renamed Pinnacle Launcher.** New app id `com.djsubterrain.pinnaclelauncher`, so it installs beside Pinnacle Launcher instead of over it. Move your setup across with Backup & restore (old Pinnacle Launcher backups still import).
- The new text from 0.36.0 (welcome guide, screen lock) is now translated into all 12 languages.

## 0.37.1

- Welcome guide: the first line no longer talks about glass. It now says "A home screen with everything you should need" (translated in all 12 languages).

## 0.37.2

- Welcome guide, last step: the text now tells you to tap Done first, then press Home (translated in all 12 languages).

## 0.38.0

- **Target Android 16 (API 36)**, which Google Play now requires. Screens keep clear of the status bar, navigation bar, camera cut-out and keyboard (Android 15+ draws apps edge to edge); the back gesture keeps the launcher's own handling.
- **Two editions from one source**: the normal build, and a **Google Play edition** with no accessibility service. The Play edition installs beside the normal app (id ends in `.play`) for testing.
- Play edition: the double-tap lock uses the device admin; Recent apps, Power menu and Screenshot are left out of the gesture and favourites lists, and Pinch out now starts as None; the accessibility section, "show the ring over other apps" and the matching welcome-guide step are hidden. Quick settings can now also be opened without the service on most phones.
- Translations for the new text in all 12 languages.

## 0.38.1

- **New app icon**: an adaptive icon (round and rounded-square launchers both fit it) made from the new artwork, plus a 512 px version for the Play Store.
- Play edition: the Battery ring page no longer mentions showing the ring over other apps (translated in all 12 languages).

## 0.38.2

- **Optimised build.** Smaller APK: the app icon is now a 43 KB WebP instead of a 249 KB PNG and unused resources are stripped (the settings icons are kept explicitly). A baseline profile is included so Google Play installs precompile the launcher's own code. An audit of the draw and start-up paths found nothing slow to fix: gradients are built once per size, the app list loads off the main thread, and the ring is cached.

## 0.38.3

- **New signing key.** Builds are now signed with a key that is kept in GitHub secrets, not in the repository, and the old key file was removed. Because the signature changed, this version cannot be installed over 0.38.2 or earlier: back up your settings, uninstall, install this one, then restore.

## 0.38.4

- The repository is now Pinnacle-Launcher. The last two German strings that still said "Glass-Launcher" (the import-backup entry and the setup title) now say Pinnacle-Launcher. Installs over 0.38.3 as normal.

## 0.39.0
- Apps that add their widget themselves (such as the Claude app's "Choose a widget" screen, which says "Your home screen will ask you to add it") now work: Pinnacle asks "Add widget" and puts it on the current page. Before, nothing was added.

## 0.39.1
- Widgets that an app asks the home screen to add: the launcher now remembers the accepted widget and places it as soon as the home screen is back in front, whatever order Android brings the screens back in. Each step is written to the debug log (Settings > About), and a message says why if it still cannot be placed.

## 0.39.2
- Widgets that an app asks the home screen to add are now bound to the launcher before they are accepted, as Android's own launcher does (asking Android's "allow" question first if needed). 0.39.1 said "Android did not give the launcher that widget" because this step was missing.

## 0.39.3
- A widget whose app was uninstalled or reinstalled is shown as "Widget no longer available – tap to remove" instead of nothing. Before, its spot stayed invisible but still taken, so other widgets could not be put there ("No room there.").

## 0.39.4
- A new widget goes into the first free spot under what is already on the page (left to right), at the size the widget asks for. If that is too wide for the free space on the page you are on, it is made narrower (down to the widget's own smallest width) before trying another page. The size it asked for and where it went are written to the debug log.

## 0.39.5
- A new widget that does not say how many cells it wants gets Android's standard size for its minimum width and height (n cells = 70n - 30 dp), so it is no longer added too small on Pinnacle's larger cells.

## 0.39.6
- New widgets get the share of the screen they ask for, whatever the grid. A widget's "4 x 1" is meant for a 5-column grid, so on a 9-column grid it now gets 7 columns instead of 4, and never less than its own minimum width and height.
