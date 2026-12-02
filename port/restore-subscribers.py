"""Restore `@Mod.EventBusSubscriber` on handler classes whose annotation was dropped in the port.

Forge discovered handlers by scanning for that annotation; without it the class' @SubscribeEvent
methods never run, which reads as "the item has no logic". The annotation is copied from the
upstream source (same modid / dist / bus) and written fully qualified so no import is needed.
"""
import glob
import io
import os
import re

UPSTREAM = '../_src201/GensokyoLegacy-backport/src/main/java'
PORT = 'src/main/java'

annotation_re = re.compile(
    r'@(?:\w+\.)*EventBusSubscriber\s*\(([^)]*)\)', re.S)


def upstream_annotation(path):
    rel = os.path.relpath(path, PORT)
    up = os.path.join(UPSTREAM, rel)
    if not os.path.exists(up):
        return None
    src = io.open(up, encoding='utf-8', errors='replace').read()
    m = annotation_re.search(src)
    return m.group(1).strip() if m else None


fixed, skipped = [], []
for path in glob.glob(os.path.join(PORT, 'dev/xkmc/**/*.java'), recursive=True):
    src = io.open(path, encoding='utf-8', errors='replace').read()
    if '@SubscribeEvent' not in src:
        continue
    if 'EventBusSubscriber' in src:
        continue
    args = upstream_annotation(path)
    if args is None:
        skipped.append((path, 'no upstream annotation'))
        continue
    cls = re.search(r'^(public\s+(?:final\s+|abstract\s+)?(?:class|interface|enum)\s+\w+)',
                    src, re.M)
    if not cls:
        skipped.append((path, 'class declaration not found'))
        continue
    src = src[:cls.start(1)] + \
        '@net.minecraftforge.fml.common.Mod.EventBusSubscriber(%s)\n' % args + \
        src[cls.start(1):]
    io.open(path, 'w', encoding='utf-8', newline='\n').write(src)
    fixed.append(os.path.relpath(path, PORT))

print('restored:', len(fixed))
for f in fixed:
    print('  ', f)
print('skipped:', len(skipped))
for f, why in skipped:
    print('  ', os.path.relpath(f, PORT), '->', why)
