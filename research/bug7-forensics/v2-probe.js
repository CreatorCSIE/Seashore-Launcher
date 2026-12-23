// 预检：烘焙表缺 jar.sha1 的 137 条在 betacraft v2 jsons 的可达性与字段完整度
const fs = require('fs');
const https = require('https');

const bake = JSON.parse(fs.readFileSync('e:/4k/github-projects/Seashore-Launcher/ZalithLauncher/src/main/assets/game/legacy_version_archive.json', 'utf8'));
const missing = bake.entries.filter(e => e.jar && !e.jar.sha1).map(e => e.id);
console.log('缺 sha1 条目数:', missing.length);

function fetchJson(url, timeoutMs = 20000) {
  return new Promise((resolve) => {
    const req = https.get(url, { timeout: timeoutMs }, res => {
      if (res.statusCode !== 200) { res.resume(); resolve({ status: res.statusCode }); return; }
      let buf = '';
      res.on('data', d => buf += d);
      res.on('end', () => { try { resolve({ status: 200, json: JSON.parse(buf) }); } catch { resolve({ status: 'parse-fail' }); } });
    });
    req.on('error', e => resolve({ status: 'err', msg: e.code || e.message }));
    req.on('timeout', () => { req.destroy(); resolve({ status: 'timeout' }); });
  });
}

(async () => {
  const results = {};
  const queue = [...missing];
  const workers = Array.from({ length: 8 }, async () => {
    while (queue.length) {
      const id = queue.shift();
      const r = await fetchJson(`https://files.betacraft.uk/launcher/v2/assets/jsons/${encodeURIComponent(id)}.json`);
      const c = r.json?.downloads?.client;
      results[id] = { status: r.status, sha1: c?.sha1 || null, size: c?.size || null, url: c?.url || null };
      process.stderr.write('.');
    }
  });
  await Promise.all(workers);
  fs.writeFileSync('e:/4k/github-projects/Seashore-Launcher/research/bug7-forensics/v2-probe-results.json', JSON.stringify(results, null, 1));
  const ok = Object.values(results).filter(r => r.sha1 && r.size).length;
  const noSha = Object.entries(results).filter(([, r]) => r.status === 200 && !r.sha1).map(([id]) => id);
  const bad = Object.entries(results).filter(([, r]) => r.status !== 200).map(([id, r]) => `${id}(${r.status})`);
  console.log('\n可回填(sha1+size):', ok);
  console.log('200但无client.sha1:', noSha.length, noSha.join(', ') || '-');
  console.log('不可达/非200:', bad.length, bad.join(', ') || '-');
})();
