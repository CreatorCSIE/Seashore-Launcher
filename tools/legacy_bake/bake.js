#!/usr/bin/env node
/**
 * 批 C 烘焙表生成脚本（案卷 zl2-rebase-delta.md §8.11-1 的权威实现，node ≥18 一次性可重跑）。
 *
 * 产出：ZalithLauncher/src/main/assets/game/legacy_version_archive.json
 * 输入（全部落 cache/ 可重跑，cache 不进 git）：
 *   - Betacraft version_list.txt（290 行，反引号分隔 id`otherName`compileMs`releaseMs`[protocol]）
 *   - 每版本 .info（Java properties，v1 ReleaseJson 字段集）
 *   - Mojang version_manifest_v2.json（撞名遮蔽/让位判据 + 官方 jar sha1 免费内嵌）
 *   - 探测集 jar 本体（era ∈ pre-classic/classic/4k/indev/infdev）：zip 条目探测 appletClass /
 *     main-vs-applet 形态（§8.7「构建期探测、安装期零探测」纪律），顺带得 sha1/size
 *
 * 纪律：
 *   - launch-method 键控主类推导（Attic info.ts 表照抄）；未映射值显式报错，
 *     仅当该 id 撞 manifest 非 old 型（1.0+ 官方让位、注定不注入）才允许跳过。
 *   - assetIndex 全表钉 pre-1.6（★偏离 §8.7 per-entry：BC v2 索引 objects 不在 Mojang CDN，
 *     ZL2 对象下载面只认 piston-data；per-era 索引是体积优化非正确性，挂后单）。
 *   - manifestAliases 14 行 = §8.10 表（全部 sha1 复核钉死），烘焙期校验 BC 条目在场。
 */
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { execFileSync } = require('node:child_process');

const BC_BASE = 'https://files.betacraft.uk/launcher/assets';
const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';

const ROOT = path.resolve(__dirname, '..');
const CACHE = path.join(ROOT, 'legacy_bake', 'cache');
const OUT = path.resolve(
  __dirname,
  '../../ZalithLauncher/src/main/assets/game/legacy_version_archive.json'
);

// ---------------------------------------------------------------- 数据表（案卷/Attic 钉版）

/** Attic packages/runtime/src/info.ts L27-39 照抄。 */
const LAUNCH_METHOD_MAIN_CLASS = {
  preclassic: 'uk.betacraft.legacyfix.applet.AppletLauncher',
  classic12a: 'uk.betacraft.legacyfix.applet.AppletLauncher',
  classic: 'uk.betacraft.legacyfix.applet.AppletLauncher',
  ClassicWithSaving: 'uk.betacraft.legacyfix.applet.AppletLauncher',
  Classic15aWithSaving: 'uk.betacraft.legacyfix.applet.AppletLauncher',
  ClassicMpWithSaving: 'uk.betacraft.legacyfix.applet.AppletLauncher',
  '4k': 'uk.betacraft.legacyfix.applet.AppletLauncher',
  indev: 'net.minecraft.client.Minecraft',
};

/** Attic packages/runtime/src/launch.ts L112-114 照抄（4k jar 仅含 M.class）。 */
const APPLET_CLASS_BY_METHOD = { '4k': 'M' };

/** Attic betacraft.ts ERA_TABLE/DATE_FIXUPS/ERA_FIXUPS 照抄（compile 口径）。 */
const ERA_TABLE = [
  { from: 0, era: 'pre-classic' },
  { from: Date.UTC(2009, 4, 17), era: 'classic' },
  { from: Date.UTC(2009, 11, 23), era: 'indev' },
  { from: Date.UTC(2010, 1, 27), era: 'infdev' },
  { from: Date.UTC(2010, 5, 28), era: 'alpha' },
  { from: Date.UTC(2010, 11, 20), era: 'beta' },
  { from: Date.UTC(2011, 10, 14), era: 'release' },
];
const DATE_FIXUPS = {
  'b1.2_02-dev-20110517': Date.UTC(2011, 4, 17),
  // ★史实核正（用户核查日期 2026-12-26；时刻取 BetterJSONs 真值 2013-03-22T18:54:18Z）
  '2.0-preview': 1363978458000,
};
const ERA_FIXUPS = [
  { prefix: '4k-', era: '4k' },
  { prefix: 'inf-', era: 'infdev' }, // ★BC id 前缀=代码族 era 权威声明，date 锚不得越权（inf-20100629/0630×3 误归 alpha 修正；与运行期 eraForListEntry 前缀优先同模型）
  { prefix: '1.0.0-rc', era: 'beta' }, // 口径：rc 属 beta 段（发布候选）；release 锚只吃 tominecon/1.0.0 起
];

