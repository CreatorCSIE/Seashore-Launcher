# Seashore-Launcher — QCL 2（qcl2）首发判读

> 2026-12-29 落档。取证面：`<projects>/qcl2`（本机 clone，路径仅本机有效；Alpha 1.0.0，git log 仅两笔：
> `0e3fc3a QCL 2 · Alpha 1.0.0 — Android public test` + `ae89151 docs`）。
> 背景口径：坊间称启动器层由 GPT 6.3 重写；本卷以代码考古核其虚实。
> 前卷 = `qcl-android-shell.md`（QCL 1.5.7 调研 + 渲染线 §10-§21），本卷只记增量，定罪引用不重抄、给 §号。

## 0. 结论一句话

★ **重写的是壳（UI/文档/账户合规/迁移工具/汉化机制），案卷逐条定罪过的核心链路原封未动**；
且代码考古显示相当部分是搬运+缝补而非重写（QCL1 版本史注释、待删探针类原样在仓）。
对 Seashore：分叉理由原封成立（「减法」措辞已按 README Q5 口径修正，见 §3.1），§15 键盘通道 /
§16 LW 解耦 / gl4esquad 三张牌仍只有我们在打。
增量（2026-12-29，用户转述）：**原作者已同意我方单方面向 QCL2 提 PR**；且对 **legacyfix 启动链路**
方向作者**略表同意、尚未拍板**——实证级修复获得上游反哺面（射程界定见 §3.3）。

## 1. 换汤不换药清单（对照前卷定罪项）

### 1.1 启动语义仍绑死 launchwrapper（§16 整节定罪的原案）

- `QCL/src/main/assets/legacy_launch_template.json` L7：主类仍 `net.minecraft.launchwrapper.Launch`，
  `__ID__/__TIME__/__TYPE__/__SOURCE__/__LWVER__/__LWSHA1__` 占位符骨架形态不变（§2 判据原样）。
- `QCL/src/main/java/com/qcl/launcher/launcher/download/game/LegacyArchiveInstallTask.java` L415-477：
  仍按版本前缀分发 `AlphaVanillaTweaker` / `IndevVanillaTweaker`，LW 1.5/1.6 版本门（`launchWrapperVersionFor`）
  连踩坑注释都是 QCL1 原文。
- ★ §16「假注入成功」陷阱结构性保留：自定义 Tweaker 壳下第三方 `-javaagent` 注入面照样整条带崩。
  讽刺点：QCL2 自家汉化改用 `-agentpath` JVMTI（native 层，不经 LW transformer 链）绕开了自己的坑——
  **自家路走通，坑没填**。
- Seashore 拍板的「壳自拼 classpath 直调版本主类、与 launchwrapper 解耦」（§16 架构决策），QCL2 一步没走。

### 1.2 二层二进制补丁纪律未改（§3/§11）

- `tools/cacio_patch/`（README + `PatchCacio.java`）原样保留：cacio `CacioFileDialogPeer` NPE 仍走
  ASM 改类塞 `ResConfHack.jar` + `-Xbootclasspath/p` 排序覆盖。§11 判据「fork 补丁进源码、二层 patch 退役」
  在 QCL2 没有发生。

### 1.3 执行栈逐字节继承（README 自认）

- README「源码与许可」节原文：「**鼠标、触屏、虚拟按键、JNI、LWJGL 与渲染库沿用 QCL 1.7.6 正式版**，
  没有移植 QCL-CE 的输入或渲染」。
- `QCL/src/main/assets/app_runtime/` 仍是 caciocavallo + caciocavallo17 + java(jre8/17/21/25) +
  lwjgl333 + lwjgl341 + jna + pojav——§1 执行栈画像整建制。
