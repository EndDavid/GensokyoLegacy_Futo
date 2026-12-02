"""Splits the current wall by owner package (own code / registrate / l2library / l2serial)."""
import collections
import io
import re

lines = io.open('wall.err', encoding='utf-8', errors='replace').read().splitlines()

total = 0
for line in reversed(lines):
    m = re.match(r'^(\d+) error', line.strip())
    if m:
        total = int(m.group(1))
        break

buckets = collections.Counter()
files = collections.Counter()
for line in lines:
    m = re.match(r'^(.*?\.java):(\d+): error', line)
    if not m:
        continue
    path = m.group(1).replace(chr(92), '/')
    files[path] += 1

for path, count in files.items():
    if '/com/tterrag/registrate/' in path:
        key = 'registrate'
    elif '/dev/xkmc/l2library/' in path:
        key = 'l2library'
    elif '/dev/xkmc/l2serial/' in path:
        key = 'l2serial'
    elif '/net/minecraftforge/' in path:
        key = 'forge shim'
    elif '/dev/xkmc/gensokyolegacy/' in path:
        key = 'mod'
    else:
        key = 'other'
    buckets[key] += count

print('total error lines: %d   (javac summary: %d)' % (sum(files.values()), total))
for k, v in buckets.most_common():
    print('%6d  %s' % (v, k))

print('\ntop 12 files:')
for path, count in files.most_common(12):
    print('%5d  %s' % (count, path.split('src/main/java/')[-1]))
