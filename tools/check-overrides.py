"""check-overrides.py DUMP_DIR: lists the generated files that replace a file 1.20.1 has itself (client jar and sounds).

Upstream makes copies and compositions of what 1.21.1 no longer has under the old name. 1.20.1 often still has the file, and the generated pack
comes before the game's own. DUMP_DIR is written by a client started with -Dlegacyconnector.dumpPacks=DUMP_DIR (tools/client-test.py passes it on).
assets/minecraft/atlases/*.json are no problem: the game merges them over all packs."""
import json, os, sys, zipfile

cache = os.path.expanduser('~/.gradle/caches/forge_gradle/')
own = set(zipfile.ZipFile(cache + 'minecraft_repo/versions/1.20.1/client.jar').namelist())
with open(cache + 'assets/indexes/5.json') as index:
    own |= {'assets/' + name for name in json.load(index)['objects']}

found = 0
for pack in sorted(os.listdir(sys.argv[1])):
    root = os.path.join(sys.argv[1], pack)
    for folder, _, files in os.walk(root):
        for file in files:
            path = os.path.relpath(os.path.join(folder, file), root).replace(os.sep, '/')
            if path in own and not path.startswith('assets/minecraft/atlases/'):
                found += 1
                print(f'{pack}: {path}')
print(f'{found} file(s) of the game replaced')
