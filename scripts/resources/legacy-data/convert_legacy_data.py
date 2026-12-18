"""Generate the pre-1.21 datapack trees for BuildScape's legacy version folders.

Usage (run with python -I):
    python -I convert_legacy_data.py <checkout> [--targets 1.20.1,1.20.4,1.20.6,1.18.2,1.19.2] [--dry-run]

<checkout> is the BuildScape multi-version checkout (the folder holding shared/ and versions/).

Why: Minecraft 1.21 renamed the datapack folders (loot_tables -> loot_table, recipes -> recipe,
advancements -> advancement, tags/blocks -> tags/block, tags/items -> tags/item, ...). 1.18.2-1.20.6 only
read the plural names, and the build (shared/build-logic/common.gradle, isExcluded) drops shared's
1.21-named folders for those targets, so each legacy version folder must carry its own plural tree.

1.20.1 / 1.20.4 / 1.20.6 (full regeneration, LA-005 / PA-001)
    Source = versions/1.21.1 data layered over shared data (1.21.1 wins), i.e. exactly what the
    minecraft1211 cluster ships on 1.21.1. Every file in the 1.21-named folders is renamed to the plural
    folder and down-converted to the target's JSON format. The generated plural folders in the target
    version are wiped and rewritten on every run, and the target's 1.21-named folders are deleted, so do
    not hand-edit them: change 1.21.1/shared and re-run (or extend this script).
    Also writes forge: copies of the c: block/item tags (Forge and NeoForge <= 1.20.4 use forge: tags).
    Only JSON is converted: the run stops, writing nothing, if a source or target renamed/plural folder holds
    any other file (an .nbt structure, an .mcfunction, ...), because the wipe would delete it for good.
    Loader-level data (versions/<mc>/<loader>/src/main/resources/data) is neither read nor written; the run
    lists any such folder so its 1.21-named content can be checked by hand.

1.18.2 / 1.19.2 (additive, LA-011)
    Adds loot tables that exist in shared but not in the version folder (converted to the 1.18 format),
    and adds buildscape: entries that shared's block/item tags have but the version's tags lack. Existing
    files and entries are never changed or removed. Re-running adds nothing new.

Vanilla reference data comes from the client jars in the Gradle cache (unimined); it is extracted next to
this script on first use (vanilla/<mc>/ and vanilla-ids-<mc>.json).
"""
import argparse
import copy
import json
import os
import re
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
GRADLE_MC = os.path.join(os.path.expanduser('~'), '.gradle', 'caches', 'unimined', 'net', 'minecraft', 'minecraft')

# 1.21 folder name -> pre-1.21 folder name
FOLDERS = [
    ('loot_table', 'loot_tables'),
    ('recipe', 'recipes'),
    ('advancement', 'advancements'),
    ('predicate', 'predicates'),
    ('item_modifier', 'item_modifiers'),
    ('function', 'functions'),
    ('structure', 'structures'),
    ('tags/block', 'tags/blocks'),
    ('tags/item', 'tags/items'),
    ('tags/entity_type', 'tags/entity_types'),
    ('tags/fluid', 'tags/fluids'),
    ('tags/game_event', 'tags/game_events'),
]
# c: (1.21 conventions) tag path -> forge: tag path, where the names differ (taken from the 1.18.2 tree).
C_TO_FORGE = {
    'glass_blocks': 'glass',
    'glass_blocks/dyed': 'stained_glass',
    'glass_panes/dyed': 'stained_glass_panes',
    'sands': 'sand',
    'stones': 'stone',
}
# Tag folders that exist only for 1.21+/26.x features; not shipped to legacy targets.
SKIP_TAG_PREFIXES = ('minecraft/tags/item/enchantable/', 'minecraft/tags/item/sulfur_cube_archetype/')
SKIP_SINGLE = ()

PACK = {
    # data pack format, resource pack format
    '1.18.2': (9, 8),
    '1.19.2': (10, 9),
    '1.20.1': (15, 15),
    '1.20.4': (26, 22),
    '1.20.6': (41, 32),
}

log_lines = []


def log(msg):
    log_lines.append(msg)
    print(msg)


class ConvertError(Exception):
    pass


def ver_tuple(v):
    return tuple(int(x) for x in v.split('.'))


# ---------------------------------------------------------------------------------------------- vanilla