- `settings.gradle`：rootProject 名都还叫 **"Quanta Craft Launcher"**（未改名）；模块簇
  `:QCL`/`:PojavLauncher`/`:FilePicker`/`:ZipTools`/`:ZipFileSystem`/`:Terracotta`，PojavLauncher 目录 413MB
  整搬。§5「Pojav 核心 + cacio + jre8 + lwjglx 正是远古所需，全保留」——全能定位不变，现代 loader
  九包（fabric/quilt/neoforge/forge/optifine/liteloader/modloader/cleanroom/babric，见
  `launcher/download/` 子包）全留，减法特化依旧不会来自上游。

### 1.4 数据层同源同件（§2）

- `QCL/src/main/assets/legacy_version_archive.json` L2：source 字段仍
  "Betacraft archive snapshot (files.betacraft.uk), captured **2026-09-13**"——与前卷同一份快照，未刷新；
  `otherName` 别名层、`sortTime=compileTime` 口径不变（消费方 `LegacyVersionArchive.java` 原样）。
- 模块簇 `LegacyArchiveInstallTask`/`LegacyVersionArchive`/`UnlistedVersions` 三名俱在（§5 分模块证据同件）。

### 1.5 ★ §15 键盘通道缺口：依旧缺失

- `QCL/src/main/java/com/qcl/launcher/launcher/launch/pojav/PojavMinecraftActivity.java` L319-334：
  `onKeyDown/onKeyUp` 只把 keyCode==4（返回键）在 mousePatch 开关下 hack 成鼠标左键；L340-351 的
  `InputDevice` 扫描只用于判「外接鼠标」决定返回键是否发 ESC(256)。
- 全仓 grep `SOURCE_KEYBOARD|KeyCharacterMap` 无物理键盘→VK/scancode 映射链路；
  `CallbackBridge.sendKeyPress` 调用方仅虚拟按键（InputBridge）、虚拟字符（LwjglCharSender）、返回键 ESC 三处。
- README 只提「外接鼠标和多人联机尚需验证」，对物理/蓝牙键盘只字未提。
- **判定：Seashore 立项需求（§15）QCL2 没接，键盘通道仍是我们的差异化牌。**

### 1.6 渲染面：gl4es 家族原班 + 修复反而倒退（§12/§13/§16）

- `launcher/launch/RendererPicker.java`：仍是 Krypton Wrapper / Holy GL4ES / VGPU(Zink) / VirGL /
  MobileGlues 第三方全家桶（L395-398 注释自述「内置渲染器里，Krypton Wrapper / Holy GL4ES / VGPU / Zink…」）。
- ★ 全仓 grep `Tessellator|TRIANGLE_MODE|GL_QUADS|quad`（Java 侧）= **0 命中**——QCL1 内置的
  GL4ES-Fix 表式离线改 jar 补丁（§16：`.orig` 备份实锤其存在）在 QCL2 **消失且无替代**。
  推测被「不改写游戏 JAR」的新洁癖顺手清掉（qcl2zh README 明言不碰 jar），但渲染修复一并陪葬——
  阴影三角/classic 色块在 QCL2 上原样复发且更没人管。
- §13「天花板论不成立、根因=gl4es 家族具体缺陷」的判读没有改变它的路线；它也没修。
  渲染器线（4c→C 层修复）独占性维持。

### 1.7 代码考古：「重写」露馅处

- 源码注释成片 QCL1 版本史（非新写者口吻）：
  - `uis/universal/setting/right/launcher/ExteriorSettingUI.java` L95「★★★ **1.5.0** 用户要求：主题色入口…」
  - `launch/RendererPicker.java` L275「从 **1.5.8** 起 MobileGlues 已经内置在 QCL 里」
  - `download/game/LegacyArchiveInstallTask.java` L415「★★★ **1.1.7/1.1.8**：按版本类型精确选择 tweaker」
    / L421「★★★ **1.3.8**：launchwrapper 版本也按类型选」
- `appletfix_src/qcl/MouseProbe.java`：2026-10-01 标注「**验证完成后删除本类与触发点**」的诊断探针
  原样在仓（§3 诊断先行文化的遗留物，QCL1 都没删的账带进 2）。
- **判读：搬运+缝补为主，GPT 重写面集中在 UI 壳/文档/新特性模块。**

