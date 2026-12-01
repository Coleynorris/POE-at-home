"""Runs one script of the game-art pipeline (C:/Projects/poe-extract/scripts) by its name.

Usage:
    python -X utf8 tools/agent-loop/run-script.py <script>.py [its arguments...]

The loop's permission list is built when the loop starts, one rule per script that exists then, so a
script written during a run (a new exporter a spec asks for) could not be run until the loop
restarted. This runner has one fixed rule, so any script in that folder runs through it, including
one made a minute ago. Only a bare file name of that folder is accepted: no path, no other folder.
The script runs with this same Python, in UTF-8 mode, from the current folder, and its exit code is
passed on.
"""
import os
import re
import subprocess
import sys

SCRIPTS = 'C:/Projects/poe-extract/scripts'


def main():
    if len(sys.argv) < 2:
        print(__doc__.strip())
        print('\nScripts:', ', '.join(sorted(n for n in os.listdir(SCRIPTS) if n.endswith('.py'))))
        return 2
    name = sys.argv[1]
    if not re.fullmatch(r'[A-Za-z0-9_-]+\.py', name):
        print(f'run-script: "{name}" is not a bare script name like export_particles.py', file=sys.stderr)
        return 2
    path = os.path.join(SCRIPTS, name)
    if not os.path.isfile(path):
        print(f'run-script: {path} does not exist', file=sys.stderr)
        return 2
    return subprocess.call([sys.executable, '-X', 'utf8', path] + sys.argv[2:])


if __name__ == '__main__':
    sys.exit(main())
