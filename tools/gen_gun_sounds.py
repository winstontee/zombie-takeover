#!/usr/bin/env python3
"""Synthesises one short, original sound per gun (numpy -> wav -> Vorbis via ffmpeg) and writes sounds.json.
Nothing is sampled from anywhere. Run from the repo root: python3 tools/gen_gun_sounds.py"""
import json, os, subprocess, tempfile, wave
import numpy as np

RATE = 44100
ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'zombietakeover')
OUT = os.path.join(ROOT, 'sounds', 'gun')
rng = np.random.default_rng(42)


def t(sec):
    return np.arange(int(RATE * sec)) / RATE


def noise(sec):
    return rng.uniform(-1, 1, int(RATE * sec))


def lowpass(x, cutoff):
    a = np.exp(-2 * np.pi * cutoff / RATE)
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc = (1 - a) * v + a * acc
        y[i] = acc
    return y


def highpass(x, cutoff):
    return x - lowpass(x, cutoff)


def env(sec, tau, attack=0.002):
    tt = t(sec)
    e = np.exp(-tt / tau)
    a = int(RATE * attack)
    if a:
        e[:a] *= np.linspace(0, 1, a)
    return e


def sweep(sec, f0, f1, shape='sine'):
    tt = t(sec)
    f = f0 * (f1 / f0) ** (tt / sec)
    ph = 2 * np.pi * np.cumsum(f) / RATE
    s = np.sin(ph)
    if shape == 'square':
        s = np.tanh(4 * s)
    return s


def tone(sec, f):
    return np.sin(2 * np.pi * f * t(sec))


def mix(sec, *parts):
    out = np.zeros(int(RATE * sec))
    for p in parts:
        out[:len(p)] += p[:len(out)]
    return out


def gunshot(sec, crack_tau, thump_hz, thump_tau, tail_tau, bright):
    crack = highpass(noise(sec), 1200 * bright) * env(sec, crack_tau)
    body = lowpass(noise(sec), 2500 * bright) * env(sec, crack_tau * 3)
    thump = tone(sec, thump_hz) * env(sec, thump_tau)
    tail = lowpass(noise(sec), 900) * env(sec, tail_tau, attack=0.01) * 0.35
    return mix(sec, crack * 0.9, body * 0.8, thump * 0.9, tail)


def click(at, f, tau, gain):
    n = int(RATE * at)
    sec = 0.12
    c = (bandpass(noise(sec), f) * 1.5 + tone(sec, f * 0.5) * 0.4) * env(sec, tau, attack=0.0005) * gain
    return np.concatenate([np.zeros(n), c])


def bandpass(x, f):
    return lowpass(highpass(x, f * 0.6), f * 1.6)


SOUNDS = {
    'rifle': lambda: gunshot(0.7, 0.012, 85, 0.09, 0.25, 1.0),
    'minigun': lambda: gunshot(0.18, 0.006, 120, 0.03, 0.05, 1.3),
    'auto_shotgun': lambda: gunshot(0.8, 0.02, 60, 0.14, 0.3, 0.7),
    'plasma_shotgun': lambda: mix(0.8, gunshot(0.8, 0.02, 55, 0.15, 0.3, 0.6) * 0.8,
                                  sweep(0.35, 700, 140, 'square') * env(0.35, 0.12) * 0.5),
    'pulse_smg': lambda: mix(0.14, sweep(0.14, 1900, 520, 'square') * env(0.14, 0.035) * 0.7,
                             highpass(noise(0.14), 3000) * env(0.14, 0.01) * 0.3),
    'laser_gun': lambda: mix(0.45, sweep(0.45, 2600, 260, 'square') * env(0.45, 0.12) * 0.6,
                             sweep(0.45, 5200, 520) * env(0.45, 0.08) * 0.25),
    'railgun': lambda: mix(1.0, gunshot(1.0, 0.008, 70, 0.12, 0.35, 1.4) * 0.8,
                           (tone(1.0, 1240) + 0.6 * tone(1.0, 2480) + 0.3 * tone(1.0, 3720)) * env(1.0, 0.25) * 0.3),
    'flamethrower': lambda: lowpass(noise(0.4), 700) * np.sin(np.pi * t(0.4) / 0.4) ** 0.6 * 1.4
                            + lowpass(noise(0.4), 2500) * env(0.4, 0.05) * 0.2,
    'freeze_ray': lambda: mix(0.6, *[tone(0.6, f) * env(0.6, 0.18 + 0.05 * i) * (0.5 + 0.5 * np.sin(2 * np.pi * 23 * t(0.6))) * 0.25
                                      for i, f in enumerate([2093, 2637, 3136, 4186])],
                              highpass(noise(0.6), 5000) * env(0.6, 0.05) * 0.3),
    'rocket_launcher': lambda: mix(1.0, gunshot(1.0, 0.015, 50, 0.18, 0.2, 0.6) * 0.7,
                                   lowpass(highpass(noise(1.0), 300), 1800) * np.sin(np.pi * np.clip(t(1.0) / 0.9, 0, 1)) * 0.6),
    'tesla_gun': lambda: (lambda sec: mix(sec,
                                          np.tanh(6 * tone(sec, 60)) * env(sec, 0.15) * 0.35,
                                          highpass(noise(sec), 2000) * (rng.uniform(0, 1, int(RATE * sec)) > 0.985) * 3.0 * env(sec, 0.2),
                                          sweep(sec, 3000, 900) * env(sec, 0.06) * 0.3))(0.5),
    'reload': lambda: mix(1.0,
                          click(0.0, 2600, 0.012, 0.7),            # magazine out
                          click(0.45, 1500, 0.02, 1.0),            # magazine in
                          click(0.47, 4200, 0.006, 0.5),
                          click(0.78, 2000, 0.015, 0.8),           # rack
                          click(0.86, 3200, 0.01, 0.8)),
}


def write(name, x):
    x = x / max(1e-9, np.max(np.abs(x))) * 0.9
    fade = int(RATE * 0.01)
    x[-fade:] *= np.linspace(1, 0, fade)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav', delete=False) as tmp:
        with wave.open(tmp.name, 'wb') as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes((x * 32767).astype(np.int16).tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', tmp.name, '-c:a', 'libvorbis', '-q:a', '5', '-ac', '1',
                        os.path.join(OUT, name + '.ogg')], check=True)
        os.unlink(tmp.name)


def main():
    sounds = {}
    for name, make in SOUNDS.items():
        write(name, make())
        sounds['gun.' + name] = {'sounds': [{'name': 'zombietakeover:gun/' + name}], 'subtitle': 'subtitles.zombietakeover.gun.' + name}
    with open(os.path.join(ROOT, 'sounds.json'), 'w') as fh:
        json.dump(sounds, fh, indent=2)
        fh.write('\n')
    print('wrote', len(sounds), 'sounds')


if __name__ == '__main__':
    main()