def vanilla_ids(mc):
    path = os.path.join(HERE, f'vanilla-ids-{mc}.json')
    if not os.path.isfile(path):
        jar = os.path.join(GRADLE_MC, mc, f'minecraft-{mc}-client.jar')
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
        with open(path, 'w', encoding='utf-8') as fh:
            json.dump({'items': sorted(items), 'blocks': sorted(blocks),
                       'tags': {k: sorted(v) for k, v in tags.items()}}, fh, indent=1)
    with open(path, encoding='utf-8') as fh:
        d = json.load(fh)
    tags = {}
    for k, v in d['tags'].items():
        # normalise the registry folder to the pre-1.21 plural name
        k = {'block': 'blocks', 'item': 'items', 'entity_type': 'entity_types', 'fluid': 'fluids',
             'game_event': 'game_events'}.get(k, k)
        tags[k] = set(v)
    return {'items': set(d['items']), 'blocks': set(d['blocks']), 'tags': tags}


def vanilla_data(mc, rel):
    """Return parsed vanilla data/minecraft/<rel> for mc, extracting the jar on first use."""
    root = os.path.join(HERE, 'vanilla', mc)
    if not os.path.isdir(os.path.join(root, 'data')):
        jar = os.path.join(GRADLE_MC, mc, f'minecraft-{mc}-client.jar')
        with zipfile.ZipFile(jar) as z:
            for n in z.namelist():
                if n.startswith('data/') and not n.endswith('/') and '..' not in n:
                    dest = os.path.join(root, n)
                    os.makedirs(os.path.dirname(dest), exist_ok=True)
                    with open(dest, 'wb') as fh:
                        fh.write(z.read(n))
    p = os.path.join(root, 'data', 'minecraft', rel)
    if not os.path.isfile(p):
        return None
    with open(p, encoding='utf-8') as fh:
        return json.load(fh)


# ---------------------------------------------------------------------------------------------- formats

class Fmt:
    """Target format switches."""

    def __init__(self, mc):
        self.mc = mc
        v = ver_tuple(mc)
        self.components = v >= (1, 20, 5)   # item components era: result.id, set_components, predicates
        self.any_of = v >= (1, 20, 0)       # 'alternative' was renamed 'any_of' in 1.20


def conv_item_predicate_items(pred, fmt, where):
    """items: in 1.20.5+ a holder set (string, '#tag' or list); before that a list plus a separate 'tag'."""
    if 'items' not in pred:
        return
    items = pred['items']
    if fmt.components:
        return
    if isinstance(items, str):
        if items.startswith('#'):
            if 'tag' in pred:
                raise ConvertError(f'{where}: items tag and tag both set')
            del pred['items']
            pred['tag'] = items[1:]
        else:
            pred['items'] = [items]
    elif isinstance(items, list):
        if any(isinstance(i, str) and i.startswith('#') for i in items):
            raise ConvertError(f'{where}: tag inside items list')
    else:
        raise ConvertError(f'{where}: unexpected items {items!r}')


def conv_tool_predicate(pred, fmt, where):
    pred = copy.deepcopy(pred)
    conv_item_predicate_items(pred, fmt, where)
    preds = pred.get('predicates')
    if preds is not None:
        unknown = set(preds) - {'minecraft:enchantments'}
        if unknown:
            raise ConvertError(f'{where}: unsupported item sub-predicates {sorted(unknown)}')
        old = []
        for e in preds.get('minecraft:enchantments', []):
            e = dict(e)
            ench = e.pop('enchantments', None)
            if ench is None:
                ench = e.pop('enchantment', None)
            if not isinstance(ench, str) or ench.startswith('#'):
                raise ConvertError(f'{where}: enchantment holder set {ench!r} has no pre-1.21 form')
            n = {'enchantment': ench}
            n.update(e)
            old.append(n)
        if fmt.components:
            # 1.20.5/1.20.6 read the single 'enchantment' field (1.21 renamed it to 'enchantments')
            pred['predicates'] = {'minecraft:enchantments': old}
        else:
            del pred['predicates']
            pred['enchantments'] = old
    return pred


def snbt_value(v):
    if isinstance(v, str):
        return json.dumps(v)
    raise ConvertError(f'unsupported block_state value {v!r}')


RANDOM_CONDITIONS = ('random_chance', 'table_bonus')


