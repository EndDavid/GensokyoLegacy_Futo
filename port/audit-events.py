"""Find event types that a handler listens for but nobody ever constructs.

A Forge event that is never `new`ed is never posted, so its handlers silently never run. This
audit lists them so the missing bridges can be added deliberately instead of being discovered as
"this feature does nothing".
"""
import glob
import io
import os
import re

ROOT = 'src/main/java'
SHIM = os.path.join(ROOT, 'net', 'minecraftforge')

sources = {}
for path in glob.glob(os.path.join(ROOT, '**', '*.java'), recursive=True):
    sources[path] = io.open(path, encoding='utf-8', errors='replace').read()

listeners = {}
for path, src in sources.items():
    if '@SubscribeEvent' not in src:
        continue
    for m in re.finditer(r'@SubscribeEvent.*?\bpublic\s+(?:static\s+)?void\s+\w+\(([\w.]+)\s+\w+\)',
                         src, re.S):
        listeners.setdefault(m.group(1), set()).add(os.path.basename(path))

posted = set()
for path, src in sources.items():
    norm = path.replace('\\', '/')
    if norm.startswith(SHIM.replace('\\', '/') + '/'):
        continue  # the shim's own constructors are not posting sites
    for m in re.finditer(r'new\s+([\w.]+)\s*\(', src):
        posted.add(m.group(1).split('.')[-1])
    if '.post(' in src or 'post(new' in src:
        for m in re.finditer(r'post\(\s*new\s+([\w.]+)\s*\(', src):
            posted.add(m.group(1).split('.')[-1])

dead = []
for event, files in sorted(listeners.items()):
    simple = event.split('.')[-1]
    if simple in posted or event in posted:
        continue
    dead.append((event, sorted(files)))

print('listened event types :', len(listeners))
print('never posted         :', len(dead))
for event, files in dead:
    print('   %-56s %s' % (event, ', '.join(files[:3])))
