import io

p = 'dev/xkmc/gensokyolegacy/init/GensokyoLegacy.java'
s = io.open(p, encoding='utf-8').read()

old = '\t\t\t\t"dev.xkmc.gensokyolegacy.init.registrate.GLBlocks",'
new_lines = [
    '"dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks"',
    '"dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks"',
    '"dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks"',
    '"dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture"',
    '"dev.xkmc.gensokyolegacy.init.registrate.GLEntities"',
    '"dev.xkmc.gensokyolegacy.init.registrate.GLSounds"',
    '"dev.xkmc.gensokyolegacy.init.registrate.GLFluids"',
    '"dev.xkmc.gensokyolegacy.init.registrate.GLItemDataMaps"',
    '"dev.xkmc.gensokyolegacy.init.registrate.GLWorldGen"',
    '"dev.xkmc.gensokyolegacy.init.registrate.GLBrains"',
]
new = '\n'.join('\t\t\t\t' + l + ',' for l in new_lines)

if 'registrate.block.GLBlocks' not in s:
    if old not in s:
        raise SystemExit('anchor not found')
    s = s.replace(old, new)
    io.open(p, 'w', encoding='utf-8', newline='\n').write(s)

print('list fixed:', 'registrate.block.GLBlocks' in io.open(p, encoding='utf-8').read())