def unquote_snbt_keys(snbt):
    """Turn quoted compound keys ("HasHaze":0b) into bare keys (HasHaze:0b). Walks the SNBT string by string so
    the contents of quoted values (including escaped quotes) are never touched."""
    out = []
    i, n = 0, len(snbt)
    while i < n:
        c = snbt[i]
        if c not in ('"', "'"):
            out.append(c)
            i += 1
            continue
        j = i + 1
        while j < n and snbt[j] != c:
            j += 2 if snbt[j] == chr(92) else 1
        if j >= n:
            raise ConvertError(f'unterminated string in SNBT {snbt!r}')
        k = j + 1
        while k < n and snbt[k].isspace():
            k += 1
        body = snbt[i + 1:j]
        if c == '"' and re.fullmatch(r'[A-Za-z0-9_]+', body) and k < n and snbt[k] == ':':
            out.append(body)
            i = k  # the ':' is emitted by the next iteration
        else:
            out.append(snbt[i:j + 1])
            i = j + 1
    return ''.join(out)


def merge_to_set_nbt(funcs, fmt, where):
    """Pre-1.20.5: set_components{minecraft:block_state} + set_custom_data -> one set_nbt (1.18.2 style)."""
    if fmt.components:
        return funcs
    out = []
    pending = None  # (conditions-json, index in out)
    for f in funcs:
        fn = f.get('function')
        if fn not in ('minecraft:set_components', 'minecraft:set_custom_data'):
            out.append(f)
            pending = None  # never merge across an unrelated function
            continue
        cond_key = json.dumps(f.get('conditions'), sort_keys=True)
        if fn == 'minecraft:set_components':
            comps = f.get('components', {})
            if set(comps) - {'minecraft:block_state'}:
                raise ConvertError(f'{where}: set_components {sorted(comps)} has no pre-1.20.5 form')
            state = comps.get('minecraft:block_state', {})
            part = 'BlockStateTag:{' + ','.join(f'{k}:{snbt_value(v)}' for k, v in state.items()) + '}'
        else:
            tag = f.get('tag')
            if not (isinstance(tag, str) and tag.startswith('{') and tag.endswith('}')):
                raise ConvertError(f'{where}: set_custom_data tag {tag!r} not an SNBT compound string')
            # unquote plain keys ("HasHaze":0b -> HasHaze:0b) to match the hand-kept 1.18.2 tree
            part = unquote_snbt_keys(tag[1:-1].strip())
        # functions that roll their own condition (random_chance...) keep separate evaluations
        mergeable = not any(r in cond_key for r in RANDOM_CONDITIONS)
        if mergeable and pending is not None and pending[0] == cond_key:
            nbt = out[pending[1]]
            nbt['tag'] = nbt['tag'][:-1] + (',' if nbt['tag'] != '{}' else '') + part + '}'
            continue
        n = {'function': 'minecraft:set_nbt', 'tag': '{' + part + '}'}
        if 'conditions' in f:
            n['conditions'] = f['conditions']
        out.append(n)
        pending = (cond_key, len(out) - 1)
    return out


def conv_loot_node(node, fmt, where, ids, missing):
    if isinstance(node, list):
        return [conv_loot_node(x, fmt, where, ids, missing) for x in node]
    if not isinstance(node, dict):
        return node
    node = dict(node)
    cond = node.get('condition')
    if cond == 'minecraft:match_tool' and 'predicate' in node:
        node['predicate'] = conv_tool_predicate(node['predicate'], fmt, where)
    if cond in ('minecraft:any_of', 'minecraft:alternative'):
        node['condition'] = 'minecraft:any_of' if fmt.any_of else 'minecraft:alternative'
    if cond == 'minecraft:all_of' and not fmt.any_of:
        raise ConvertError(f'{where}: all_of has no pre-1.20 form')
    fn = node.get('function')
    if fn in ('minecraft:copy_components', 'minecraft:copy_custom_data') and not fmt.components:
        raise ConvertError(f'{where}: {fn} has no pre-1.20.5 form')
    if fn == 'minecraft:enchant_with_levels' and 'options' in node:
        # 1.21 'options' (enchantment tag) replaced the old 'treasure' flag
        opts = node.pop('options')
        if opts != '#minecraft:on_random_loot':
            raise ConvertError(f'{where}: enchant_with_levels options {opts!r}')
        node['treasure'] = True
    if fn == 'minecraft:enchant_randomly' and 'options' in node:
        opts = node.pop('options')
        if opts != '#minecraft:on_random_loot':
            raise ConvertError(f'{where}: enchant_randomly options {opts!r}')
    if node.get('type') == 'minecraft:item' and isinstance(node.get('name'), str):
        name = node['name']
        if name.startswith('minecraft:') and name not in ids['items']:
            missing.append(name)
    for k, v in list(node.items()):
        if k in ('predicate',):
            continue
        if isinstance(v, (list, dict)):
            node[k] = conv_loot_node(v, fmt, where, ids, missing)
    if isinstance(node.get('functions'), list):
        node['functions'] = merge_to_set_nbt(node['functions'], fmt, where)
    return node


