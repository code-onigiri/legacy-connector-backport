#!/usr/bin/env python3
"""What another version of upstream asks for, and the patches carried over to it.

  python tools/update.py <checkout of upstream>          converts, patches and compiles it beside the pinned version, prints what is left to do
  python tools/update.py <checkout of upstream> --check  after edits in build/update/**/patched/java, rules or compat classes: only compiles
  python tools/update.py --save                          writes build/update/**/patched/java back as port/patches

A patch that no longer applies is merged with the two versions of the converted file. What still conflicts is written with markers to
build/update/conflicts, and build/update/**/patched/java lacks those hunks (.rej). Needs what tools/try-compile.sh needs.
"""
import concurrent.futures as cf
import os
import pathlib
import re
import shutil
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
os.chdir(ROOT)
OUT = pathlib.Path('build/update')
PARTS = {'runtime': ('', 'build/try/runtime-report'), 'loader': ('loader/', 'build/try/loader-report')}
BASH = os.environ.get('LCFF_BASH') or ('C:/Program Files/Git/bin/bash.exe' if os.name == 'nt' else 'bash')
JAVA = os.environ.get('JDK21', 'C:/Program Files/Java/jdk-21') + '/bin/java'
JAVA27 = os.environ.get('TRY_JDK', 'C:/Program Files/Java/jdk-27') + '/bin/java'


def trees(base, part):
    return base / (part + 'build/converted/java'), base / (part + 'build/patched/java')


def compile_(upstream=None, skip=False):
    env = dict(os.environ)
    if upstream: env.update(UPSTREAM=upstream, TRY_OUT=OUT.as_posix(), AT_CLASSES=(OUT / 'at-classes').as_posix())
    if skip: env['TRY_SKIP_CONVERT'] = '1'
    r = subprocess.run([BASH, 'tools/try-compile.sh'], env=env, capture_output=True, text=True, encoding='utf-8', errors='replace')
    if r.returncode: sys.exit(r.stdout + r.stderr)
    return [l for l in r.stdout.split('\n') if l.startswith(('==', 'patches', 'converted'))]


def access(upstream):
    """The members the other version's access transformer opens too, for compiling. ./gradlew accessTransformer does it for the jar."""
    def lines(root): return {re.sub('#.*', '', l).strip() for l in (pathlib.Path(root) / 'src/main/resources/META-INF/accesstransformer.cfg').read_text(encoding='utf-8').split('\n')}
    classes = dict(re.findall(r'^class (\S+) => ([\w.]+)', '\n'.join(p.read_text(encoding='utf-8') for p in sorted(pathlib.Path('port/rules').glob('*.rules'))), re.M))
    more = []
    for l in sorted(lines(upstream) - lines('upstream') - {''}):
        how, owner, *member = l.split()
        dotted = owner.replace('$', '.')
        old = next((k for k in (dotted, dotted.rpartition('.')[0]) if k in classes), None)
        if old: owner = re.sub(r'(?<=[A-Z])(\w*)\.(?=[A-Z])', r'\1$', classes[old]) + dotted[len(old):].replace('.', '$')
        more.append(f"?{owner} {member[0].split('(')[0] if member else '*'}{' +f' if how.endswith('-f') else ''}")
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / 'at.txt').write_text(pathlib.Path('port/at/extra.txt').read_text(encoding='utf-8') + '\n'.join(more) + '\n', encoding='utf-8')
    shutil.rmtree(OUT / 'at-classes', ignore_errors=True)
    forge = next(p for p in pathlib.Path('build/classpath.txt').read_text().strip().split(';') if re.search(r'[\\/]forge-1\.20\.1.*_mapped_official_1\.20\.1\.jar$', p))
    subprocess.run([JAVA27, 'tools/Widen.java', forge, OUT / 'at.txt', OUT / 'at-classes'], check=True, stdout=subprocess.DEVNULL)
    return len(more)


def absent(base):
    """The references to layers that are left out, with the neutral value each got."""
    f = base / 'build/try/runtime-report/absent.txt'
    return {re.sub(r'org\.\w+\.legacyconnector\.|:\d+(?=\t)', '', l): re.sub(r'org\.\w+\.legacyconnector\.', '', l) for l in f.read_text(encoding='utf-8').split('\n') if l}


def stale():
    report = pathlib.Path('build/try/runtime-report/unused-rules.txt')
    if not report.exists() or not trees(pathlib.Path('.'), '')[1].is_dir(): return True
    newest = max(p.stat().st_mtime for d in ('port', 'converter/src') for p in pathlib.Path(d).rglob('*') if p.is_file())
    return newest > report.stat().st_mtime


def rejected(report):
    f = pathlib.Path(report) / 'patches-rejected.txt'
    return [l.split('\t')[1] for l in f.read_text(encoding='utf-8').split('\n') if l] if f.exists() else []


