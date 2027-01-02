'use strict';
const fs = require('node:fs');
const path = require('node:path');
const { spawn } = require('node:child_process');

/** 공식 마인크래프트 런처를 여는 명령. 앞에서부터 차례로 시도한다. */
function commands(platform = process.platform, env = process.env) {
  if (platform === 'win32') {
    const exe = [env['ProgramFiles(x86)'], env.ProgramFiles].filter(Boolean).map((p) => path.win32.join(p, 'Minecraft Launcher', 'MinecraftLauncher.exe'));
    return [...exe.map((e) => ({ file: e, args: [], needs: e })), { file: 'explorer.exe', args: ['shell:AppsFolder\\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft'] }];
  }
  if (platform === 'darwin') return [{ file: 'open', args: ['-a', 'Minecraft'] }];
  return [{ file: 'minecraft-launcher', args: [] }];
}

function run(c) {
  return new Promise((resolve) => {
    const p = spawn(c.file, c.args, { detached: true, stdio: 'ignore' });
    p.once('error', () => resolve(false));
    p.once('spawn', () => {
      p.unref();
      resolve(true);
    });
  });
}

async function openMinecraft(list = commands()) {
  for (const c of list) {
    if ((!c.needs || fs.existsSync(c.needs)) && (await run(c))) return true;
  }
  return false;
}

module.exports = { openMinecraft, commands };