def conv_loot(obj, fmt, where, ids):
    missing = []
    out = conv_loot_node(obj, fmt, where, ids, missing)
    if missing:
        raise ConvertError(f'{where}: vanilla items missing in {fmt.mc}: {sorted(set(missing))}')
    return out


def conv_ingredient(ing, where):
    if isinstance(ing, str):
        return {'tag': ing[1:]} if ing.startswith('#') else {'item': ing}
    if isinstance(ing, list):
        return [conv_ingredient(i, where) for i in ing]
    if isinstance(ing, dict):
        return ing
    raise ConvertError(f'{where}: ingredient {ing!r}')


RECIPE_TYPES = {'minecraft:crafting_shaped', 'minecraft:crafting_shapeless'}


def conv_recipe(obj, fmt, where, ids):
    obj = copy.deepcopy(obj)
    t = obj.get('type', '')
    if t.startswith('minecraft:') and t not in RECIPE_TYPES:
        raise ConvertError(f'{where}: recipe type {t} not handled')
    if 'ingredients' in obj:
        obj['ingredients'] = [conv_ingredient(i, where) for i in obj['ingredients']]
    if 'key' in obj:
        obj['key'] = {k: conv_ingredient(v, where) for k, v in obj['key'].items()}
    res = obj.get('result')
    if isinstance(res, str):
        res = {'id': res}
    if isinstance(res, dict):
        res = dict(res)
        rid = res.pop('id', None) or res.pop('item', None)
        if 'components' in res and not fmt.components:
            raise ConvertError(f'{where}: result components')
        key = 'id' if fmt.components else 'item'
        new = {key: rid}
        new.update(res)
        obj['result'] = new
        if rid.startswith('minecraft:') and rid not in ids['items']:
            raise ConvertError(f'{where}: result {rid} missing in {fmt.mc}')
    return obj


def conv_advancement(obj, fmt, where, ids, warnings):
    obj = copy.deepcopy(obj)
    icon = obj.get('display', {}).get('icon')
    if isinstance(icon, dict):
        iid = icon.pop('id', None) or icon.pop('item', None)
        if 'components' in icon and not fmt.components:
            raise ConvertError(f'{where}: icon components')
        new = {('id' if fmt.components else 'item'): iid}
        new.update(icon)
        obj['display']['icon'] = new
        if iid.startswith('minecraft:') and iid not in ids['items']:
            raise ConvertError(f'{where}: icon {iid} missing in {fmt.mc}')
    for name, crit in obj.get('criteria', {}).items():
        cond = crit.get('conditions', {})
        for pred in cond.get('items', []) if isinstance(cond.get('items'), list) else []:
            listed = pred.get('items')
            for i in [listed] if isinstance(listed, str) else listed or []:
                if i.startswith('minecraft:') and i not in ids['items']:
                    raise ConvertError(f'{where}: criterion {name} item {i} missing in {fmt.mc}')
            conv_item_predicate_items(pred, fmt, where)
            if not fmt.components and 'predicates' in pred:
                sub = pred.pop('predicates')
                unknown = set(sub) - {'minecraft:custom_data'}
                if unknown:
                    raise ConvertError(f'{where}: criterion {name} unsupported item sub-predicates {sorted(unknown)}')
                if 'minecraft:custom_data' in sub:
                    if 'nbt' in pred and pred['nbt'] != sub['minecraft:custom_data']:
                        raise ConvertError(f'{where}: criterion {name} nbt differs from custom_data')
                    pred['nbt'] = sub['minecraft:custom_data']
            if fmt.components and 'nbt' in pred:
                warnings.append(f'{where}: criterion {name} uses item predicate "nbt", which 1.20.5+ ignores '
                                f'(kept as in 1.21.1)')
    return obj


