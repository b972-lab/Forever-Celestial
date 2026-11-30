"""Generate the original preview score and temporary synthetic voice with FFmpeg."""
from array import array
from math import exp, pi, sin, tanh
from pathlib import Path
from random import Random
import subprocess
import wave

root = Path(__file__).resolve().parents[1] / "src/main/resources/assets/forever_celestial/sounds"
root.mkdir(parents=True, exist_ok=True)
rate = 22050
rng = Random(130)
def smooth(x):
    x = max(0, min(1, x))
    return x * x * (3 - 2 * x)


def hz(note):
    return 440 * 2 ** ((note - 69) / 12)


# D minor, B-flat major, G minor, A major. Resolve to D after the breakdown.
chords = tuple(tuple(map(hz, midi)) for midi in (
    (38, 50, 57, 65), (34, 46, 53, 62), (43, 55, 62, 70), (45, 57, 64, 73)
))
hits = (10, 12, 16, 20, 24, 28, 32)
samples = array('h')
noise_memory = 0.0
for index in range(rate * 38):
    time = index / rate
    beat = int(time * 2)
    phase = time % .5
    opening = smooth(time / 1.2)
    ending = smooth((38 - time) / 2.1)
    chord = chords[beat // 8 % 4] if time < 32 else chords[0]
    chord_before = chords[(beat // 8 - 1) % 4] if time < 32 else chords[0]
    chord_mix = smooth((time % 4) / .22)
    pad = 0
    for i in range(1, 4):
        part = chord[i] * time
        old_part = chord_before[i] * time
        tuned = sin(2 * pi * part) + .26 * sin(4 * pi * part + i)
        before = sin(2 * pi * old_part) + .26 * sin(4 * pi * old_part + i)
        pad += (before * (1 - chord_mix) + tuned * chord_mix) * (.8 + .2 * sin(time * 4 + i))
    noise = rng.uniform(-1, 1)
    high = noise - noise_memory
    noise_memory += .09 * high
    sub = sin(2 * pi * chord[0] * time)
    kick = sin(2 * pi * (43 * phase + 4.1 * (1 - exp(-27 * phase)))) * exp(-15 * phase)
    offbeat = exp(-53 * ((time + .25) % .5))
    bass_phase = time % .25
    bass = sin(4 * pi * chord[0] * time + 1.1 * sin(10 * pi * chord[0] * time)) * exp(-7 * bass_phase)
    swell = smooth((time - 5.8) / 3.6) * (1 - smooth((time - 9.55) / .20))
    buildup = (high * .085 + sin(2 * pi * (110 * time + max(0, time - 6) ** 2 * 29)) * .06) * swell
    breakdown = 1 - smooth((time - 30.3) / 1.25)
    percussion = (kick * .55 + high * offbeat * .094 + bass * .22) * breakdown
    rhythm = smooth((time - 4.4) / 3.05) * .39 if time < 10 else 1
    rest = 1 - smooth((time - 9.56) / .17) if time < 10 else 1
    if 31.35 < time < 32:
        rest *= 1 - smooth((time - 31.35) / .26)
    impact = 0
    for hit in hits:
        age = time - hit
        if 0 <= age < .83:
            impact += exp(-6 * age) * (sin(2 * pi * (36 * age + 3 * (1 - exp(-14 * age)))) * .39
                                       + .20 * high * exp(-9 * age))
    # Give the four-word lines space in the mix. The score remains a single stream.
    dialogue = .56 if 1.98 < time < 3.56 or 33.96 < time < 35.66 else 1
    chime_age = time % 2
    chime = sin(2 * pi * chord[3] * 2 * time + .36 * sin(2 * pi * chord[3] * 3 * time)) * exp(-4 * chime_age)
    score = (.113 * pad + .195 * sub + .067 * chime + rhythm * percussion + buildup) * rest + impact
    samples.append(int(tanh(opening * ending * dialogue * score) * 31000))

with wave.open(str(root / "score.wav"), "wb") as handle:
    handle.setparams((1, 2, rate, 0, "NONE", "not compressed"))
    handle.writeframes(samples.tobytes())
subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(root / "score.wav"),
                "-c:a", "libvorbis", "-q:a", "5", str(root / "score.ogg")], check=True)
(root / "score.wav").unlink()
for word in ("you", "dare", "look", "up", "then", "watch", "me", "fall"):
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i",
                    f"flite=text={word}:voice=kal16", "-af",
                    "asetrate=14500,aresample=22050,acompressor,aecho=0.8:0.7:30:0.23,afade=t=out:st=0.31:d=0.11",
                    "-t", "0.43", "-c:a", "libvorbis", str(root / f"{word}.ogg")], check=True)
