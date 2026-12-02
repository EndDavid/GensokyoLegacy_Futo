#!/usr/bin/env bash
# Scans the whole source tree with a standalone javac and aggregates the error wall.
#
# Why not `gradlew compileJava`: the Gradle daemon OOMs when it has to relay
# thousands of diagnostics, and PowerShell's error-record formatting wraps lines
# (which corrupted every earlier regex pass). So the classpath comes from a Gradle
# task and javac is invoked directly, with English diagnostics forced through
# JAVA_TOOL_OPTIONS so the output is locale-independent and UTF-8 safe.
#
# Usage:  bash port/scan-wall.sh [project-dir]

set -uo pipefail

PROJ="${1:-$(cd "$(dirname "$0")/.." && pwd)}"
cd "$PROJ" || exit 1

JAVAC="/c/Program Files/Java/jdk-17/bin/javac.exe"
[ -x "$JAVAC" ] || { echo "javac not found at $JAVAC"; exit 1; }

echo "[1/4] dumping compile classpath"
cmd //c "gradlew.bat dumpCompileClasspath --console=plain" > dump.log 2>&1 || {
	echo "dumpCompileClasspath failed; see dump.log"; tail -20 dump.log; exit 1; }

echo "[2/4] building javac argfile"
python - <<'PY'
import io, os
cp = io.open('build/compile-cp.txt', encoding='utf-8').read().strip().replace('\\', '/')
srcs = [l.strip() for l in io.open('build/java-sources.txt', encoding='utf-8') if l.strip()]
head = ['-J-Xmx3g', '-Xmaxerrs', '100000', '-nowarn', '-proc:none', '--release', '17',
        '-encoding', 'UTF-8', '-d', 'build/javac-out', '-cp', '"%s"' % cp]
body = ['"%s"' % s.replace('\\', '/') for s in srcs]
io.open('build/javac-args.txt', 'w', encoding='utf-8', newline='\n').write('\n'.join(head + body))
print('  sources: %d' % len(srcs))
PY

echo "[3/4] javac"
rm -rf build/javac-out && mkdir -p build/javac-out
JAVA_TOOL_OPTIONS='-Duser.language=en -Duser.country=US -Dfile.encoding=UTF-8' \
	"$JAVAC" '@build/javac-args.txt' > wall.log 2> wall.err
echo "  javac exit=$?"

echo "[4/4] aggregating"
python - <<'PY'
import io, re, collections

lines = io.open('wall.err', encoding='utf-8', errors='replace').read().splitlines()

total = 0
for l in reversed(lines):
    m = re.match(r'^(\d+) error', l.strip())
    if m:
        total = int(m.group(1)); break

pkg = collections.Counter()
sym = collections.Counter()
dirc = collections.Counter()

for l in lines:
    m = re.search(r'error: package ([\w.]+) does not exist', l)
    if m:
        pkg[m.group(1)] += 1; continue
    m = re.search(r'symbol:\s+(class|interface|method|variable|enum)\s+([\w.]+)', l)
    if m:
        sym[m.group(1) + ' ' + m.group(2)] += 1; continue
    m = re.search(r'src[\\/]main[\\/]java[\\/]dev[\\/]xkmc[\\/]gensokyolegacy[\\/]([\w\\/]+)[\\/]\w+\.java:\d+: error', l)
    if m:
        dirc[m.group(1).replace('\\', '/')] += 1

OWNERS = [
    ('L2: l2serial',        r'^dev\.xkmc\.l2serial'),
    ('L2: l2library',       r'^dev\.xkmc\.l2library'),
    ('L2: l2modularblock',  r'^dev\.xkmc\.l2modularblock'),
    ('L2: l2itemselector',  r'^dev\.xkmc\.l2itemselector'),
    ('L2: other sublibs',   r'^dev\.xkmc\.l2(tabs|screentracker|damagetracker)'),
    ('danmaku_api',         r'^dev\.xkmc\.danmakuapi'),
    ('fast_projectile_api', r'^dev\.xkmc\.fastprojectileapi'),
    ('Registrate',          r'^com\.tterrag\.registrate'),
    ('Forge shim',          r'^net\.minecraftforge'),
    ('JEI',                 r'^mezz\.jei'),
    ('GeckoLib',            r'^software\.bernie'),
    ('Curios',              r'^top\.theillusivec4'),
    ('TerraBlender',        r'^terrablender'),
    ('own (datagen/entry)', r'^dev\.xkmc\.gensokyolegacy'),
]
buckets = collections.Counter()
for name, n in pkg.items():
    for label, pat in OWNERS:
        if re.match(pat, name):
            buckets[label] += n; break
    else:
        buckets['other (needs 2nd pass)'] += n

print('')
print('total errors      : %d' % total)
print('missing packages  : %d' % len(pkg))
print('missing symbols   : %d' % len(sym))
print('')
print('=== errors by owner (package-not-found only: %d)' % sum(pkg.values()))
for k, v in buckets.most_common():
    print('%6d  %s' % (v, k))
print('')
print('=== top 25 missing packages')
for k, v in pkg.most_common(25):
    print('%6d  %s' % (v, k))
print('')
print('=== top 20 missing symbols')
for k, v in sym.most_common(20):
    print('%6d  %s' % (v, k))
print('')
print('=== top 15 directories by error count')
for k, v in dirc.most_common(15):
    print('%6d  %s' % (v, k))
PY

echo "[5/5] mixin targets"
python "$(dirname "$0")/check-mixins.py" 2>/dev/null | tail -1
