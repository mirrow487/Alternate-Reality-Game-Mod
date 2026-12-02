# Alternate Reality Game Mod

Analog horror props for making ARG / found-footage videos in Minecraft (Fabric 26.3).

## What's inside

- **VHS Tape**: a detailed tape model (two reels behind a smoked window, ribbed grips, spine label, front flap, screws underneath). Place it on a desk; right-click it to pick it back up. A tape remembers which recording is on it.
- **CRT Computer**: a beige desktop unit with a tape slot and a blinking `12:00` clock, and a CRT monitor on top. The glass is really curved: the middle bulges out and the edges sit flush with the bezel.
- **The screen plays tapes**, with the analog damage painted on: scanlines, noise, red colour bleed, tracking jitter right after you insert a tape, a rolling bright band and the VCR display (`PLAY >`, `SP`, counter, date). With no tape it shows snow and `CH 03`.
- **Sit and zoom**: right-click the computer with an empty hand and the camera glides to a seat in front of the screen. Press **V** and it zooms into the middle of the glass until the tape fills the whole view. Press **Sneak** to stand up.
- **VHS atmosphere shader** (full screen): playing screens glow into the dark room, cold washed-out grade, lens colour fringing, film grain and a vignette. While zoomed in, the whole view turns into the tube: barrel distortion, rounded corners, scanlines, RGB mask, rolling band and flicker.

## Controls

| Action | Key |
| --- | --- |
| Insert tape | Right-click the computer holding a tape |
| Eject tape | Sneak + right-click with an empty hand |
| Sit at the computer | Right-click with an empty hand |
| Zoom into the screen / back out | **V** |
| Stand up | **Sneak** |
| Atmosphere: auto / always / off | **B** |

"Auto" turns the atmosphere on near a playing screen and fades it out when you walk away. Press **F1** to hide the HUD when recording.

## Making your own tapes

A tape is a resource pack entry, so you can make recordings without touching code.

1. Write `assets/<namespace>/tapes/<name>.json`:

```json
{
  "label": "Tape 07",
  "date": "MAR 14 1994",
  "loop": true,
  "clips": [
    { "image": "standby", "duration": 4 },
    { "static": true, "duration": 0.6 },
    { "sequence": "hall_", "count": 12, "fps": 3 },
    { "image": "hidden", "duration": 0.15 }
  ]
}
```

2. Put the pictures in `assets/<namespace>/textures/tape/<name>/` (`standby.png`, `hall_0000.png`, `hall_0001.png`, ...). Any size works; 320x240 matches the screen.
3. Give yourself the tape:

```
/give @s argmod:vhs_tape[argmod:tape="<namespace>:<name>"]
```

Clip types: `image` (one picture for `duration` seconds), `sequence` (numbered pictures `prefix0000.png`... at `fps`) and `static` (snow for `duration` seconds). A short `image` clip (0.1 to 0.2 s) makes a hidden frame that viewers only catch when they step through the video.

To turn a real video into a sequence:

```
ffmpeg -i input.mp4 -vf "fps=12,scale=320:240" hall_%04d.png
```

Pictures are read again every time you sit down at the computer, so you can edit them, press F3+T and sit down again to see the change.

## Building

GitHub Actions builds the mod on every push. Download the jar from the **argmod-jar** artifact of the latest run, or build locally with `./gradlew build` (Java 25).
