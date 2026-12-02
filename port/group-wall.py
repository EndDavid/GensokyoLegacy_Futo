"""Prints the wall grouped by file, with each distinct diagnostic collapsed."""
import collections
import io
import re

lines = io.open('wall.err', encoding='utf-8', errors='replace').read().splitlines()
current_file = None
errors = collections.defaultdict(collections.Counter)

i = 0
while i < len(lines):
    line = lines[i]
    m = re.match(r'^(.*?\.java):(\d+): (error|错误): (.*)$', line)
    if m:
        current_file = m.group(1).replace(chr(92), '/').split('src/main/java/')[-1]
        msg = m.group(4)
        detail = ''
        for j in range(i + 1, min(i + 6, len(lines))):
            stripped = lines[j].strip()
            if stripped.startswith(('symbol:', '符号:')):
                detail = stripped
                break
            if stripped.startswith(('location:', '位置:')):
                break
        errors[current_file][msg + ' | ' + detail] += 1
    i += 1

total = sum(sum(c.values()) for c in errors.values())
print('files: %d   errors: %d\n' % (len(errors), total))
for f, counter in sorted(errors.items(), key=lambda kv: -sum(kv[1].values())):
    print('=== %s  (%d)' % (f, sum(counter.values())))
    for msg, n in counter.most_common():
        print('    x%-2d %s' % (n, msg[:150]))