/** manifest 现量已删 13w16a 前周快照，且 1.0.0 官方 id 写作 "1.0"——同构建异形名让位表。
 *  ★2.0 彩版三条对 unlist 表官方下划线 id（jar sha1 逐一相等）；bake 面 manifestById 不含
 *  unlist，此三行仅同源记账，实际拦截在运行期 LegacyArchive.MANIFEST_EQUIV。 */
const MANIFEST_EQUIV = {
  '1.0.0': '1.0',
  '2.0-red': '2.0_red',
  '2.0-blue': '2.0_blue',
  '2.0-purple': '2.0_purple',
  // sha1 级去重别名（对账轮 2026-12-26，与 LegacyArchive.kt 同源）
  '12w05a-1542': '12w05a',
  '12w17a-1424': '12w17a',
  '12w32a-1533': '12w32a',
  '12w39a-1243': '12w39a',
  '13w02a-101431': '13w02a',
  '13w03a-1647': '13w03a',
  '13w04a-241349': '13w04a',
  '13w05a-1538': '13w05a',
  '13w06a-1636': '13w06a',
  '13w12~-1439': '13w12~',
};

/** §8.10 别名总表：manifestId → bcId（全部 sha1 复核钉死，烘焙期校验 bcId 在场）。 */
const MANIFEST_ALIASES = [
  { manifestId: 'rd-132211', bcId: 'pc-132011' },
  { manifestId: 'rd-132328', bcId: 'pc-132128' },
  { manifestId: 'rd-160052', bcId: 'pc-152252' },
  { manifestId: 'rd-161348', bcId: 'pc-161148' },
  { manifestId: 'rd-20090515', bcId: 'pc-161148' }, // 一 BC 条目双 manifest 别名
  { manifestId: 'c0.30_01c', bcId: 'c0.30-c-1900-renew' },
  { manifestId: 'c0.0.11a', bcId: 'c0.0.12a-dev' },
  { manifestId: 'c0.0.13a', bcId: 'c0.0.13a-dev' },
  { manifestId: 'b1.4', bcId: 'b1.4-1634' },
  { manifestId: 'b1.3b', bcId: 'b1.3-1750' },
  { manifestId: 'a1.2.1', bcId: 'a1.2.1_01' },
  { manifestId: 'a1.2.2a', bcId: 'a1.2.2-1624' },
  { manifestId: 'a1.2.2b', bcId: 'a1.2.2-1938' },
  { manifestId: 'a1.2.3_01', bcId: 'a1.2.3_01-0958' },
];

