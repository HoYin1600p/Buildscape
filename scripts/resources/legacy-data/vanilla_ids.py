"""List vanilla item/block ids and tag names from a client jar.

usage: python -I vanilla_ids.py <client.jar> <out.json>
items  = assets/minecraft/models/item/*.json   (every item has an item model up to 1.21.3)
blocks = assets/minecraft/blockstates/*.json
tags   = data/minecraft/tags/<registry>/**.json
"""
import json, sys, zipfile

jar, out = sys.argv[1], sys.argv[2]
items, blocks, tags = set(), set(), {}
with zipfile.ZipFile(jar) as z:
    for n in z.namelist():
        if not n.endswith('.json'):
            continue
        if n.startswith('assets/minecraft/models/item/') and n.count('/') == 4:
            items.add('minecraft:' + n.rsplit('/', 1)[1][:-5])
        elif n.startswith('assets/minecraft/blockstates/'):
            blocks.add('minecraft:' + n.rsplit('/', 1)[1][:-5])
        elif n.startswith('data/minecraft/tags/'):
            rest = n[len('data/minecraft/tags/'):-5]
            reg, _, name = rest.partition('/')
            if reg == 'worldgen':
                sub, _, name = name.partition('/')
                reg = 'worldgen/' + sub
            tags.setdefault(reg, []).append('minecraft:' + name)
with open(out, 'w', encoding='utf-8') as fh:
    json.dump({'items': sorted(items), 'blocks': sorted(blocks),
               'tags': {k: sorted(v) for k, v in tags.items()}}, fh, indent=1)
print(out, len(items), 'items', len(blocks), 'blocks', {k: len(v) for k, v in tags.items() if k in ('blocks', 'items')})