## 2. 真正换了药的部分（公平记账）

1. **汉化机制换代（qcl2zh）**：`tools/qcl2zh/README.md` 自述 + `localization/` 包
   （`AgentFiles`/`ClassicChinese`/`LegacyFont`/`Payload`/`WorldStore` 等）——
   `-agentpath` 加载 native JVMTI agent（`native/zh.c` 的 `Agent_OnLoad`），在文本测宽/绘制/选档入口设
   **运行时断点**劫持，无 ClassFileLoadHook、无 ASM、无类替换、不改 jar、不写版本配置。
   数据面：174 原始客户端指纹（SHA-256 表）、1655 条静态文本、字模沿用 QCL1 位图资产
   （`convert/GlyphCompiler.java` 编译 `glyph_sizes.bin`/`glyph_XX.png`；`data/book.tsv` 自述
   「从旧 QCL 文本资料整理并校订」——§2 汉化资产数据表血脉的延续）。
   **定位：与 QCL1 jar 字节码补丁（§2）、Seashore LMC javaagent（lmc-agent-integration.md 拍板）并列的
   第三条路线**；JVMTI 断点路线的性能/稳定性（断点=安全点挂起）与可维护性值得开专题对照卷。
2. **远古存档面（新特性）**：多份快照/世界备份（`QCL2/snapshots`）、手动选档（25 Classic + 19 Indev，
   截至 20100223、20100227 起不接管——分界钉与我们版本取证口径兼容待核）、`play-*/pick-*` 面板交接协议、
   c0.24_st_03 暂停页 BCI 291 特判、`.mine` 反序列化白名单（只允本安装同客户端登记摘要的副本）。
3. **一代迁移**：`launcher/q2/`（`LibraryTransfer`/`StorageChoice`/`StorageLens`/`Toolbox`）——
   从 QCL1 数据根复制存档，账户/令牌/按键布局/渲染配置明确不导入。
4. **工程/合规外壳**：Microsoft 客户端 ID 未获批的离线启动免责（README/RELEASE_NOTES/
   `docs/qcl2/ACCOUNT_ACCESS.md` 三处口径一致）、更新清单 `docs/releases/qcl2_version.json`
   （包名/版本/摘要/签名核对后再装）、16KiB 页对齐挂账、签名证书指纹公示。
5. **多人联机**：`:Terracotta` 模块（burningtnt/Terracotta + EasyTier），README 限定「仅中国大陆地区使用」。

## 3. 对 Seashore 的含义

1. ★ **分叉必要性不因 QCL2 动摇**——但 ~~C 案论证（§5）原封成立~~ 措辞修正（2026-12-29 用户指正）：
   「版本减法/纯远古特化」是 QCL 基座时代（C 案）的论证，已被现路线取代——本仓 README L29「与 QCL 线的
   关系已成历史（归档 `qcl-base`）」+ Q5 口径「现代面随 ZL2 基座自然存在、不额外施工，非目标=不做施工
   承诺而非功能排除」。现行分叉论=**特化价值面收敛（Pre-Classic→b1.8/1.5.2）+ 现代面不施工**；
   QCL2 全能定位对此不构成威胁，§5 减法判例降为历史论证。
2. **差异化三张牌维持**：物理键盘通道（§15）、launchwrapper 解耦直调主类（§16）、gl4esquad/渲染修复
   （§12/§13）——QCL2 一张都没接，其中第三张反而倒退（QCL1 有表式补丁、2 没了）。
