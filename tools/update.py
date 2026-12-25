#!/usr/bin/env python3
"""What another version of upstream asks for, and the patches carried over to it.

  python tools/update.py <checkout of upstream>          converts, patches and compiles it beside the pinned version, prints what is left to do
  python tools/update.py <checkout of upstream> --check  after edits in build/update/**/patched/java, rules or compat classes: only compiles
  python tools/update.py --save                          writes build/update/**/patched/java back as port/patches

A patch that no longer applies is merged with the two versions of the converted file. What still conflicts is written with markers to
build/update/conflicts, and build/update/**/patched/java has upstream's side of it. Needs what tools/try-compile.sh needs.
"""
import concurrent.futures as cf
import os
import pathlib
import shutil
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
os.chdir(ROOT)
OUT = pathlib.Path('build/update')
PARTS = {'runtime': ('', 'build/try/runtime-report'), 'loader': ('loader/', 'build/try/loader-report')}
BASH = os.environ.get('LCFF_BASH') or ('C:/Program Files/Git/bin/bash.exe' if os.name == 'nt' else 'bash')
JAVA = os.environ.get('JDK21', 'C:/Program Files/Java/jdk-21') + '/bin/java'


def trees(base, part):
    return base / (part + 'build/converted/java'), base / (part + 'build/patched/java')


def compile_(upstream=None, skip=False):
    env = dict(os.environ)
    if upstream: env.update(UPSTREAM=upstream, TRY_OUT=OUT.as_posix())
    if skip: env['TRY_SKIP_CONVERT'] = '1'
    r = subprocess.run([BASH, 'tools/try-compile.sh'], env=env, capture_output=True, text=True, encoding='utf-8', errors='replace')
    if r.returncode: sys.exit(r.stdout + r.stderr)
    return [l for l in r.stdout.split('\n') if l.startswith(('==', 'patches', 'converted'))]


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
        if 0 <= r.returncode < 128 and (best is None or r.returncode < best[0]): best = (r.returncode, r.stdout, how)
    if best is None: return name, -1
    if best[0]:
        c = OUT / 'conflicts' / name
        c.parent.mkdir(parents=True, exist_ok=True)
        c.write_bytes(best[1])
        best = (best[0], subprocess.run(['git', 'merge-file', '-p', '--ours', *best[2], new / name, old / name, port / name], capture_output=True).stdout)
    (out / name).write_bytes(best[1])
    for left in ('.rej', '.orig'): (out / (name + left)).unlink(missing_ok=True)
    return name, best[0]


def unused(base):
    """A rule belongs to both parts, so it is unused when neither has a place for it."""
    return set.intersection(*(set((base / r / 'unused-rules.txt').read_text(encoding='utf-8').split('\n')) for _, r in PARTS.values()))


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
    if stale():
        print('pinned version (rules or patches changed since the last time):')
        print('\n'.join('  ' + l for l in compile_()))
    print(f'{upstream}:')
    first = compile_(upstream)
    print('\n'.join('  ' + l for l in first))
    shutil.rmtree(OUT / 'conflicts', ignore_errors=True)
    todo = [(part, f) for part, report in PARTS.values() for f in rejected(OUT / report)]
    if todo:
        with cf.ThreadPoolExecutor(6) as ex: done = list(ex.map(lambda t: merge(*t), todo))
        left = [(f, n) for f, n in done if n]
        print(f'merged {len(done) - len(left)} of {len(done)} files with rejected hunks; conflicts in build/update/conflicts:')
        for f, n in left: print(f'  {n:3} {f}')
        print('\n'.join('  ' + l for l in compile_(upstream, skip=True) if l.startswith('==')))
    gone = sorted(unused(OUT) - unused(pathlib.Path('.')))
    print(f'{len(gone)} rules had a place before and have none now (upstream changed or dropped it; text rules fail without an error):')
    for g in gone: print('  ' + g)
    for name, (_, report) in PARTS.items():
        f = OUT / report / 'patches-missing-target.txt'
        for l in f.read_text(encoding='utf-8').split('\n') if f.exists() else ():
            if l: print(f'patched file is gone: {name} {l}')
    print('errors by cause: build/update/build/try/{runtime,loader}.report')


if __name__ == '__main__': main(sys.argv[1:])