def merge(part, name):
    (old, port), (new, out) = trees(pathlib.Path('.'), part), trees(OUT, part)
    best = None
    for how in ([], ['--diff-algorithm=histogram']):
        r = subprocess.run(['git', 'merge-file', '-p', '--diff3', '-L', 'upstream', '-L', 'before', '-L', 'port', *how, new / name, old / name, port / name], capture_output=True)
        if 0 <= r.returncode < 128 and (best is None or r.returncode < best[0]): best = (r.returncode, r.stdout)
    if best is None: return name, -1
    if best[0]:
        # what git apply made of the patch stays, with the rejected hunks beside it
        c = OUT / 'conflicts' / name
        c.parent.mkdir(parents=True, exist_ok=True)
        c.write_bytes(best[1])
        return name, best[0]
    (out / name).write_bytes(best[1])
    for left in ('.rej', '.orig'): (out / (name + left)).unlink(missing_ok=True)
    return name, best[0]


def unused(base):
    """A rule belongs to both parts, so it is unused when neither has a place for it."""
    return set.intersection(*(set((base / r / 'unused-rules.txt').read_text(encoding='utf-8').split('\n')) for _, r in PARTS.values()))


def own_fixes(upstream):
    """The fixes of port/FIXES.md in files this version of upstream changed: upstream may have fixed the same thing, and then its way stays."""
    changed = set()
    for part, _ in PARTS.values():
        old, new = trees(pathlib.Path('.'), part)[0], trees(OUT, part)[0]
        for f in old.rglob('*.java'):
            to = new / f.relative_to(old)
            if not to.exists() or f.read_bytes() != to.read_bytes(): changed.add(f.stem)
    ported, api = pathlib.Path('port/coremod-api'), 'loader/src/coremodApi/java'
    for f in ported.rglob('*.java'):
        was, now = (pathlib.Path(u) / api / f.relative_to(ported) for u in ('upstream', upstream))
        if not now.exists() or not was.exists() or was.read_text(encoding='utf-8') != now.read_text(encoding='utf-8'): changed.add(f.stem)
    rows = []
    for l in pathlib.Path('port/FIXES.md').read_text(encoding='utf-8').split('\n'):
        cells = [c.strip() for c in l.strip('|').split('|')]
        hit = [n for n in re.findall('`(\\w+)`', cells[-1]) if n in changed] if l.startswith('|') and len(cells) == 3 else []
        if hit: rows.append((cells[0], cells[1], hit))
    return rows


def main(argv):
    if argv == ['--save']:
        for name, (part, _) in PARTS.items():
            old, new = trees(OUT, part)
            subprocess.run([JAVA, '-cp', 'build/update/build/try/tool', 'lcsub.Patches', 'save', old, new, f'port/patches/{name}'], check=True)
        return
    if not argv or argv[0].startswith('-') or not pathlib.Path(argv[0], 'src/main/java').is_dir(): sys.exit(__doc__)
    upstream = pathlib.Path(argv[0]).as_posix()
    if '--check' in argv:
        print('\n'.join(compile_(upstream, skip=True)))
        return
    # the two versions keep their files apart, so they run side by side
    with cf.ThreadPoolExecutor(2) as ex:
        pinned = ex.submit(compile_) if stale() else None
        opened = access(upstream)
        first = compile_(upstream)
    if pinned:
        print('pinned version (rules or patches changed since the last time):')
        print('\n'.join('  ' + l for l in pinned.result()))
    print(f'{upstream}:')
    print(f'  access transformer: {opened} new lines')
    print('\n'.join('  ' + l for l in first))
    shutil.rmtree(OUT / 'conflicts', ignore_errors=True)
    todo = [(part, f) for part, report in PARTS.values() for f in rejected(OUT / report)]
    if todo:
        with cf.ThreadPoolExecutor(6) as ex: done = list(ex.map(lambda t: merge(*t), todo))
        left = [(f, n) for f, n in done if n]
        print(f'merged {len(done) - len(left)} of {len(done)} files with rejected hunks; conflicts in build/update/conflicts:')
        for f, n in left: print(f'  {n:3} {f}')
        if len(left) < len(done): print('\n'.join('  ' + l for l in compile_(upstream, skip=True) if l.startswith('==')))
    gone = sorted(unused(OUT) - unused(pathlib.Path('.')))
    print(f'{len(gone)} rules had a place before and have none now (upstream changed or dropped it; text rules fail without an error):')
    for g in gone: print('  ' + g)
    for name, (_, report) in PARTS.items():
        f = OUT / report / 'patches-missing-target.txt'
        for l in f.read_text(encoding='utf-8').split('\n') if f.exists() else ():
            if l: print(f'patched file is gone: {name} {l}')
    was, now = absent(pathlib.Path('.')), absent(OUT)
    new = [now[k] for k in now if k not in was]
    print(f'{len(new)} new references to layers that are left out, and what stands in for them (they compile; check that the value does no harm):')
    for l in new: print('  ' + '  =>  '.join(' '.join(x.split())[:150] for x in l.split('\t')))
    fixes = own_fixes(upstream)
    print(f'{len(fixes)} fixes of our own (port/FIXES.md) in files upstream changed; drop the ones upstream has now:')
    for what, mods, files in fixes: print(f"  {what}  [{', '.join(files)}]  check with: {mods}")
    print('errors by cause: build/update/build/try/{runtime,loader}.report')


if __name__ == '__main__': main(sys.argv[1:])
