#!/usr/bin/env python3
"""Dump global-metadata.dat from the memory of a running Unity IL2CPP game (needs root).

Usage (as root, game already running):  python3 dump_metadata.py [pid] [out_dir]
Without a pid it waits for com.axlebolt.standoff2 and rescans every few seconds.
Writes: global-metadata.dat (only if a plausible metadata header was found),
        maps.txt (memory map of the process), report.txt (what was found).
"""
import os
import struct
import sys
import time

PKG = "com.axlebolt.standoff2"
MAGIC = b"\xaf\x1b\xb1\xfa"
CHUNK = 16 * 1024 * 1024
SKIP_PREFIXES = ("/dev/", "/system/", "/vendor/", "/apex/", "/product/", "/odm/")


def find_pid(pkg):
    for name in os.listdir("/proc"):
        if not name.isdigit():
            continue
        try:
            with open(f"/proc/{name}/cmdline", "rb") as f:
                cmd = f.read().split(b"\0")[0].decode("utf-8", "ignore")
        except OSError:
            continue
        if cmd == pkg:
            return int(name)
    return None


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


def plausible_total(buf):
    """Header: sanity, version, then (offset,size) int32 pairs. Returns (version, total) or None."""
    if len(buf) < 8 + 4 * 60:
        return None
    version = struct.unpack_from("<i", buf, 4)[0]
    if not 24 <= version <= 40:
        return None
    vals = struct.unpack_from("<60i", buf, 8)
    total = 0
    good = 0
    for i in range(0, 60, 2):
        off, size = vals[i], vals[i + 1]
        if 0 < off < 0x20000000 and 0 <= size < 0x20000000 and off % 4 == 0:
            good += 1
            total = max(total, off + size)
    if good < 20 or not 0x100000 <= total <= 0x20000000:
        return None
    return version, total


def scan(pid, mem_fd):
    found = []
    for lo, hi, perms, path in read_maps(pid):
        if not perms.startswith("r") or path.startswith(SKIP_PREFIXES) or path == "[vvar]":
            continue
        pos = lo
        while pos < hi:
            n = min(CHUNK + 4, hi - pos)
            try:
                data = os.pread(mem_fd, n, pos)
            except OSError:
                break
            if not data:
                break
            start = 0
            while True:
                i = data.find(MAGIC, start)
                if i < 0:
                    break
                addr = pos + i
                try:
                    head = os.pread(mem_fd, 8 + 4 * 60, addr)
                except OSError:
                    head = b""
                res = plausible_total(head)
                if res:
                    found.append((addr, res[0], res[1], path))
                start = i + 1
            pos += CHUNK
    return found


def main():
    pid = int(sys.argv[1]) if len(sys.argv) > 1 else None
    out = sys.argv[2] if len(sys.argv) > 2 else "/sdcard/Download/s2"
    os.makedirs(out, exist_ok=True)
    deadline = time.time() + 300
    report = []
    while time.time() < deadline:
        p = pid or find_pid(PKG)
        if not p:
            print("waiting for game process...")
            time.sleep(3)
            continue
        try:
            fd = os.open(f"/proc/{p}/mem", os.O_RDONLY)
        except OSError as e:
            print("cannot open process memory (root?):", e)
            return 2
        try:
            with open(os.path.join(out, "maps.txt"), "w") as f:
                f.write(open(f"/proc/{p}/maps").read())
            hits = scan(p, fd)
            report.append(f"pid={p} hits={len(hits)}")
            for addr, ver, total, path in hits:
                report.append(f"  addr=0x{addr:x} version={ver} size={total} region={path or 'anon'}")
            if hits:
                addr, ver, total, _ = max(hits, key=lambda h: h[2])
                blob = os.pread(fd, total, addr)
                if len(blob) == total:
                    with open(os.path.join(out, "global-metadata.dat"), "wb") as f:
                        f.write(blob)
                    report.append(f"saved global-metadata.dat ({total} bytes, version {ver})")
                    print(report[-1])
                    break
                report.append(f"short read: {len(blob)} of {total}")
        finally:
            os.close(fd)
        print("not found yet, retrying (stay in the game menu)...")
        time.sleep(5)
    else:
        report.append("timeout: metadata not found in memory")
        print(report[-1])
    with open(os.path.join(out, "report.txt"), "w") as f:
        f.write("\n".join(report) + "\n")
    print("\n".join(report))


if __name__ == "__main__":
    sys.exit(main() or 0)
