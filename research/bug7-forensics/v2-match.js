// 12 条 v2 404 缺口的精确对账：
// 下载烘焙表原 url 的 jar 自算 sha1 → 全量拉 v2 jsons 建 sha1 反查表 → 匹配
const fs = require('fs');
const https = require('https');
const crypto = require('crypto');
const http = require('http');

const bake = JSON.parse(fs.readFileSync('e:/4k/github-projects/Seashore-Launcher/ZalithLauncher/src/main/assets/game/legacy_version_archive.json', 'utf8'));
const targets = ['a1.2.0','b1.6-test_build_3','b1.3-pcgamer_demo','b1.9-pre4-1434','12w05a-1454','12w05a-1542','12w32a-1533','13w02a-101431','13w02a-110047','13w04a-281033','13w04a-241349','1.5-pre-121034'];
const names = fs.readFileSync('e:/4k/github-projects/Seashore-Launcher/research/bug7-forensics/v2-names.txt', 'utf8').trim().split(/\r?\n/).map(decodeURIComponent);

function get(url, binary = false, timeoutMs = 60000) {
  return new Promise((resolve, reject) => {
    const mod = url.startsWith('https:') ? https : http;
    const req = mod.get(url, { timeout: timeoutMs }, res => {
      if (res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
        res.resume();
        return resolve(get(new URL(res.headers.location, url).href, binary, timeoutMs));
      }
      if (res.statusCode !== 200) { res.resume(); return reject(new Error('HTTP ' + res.statusCode)); }
      const chunks = [];
      res.on('data', d => chunks.push(d));
      res.on('end', () => resolve(binary ? Buffer.concat(chunks) : Buffer.concat(chunks).toString('utf8')));
    });
    req.on('error', reject);
    req.on('timeout', () => { req.destroy(); reject(new Error('timeout')); });
  });
}

(async () => {
  // 1) v2 全量 sha1 反查表
  const sha2v2 = {};
  const q = [...names];
  await Promise.all(Array.from({ length: 10 }, async () => {
    while (q.length) {
      const n = q.shift();
      try {
        const j = JSON.parse(await get(`https://files.betacraft.uk/launcher/v2/assets/jsons/${encodeURIComponent(n)}.json`));
        const c = j.downloads?.client;
        if (c?.sha1) (sha2v2[c.sha1] ||= []).push({ v2id: n, url: c.url, size: c.size });
      } catch (e) { console.log('v2 fetch fail:', n, e.message); }
    }
  }));
  console.log('v2 反查表条目:', Object.keys(sha2v2).length);

  // 2) 12 条目标 jar 自算哈希
  const out = {};
  for (const id of targets) {
    const e = bake.entries.find(x => x.id === id);
    const url = e?.jar?.url;
    if (!url) { out[id] = { error: 'no url in bake' }; continue; }
    try {
      const buf = await get(url, true);
      const sha1 = crypto.createHash('sha1').update(buf).digest('hex');
      const match = sha2v2[sha1];
      out[id] = { sha1, size: buf.length, v2match: match || null };
      console.log(id, '->', sha1, buf.length, match ? 'MATCH v2:' + match.map(m => m.v2id).join('/') : 'NO MATCH');
    } catch (err) {
      out[id] = { error: err.message };
      console.log(id, 'DOWNLOAD FAIL:', err.message);
    }
  }
  fs.writeFileSync('e:/4k/github-projects/Seashore-Launcher/research/bug7-forensics/v2-match-results.json', JSON.stringify(out, null, 1));
})();
