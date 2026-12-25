#!/usr/bin/env python3
"""Calibration numbers from warden-recorder samples.csv (stdlib only)."""
import argparse
import csv
import json
import sys

TICK_MS = 50
SCREEN_OPEN, SCREEN_CLOSE = 64, 128
ACTIONS = {1: "attack", 2: "use", 4: "jump", 8: "sneak", 16: "slot", 32: "drop"}
PCTS = (50, 75, 90, 95, 99)


def percentile(ordered, p):
    """Linear interpolation; ordered must be sorted."""
    if not ordered:
        return None
    k = (len(ordered) - 1) * p / 100
    lo = int(k)
    hi = min(lo + 1, len(ordered) - 1)
    return ordered[lo] + (ordered[hi] - ordered[lo]) * (k - lo)


def stats(values, scale=1):
    ordered = sorted(values)
    out = {"n": len(ordered)}
    for p in PCTS:
        v = percentile(ordered, p)
        out[f"p{p}"] = None if v is None else round(v * scale, 3)
    return out


def load(path):
    """Return recording sessions; a new one starts when tick does not grow."""
    sessions, current, previous, bad = [], [], None, 0
    with open(path, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            try:
                r = (int(row["tick"]), float(row["deltaYaw"]), float(row["deltaPitch"]),
                     int(row["isMoving"]), int(row["isSprinting"]),
                     int(row["screenOpen"]), int(row["actionEvent"]))
            except (KeyError, TypeError, ValueError):
                bad += 1  # e.g. a line cut off by a crash
                continue
            if previous is not None and r[0] <= previous and current:
                sessions.append(current)
                current = []
            current.append(r)
            previous = r[0]
    if current:
        sessions.append(current)
    return sessions, bad


def analyze(sessions):
    rows = [r for s in sessions for r in s]
    free = [r for r in rows if not r[5]]
    walking = [r for r in free if r[3]]

    def share(sample, test):
        return round(sum(map(test, sample)) / len(sample), 4) if sample else None

    screens, after_close, gaps, rests = [], [], [], []
    by_action = {name: 0 for name in ACTIONS.values()}
    for s in sessions:
        opened = closed = last_action = None
        still = 0
        for i, (_, yaw, pitch, _, _, screen, event) in enumerate(s):
            if event & SCREEN_OPEN:
                opened = i
                closed = None
            if event & SCREEN_CLOSE:
                if opened is not None:
                    screens.append(i - opened)
                opened, closed = None, i
            acted = 0
            for bit, name in ACTIONS.items():
                if event & bit:
                    by_action[name] += 1
                    acted |= bit
            if acted:
                if last_action is not None:
                    gaps.append(i - last_action)
                last_action = i
            # first sign of input after a screen closes
            if closed is not None and i > closed and (acted or yaw or pitch):
                after_close.append(i - closed)
                closed = None
            # rests: runs of ticks without camera movement, outside screens
            if screen or yaw or pitch:
                if still and not screen:
                    rests.append(still)
                still = 0
            else:
                still += 1

    return {
        "samples": len(rows),
        "sessions": len(sessions),
        "camera": {
            "yaw_deg_per_tick": stats([abs(r[1]) for r in free if r[1]]),
            "pitch_deg_per_tick": stats([abs(r[2]) for r in free if r[2]]),
            "yaw_deg_per_tick_sprinting": stats([abs(r[1]) for r in free if r[1] and r[4]]),
            "walk_zero_yaw_share": share(walking, lambda r: r[1] == 0),
            "walk_zero_pitch_share": share(walking, lambda r: r[2] == 0),
            "walk_deadzone_share": share(walking, lambda r: r[1] == 0 and r[2] == 0),
        },
        "delays_ms": {
            "screen_open_duration": stats(screens, TICK_MS),
            "first_input_after_screen_close": stats(after_close, TICK_MS),
            "between_actions": stats(gaps, TICK_MS),
            "camera_rest": stats(rests, TICK_MS),
        },
        "action_counts": by_action,
    }


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("csv", nargs="?", default="samples.csv")
    ap.add_argument("--json", help="also save the result to this file")
    args = ap.parse_args()
    try:
        sessions, bad = load(args.csv)
    except OSError as e:
        sys.exit(f"Cannot read {args.csv}: {e}")
    if not sessions:
        sys.exit("No valid rows.")
    result = analyze(sessions)
    text = json.dumps(result, indent=2)
    print(text)
    if bad:
        print(f"Skipped bad lines: {bad}", file=sys.stderr)
    if args.json:
        with open(args.json, "w", encoding="utf-8") as f:
            f.write(text + "\n")


if __name__ == "__main__":
    main()
