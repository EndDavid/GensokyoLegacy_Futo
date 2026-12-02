"""Checks that every @Inject target of our mixins exists in the mapped Minecraft jar.

Mixin descriptor mismatches are runtime-only and hard-fail the game, so this reproduces the
lookup the mixin processor performs at load time, before a server start is spent.
"""
import io
import os
import re
import subprocess

JAVAP = r"C:\Program Files\Java\jdk-17\bin\javap.exe"
MC_JAR = io.open('port/mcjar.txt', encoding='utf-8').read().strip()
MIXIN_DIR = 'src/main/java/dev/xkmc/gensokyolegacy/mixin'

MIXIN = re.compile(r'@Mixin\((\w+)\.class\)')
INJECT = re.compile(r'@(?:Inject|ModifyVariable|Redirect|WrapOperation)\(method\s*=\s*"([^"]+)"')


def fqn_of(simple_name, source):
    for pkg, tail in re.findall(r'import\s+([\w.]+)\.(\w+);', source):
        if tail == simple_name:
            return pkg + '.' + tail
    return simple_name


def javap(class_name):
    result = subprocess.run([JAVAP, '-classpath', MC_JAR, '-private', class_name],
                            capture_output=True, text=True)
    return result.stdout


def main():
    checked = 0
    failures = []
    for file_name in sorted(os.listdir(MIXIN_DIR)):
        if not file_name.endswith('.java'):
            continue
        source = io.open(os.path.join(MIXIN_DIR, file_name), encoding='utf-8').read()
        target = MIXIN.search(source)
        if not target:
            continue
        class_name = fqn_of(target.group(1), source)
        members = javap(class_name)
        for selector in INJECT.findall(source):
            checked += 1
            name = selector.split('(')[0]
            # Mixin allows "render*" style prefix selectors; strip the star for the check.
            if name.endswith('*'):
                name = name[:-1]
            if name == '<init>':
                needle = re.search(r'\b' + re.escape(class_name.split('.')[-1]) + r'\s*\(', members)
            else:
                needle = re.search(r'\b' + re.escape(name) + r'\s*\(', members)
            if needle:
                print('  OK   %-32s %s' % (file_name, selector))
            else:
                print('  FAIL %-32s %s' % (file_name, selector))
                failures.append((file_name, selector))

    print('\nchecked=%d failed=%d' % (checked, len(failures)))
    return 1 if failures else 0


if __name__ == '__main__':
    raise SystemExit(main())
