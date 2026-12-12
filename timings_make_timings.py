# -*- coding: utf-8 -*-
"""Builds ayah timings for a reciter whose recording has no published verse timings.

How it decides (Saif's rule):
  1. cut the surah at its silent pauses (ffmpeg silencedetect)
  2. if the number of speech segments equals the number of ayahs -> exact timings
  3. otherwise distribute proportionally, then check the result against a second,
     independent model (a known-good reciter's relative profile scaled to this duration)
  4. if more than 20% of the ayahs disagree by more than 20% of their length -> REJECT

usage: python3 make_timings.py <surah> [<surah> ...]
"""
import json, os, re, subprocess, sys, urllib.request

CACHE = "/tmp/sobhi"
SERVER = "https://cdn.mp3quran.net/audio/islam-sobhi/r1/"
QURAN = "/downloads/noor/assets/quran.json"
OUT = "/downloads/noor/assets/sobhi_timings.json"
UA = {"User-Agent": "Mozilla/5.0"}


def fetch(url):
    req = urllib.request.Request(url, headers=UA)
    return json.load(urllib.request.urlopen(req, timeout=40))


def duration(path):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration",
                          "-of", "csv=p=0", path], capture_output=True, text=True).stdout.strip()
    return float(out)


def speech_spans(path, th=-30, d=0.25):
    """The stretches where the reciter is actually reciting."""
    out = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", path, "-af",
                          f"silencedetect=noise={th}dB:d={d}", "-f", "null", "-"],
                         capture_output=True, text=True).stderr
    starts = [float(x) for x in re.findall(r"silence_start: ([\d.]+)", out)]
    ends = [float(x) for x in re.findall(r"silence_end: ([\d.]+)", out)]
    total = duration(path)
    sil = list(zip(starts, ends + [total] * (len(starts) - len(ends))))
    spans, cur = [], 0.0
    for s, e in sil:
        if s > cur + 0.15:
            spans.append((cur, s))
        cur = max(cur, e)
    if cur < total - 0.15:
        spans.append((cur, total))
    return spans, total


def reference_profile(surah, count):
    """Relative ayah profile of a known-good reciter (Alafasy) for the same surah."""
    d = fetch(f"https://api.quran.com/api/v4/chapter_recitations/7/{surah}?segments=true")
    ts = d["audio_file"]["timestamps"]
    total = max(t["timestamp_to"] for t in ts)
    return [t["timestamp_from"] / total for t in ts], total


def text_profile(ayahs):
    lens = [max(1, len(a)) for a in ayahs]
    tot = sum(lens)
    starts, acc = [], 0
    for L in lens:
        starts.append(acc / tot)
        acc += L
    return starts


def build(surah, ayahs, spans, total):
    n = len(ayahs)
    if len(spans) == n:
        return [[round(s * 1000), round(e * 1000)] for s, e in spans], "exact"
    ref, _ = reference_profile(surah, n)
    if len(ref) != n:                      # reference disagrees with our own text: refuse
        return None, "no reference"
    marks = [max(0.0, min(1.0, f)) for f in ref]
    out = []
    for i, f in enumerate(marks):
        start = round(f * total * 1000)
        end = round((marks[i + 1] if i + 1 < n else 1.0) * total * 1000)
        out.append([start, end])
    return out, "estimated"


def validate(ayahs, timings, total):
    """Compare the estimate with the text-length model; the gate Saif asked for."""
    starts = text_profile(ayahs)
    n = len(ayahs)
    bad = 0
    for i, (a, b) in enumerate(timings):
        expected_ms = starts[i] * total * 1000.0
        dur_ms = b - a
        dev_ms = abs(a - expected_ms)
        if dur_ms > 0 and dev_ms / dur_ms > 0.20:
            bad += 1
    return bad, n, (bad / n * 100.0)


def main():
    quran = json.load(open(QURAN, encoding="utf-8"))["surahs"]
    os.makedirs(CACHE, exist_ok=True)
    result = {}
    if os.path.exists(OUT):
        result = json.load(open(OUT, encoding="utf-8"))
    report = []
    for surah in [int(x) for x in sys.argv[1:]]:
        path = f"{CACHE}/{surah:03d}.mp3"
        if not os.path.exists(path):
            urllib.request.urlretrieve(SERVER + f"{surah:03d}.mp3", path)
        ayahs = quran[surah - 1]["ayahs"]
        spans, total = speech_spans(path)
        timings, how = build(surah, ayahs, spans, total)
        if timings is None:
            result.pop(str(surah), None)
            report.append(f"surah {surah}: REJECT (no usable segmentation), spans={len(spans)} ayahs={len(ayahs)}")
            continue
        bad, n, pct = validate(ayahs, timings, total)
        ok = pct <= 20.0
        report.append(f"surah {surah}: {how} spans={len(spans)} ayahs={n} "
                      f"duration={total:.0f}s deviations_over_20%={bad} ({pct:.0f}%) -> {'ACCEPT' if ok else 'REJECT'}")
        if ok:
            result[str(surah)] = timings
        else:
            result.pop(str(surah), None)
    json.dump(result, open(OUT, "w", encoding="utf-8"), ensure_ascii=False)
    print("\n".join(report))
    print("surahs with accepted timings:", sorted(int(k) for k in result))


if __name__ == "__main__":
    main()