def conv_tag(obj, registry, fmt, ids, known_tags, where, stats, ns_map=None):
    """Keep entries; mark entries the target cannot resolve as optional instead of failing the whole tag."""
    obj = copy.deepcopy(obj)
    vals = []
    reg_ids = ids['blocks'] if registry == 'blocks' else ids['items'] if registry == 'items' else None
    for v in obj.get('values', []):
        entry = v if isinstance(v, dict) else {'id': v}
        rid = entry['id']
        if ns_map:
            rid = ns_map(rid)
            entry = dict(entry, id=rid)
        required = entry.get('required', True)
        ok = True
        if rid.startswith('#'):
            t = rid[1:]
            ns = t.split(':', 1)[0]
            if ns == 'minecraft':
                ok = t in ids['tags'].get(registry, set()) or t in known_tags.get(registry, set())
            else:
                ok = t in known_tags.get(registry, set())
        elif rid.startswith('minecraft:') and reg_ids is not None:
            ok = rid in reg_ids
        if required and not ok:
            entry = {'id': rid, 'required': False}
            stats['made_optional'] = stats.get('made_optional', 0) + 1
            stats.setdefault('optional_examples', []).append(f'{where}: {rid}')
        if set(entry) == {'id'}:
            vals.append(entry['id'])
        elif entry.get('required', True) is True and set(entry) == {'id', 'required'}:
            vals.append(entry['id'])
        else:
            vals.append(entry)
    obj['values'] = vals
    return obj


# ---------------------------------------------------------------------------------------------- io

def read_json(p):
    with open(p, encoding='utf-8') as fh:
        return json.load(fh)


def write_json(p, obj, dry):
    if dry:
        return
    os.makedirs(os.path.dirname(p), exist_ok=True)
    text = json.dumps(obj, indent=2, ensure_ascii=False) + '\n'
    with open(p, 'w', encoding='utf-8', newline='\n') as fh:
        fh.write(text)


def walk_files(root):
    out = {}
    if not os.path.isdir(root):
        return out
    for dp, dn, fn in os.walk(root):
        for f in fn:
            p = os.path.join(dp, f)
            out[os.path.relpath(p, root).replace(os.sep, '/')] = p
    return out


def split_rel(rel):
    """data-relative path -> (namespace, singular folder, rest) for the renamed folders, else None."""
    ns, _, rest = rel.partition('/')
    for new, old in FOLDERS:
        if rest.startswith(new + '/'):
            return ns, new, rest[len(new) + 1:]
    return None


def split_rel_plural(rel):
    ns, _, rest = rel.partition('/')
    for new, old in FOLDERS:
        if rest.startswith(old + '/'):
            return ns, old, rest[len(old) + 1:]
    return None


def plural(folder):
    return dict(FOLDERS)[folder]


def non_json_in_renamed_folders(files):
    """Data-relative paths of non-JSON files in the 1.21-named or plural folders (the wipe would delete them)."""
    return sorted(rel for rel in files if (split_rel(rel) or split_rel_plural(rel)) and not rel.endswith('.json'))


def loader_data_dirs(co, mc):
    vroot = os.path.join(co, 'versions', mc)
    if not os.path.isdir(vroot):
        return []
    out = []
    for loader in sorted(os.listdir(vroot)):
        if loader == 'common':
            continue
        d = os.path.join(vroot, loader, 'src', 'main', 'resources', 'data')
        if os.path.isdir(d) and walk_files(d):
            out.append(os.path.relpath(d, co).replace(os.sep, '/'))
    return out


def count_by_folder(files):
    c = {}
    for rel in files:
        parts = rel.split('/')
        key = '/'.join(parts[:3] if len(parts) > 3 and parts[1] == 'tags' else parts[:2])
        c[key] = c.get(key, 0) + 1
    return c


# ---------------------------------------------------------------------------------------------- 1.20.x

