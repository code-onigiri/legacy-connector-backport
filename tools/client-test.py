#!/usr/bin/env python3
"""client-test.py [-Dname=value...] [JAR|FOLDER...]: starts an installed Forge 1.20.1 client (outside the development environment) with the built jar, the
upstream test mod and the given jars, in run-client. The window stays hidden and the game is silent and offline. The jars of a given folder go to
mods/1.7.10.

Without -D it runs upstream's client self test, which reports the missing textures and models on the title screen and quits. With
-Dlegacyconnector.screenshotTest=true it runs the screenshot test, whose pictures are in run-client/shots.
The libraries and assets come from the launcher's folder (MINECRAFT_DIR, by default %APPDATA%/.minecraft), which is only read. FORGE names the version,
LIMIT is the time in seconds, HEAP the memory, JAR the jar of the mod, GAME another game directory (a name in this repository, git ignores run-*)."""
import glob, json, os, shutil, subprocess, sys, time

root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
home = os.environ.get('MINECRAFT_DIR') or os.path.join(os.environ['APPDATA'], '.minecraft')
java = os.path.join(os.environ.get('JAVA17', r'C:\Program Files\Java\jdk-17'), 'bin', 'java.exe')
game, libraries = os.path.join(root, os.environ.get('GAME', 'run-client')), os.path.join(home, 'libraries')


def version(name):
    with open(os.path.join(home, 'versions', name, name + '.json'), encoding='utf-8') as f:
        return json.load(f)


def allowed(entry):
    """The rules of a library or an argument, for 64 bit Windows without the launcher's features."""
    ok = 'rules' not in entry
    for r in entry.get('rules', []):
        here = r.get('os', {})
        if 'features' not in r and here.get('name', 'windows') == 'windows' and here.get('arch', 'x86_64') == 'x86_64' and 'version' not in here:
            ok = r['action'] == 'allow'
    return ok


# the installer writes the client jar last: without it the version was never finished
installed = [n for n in sorted(os.listdir(os.path.join(home, 'versions'))) if n.startswith('1.20.1-forge-47.') and glob.glob(
    os.path.join(libraries, 'net', 'minecraftforge', 'forge', n.replace('forge-', ''), '*-client.jar'))]
if not installed:
    sys.exit('no Forge 1.20.1 client in ' + home)
forge = version(os.environ.get('FORGE') or installed[-1])
base = version(forge['inheritsFrom'])
paths = []
for lib in forge['libraries'] + base['libraries']:
    if allowed(lib) and not ('natives-windows-' in lib['name']):
        path = os.path.join(libraries, *lib['downloads']['artifact']['path'].split('/'))
        if path not in paths:
            paths.append(path)
missing = [p for p in paths if not os.path.exists(p)]
if missing:
    sys.exit('not installed: ' + ', '.join(missing))
paths.append(os.path.join(home, 'versions', base['id'], base['id'] + '.jar'))

jar = os.environ.get('JAR') or max(glob.glob(os.path.join(root, 'build', 'dist', 'legacyconnector-forge-*.jar')), key=os.path.getmtime)
properties = [a for a in sys.argv[1:] if a.startswith('-D')] or ['-Dlegacyconnector.clientSelfTest=true']
for name in ('mods', 'shots', 'crash-reports'):
    shutil.rmtree(os.path.join(game, name), ignore_errors=True)
os.makedirs(os.path.join(game, 'mods'))
for f in [jar, os.path.join(root, 'testmods', 'build', 'libs', 'LegacyTest-1.0-1.7.10.jar')] + [a for a in sys.argv[1:] if not a.startswith('-D')]:
    if os.path.isdir(f):
        shutil.copytree(f, os.path.join(game, 'mods', '1.7.10'), dirs_exist_ok=True)
    else:
        shutil.copy2(f, os.path.join(game, 'mods'))
options = os.path.join(game, 'options.txt')
if not os.path.exists(options):
    with open(options, 'w') as f:
        f.write('onboardAccessibility:false\nnarrator:0\npauseOnLostFocus:false\nskipMultiplayerWarning:true\ntutorialStep:none\nsoundCategory_master:0.0\nrenderDistance:8\n')
config = os.path.join(game, 'config', 'fml.toml')
if not os.path.exists(config):  # the early loading window would show before the mod can hide it
    os.makedirs(os.path.dirname(config), exist_ok=True)
    with open(config, 'w') as f:
        f.write('earlyWindowControl = false\n')
log = os.path.join(game, 'logs', 'latest.log')
if os.path.exists(log):
    os.remove(log)

values = {'version_name': base['id'], 'library_directory': libraries.replace('\\', '/'), 'classpath_separator': ';'}
def fill(text):
    for k, v in values.items():
        text = text.replace('${' + k + '}', v)
    return text
command = [java, '-Xmx' + os.environ.get('HEAP', '4G'), '-Dfile.encoding=UTF-8', '-Djava.library.path=' + os.path.join(game, 'natives'),
           '-Dlegacyconnector.testWindow=hidden'] + properties
command += [fill(a) for a in forge['arguments']['jvm'] if isinstance(a, str)] + ['-cp', ';'.join(paths), forge['mainClass']]
command += ['--username', 'Dev', '--version', forge['id'], '--gameDir', game, '--assetsDir', os.path.join(home, 'assets'), '--assetIndex', base['assetIndex']['id'],
            '--uuid', '380df991f603344ca090369bad2a924a', '--accessToken', '0', '--userType', 'legacy', '--versionType', 'release']
command += [a for a in forge['arguments']['game'] if isinstance(a, str)]
started = time.time()
with open(os.path.join(game, 'console.txt'), 'w', encoding='utf-8') as out:
    process = subprocess.Popen(command, cwd=game, stdout=out, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, env={**os.environ, 'ALSOFT_DRIVERS': 'null'})
    try:
        code = process.wait(float(os.environ.get('LIMIT', '300')))
    except subprocess.TimeoutExpired:
        process.kill()
        process.wait()
        code = 'the time limit'
print('client ended with', code, 'after', round(time.time() - started), 's')
if os.path.exists(log):
    with open(log, encoding='utf-8', errors='replace') as f:
        for line in f:
            if any(k in line for k in ('SELF TEST', 'Screenshot test', 'missing texture', 'missing model')):
                print(line.rstrip()[:300])
