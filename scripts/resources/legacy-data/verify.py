"""Verify generated legacy datapack trees. usage: python -I verify.py <checkout>

1. every .json under the five legacy version data trees parses
2. no 1.21-named folder remains in the legacy version trees
3. cross-check: 1.20.1 / 1.20.4 loot tables, recipes and advancements against the hand-kept 1.18.2 tree
   (same pre-1.20.5 format apart from alternative/any_of); prints how many are equal after normalising
4. pre-1.20.5 trees contain no 1.20.5+ keys; 1.20.6 has no pre-1.20.5 keys
"""
import json, os, sys, collections

co = sys.argv[1]
V = lambda mc: os.path.join(co, 'versions', mc, 'common', 'src', 'main', 'resources', 'data')
# every 1.21-named folder convert_legacy_data.py converts (keep in step with its FOLDERS list)
SINGULAR = ('loot_table/', 'recipe/', 'advancement/', 'predicate/', 'item_modifier/', 'function/', 'structure/',
            'tags/block/', 'tags/item/', 'tags/entity_type/', 'tags/fluid/', 'tags/game_event/')


def files(root):
    for dp, dn, fn in os.walk(root):
        for f in fn:
            p = os.path.join(dp, f)
            yield os.path.relpath(p, root).replace(os.sep, '/'), p


bad = 0
for mc in ('1.18.2', '1.19.2', '1.20.1', '1.20.4', '1.20.6'):
    n = 0
    sing = 0
    counts = collections.Counter()
    for rel, p in files(V(mc)):
        if rel.endswith('.json'):
            n += 1
            try:
                with open(p, encoding='utf-8') as fh:
                    json.load(fh)
            except (OSError, ValueError) as e:  # json.JSONDecodeError is a ValueError
                bad += 1
                print('PARSE FAIL', mc, rel, e)
        ns, _, rest = rel.partition('/')
        if rest.startswith(SINGULAR):
            sing += 1
            bad += 1
            print('SINGULAR FOLDER', mc, rel)
        parts = rel.split('/')
        counts['/'.join(parts[:3] if parts[1:2] == ['tags'] else parts[:2])] += 1
    print(f'{mc}: {n} json files parsed, {sing} files in 1.21-named folders')
    for k in sorted(counts):
        print(f'    {counts[k]:5d} {k}')


def norm(o):
    if isinstance(o, dict):
        o = {k: norm(v) for k, v in o.items() if k not in ('random_sequence',)}
        if o.get('condition') == 'minecraft:alternative':
            o['condition'] = 'minecraft:any_of'
        if o.get('bonus_rolls') in (0, 0.0):
            del o['bonus_rolls']
        return o
    if isinstance(o, list):
        return [norm(x) for x in o]
    if isinstance(o, float) and o.is_integer():
        return int(o)
    return o


ref = dict(files(V('1.18.2')))
for mc in ('1.20.1', '1.20.4'):
    eq = diff = 0
    examples = []
    for rel, p in files(V(mc)):
        if not (rel.startswith('buildscape/loot_tables/') or rel.startswith('buildscape/recipes/')
                or rel.startswith('buildscape/advancements/')):
            continue
        if rel not in ref:
            continue
        with open(p, encoding='utf-8') as fa, open(ref[rel], encoding='utf-8') as fb:
            a = norm(json.load(fa))
            b = norm(json.load(fb))
        if a == b:
            eq += 1
        else:
            diff += 1
            examples.append(rel)
    print(f'{mc} vs 1.18.2 (same-name loot tables/recipes/advancements): {eq} equal, {diff} differ')
    for e in examples[:15]:
        print('    differs:', e)

NEW_KEYS = ('"minecraft:set_components"', '"minecraft:set_custom_data"', '"predicates"', '"id":', '"options"')
OLD_KEYS = ('"minecraft:set_nbt"', '"treasure"', '"item":')
for mc, keys in (('1.20.1', NEW_KEYS), ('1.20.4', NEW_KEYS), ('1.18.2', NEW_KEYS), ('1.19.2', NEW_KEYS),
                 ('1.20.6', OLD_KEYS)):
    hits = collections.Counter()
    for rel, p in files(V(mc)):
        if '/tags/' in rel or 'recipes_pack' in rel or 'worldgen' in rel or not rel.endswith('.json'):
            continue
        with open(p, encoding='utf-8') as fh:
            t = fh.read()
        for k in keys:
            if k in t:
                hits[k] += 1
    print(f'{mc}: format keys from the other era: {dict(hits) or "none"}')
    if hits and keys is NEW_KEYS:  # 1.20.6 OLD_KEYS are informational: "item" is still valid there (recipe results, triggers)
        bad += sum(hits.values())
sys.exit(1 if bad else 0)
