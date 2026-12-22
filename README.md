# Easy Call Launcher v0.4
Native WhatsApp pinned shortcuts (up to six); no accessibility or overlay permission in launcher.
Requires main launcher and Automate flows 2 CALL, 3 PREPARE → WATCH → CALL → delay 10s, 4 AUTO HOME.
Home: occupied slots only; no drag or edit. Gear press exactly 3 seconds, visible fixed configurable 4-digit PIN, 10-second absolute timeout.
Settings: edit names, photos, sizes, order, add native WA shortcuts, exit launcher, diagnostics. Large spans full width; small/medium use two columns. Images locally copied and resized.
Logs record launcher events only; Automate execution status must be checked separately.
The known-tested v0.3 PREPARE retry loop is retained; no overlay or READY signal. The launcher prevents another call tap within 10 seconds of first tap.
Test on real phone before deployment. Flow XPath and package are device/WhatsApp-version-specific.
