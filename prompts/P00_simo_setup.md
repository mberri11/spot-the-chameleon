# P00 — Simo, by hand (no Claude Code)
1. Clone the `spot-the-chameleon` repo next to the other studio repos. Check: `ls` shows CLAUDE.md content/ design/ docs/ prompts/ tools/.
2. Phone: Developer options → USB debugging on, plug it in, accept the RSA prompt. Check: `adb devices` lists it as `device`. The phone is the device for every gate.
3. python3 + numpy: `sudo apt install -y python3-numpy` (for tools/design_compare.py; it also needs Pillow, `python3-pil`, check with `python3 -c "import PIL"`). Every tool is called with `python3`, e.g. `python3 tools/design_compare.py 00`.
4. Nothing else by hand: Claude Code builds the Gradle project (wrapper, settings, `app/` module) in P01 and installs any missing Android SDK platform with sdkmanager.
5. Screenshots need no device: Roborazzi renders every frame at 360×800 dp, 3× (1080×2400 px) in the JVM, and `tools/design_compare.py` puts them next to the design.
