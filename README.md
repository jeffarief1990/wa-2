# Shortcut Launcher Overlay 0.3 (test)
Keeps the native WhatsApp pinned shortcut and app ID of 0.2. No accessibility permission in launcher.
Requires default launcher and display-over-other-apps permission.
Flow 2 stays unchanged (CALL receiver -> Interact Click -> receiver).
Flow 3: PREPARE receiver -> Inspect layout (Voice call, WhatsApp Business, immediate).
YES -> Send broadcast action com.jeffry.shortcutlauncher.READY, package com.jeffry.shortcutlauncher.overlaytest.
NO and send OK -> PREPARE receiver. Disconnect but keep Web dialog as backup.
Launcher sends PREPARE after onPause, repeats for up to 8 seconds until READY.
READY shows overlay only while waiting and paused. User must confirm TELEPON; overlay closes then CALL passes to Flow 2.
Cancel, outside touch, screen off, returning to launcher or 60 second timeout dismisses overlay.
Inspect checks voice call button, not contact identity; verify chat header in test.
ADB debug: adb logcat -s ShortcutOverlay
Debug signing across CI runners may differ: attempt adb install -r first, never uninstall automatically.