/** §8.11 构件面：Releases 端点为产品事实源（本地 build/libs 件 zip 时间戳不同，勿混用——
 *  ★2026-12-20 发版后已对账：本块 sha1/size=GitHub Release 附件实测值，非本地产物）。
 *  ★§8.12 装机实证：attic.10 的 iconnoop 补丁把 lwjglx Display.setIcon（返回 int）改成
 *  无返回值 → VerifyError 崩游戏线程；模板挂 -Dlf.iconnoop 起必须 ≥26.12-attic.11
 *  （setBody 分返回类型修复，桌面影响面=零，用户已发版 0ca46e6）。
 *  ★§8.13 ViewportSeedPatch（viewport-seed，pre-loop 视口初值播种，Android 平台门）
 *  .12 装机回归 classic 崩（insertAfter×astore_0 handler 验证器拒收），35308f1 改中段插桩修，
 *  随 `26.12-attic.13` 发版；本块 sha1/size=该 Release 附件实测值（sha256 与 GitHub digest 对账一致）。
 *  ★§8.13 真机复判翻案：Quit 冻结根因=退出三件套被 lf.deawt.disable 连坐（链回归），
 *  ExitAfterRunPatch 拆分修复随 `26.12-attic.14` 发版；本块改钉 .14 附件实测值
 *  （sha1 `76c48460…`/1128970B，sha256 与 GitHub digest 对账一致，jar 内含 ExitAfterRunPatch.class）。
 *  ★Bug6（inf-20100629/0630 freeze，案卷 workorder-bug6-9-batch.md）：
 *  EdtTeardownPatch（crash panel 转 EDT + join 超时 isAlive 守卫）随 `26.12-attic.15` 发版
 *  （7e15428）；本块曾钉 .15 附件实测值（sha1 `93766f76…`/1137549B）。
 *  ★§Bug6 改判轮（2026-12-23）：根因改判=AppletLauncher 双开（--appletClass 显式成功后
 *  fall-through 候选循环再实例化；病态下界=inf-20100624 的 crash-panel catch）；
 *  `26.12-attic.16` = 双开修复（显式成功即 return）+ EdtTeardownPatch 仅留 Part A（撤 B/C）。
 *  本块改钉 .16 附件实测值（sha1 `9a65c14e…`/1135451B，launch() 字节码 ifne→return 与
 *  EdtTeardownPatch 仅剩 Part A 均已 javap 复核）。 */
const LEGACYFIX = {
  name: 'uk.betacraft:legacyfix:26.12-attic.16',
  version: '26.12-attic.16',
  url: 'https://github.com/CreatorCSIE/legacyfix-attic/releases/download/26.12-attic.16/legacyfix-26.12-attic.16.jar',
  sha1: '9a65c14e3166b73607128d54c9c845b3a463bf95',
  size: 1135451,
};

/** LMC（LegacyMCLocalization）汉化 agent 构件块（案卷 §8.9，批 E）。
 *  ★钉 v0.3.0 发版件实测值（2026-12-26 下载对账）：1,404,999B，
 *  sha1 `47962d5a…`，sha256 `0c71cd64…` 与 GitHub digest 一致；内置 26 语词典。
 *  消费面：安装通道按 LmcGate 白名单注入 libraries 下载任务 + 启动装配挂
 *  第二条 -javaagent（jar 不入游戏 classpath）。 */
const LMC = {
  name: 'com.legacymc:l10n-agent:0.3.0',
  version: '0.3.0',
  url: 'https://github.com/CreatorCSIE/LegacyMCLocalization/releases/download/v0.3.0/l10n-agent.jar',
  sha1: '47962d5affe13fd0df6dd5c4966b0f3a4e22fbd4',
  size: 1404999,
};

/** 全表钉 pre-1.6（QCL legacy_launch_template.json 同值，Mojang 官方件）。 */
const ASSET_INDEX = {
  id: 'pre-1.6',
  sha1: '3d8e55480977e32acd9844e545177e69a52f594b',
  size: 74091,
  url: 'https://launchermeta.mojang.com/v1/packages/3d8e55480977e32acd9844e545177e69a52f594b/pre-1.6.json',
};

/** 探测集：这些 era 必须下 jar 做 zip 条目探测；beta+ 信任 Minecraft.main（实证）。
 *  ★alpha 不可信任（Bug12 定罪，见 4.5 节）：a1.0.6 前无 main，界内条目走 AppletLauncher 容器。
 *  另按 id 前缀补探 in-/inf- 系——ERA_TABLE 日期分桶会把 inf-20100627+ 划进 alpha 桶（Attic 同源边界），
 *  该代 jar 形态仍可能仅 Applet，必须探测归位。 */
const PROBE_ERAS = new Set(['pre-classic', 'classic', '4k', 'indev', 'infdev']);
const PROBE_ID_PREFIX = /^(in|inf)-/;

