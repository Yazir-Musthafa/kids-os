#!/usr/bin/env python3
"""Generate original, friendly CC0-equivalent chime audio files for Kids OS."""

import math
from pathlib import Path
import struct
import wave

SAMPLE_RATE = 44100


def synth_notes(notes_hz_sec, amplitude=0.35):
    samples = []
    for freq, dur in notes_hz_sec:
        n = int(SAMPLE_RATE * dur)
        for i in range(n):
            t = i / SAMPLE_RATE
            env = min(1.0, i / 400.0) * math.exp(-4.5 * t / dur)
            val = amplitude * env * (
                0.75 * math.sin(2.0 * math.pi * freq * t)
                + 0.25 * math.sin(4.0 * math.pi * freq * t)
            )
            samples.append(int(max(-32767, min(32767, val * 32767))))
    return samples


def write_wav(path: Path, samples):
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(struct.pack("<" + "h" * len(samples), *samples))


def main() -> None:
    audio_dir = Path("/Users/yazir/Desktop/SRP2/kids-os/aosp-overlay/device/kids/kidsos_x86_64/media/audio")
    # Playful marimba-like C-major chime
    notif = synth_notes([(523.25, 0.16), (659.25, 0.16), (783.99, 0.28)])
    ring = synth_notes([(523.25, 0.2), (659.25, 0.2), (783.99, 0.2), (1046.50, 0.4)] * 2)
    alarm = synth_notes([(587.33, 0.22), (739.99, 0.22), (880.00, 0.35)] * 2)

    write_wav(audio_dir / "notifications" / "KidsOS_Chime.wav", notif)
    write_wav(audio_dir / "ringtones" / "KidsOS_Sunny.wav", ring)
    write_wav(audio_dir / "alarms" / "KidsOS_Morning.wav", alarm)
    print(f"Generated friendly Kids OS audio chimes in {audio_dir}")


if __name__ == "__main__":
    main()
