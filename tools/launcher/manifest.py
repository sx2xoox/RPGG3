"""런처가 읽는 배포 목록을 만든다.

    python3 tools/launcher/manifest.py 0.1.0 build/libs/rift-0.1.0.jar > manifest.json
"""
import hashlib
import json
import re
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def main(version, jar):
    p = dict(re.findall(r'^(\w+)=(.+)$', (ROOT / 'gradle.properties').read_text(), re.M)); jar = Path(jar); own = jar.read_bytes()
    api = p['fabric_api_version']; url = f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api}/fabric-api-{api}.jar'
    lib = urllib.request.urlopen(url, timeout=60).read()
    one = lambda name, u, b: {'path': f'mods/{name}', 'url': u, 'size': len(b), 'sha256': hashlib.sha256(b).hexdigest()}
    print(json.dumps({'version': version, 'minecraft': p['minecraft_version'], 'loader': p['loader_version'], 'files': [
        one('rift.jar', f'https://github.com/sx2xoox/RPGG3/releases/download/v{version}/{jar.name}', own), one('fabric-api.jar', url, lib)]}, indent=2))


if __name__ == '__main__':
    main(*sys.argv[1:])