def regenerate_120(co, mc, dry):
    fmt = Fmt(mc)
    ids = vanilla_ids(mc)
    shared = os.path.join(co, 'shared', 'src', 'main', 'resources', 'data')
    src121 = os.path.join(co, 'versions', '1.21.1', 'common', 'src', 'main', 'resources', 'data')
    target = os.path.join(co, 'versions', mc, 'common', 'src', 'main', 'resources', 'data')

    before = walk_files(target)
    blocked = []
    for label, root in (('shared', shared), ('1.21.1', src121), (mc, target)):
        blocked += [f'{label}: {rel}' for rel in non_json_in_renamed_folders(walk_files(root))]
    if blocked:
        for b in blocked:
            log('   ERROR non-JSON file in a converted folder: ' + b)
        raise SystemExit(f'{mc}: {len(blocked)} non-JSON file(s) in converted data folders (this script only '
                         f'regenerates JSON and would delete them); move them out or extend the script. '
                         f'Nothing written.')
    for d in loader_data_dirs(co, '1.21.1') + loader_data_dirs(co, mc):
        log(f'   note: loader-level data folder not read or written: {d}')

    eff = {}
    for root in (shared, src121):          # later wins
        for rel, p in walk_files(root).items():
            if split_rel(rel) and rel.endswith('.json'):
                eff[rel] = p
    log(f'== {mc}: data pack format {PACK[mc][0]}, {len(eff)} source files (1.21.1 over shared)')
    log(f'   before: {sum(1 for r in before if split_rel(r))} files in 1.21-named folders, '
        f'{sum(1 for r in before if split_rel_plural(r))} in plural folders')

    out = {}       # plural rel -> obj
    errors, warnings = [], []
    known_tags = {}
    for rel in eff:
        ns, folder, rest = split_rel(rel)
        if folder.startswith('tags/') and rest.endswith('.json'):
            known_tags.setdefault(plural(folder)[5:], set()).add(f'{ns}:{rest[:-5]}')
            if ns == 'c' and folder in ('tags/block', 'tags/item'):
                fpath = C_TO_FORGE.get(rest[:-5], rest[:-5])
                known_tags.setdefault(plural(folder)[5:], set()).add(f'forge:{fpath}')
    stats = {}
    for rel in sorted(eff):
        ns, folder, rest = split_rel(rel)
        if any(rel.startswith(p) for p in SKIP_TAG_PREFIXES):
            continue
        prel = f'{ns}/{plural(folder)}/{rest}'
        obj = read_json(eff[rel])
        try:
            if folder == 'loot_table':
                if ns == 'minecraft' and not rest.startswith('blocks/'):
                    obj = merge_vanilla_loot(mc, rest, obj, fmt, ids, rel)
                else:
                    obj = conv_loot(obj, fmt, rel, ids)
            elif folder == 'recipe':
                obj = conv_recipe(obj, fmt, rel, ids)
            elif folder == 'advancement':
                obj = conv_advancement(obj, fmt, rel, ids, warnings)
            elif folder.startswith('tags/'):
                obj = conv_tag(obj, plural(folder)[5:], fmt, ids, known_tags, rel, stats)
                if ns == 'c' and folder in ('tags/block', 'tags/item'):
                    fpath = C_TO_FORGE.get(rest[:-5], rest[:-5])
                    fobj = conv_tag(read_json(eff[rel]), plural(folder)[5:], fmt, ids, known_tags, rel, {},
                                    ns_map=c_ref_to_forge)
                    out[f'forge/{plural(folder)}/{fpath}.json'] = fobj
            else:
                raise ConvertError(f'{rel}: no converter for {folder}')
        except ConvertError as e:
            errors.append(str(e))
            continue
        out[prel] = obj

    if errors:
        for e in errors:
            log('   ERROR ' + e)
        raise SystemExit(f'{mc}: {len(errors)} conversion errors, nothing written')

    apply_minecraft1201_restorations(co, mc, out)

    # wipe: 1.21-named folders and previously generated plural folders, then write
    removed = 0
    for rel, p in before.items():
        if split_rel(rel) or split_rel_plural(rel):
            removed += 1
            if not dry:
                os.remove(p)
    if not dry:
        prune_empty_dirs(target)
    for prel, obj in out.items():
        write_json(os.path.join(target, prel), obj, dry)
    after = count_by_folder(out)
    log(f'   removed {removed} files, wrote {len(out)} files; '
        f'{stats.get("made_optional", 0)} tag entries the target cannot resolve marked required:false')
    for k in sorted(after):
        log(f'     {after[k]:5d} {k}')
    for ex in stats.get('optional_examples', [])[:12]:
        log('     optional: ' + ex)
    for w in warnings:
        log('   WARN ' + w)
    return out



# ---------------------------------------------------------------------------------------------- 1.20.x restorations

COPPER_FAMILIES_1201 = ('chiseled_copper', 'copper_bulb', 'copper_door', 'copper_grate', 'copper_trapdoor')
TUFF_1201 = ('chiseled_tuff', 'chiseled_tuff_bricks', 'polished_tuff', 'polished_tuff_slab', 'polished_tuff_stairs',
             'polished_tuff_wall', 'tuff_bricks', 'tuff_brick_slab', 'tuff_brick_stairs', 'tuff_brick_wall',
             'tuff_slab', 'tuff_stairs', 'tuff_wall')


