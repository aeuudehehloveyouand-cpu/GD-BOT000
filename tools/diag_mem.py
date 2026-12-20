#!/usr/bin/env python3
"""Diagnose why dump_metadata.py finds nothing: can we even read /proc/<pid>/mem?
Usage: python3 diag.py <pid>
"""
import os
import sys


def read_maps(pid):
    regions = []
    with open(f"/proc/{pid}/maps") as f:
        for line in f:
            parts = line.split(None, 5)
            if len(parts) < 5:
                continue
            lo, hi = (int(x, 16) for x in parts[0].split("-"))
            path = parts[5].strip() if len(parts) > 5 else ""
            regions.append((lo, hi, parts[1], path))
    return regions


def main():
    pid = int(sys.argv[1])
    try:
        fd = os.open(f"/proc/{pid}/mem", os.O_RDONLY)
    except OSError as e:
        print("open /proc/pid/mem FAILED:", e)
        return
    print("open /proc/pid/mem OK, fd =", fd)
    regions = read_maps(pid)
    print("maps entries:", len(regions))
    readable = [r for r in regions if r[2].startswith("r")]
    print("readable (perm starts with r):", len(readable))
    ok = 0
    err_counts = {}
    sample_errs = []
    for lo, hi, perms, path in readable:
        n = min(hi - lo, 4096)
        try:
            data = os.pread(fd, n, lo)
            if data:
                ok += 1
        except OSError as e:
            key = e.errno
            err_counts[key] = err_counts.get(key, 0) + 1
            if len(sample_errs) < 5:
                sample_errs.append((hex(lo), hex(hi), perms, path, str(e)))
    print("successful small reads:", ok, "of", len(readable))
    print("error counts (errno: count):", err_counts)
    for s in sample_errs:
        print("  sample fail:", s)
    # also report process identity/status to catch stale-pid issues
    try:
        with open(f"/proc/{pid}/status") as f:
            for line in f:
                if line.startswith(("Name:", "State:", "Uid:", "Gid:")):
                    print(line.strip())
    except OSError as e:
        print("status read failed:", e)
    os.close(fd)


if __name__ == "__main__":
    main()
