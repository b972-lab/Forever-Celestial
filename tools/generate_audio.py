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
samples = array('h')
for index in range(rate * 38):
    time = index / rate
    beat = int(time * 2)
    phase = time % .5
    chord = [46.25, 43.65, 51.91, 38.89][beat // 8 % 4]
    envelope = min(1, time * .45, (38 - time) * 1.6)
    drone = sum(sin(2 * pi * chord * harmonic * time) / harmonic for harmonic in (1, 2, 3, 5))
    noise = rng.uniform(-1, 1)
    scene = .32 if time < 6 or time > 32 else .65 if time < 12 else 1
    kick = sin(2 * pi * (41 * phase + 4 * (1 - exp(-24 * phase)))) * exp(-13 * phase)
    rattle = noise * exp(-68 * (time % .25))
    pulse = sin(2 * pi * chord * 4 * time + sin(2 * pi * chord * time)) * exp(-9 * (time % .25))
    hit = sum(exp(-12 * (time - at)) for at in (12, 16, 20, 24, 28) if 0 <= time - at <= .4)
    signal = envelope * (.19 * drone + scene * (.61 * kick + .17 * rattle + .13 * pulse + .24 * hit * noise))
    samples.append(int(tanh(signal) * 26000))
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