def restored_ids_1201(co):
    """Bare ids of the blocks ContentRemovalPolicy keeps on 1.20.x (minecraft1201) that minecraft1211 removes.
    Built from the policy's own family rules and cross-checked against its MINECRAFT_1211 list."""
    ids = []
    for waxed in ('', 'waxed_'):
        for stage in ('', 'exposed_', 'weathered_', 'oxidized_'):
            ids += [waxed + stage + f for f in COPPER_FAMILIES_1201]
    ids += list(TUFF_1201)
    java = os.path.join(co, 'shared', 'src', 'main', 'java', 'com', 'kingodogo', 'buildscape', 'registry',
                        'ContentRemovalPolicy.java')
    with open(java, encoding='utf-8') as fh:
        text = fh.read()
    start = text.index('List<Removal> MINECRAFT_1211')
    region = text[start:text.index('MINECRAFT_121_RELEASE_TWINS', start)]
    for i in ids:
        if f'"buildscape:{i}"' not in region:
            raise SystemExit(f'restoration id {i} is not in the MINECRAFT_1211 removal list')
    if len(ids) != 53 or len(set(ids)) != 53:
        raise SystemExit(f'expected 53 restored ids, got {len(ids)}')
    return ids


def apply_minecraft1201_restorations(co, mc, out):
    """1.20.x keeps the blocks whose vanilla twin first shipped in 1.21 (copper bulb/grate/door/trapdoor/chiseled
    families and the tuff brick / polished tuff blocks). 1.21.1 retires them for the vanilla twins, so on 1.20.x:
    add the self-drop loot tables (model: sibling tables already in `out`) and point every tag entry from
    minecraft:<id> back to buildscape:<id>."""
    ids = restored_ids_1201(co)
    idset = set(ids)
    loot = 'buildscape/loot_tables/blocks/'

    def sibling(i):
        if i.endswith('_trapdoor'):
            return 'flaming_steel_trapdoor'
        if i.endswith('_door'):
            return 'flaming_steel_door'
        if i.endswith('_slab'):
            return 'mud_brick_slab'
        if i.endswith('_stairs'):
            return 'mud_brick_stairs'
        if i.endswith('_wall'):
            return 'mud_brick_wall'
        return 'chiseled_cinnabar'

    added = 0
    for i in ids:
        sib = sibling(i)
        src = loot + sib + '.json'
        if src not in out:
            raise SystemExit(f'{mc}: sibling loot table {src} missing')
        txt = json.dumps(out[src]).replace('buildscape:' + sib, 'buildscape:' + i)
        out[loot + i + '.json'] = json.loads(txt)
        added += 1

    changed = {}
    for prel, obj in out.items():
        parts = prel.split('/')
        if len(parts) < 4 or parts[1] != 'tags' or not isinstance(obj, dict) or 'values' not in obj:
            continue
        have = {(v if isinstance(v, str) else v.get('id')) for v in obj['values']}
        vals = []
        n = 0
        for v in obj['values']:
            rid = v if isinstance(v, str) else v.get('id')
            if rid.startswith('minecraft:') and rid[10:] in idset:
                n += 1
                if 'buildscape:' + rid[10:] in have:
                    continue
                have.add('buildscape:' + rid[10:])
                vals.append('buildscape:' + rid[10:])
            else:
                vals.append(v)
        if n:
            obj['values'] = vals
            changed[prel] = n
    log(f'   minecraft1201 restorations: {added} loot tables added, {sum(changed.values())} tag entries in '
        f'{len(changed)} tags repointed to buildscape:')
    for k in sorted(changed):
        log(f'     {changed[k]:3d} {k}')


def c_ref_to_forge(rid):
    if rid.startswith('#c:'):
        p = rid[3:]
        return '#forge:' + C_TO_FORGE.get(p, p)
    return rid


def merge_vanilla_loot(mc, rest, obj, fmt, ids, where):
    """Vanilla table overrides (chests, gameplay): take the target's own vanilla table and append the
    pools BuildScape adds on 1.21.1, so the vanilla part matches the target version."""
    van121 = vanilla_data('1.21.1', 'loot_table/' + rest)
    vant = vanilla_data(mc, 'loot_tables/' + rest)
    if van121 is None or vant is None:
        raise ConvertError(f'{where}: no vanilla table to merge with')
    extra = [p for p in obj['pools'] if p not in van121['pools']]
    if not extra or not all('buildscape:' in json.dumps(p) for p in extra):
        raise ConvertError(f'{where}: BuildScape pools could not be isolated from the vanilla table')
    if len(obj['pools']) - len(extra) != len(van121['pools']):
        raise ConvertError(f'{where}: override drops or edits vanilla pools; convert by hand')
    merged = copy.deepcopy(vant)
    merged['pools'] = merged['pools'] + [conv_loot(p, fmt, where, ids) for p in extra]
    return merged


