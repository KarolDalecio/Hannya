# HANNYA — The Shape of Sorrow

> She did not become a demon because she stopped feeling. She became one because she felt too much.

An original **Java 17 ASCII animation** based on the emotional symbolism of the Japanese **Hannya** mask in Noh theatre: sorrow, jealousy, rage, transformation, and the grief still present beneath a demonic face.

![Hannya — ASCII preview](previews/HANNYA_ASCII_Color.png)

[Watch the accelerated animation (MP4)](previews/HANNYA_ASCII_Color.mp4) · [Animated GIF](previews/HANNYA_ASCII_Color.gif) · [Compare the three styles](previews/COMPARACAO_TRES_ESTILOS.jpg)

## Fast-paced edition

The earlier version ran for **21.5 seconds**. This edition runs for **13 seconds** (approximately 40% shorter), with the same 12 moments but less idle time. The Java timing changes, so the interactive animation, video export and GIF all agree. The three visual styles remain manual and independent.

## Story

A woman's face emerges from darkness. Her grief deepens; the first horn appears. Red replaces pale skin, golden eyes catch the light, and the Hannya mask is revealed. At the end, the mask bows and a single tear falls. The expression of terror turns back into sadness.

The new **13-second** version condenses the 12 narrative stages with a custom timing curve: grief leads into the transformation more quickly, while the final tear has room to register. Playback and export use **30 FPS** for smoother motion. The opening already has subtle ambient movement. The whole visual is reconstructed by the Java renderer: **no picture is painted underneath the characters**. Fine ambient particles and the tear animate from the opening seconds, while the face is protected from global wave distortions.

## Visual styles

Three **independent, manually selectable** rendering modes, not automatic transitions:

- `1` — ASCII: monospaced glyphs
- `2` — Pointillism: colored dots
- `3` — Sand: tiny individually placed grains

Press `C` to toggle color and monochrome without changing the chosen style.

## Run on Windows

Install Java 17 or newer and double-click **`ABRIR_SEM_TERMINAL.vbs`**, or run from PowerShell:

```powershell
java -jar .\HANNYA.jar
```

The JAR already includes the 12 compressed color maps. **Do not run `java Hannya.java`** from `src`: that source-file command does not automatically include the resources.

## Rebuild

```powershell
.\compilar.ps1
java -jar .\HANNYA.jar
```

Or compile without PowerShell:

```powershell
javac --release 17 -d build src/Hannya.java
# Copy assets/*.rgb.gz into build/assets before packaging
jar --create --file HANNYA.jar --main-class Hannya -C build .
```

## Keyboard controls

| Key | Action |
| --- | --- |
| `1` / `2` / `3` | ASCII / Pointillism / Sand |
| `C` | Color / monochrome |
| `Space` | Pause / resume |
| `R` | Replay the story |
| `S` | Save current PNG to `captures/` |
| `E` | Export PNG, MP4 and GIF in the selected style |
| `F11` | Full-screen toggle |
| `Esc` | Exit full-screen |

## Export

FFmpeg must be available on your PATH to create MP4/GIF:

```powershell
java -jar .\HANNYA.jar --all --style ascii --out saida
java -jar .\HANNYA.jar --all --style pontilhismo --out saida
java -jar .\HANNYA.jar --all --style areia --out saida
```

Still PNG rendering requires only Java:

```powershell
java -jar .\HANNYA.jar --preview --seconds 6.3 --style ascii --out preview.png
```

## Recreating the maps (optional)

The original animated concept is archived at `references/hannya_concept.gif`. The preprocessed maps are bundled, so **Python is not needed to run the Java program**. If you want to reprocess the reference, install Pillow, NumPy and OpenCV, then run:

```bash
python tools/gerar_mapas.py
```

Rebuild the JAR afterwards. The project renders the sampled color/shape data exclusively using glyphs or procedural dots/grains, rather than displaying the reference GIF as a layer.

## Structure

```text
HANNYA/
├── src/Hannya.java
├── assets/frame_00.rgb.gz ... frame_11.rgb.gz
├── previews/
├── references/hannya_concept.gif
├── tools/gerar_mapas.py
├── HANNYA.jar
├── ABRIR_SEM_TERMINAL.vbs
├── compilar.ps1
├── EXPORTAR_VIDEO.ps1
├── .gitignore
└── README.md
```

**Technical note:** The compressed `.rgb.gz` maps contain per-character colors sampled from the reference artwork, not images displayed at runtime. Java draws actual glyphs, dots or grains on a flat dark background, with time-based interpolation and small independent particles. This is a stylized, narrative reinterpretation, not a literal depiction of any particular Noh play.

## License and inspiration

Original animation and code created as a personal creative-coding study, inspired by traditional Hannya mask imagery and its emotional expressiveness. 

## Pacing adjustment

To adjust the narrative rhythm, edit `FAST_TIME` and `DURATION` in `src/Hannya.java`, then run `compilar.ps1`. `SCENE_TIME` preserves the original source-frame timing and `FAST_TIME` determines when each scene appears in the shorter animation. The render loop interpolates between the same 12 maps without removing frames.
