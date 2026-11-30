# Forever Celestial

Version `0.4.0-cinematic-cut` is an original 38-second boss encounter for Minecraft Java 1.21.1, NeoForge 21.1.267 and Java 21. The procedural rig is rendered directly by Minecraft and has no GeckoLib or shader-pack dependency.

The combat preview gives each attack a different tell and recovery pose. The sweep twists through a wide crescent. The slam lifts the boss as sparks spiral upward, then sends a low shockwave across the floor. The dash travels the length of its marked lane with a trailing wake. A timed shield parry interrupts the dash and creates a longer opening to counterattack.

The cinematic cut adds a low approach, a visor close-up, a blade-summoning insert, a wing reveal, and a rising finale that fades to black. The opening blends back to the player's normal camera before the first hit. The original score is arranged around short silences at the wing reveal and finale, with attack impacts kept on the score grid. Cinematic dialogue uses Cinzel under the SIL Open Font License, included beside the font.

## Install and play

1. Install NeoForge 21.1.267 for Minecraft 1.21.1. Replace any older Forever Celestial JAR in `mods/` with the preview JAR on the client and on the dedicated server, if used.
2. Launch with Java 21. For multiplayer, every participant needs the same mod.
3. Equip a shield and a melee weapon in Survival and run `/celestial start` as an operator in a disposable test world. The command transports participants to a separate sanctuary dimension and returns them when the sequence concludes.
4. Press **F8** to skip the local camera override and regain the normal HUD. The encounter clock continues for all participants.

Read the gold floor markings. Back out of the sweep, sidestep the parallel lunge lines, and jump as the advancing shockwave reaches you. To parry, face the attacker and begin raising a shield just before the blade reaches you. The shield must have entered Minecraft's blocking state, and the use duration must be at most 13 ticks. Hit the boss during its recovery. Health scales with the initial participant count.

## Operator commands

Commands require permission level 2.

| Command | Behavior |
| --- | --- |
| `/celestial start [players]` | Start for yourself or one to three named or selected online players. |
| `/celestial stop` | Cancel, remove the boss, and restore participant locations. |
| `/celestial reset` | Stop the session. The generated sanctuary remains ready for reuse. |
| `/celestial replay` | Stop the current session and start again for the operator. |
| `/celestial debug` | Toggle the client clock display and print current server cue status. |
| `/celestial timeline [seconds]` | Inspect or seek to a new position. Earlier destructive cues are skipped. |
| `/celestial test <cue>` | Seek to the first matching form or attack anticipation cue. Examples include `wings`, `eclipse`, `sweep`, `lunge`, and `ring`. |

## Configuration

On each client, create `config/forever_celestial-client.properties` and restart.

```properties
camera=true
shake=0.65
effects=0.8
reducedFlashing=true
post=true
typography=true
music=0.75
dialogue=0.85
```

Set `post=false` to bypass the fullscreen post-processing passes. Set `camera=false` to keep normal camera control, and `shake=0` to remove encounter camera shake. The default reduced-flashing setting disables inversion, glitch displacement and fast glyph duplicates. Volumes and intensities range from 0 to 1. Layered vanilla impact cues are controlled by Minecraft master volume.

To edit the encounter, copy the bundled `assets/forever_celestial/timeline.json` to `config/forever_celestial-timeline.json` on the server. It is read when starting a new session. The file contains a duration in seconds and an ordered array of `time`, `type`, and `value` cue objects. Supported types are `word`, `form`, `warn` and `hit`. Forms are `weapon`, `wings` and `eclipse`. Attack values are `sweep`, `ring` and `lunge`. Pair each hit with the corresponding warn cue 1.5 seconds earlier. Camera segments and the palette transitions use fixed timestamps in this preview.

Audio is replaceable via a client resource pack for Minecraft 1.21.1 (pack format 34). Put mono Ogg Vorbis files at `assets/forever_celestial/sounds/score.ogg` and the matching lowercase word names. Register new dialogue keys in `assets/forever_celestial/sounds.json`. When privately testing a locally supplied score, update both the track and the server cue timestamps. The bundled score is original. The temporary voice uses FFmpeg's Flite filter. No reference music or recordings are packaged.

## Source assets and build

- `CelestialRenderer.java` contains the editable mesh geometry, material assignments and hierarchical motion curves. The source is procedural Java geometry.
- `assets/forever_celestial/textures/entity/armor.png` holds its four material strips. Regenerate it with `tools/generate_armor.py` and Pillow.
- `Sanctuary.java` contains the editable arena build recipe. `data/forever_celestial/dimension/sanctuary.json` registers the isolated world.
- `tools/generate_audio.py` regenerates the score and temporary voice with Python and FFmpeg.
- `CUES.md` describes the original provisional cue sheet.
- `TESTS.md` records verification and the remaining test gaps.

From a Java 21 JDK, run `./gradlew build` or `gradlew.bat build`. The JAR is in `build/libs/`. For development use `runClient` or `runServer`.

## Current limits

- The reference video was absent. Its frame analysis and reference-accurate timing remain open.
- The authored rig covers this slice's hover, reveal, weapon, wing, attack and final poses. It has no standalone Blockbench model or full animation library.
- The server schedules cues from monotonic time and resolves hit tests on server ticks. Clients start audio when the start packet arrives and timestamp received presentation events locally. Startup latency and audio device latency remain, and a seek skips score playback until replay.
- Participants cannot join an active sequence. Disconnecting participants are restored on rejoin, and dead participants leave the encounter. Vanilla death rules apply.
- The frame effect is luminance-based and the boss uses deliberately dark lighting during the silhouette. It has no per-object mask. The preview has no persistent afterimages or animated block structures.
- Forever World's specific mod list, shader-loader interoperability, and production deployment have not been validated.
