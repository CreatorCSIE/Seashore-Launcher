// Bug7 B 方案回填：137 条缺 sha1 的 jar 全部从烘焙表原 url 实测 sha1+size，
// v2 清单 sha1 仅作交叉验证（不一致即报警，不写入）。
// 范围仅此 137 条（sha1+size 一并实测）；其余缺 size 不影响死循环，暂不动。
const fs = require('fs');
const http = require('http');
const https = require('https');
const crypto = require('crypto');

const BAKE = 'e:/4k/github-projects/Seashore-Launcher/ZalithLauncher/src/main/assets/game/legacy_version_archive.json';
const bake = JSON.parse(fs.readFileSync(BAKE, 'utf8'));
const probe = JSON.parse(fs.readFileSync('e:/4k/github-projects/Seashore-Launcher/research/bug7-forensics/v2-probe-results.json', 'utf8'));
const match = JSON.parse(fs.readFileSync('e:/4k/github-projects/Seashore-Launcher/research/bug7-forensics/v2-match-results.json', 'utf8'));

function getBuffer(url, timeoutMs = 120000) {
  return new Promise((resolve, reject) => {
    const mod = url.startsWith('https:') ? https : http;
    const req = mod.get(url, { timeout: timeoutMs }, res => {
      if (res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
        res.resume();
        return resolve(getBuffer(new URL(res.headers.location, url).href, timeoutMs));
      }
      if (res.statusCode !== 200) { res.resume(); return reject(new Error('HTTP ' + res.statusCode)); }
      const chunks = [];
      res.on('data', d => chunks.push(d));
      res.on('end', () => resolve(Buffer.concat(chunks)));
    });
    req.on('error', reject);
    req.on('timeout', () => { req.destroy(); reject(new Error('timeout')); });
  });
}

(async () => {
  const needSha = bake.entries.filter(e => e.jar && !e.jar.sha1);
  console.log('待实测回填:', needSha.length);
  const report = { ok: [], v2mismatch: [], failed: [] };

  const queue = [...needSha];
  const worker = async () => {
    while (queue.length) {
      const e = queue.shift();
      let buf;
      try {
        buf = await getBuffer(e.jar.url);
      } catch (err) {
        // 一次重试
        try { buf = await getBuffer(e.jar.url); }
        catch (err2) { report.failed.push(`${e.id}: ${err2.message}`); continue; }
      }
      const sha1 = crypto.createHash('sha1').update(buf).digest('hex');
      const v2sha = probe[e.id]?.sha1 || match[e.id]?.sha1 || null;
      if (v2sha && v2sha !== sha1) {
        report.v2mismatch.push(`${e.id}: actual=${sha1} v2=${v2sha}`);
      }
      e.jar.sha1 = sha1;
      e.jar.size = buf.length;
      report.ok.push(e.id);
      process.stderr.write('.');
    }
  };
  await Promise.all(Array.from({ length: 5 }, worker));

  console.log('\n实测回填成功:', report.ok.length);
  console.log('v2 交叉验证不一致:', report.v2mismatch.length, report.v2mismatch.join('\n') || '-');
  console.log('下载失败:', report.failed.length, report.failed.join('\n') || '-');

  if (report.v2mismatch.length === 0 && report.failed.length === 0) {
    fs.writeFileSync(BAKE, JSON.stringify(bake, null, 1).replace(/\n/g, '\n') + '\n');
    console.log('已写入烘焙表');
  } else {
    console.log('存在不一致/失败，未写入。请检查后重跑。');
  }
})();
