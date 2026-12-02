"""Attributes the l2library compile errors to whether the file imports Registrate."""
import collections
import io
import re

lines = io.open('wall.err', encoding='utf-8', errors='replace').read().splitlines()
byfile = collections.Counter()
for line in lines:
    m = re.match(r'^(.*?\.java):(\d+): error', line)
    if m:
        byfile[m.group(1).replace(chr(92), '/')] += 1

l2 = {f: c for f, c in byfile.items() if '/dev/xkmc/l2library/' in f}
print('l2library files with errors: %d (errors: %d)' % (len(l2), sum(l2.values())))

reg = nonreg = 0
for f, c in l2.items():
    try:
        src = io.open(f, encoding='utf-8', errors='replace').read()
    except OSError:
        src = ''
    if 'com.tterrag.registrate' in src:
        reg += c
    else:
        nonreg += c
print('  errors in files importing Registrate: %d' % reg)
print('  errors elsewhere                    : %d' % nonreg)

print('\ntop l2library files by error count:')
for f, c in sorted(l2.items(), key=lambda kv: -kv[1])[:12]:
    print('%5d  %s' % (c, f.split('/dev/xkmc/l2library/')[1]))
