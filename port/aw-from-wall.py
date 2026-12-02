"""Turns "X has private access in Y" diagnostics into access-widener entries.

Forge widened a large number of vanilla members with its access transformer. The port has to do
the same thing with an access widener, and doing it by hand for every member is both slow and
error prone. This script reads the last scan (wall.err), collects the (class, member) pairs javac
complained about, asks javap for the real descriptors, and prints widener lines.

Usage:
    python port/aw-from-wall.py            # print the lines it proposes
    python port/aw-from-wall.py --append   # append the new ones to the widener file
"""
import io
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WALL = os.path.join(ROOT, 'wall.err')
AW = os.path.join(ROOT, 'src', 'main', 'resources', 'gensokyolegacy.accesswidener')
MCJAR = io.open(os.path.join(ROOT, 'port', 'mcjar.txt'), encoding='utf-8').read().strip()
JAVAP = r'C:\Program Files\Java\jdk-17\bin\javap.exe'

# "advancement has private access in ShapedRecipeBuilder"
# "item is not public in LootItem; cannot be accessed from outside package"
# "functions has protected access in LootPoolSingletonContainer"
PATTERNS = [
    re.compile(r'error:\s+(\w+)(?:\([^)]*\))? has (?:private|protected) access in ([\w.$]+)'),
    re.compile(r'error:\s+(\w+) is not public in ([\w.$]+);'),
]

PRIMITIVES = {'int': 'I', 'float': 'F', 'double': 'D', 'long': 'J', 'boolean': 'Z',
              'byte': 'B', 'short': 'S', 'char': 'C', 'void': 'V'}


_INDEX = {}


def simple_name_index():
    """javac names the owner class by its simple name, so map simple -> FQN from the jar."""
    global _INDEX
    if _INDEX:
        return _INDEX
    import zipfile
    with zipfile.ZipFile(MCJAR) as z:
        for n in z.namelist():
            if not n.endswith('.class') or '$' in n:
                continue
            fqn = n[:-6].replace('/', '.')
            _INDEX.setdefault(fqn.rsplit('.', 1)[-1], []).append(fqn)
    return _INDEX


def resolve(cls):
    return cls if '.' in cls else (simple_name_index().get(cls) or [cls])[0]


def javap(cls):
    cls = resolve(cls)
    out = subprocess.run([JAVAP, '-classpath', MCJAR, '-p', cls],
                         capture_output=True, text=True, errors='replace').stdout
    return out.splitlines()


def descriptor(type_name):
    """Turns a javap type name into a JVM descriptor (generics stripped: descriptors never carry them)."""
    type_name = type_name.strip()
    type_name = type_name.replace('<init>', 'PLACEHOLDER_INIT').replace('<clinit>', 'PLACEHOLDER_CLINIT')
    type_name = re.sub(r'<[^<>]*(?:<[^<>]*>[^<>]*)*>', '', type_name)
    type_name = type_name.replace('PLACEHOLDER_INIT', '<init>').replace('PLACEHOLDER_CLINIT', '<clinit>')
    dims = 0
    while type_name.endswith('[]'):
        dims += 1
        type_name = type_name[:-2]
    if type_name in PRIMITIVES:
        base = PRIMITIVES[type_name]
    else:
        base = 'L' + type_name.replace('.', '/') + ';'
    return '[' * dims + base


def find_member(cls, member):
    """Returns (kind, name, descriptor, owner) for the first matching field or method."""
    for line in javap(cls):
        line = line.strip()
        if not line.endswith(';') or '(' not in line and ' ' not in line:
            continue
        # fields: "private final net.minecraft.world.item.Item item;"
        if '(' not in line:
            m = re.match(r'^(?:[\w<>\[\].@]+ )*([\w.$<>\[\]]+) ([\w$]+);$', line)
            if m and m.group(2) == member:
                return ('field', member, descriptor(m.group(1).split('<')[0]), cls)
            continue
        # methods: "... sanityCheck() ...;" / "... effect(net.minecraft...MobEffectInstance, float);"
        m = re.match(r'^(?:[\w<>\[\].@]+ )*([\w.$<>\[\]]+) (\w+)\((.*)\);$', line)
        if m and m.group(2) == member:
            args = m.group(3).strip()
            desc = ''
            if args:
                for part in args.split(','):
                    desc += descriptor(part)
            return ('method', member, '(' + desc + ')' + descriptor(m.group(1)), cls)
    return None


def main():
    pairs = set()
    for line in io.open(WALL, encoding='utf-8', errors='replace'):
        for pat in PATTERNS[:2]:
            m = pat.search(line)
            if m:
                pairs.add((m.group(2), m.group(1)))
                break

    existing = io.open(AW, encoding='utf-8').read() if os.path.exists(AW) else ''
    lines = []
    for cls, member in sorted(pairs):
        hit = find_member(resolve(cls), member)
        if not hit:
            print('# unresolved: %s.%s' % (cls, member), file=sys.stderr)
            continue
        kind, name, desc, owner = hit
        entry = 'accessible %s %s %s %s' % (kind, kind and owner.replace('.', '/'), name, desc)
        entry = 'accessible %s %s %s %s' % (kind, owner.replace('.', '/'), name, desc)
        if entry in existing or entry in lines:
            continue
        lines.append(entry)

    print('\n'.join(lines))
    if '--append' in sys.argv and lines:
        with io.open(AW, 'a', encoding='utf-8', newline='\n') as f:
            f.write('\n# Generated from the last scan by port/aw-from-wall.py\n')
            f.write('\n'.join(lines) + '\n')
        print('\n# appended %d entries' % len(lines), file=sys.stderr)


if __name__ == '__main__':
    main()
