"""Lists Fabric API event classes available on the compile classpath."""
import io
import os
import zipfile

WANT = ['EntityTrackingEvents', 'ServerPlayerEvents', 'ServerPlayConnectionEvents', 'ServerTickEvents']
SEP = chr(92)

cp = io.open('build/compile-cp.txt', encoding='utf-8').read().strip()
for jar in cp.split(';'):
    if 'fabric' not in jar.lower():
        continue
    try:
        z = zipfile.ZipFile(jar)
    except Exception:
        continue
    for n in z.namelist():
        if n.endswith('.class') and any(w in n for w in WANT):
            print(n.replace('/', '.'), '<-', os.path.basename(jar))
