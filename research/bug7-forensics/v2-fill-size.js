// 补 66 条有 sha1 缺 size 的 size（从 v2 json 元数据取；sha1 一致性顺带复核）
const fs = require('fs');
const https = require('https');

const BAKE = 'e:/4k/github-projects/Seashore-Launcher/ZalithLauncher/src/main/assets/game/legacy_version_archive.json';
const bake = JSON.parse(fs.readFileSync(BAKE, 'utf8'));
const targets = bake.entries.filter(e => e.jar && e.jar.sha1 && !e.jar.size);
console.log('缺 size 待补:', targets.length);

function getJson(url, timeoutMs = 30000) {
  return new Promise((resolve, reject) => {
    const req = https.get(url, { timeout: timeoutMs }, res => {
      if (res.statusCode !== 200) { res.resume(); return reject(new Error('HTTP ' + res.statusCode)); }
      let buf = '';
      res.on('data', d => buf += d);
      res.on('end', () => { try { resolve(JSON.parse(buf)); } catch (e) { reject(e); } });
    });
    req.on('error', reject);
    req.on('timeout', () => { req.destroy(); reject(new Error('timeout')); });
  });
}

(async () => {
  const filled = [], shaMismatch = [], missed = [];
  const queue = [...targets];
  await Promise.all(Array.from({ length: 8 }, async () => {
    while (queue.length) {
      const e = queue.shift();
      try {
        const j = await getJson(`https://files.betacraft.uk/launcher/v2/assets/jsons/${encodeURIComponent(e.id)}.json`);
        const c = j.downloads?.client;
        if (!c?.size) { missed.push(e.id); continue; }
        if (c.sha1 && c.sha1 !== e.jar.sha1) { shaMismatch.push(`${e.id}: bake=${e.jar.sha1} v2=${c.sha1}`); continue; }
        e.jar.size = c.size;
        filled.push(e.id);
      } catch { missed.push(e.id); }
      process.stderr.write('.');
    }
  }));
  console.log('\n已补 size:', filled.length);
  console.log('sha1 与 v2 不一致(未动):', shaMismatch.length, shaMismatch.join('\n') || '-');
  console.log('v2 无对应/失败(未动):', missed.length, missed.join(', ') || '-');
  fs.writeFileSync(BAKE, JSON.stringify(bake, null, 1) + '\n');
  console.log('已写入');
})();