/** Mojang objects url 免费内嵌 sha1（§8.11）：/v1/objects/<40hex>/ 路径段即 jar 本体 sha1。
 *  ⚠️ 严禁拿 manifest Version.sha1 顶替——那是版本 json 文件的哈希。 */
function objectSha1FromUrl(url) {
  const m = url.match(/\/objects\/([0-9a-f]{40})\//);
  return m ? m[1] : undefined;
}

// ---------------------------------------------------------------- 工具

function ensureDir(dir) {
  fs.mkdirSync(dir, { recursive: true });
}

async function fetchBuffer(url, { tries = 4 } = {}) {
  let last;
  for (let i = 0; i < tries; i++) {
    try {
      const res = await fetch(url, { redirect: 'follow' });
      if (res.status === 404) return { notFound: true };
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      return { buffer: Buffer.from(await res.arrayBuffer()) };
    } catch (e) {
      last = e;
      // QCL 过程纪律：http/https 双候选轮转
      if (url.startsWith('https://') && i === tries - 2) {
        url = 'http://' + url.slice('https://'.length);
      }
      await new Promise((r) => setTimeout(r, 500 * (i + 1)));
    }
  }
  throw new Error(`fetch failed: ${url}: ${last?.message}`);
}

async function fetchCached(name, url, { tries } = {}) {
  const file = path.join(CACHE, name);
  if (fs.existsSync(file) && fs.statSync(file).size > 0) return fs.readFileSync(file);
  const r = await fetchBuffer(url, { tries });
  if (r.notFound) return null;
  ensureDir(path.dirname(file));
  fs.writeFileSync(file, r.buffer);
  return r.buffer;
}

function sha1(buf) {
  return crypto.createHash('sha1').update(buf).digest('hex');
}

/** 最小 zip 中央目录解析：只取条目名（探测语义 = 类条目存在性，Attic wrapperDetector 同构）。 */
function zipEntryNames(buf) {
  const names = new Set();
  let eocd = -1;
  for (let i = buf.length - 22; i >= 0 && i > buf.length - 65557; i--) {
    if (buf.readUInt32LE(i) === 0x06054b50) { eocd = i; break; }
  }
  if (eocd < 0) throw new Error('not a zip (no EOCD)');
  const count = buf.readUInt16LE(eocd + 10);
  let off = buf.readUInt32LE(eocd + 16);
  for (let n = 0; n < count; n++) {
    if (buf.readUInt32LE(off) !== 0x02014b50) throw new Error('bad central dir');
    const nameLen = buf.readUInt16LE(off + 28);
    const extraLen = buf.readUInt16LE(off + 30);
    const commentLen = buf.readUInt16LE(off + 32);
    names.add(buf.toString('utf8', off + 46, off + 46 + nameLen));
    off += 46 + nameLen + extraLen + commentLen;
  }
  return names;
}

/** Java properties 宽松解析（.info 只有 `键:值` 单行形态，Attic/QCL 同口径）。 */
function parseInfo(text) {
  const props = {};
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    const m = line.match(/^([^:=]+)[:=](.*)$/);
    if (m) props[m[1].trim()] = m[2].trim();
  }
  return props;
}

function eraForDate(ms) {
  let era;
  for (const row of ERA_TABLE) if (ms >= row.from) era = row.era;
  return era;
}

// ---------------------------------------------------------------- 主流程

