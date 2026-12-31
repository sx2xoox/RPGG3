'use strict';
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');

/** 공식 마인크래프트 런처가 쓰는 폴더. */
function minecraftDir(env = process.env, platform = process.platform, home = os.homedir()) {
  if (platform === 'win32') return path.join(env.APPDATA || path.join(home, 'AppData', 'Roaming'), '.minecraft');
  if (platform === 'darwin') return path.join(home, 'Library', 'Application Support', 'minecraft');
  return path.join(home, '.minecraft');
}

/** 공식 런처의 프로필 파일. 마이크로소프트 스토어판은 이름이 다르다. 한 번도 실행하지 않았으면 빈 배열. */
function profileFiles(dir) {
  return ['launcher_profiles.json', 'launcher_profiles_microsoft_store.json'].map((f) => path.join(dir, f)).filter((f) => fs.existsSync(f));
}

module.exports = { minecraftDir, profileFiles };