3. ★ **上游反哺通道开启（2026-12-29，用户转述）**——性质=**唯一形式是 PR**：我方可贡献更改，但
   无任何写权限/共建身份，合并闸门在作者手里；我们的实证修复首次有合法反哺面，与 legacyfix fork
   「PR 先行」纪律（§10 支配性论证）同款。射程界定：
   - **可 PR 面**：实证级单点修复——gl4esquad 语义（E2 双证痊愈）、键盘输入链路（§15 需求，QCL2 缺口）、
     cacio FileDialog 源码化（§11 判据）、s3 文件级 handler（§14 遗留）等。
   - **试探面（待作者拍板）**：**legacyfix 启动链路接入**——作者已**略表同意但尚未拍板**
     （2026-12-29 用户转述）。处置：先以 issue/草案 PR 探水，不做全量施工承诺；前置问题=§16
     「假注入成功」陷阱（AlphaVanillaTweaker 壳下第三方 agent 静默死，挂账③已提级）——作者若拍板，
     fork 侧注入面修复（LFTweaker 命中或直连路径重设计）必须先于链路 PR。
   - **不入 PR 面**：①launchwrapper 解耦/直调主类属架构级分叉（§16 拍板是 Seashore 产品定义使然；
     注：作者对 legacyfix 链的同意**不达**此层——接入 agent ≠ 拆 Tweaker，两条射程勿混）；
     ②~~版本减法与 QCL2 README 自身定位直接冲突~~ →**改判（2026-12-29 用户再指正）**：矛盾点不在 QCL2
     README，在**我方 README**——Q5 已明载现代面随 ZL2 基座自然存在、不做功能排除，「减法提案」我方
     自己就不持有，根本不存在可外提的减法 PR（见 §3.1 修正）；§5「减法提上游必被拒」判例仅对 QCL 基座
     时代有效。故不外提面实为①一条，减法条目从射程清单出清。
   - **纪律**：PR 内容以我方 fork/工单定稿为准，不因「可提 PR」反向调整 Seashore 架构决策；
     对外提交前按 §10 取证戒律给全锚（版本行为结论回 minecraft-verification-analysis 树）。
     PR-only 形态的三条推论：①**粒度=单点可独立评审/合并**，别指望整分支推入——射程清单里的修复
     按「一枚 PR 一个挂点」拆单；②**反哺以 merged 为事实线**，案卷记账区分三态（草案 PR / merged /
     被拒），提了≠上了；③对外构件自包含——GPL 血脉内无品牌资产可带，fork 发版轮出清（§16 待办：
     测试脚手架/探针类）是提 PR 的硬前置。
4. **基座纪律更新候选**：cherry-pick 源仍是 QCL1 活跃线（§6 纪律不变）；qcl2 仓对 Seashore 的价值收敛为
   ①qcl2zh 机制对照样本、②存档快照/选档协议的实现参照、③其保留的 QCL1 远古链（与 §16 坑同构，取用时
   按 Seashore 解耦架构重接）。
5. **待验证面（挂账，未实测禁写成事实）**：
   - [ ] qcl2zh JVMTI 断点在捆绑 jre8 上的实际开销/死锁面（断点挂起语义在 Pojav fork 进程的表现）——待活体。
   - [ ] 手动选档 20100227 分界与我们 20100227-1414/1419 落名口径（§10 别名坑）对榫——待回
         minecraft-verification-analysis 索引核。
   - [ ] QCL2 在 AlphaVanillaTweaker 壳下第三方 agent 静默死是否复现（预期复现，机制同 §16）——
         ~~低优先~~ **2026-12-29 提级：legacyfix 链路试探面的前置问题（§3.3），作者拍板即须复现收口**。
   - [ ] README 把 NG-GL4ES 链到 ShirosakiMio/NG-GL4ES（§16 E5 勘误钉的是 BZLZHH/NG-GL4ES）——
         疑仓库转移/改名，引用前重钉出处。

## 4. 前卷挂账影响

- §5 闸门二（减法可行性审计）：QCL2 证据补强「远古链是分模块非主干截肢」（1.4 节模块簇同名俱在），
  依赖图审计仍以 QCL1 活跃线为对象，不因 2 换靶。
- §10-§21 渲染线：不受 QCL2 影响；4c 判定点（带 trace gl4es 重编）维持唯一判定位。
- lmc-agent-integration.md：LMC=唯一汉化引擎拍板**不改**；qcl2zh 路线入对照卷候选（3.5 挂账①）。
