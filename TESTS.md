# Preview test report

## 0.4.0 cinematic cut

Loaded the preview JAR in an integrated Minecraft Java 1.21.1 instance with NeoForge 21.1.267. The full encounter restored the exact entry coordinates and reported an idle timeline. The capture includes the visor shot, blade assembly, camera handoff, combat, and the final fade with actual OpenAL game audio. The decoded score dips below −58 dBFS in the first break and −71 dBFS in the second. After the run the font license path was lowercased, and the original voice containers were restored after matching their decoded PCM hashes. Dedicated multiplayer was not rerun for this preview.

## 0.3.0 combat preview

The packaged build completed the encounter in integrated Minecraft on NeoForge 21.1.267 and restored the exact entry coordinates. The game rendered the sweep, the suspended slam and its wave, and the dash wake. With natural regeneration disabled, the dash dealt 7 damage to a player in its marked lane. A lateral dodge kept the player's health at 20. Timed shield raises stopped the boss partway down the lane in two attempts. Dedicated multiplayer remains unverified for this build.

## 0.2.0 cinematic preview

The packaged JAR was loaded in Minecraft Java 1.21.1 with NeoForge 21.1.267 and Java 21. An existing 0.1 sanctuary received the new architecture on encounter start. A complete single-player run showed the opening close-up, crimson wing reveal, attack telegraphs and effects, and closing ascent. The timeline reported idle after the finale. The capture includes actual game audio from OpenAL. The pass was tested with the default reduced-flashing setting and Mesa software rendering. Dedicated multiplayer was tested on 0.1; this pass did not repeat that test.

## 0.1.0 cinematic preview

Test date November 30, 2026. Minecraft Java 1.21.1, NeoForge 21.1.267, Java 21.0.13, Linux and Mesa llvmpipe. Development launch infrastructure was used. The integrated client and final dedicated server both loaded the built mod from their `mods/` directories.

| Test | Observation |
| --- | --- |
| Gradle build and JAR integrity | Build completed and every ZIP entry passed decompression. |
| Integrated single-player | Ran the 38-second sequence through its closing shot. The player's position before and after was `[5.5, -60.0, -1.5]`. The timeline command reported no active encounter afterward. |
| Dedicated server | Two NeoForge clients connected to a local offline test instance. The two-player boss maximum was 40 health. F8 restored the second client's normal view independently. A later dedicated startup loaded the packaged mod with the cleanup revisions and accepted its timeline command. |
| Rendering | In-game captures show the procedural boss, word reveals, crimson scene grade, attack outlines and expanding shockwave, and the monochrome closing shot. The first run identified an off-center camera. The revised capture shows the boss centered. |
| Audio | OpenAL rendered actual game output to a WAV file for the single-player recording. Score windows at 7, 13, 21, and 29 seconds had the same measured capture offset, 3.827 seconds. That offset includes arena loading and capture lead-in. It is a check of soundtrack continuity in this capture. It does not measure end-to-end cue or network latency. |
| Shield parry and sidestep | A timed raise against the sweep produced the gold parry cue. A lateral move out of the lunge lane avoided its hit. |
| Death and respawn | An operator-triggered death during the final shot cleared the cinematic. After respawn the player returned to `[5.5, -60.0, -1.5]` and the timeline was idle. |
| Operator flow | Start, replay, cue seek, cancellation and idle timeline status were exercised in-game. |

The two-client capture predates the arena streaming lead-in and the change that detaches dead participants from presentation. This capture includes offline chat-authentication toasts. A final metadata edit changed the mod description after the gameplay capture. The packaged Java classes and gameplay assets match those in the revised single-player run.

The original edit was unavailable. The cue sheet is an authored substitute for development. Authenticated internet play, the Forever World modpack, three concurrent clients, shader-loader compatibility, and high-latency timing remain unverified.