async function main() {
  ensureDir(path.join(CACHE, 'info'));
  ensureDir(path.join(CACHE, 'jars'));

  // 1. version_list.txt
  const listBuf = await fetchCached('version_list.txt', `${BC_BASE}/version_list.txt`);
  if (!listBuf) throw new Error('version_list.txt not found');
  fs.writeFileSync(path.join(CACHE, 'version_list.txt'), listBuf);
  const refs = [];
  for (const line of listBuf.toString('utf8').split(/\r?\n/)) {
    const trimmed = line.trim();
    if (!trimmed) continue;
    const f = trimmed.split('`');
    const id = f[0];
    if (!id) continue;
    let compile = Number(f[2]) > 0 ? Number(f[2]) : undefined;
    let release = Number(f[3]) > 0 ? Number(f[3]) : undefined;
    const fix = DATE_FIXUPS[id];
    if (fix !== undefined && compile === undefined && release === undefined) {
      compile = fix;
      release = fix;
    }
    let era = eraForDate(compile ?? release);
    for (const fx of ERA_FIXUPS) if (id.startsWith(fx.prefix)) era = fx.era;
    refs.push({ id, otherName: f[1] || undefined, compile, release, era, protocol: f[4] || undefined });
  }
  // -renew 继承基名（Attic parseVersionList 尾段同构）
  const byId = new Map(refs.map((r) => [r.id, r]));
  for (const r of refs) {
    if (!r.id.endsWith('-renew')) continue;
    const base = byId.get(r.id.slice(0, -'-renew'.length));
    if (base) { r.compile = base.compile; r.release = base.release; r.era = base.era; }
  }
  console.log(`version_list: ${refs.length} rows`);

  // 2. manifest
  const manifestBuf = await fetchCached('version_manifest_v2.json', MANIFEST_URL);
  const manifest = JSON.parse(manifestBuf.toString('utf8'));
  const manifestById = new Map(manifest.versions.map((v) => [v.id, v]));
  const isOld = (v) => v && (v.type === 'old_alpha' || v.type === 'old_beta');

  // 3. .info 抓取 + 合成字段
  const entries = [];
  const skipped = [];
  let cursor = 0;
  async function worker() {
    while (cursor < refs.length) {
      const ref = refs[cursor++];
      const infoUrl = `${BC_BASE}/jsons/${ref.id}.info`;
      const infoBuf = await fetchCached(path.join('info', `${safe(ref.id)}.info`), infoUrl, { tries: 3 });
      const mv = manifestById.get(ref.id) || manifestById.get(MANIFEST_EQUIV[ref.id]);
      const yields = !!mv && !isOld(mv); // 撞 manifest 非 old 型 → 官方优先，注定不注入
      if (!infoBuf) {
        if (yields || ref.era === 'release') { skipped.push({ id: ref.id, reason: 'info-404' }); continue; }
        throw new Error(`Missing .info for ${ref.id} (no manifest fallback)`);
      }
      const props = parseInfo(infoBuf.toString('utf8'));
      const method = props['launch-method'];
      let mainClass = props['main-class'] || LAUNCH_METHOD_MAIN_CLASS[method];
      // 软跳过面：release 段（1.0+，官方优先/长尾）或撞 manifest 非 old 型让位条目——
      // 数据缺口不拦烘焙（注定不注入或长尾）；old 段（<1.0，本表为唯一权威源）缺口显式报错。
      const soft = yields || ref.era === 'release';
      if (!mainClass) {
        if (soft) { skipped.push({ id: ref.id, reason: `launch-method unmapped: ${method}` }); continue; }
        throw new Error(`Unmapped launch-method "${method}" for ${ref.id}`);
      }
      const jarUrl = props['url'];
      if (!jarUrl) throw new Error(`No url: in .info for ${ref.id}`);
      entries.push({
        ref, props, infoUrl, jarUrl, mv, yields,
        launchMethod: method,
        mainClass,
        appletClass: APPLET_CLASS_BY_METHOD[method],
      });
    }
  }
  const safe = (s) => s.replace(/[^\w.-]/g, '_');
  await Promise.all(Array.from({ length: 8 }, worker));
  entries.sort((a, b) => refs.indexOf(a.ref) - refs.indexOf(b.ref));
  console.log(`info parsed: ${entries.length} kept, ${skipped.length} skipped`);
  for (const s of skipped) console.log(`  skip ${s.id}: ${s.reason}`);

  // 4. jar 探测（pre-classic/classic/4k 定 appletClass；indev/infdev 定 main-vs-applet；顺带 sha1/size）
  for (const e of entries) {
    const era = e.ref.era;
    if (!PROBE_ERAS.has(era) && !PROBE_ID_PREFIX.test(e.ref.id)) continue;
    const file = path.join(CACHE, 'jars', `${safe(e.ref.id)}.jar`);
    let buf = fs.existsSync(file) && fs.statSync(file).size > 1024 ? fs.readFileSync(file) : null;
    if (!buf) {
      const r = await fetchBuffer(e.jarUrl);
      if (r.notFound || !r.buffer || r.buffer.length < 1024 || r.buffer.readUInt32LE(0) !== 0x04034b50) {
        if (e.yields) { e.probeSkip = true; continue; }
        throw new Error(`Probe jar unusable: ${e.ref.id} @ ${e.jarUrl}`);
      }
      buf = r.buffer;
      fs.writeFileSync(file, buf);
    }
    e.jarSha1 = sha1(buf);
    e.jarSize = buf.length;
    const names = zipEntryNames(buf);
    const has = (fqcn) => names.has(`${fqcn.replace(/\./g, '/')}.class`);

    if (era === 'pre-classic') {
      // Attic probePreclassicEntry：rd 系仅 RubyDung 入口，--appletClass 唯一通道
      const cls = ['com.mojang.rubydung.RubyDung', 'com.mojang.minecraft.RubyDung'].find(has);
      if (!cls) throw new Error(`pre-classic ${e.ref.id}: no RubyDung entry in jar`);
      e.appletClass = cls;
    } else if (era === '4k') {
      if (!has('M')) throw new Error(`4k ${e.ref.id}: M.class absent`);
      e.appletClass = 'M';
    } else if (era === 'classic') {
      // §8.11：MinecraftApplet 双 FQCN 试名
      const cls = ['net.minecraft.client.MinecraftApplet', 'com.mojang.minecraft.MinecraftApplet'].find(has);
      if (!cls) throw new Error(`classic ${e.ref.id}: no MinecraftApplet FQCN in jar`);
      e.appletClass = cls;
    } else {
      // indev/infdev：Attic probeIndevEntry 同构——仅 Applet 形态改走 AppletLauncher 容器
      if (has('net.minecraft.client.Minecraft')) {
        e.mainClass = 'net.minecraft.client.Minecraft';
        e.appletClass = undefined;
      } else if (has('net.minecraft.client.MinecraftApplet')) {
        e.mainClass = 'uk.betacraft.legacyfix.applet.AppletLauncher';
        e.appletClass = 'net.minecraft.client.MinecraftApplet';
      } else {
        throw new Error(`${e.ref.id} (${era}): neither Minecraft nor MinecraftApplet class`);
      }
    }
  }

  // 4.5 ★Bug12（2026-12-31 活体定罪）：早期 alpha（<a1.0.6）无 Minecraft.main()——
  //     BC .info 对 a1.0.x 也照抄 launch-method:indev（→表导 Minecraft 直启），
  //     BC 桌面 v1 靠 Wrapper.loadClass 兜底探测救回，我方显式合成 json 无兜底
  //     → 装机启动报「找不到主类 Minecraft」。断代锚（verification-analysis 树，grep main）：
  //     src-minecraft-alpha-v1.0.5/net/minecraft/src/Minecraft.java=无 main；
  //     src-minecraft-alpha-v1.0.6_01/net/minecraft/client/Minecraft.java L?=有 main。
  //     修法=改走 AppletLauncher 容器：候选表首项 net.minecraft.client.MinecraftApplet
  //     （AppletLauncher.java L13；GameClasses.findMinecraftAppletClass 以 fields>0 过滤，L35）
  //     经 legacyfix 名映射命中混淆 jar 对应类，无需 --appletClass。
  //     纯混淆 jar（a.class）按名 zip 探测不可行，故用版本界数据规则而非 jar 探测。
  for (const e of entries) {
    if (e.ref.era !== 'alpha') continue;
    const m = /^a(\d+)\.(\d+)(?:\.(\d+))?/.exec(e.ref.id);
    if (!m) continue;
    const v = [Number(m[1]), Number(m[2] || 0), Number(m[3] || 0)];
    if (v[0] === 1 && v[1] === 0 && v[2] < 6) {
      e.mainClass = 'uk.betacraft.legacyfix.applet.AppletLauncher';
      e.appletClass = undefined; // 候选表自动，勿显式注入（a1.0.x Applet 类名可候选命中）
    }
  }

  // 5. manifest 遮蔽统计（45 同 id 撞名核对）+ 别名在场校验
  const masked = entries.filter((e) => e.mv && isOld(e.mv)).map((e) => e.ref.id);
  console.log(`masked (manifest old ids covered by BC): ${masked.length}`);
  for (const a of MANIFEST_ALIASES) {
    if (!entries.some((e) => e.ref.id === a.bcId)) throw new Error(`alias bcId absent: ${a.bcId}`);
    if (!manifestById.has(a.manifestId)) console.log(`  note: alias manifestId not in current manifest: ${a.manifestId}`);
  }

  // 6. 输出
  // ★重跑警告（批 E，2026-12-26 实证）：在册 json 的 alpha/beta/release 段 jar sha1/size
  // 是 Bug7 结账轮一次性补钉产物（137 条 url 实测 + v2 交叉、12 条哈希反查、66+1 条 size 补齐），
  // 本脚本无该回填逻辑——直接重跑会把 287/287 覆盖打回 ~150/287。增量改表请外科式编辑 json；
  // 全量重烘须先恢复补钉流程再跑。
  const out = {
    source: `Betacraft version_list snapshot via files.betacraft.uk, baked ${new Date().toISOString().slice(0, 10)}`,
    note: 'Seashore 老版本安装通道烘焙表（案卷 §8.10/§8.11）。old 段（id<1.0）本表遮蔽 Mojang manifest；1.0+ 段官方优先，消费端按 manifest 现量让位。assetIndex 全表钉 pre-1.6（★§8.11）。',
    count: entries.filter((e) => !e.probeSkip).length,
    legacyfix: LEGACYFIX,
    lmc: LMC,
    assetIndex: ASSET_INDEX,
    manifestAliases: MANIFEST_ALIASES,
    entries: entries.filter((e) => !e.probeSkip).map((e) => {
      const mv = e.mv;
      const jar = { url: e.jarUrl };
      const sha1v = e.jarSha1 || e.props['sha1'] || objectSha1FromUrl(e.jarUrl);
      if (sha1v) jar.sha1 = sha1v;
      if (e.jarSize) jar.size = e.jarSize;
      const entry = {
        id: e.ref.id,
        era: e.ref.era,
        launchMethod: e.launchMethod,
        mainClass: e.mainClass,
        jar,
        infoUrl: e.infoUrl,
      };
      if (e.ref.otherName) entry.otherName = e.ref.otherName;
      if (e.appletClass) entry.appletClass = e.appletClass;
      if (e.ref.compile) entry.compileDate = e.ref.compile;
      if (e.ref.release) entry.releaseDate = e.ref.release;
      if (e.ref.protocol) entry.protocol = e.ref.protocol;
      if (e.props['proxy-args']) entry.proxyArgs = e.props['proxy-args'].split(/\s+/);
      if (mv && isOld(mv)) entry.manifestId = mv.id; // 遮蔽对账锚（同 id 撞名 45 条）
      return entry;
    }),
  };
  ensureDir(path.dirname(OUT));
  fs.writeFileSync(OUT, JSON.stringify(out, null, 1) + '\n');
  console.log(`baked: ${OUT} (${out.count} entries)`);

  // 快速分布报表
  const dist = {};
  for (const en of out.entries) dist[en.era] = (dist[en.era] || 0) + 1;
  console.log('era distribution:', dist);
  const noSha = out.entries.filter((en) => !en.jar.sha1).length;
  console.log(`jar sha1 coverage: ${out.count - noSha}/${out.count}`);
}

main().catch((e) => { console.error('BAKE FAILED:', e.message); process.exit(1); });