def prune_empty_dirs(root):
    for dp, dn, fn in os.walk(root, topdown=False):
        if dp != root and not os.listdir(dp):
            os.rmdir(dp)


# ---------------------------------------------------------------------------------------------- 1.18.2 / 1.19.2

def add_missing_legacy(co, mc, dry):
    fmt = Fmt(mc)
    ids = vanilla_ids('1.18.2')  # the 1.18.2 and 1.19.2 trees are kept identical; use the stricter set
    shared = os.path.join(co, 'shared', 'src', 'main', 'resources', 'data')
    target = os.path.join(co, 'versions', mc, 'common', 'src', 'main', 'resources', 'data')
    sfiles = walk_files(shared)
    tfiles = walk_files(target)
    log(f'== {mc}: additive fill from shared')
    added_lt, errors = 0, []
    staged = []  # (path, obj): written only once every conversion has succeeded
    for rel, p in sorted(sfiles.items()):
        sp = split_rel(rel)
        if not sp or sp[1] != 'loot_table' or sp[0] != 'buildscape':
            continue
        prel = f'{sp[0]}/loot_tables/{sp[2]}'
        if prel in tfiles:
            continue
        try:
            obj = conv_loot(read_json(p), fmt, rel, ids)
        except ConvertError as e:
            errors.append(str(e))
            continue
        staged.append((os.path.join(target, prel), obj))
        added_lt += 1
    log(f'   added {added_lt} buildscape loot tables')

    added_entries, touched = 0, []
    for rel, p in sorted(sfiles.items()):
        sp = split_rel(rel)
        if not sp or sp[1] not in ('tags/block', 'tags/item') or sp[0] not in ('buildscape', 'minecraft'):
            continue
        prel = f'{sp[0]}/{plural(sp[1])}/{sp[2]}'
        tp = os.path.join(target, prel)
        if not os.path.isfile(tp):
            continue
        tobj = read_json(tp)
        have = {v if isinstance(v, str) else v['id'] for v in tobj['values']}
        new = []
        for v in read_json(p)['values']:
            rid = v if isinstance(v, str) else v['id']
            if rid in have or not rid.startswith('buildscape:'):
                continue
            new.append(v)
            have.add(rid)
        if new:
            tobj['values'].extend(new)
            staged.append((tp, tobj))
            added_entries += len(new)
            touched.append(f'{prel} (+{len(new)})')
    log(f'   added {added_entries} buildscape tag entries to {len(touched)} files')
    for t in touched:
        log('     ' + t)
    # report (not fix) other 1.21-named shared files with no plural counterpart
    for rel in sorted(sfiles):
        sp = split_rel(rel)
        if not sp or sp[1] in ('loot_table', 'tags/block', 'tags/item'):
            continue
        prel = f'{sp[0]}/{plural(sp[1])}/{sp[2]}'
        if prel not in tfiles:
            log(f'   note: shared {rel} has no {mc} counterpart {prel}')
    if errors:
        for e in errors:
            log('   ERROR ' + e)
        raise SystemExit(f'{mc}: {len(errors)} conversion errors, nothing written')
    for tp, tobj in staged:
        write_json(tp, tobj, dry)


# ---------------------------------------------------------------------------------------------- main

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('checkout')
    ap.add_argument('--targets', default='1.20.1,1.20.4,1.20.6,1.18.2,1.19.2')
    ap.add_argument('--dry-run', action='store_true')
    a = ap.parse_args()
    co = os.path.abspath(a.checkout)
    if not os.path.isdir(os.path.join(co, 'shared')) or not os.path.isdir(os.path.join(co, 'versions')):
        raise SystemExit('not a BuildScape checkout: ' + co)
    for mc in a.targets.split(','):
        if mc in ('1.20.1', '1.20.4', '1.20.6'):
            regenerate_120(co, mc, a.dry_run)
        elif mc in ('1.18.2', '1.19.2'):
            add_missing_legacy(co, mc, a.dry_run)
        else:
            raise SystemExit('unsupported target ' + mc)
    with open(os.path.join(HERE, 'last-run.log'), 'w', encoding='utf-8') as fh:
        fh.write('\n'.join(log_lines) + '\n')


if __name__ == '__main__':
    main()
