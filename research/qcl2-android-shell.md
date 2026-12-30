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
   - **敏感面（2026-12-30 新增）**：**qcl2zh→类 LMC 方案替换**——作者对 legacyfix 链的软同意
     **不覆盖**此题；qcl2zh 是作者新鲜沉没成本（四 ABI native、1655 条、字模编译链、1.0.1 刚扩
     LocalAudio），替换=请作者弃自己刚建的线，敏感度高于既有全部挂点。处置：只走 issue 意愿探水
     （附 JVMTI 断点开销实测=挂账①证据 + javaagent 路线免 NDK 的维护成本论证），意愿未明前
     禁直接开替换 PR、禁在任何对外文本预设「作者会换」。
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
   按 Seashore 解耦架构重接）、④**可测性形态参照**（2026-12-30 补）：QCL2 纯 View/UI 栈使
   Robolectric JVM 面板回归可行（BUILD.md L52 桌面 JVM×Robolectric 信箱协议测试；套件未入库，
   使用事实=作者自述+2026-12-30 口头确认二手档，doc 配图即 Robolectric 渲染——详见工程 test 专卷 §2）；
   我方新增远古特化 UI（选档面板/filemanager/L1 织入件启动器侧面板）优先 View 或「纯逻辑+薄 View」，
   现代 Compose 面照旧不施工——载具选择决定付维护税还是测试税，专卷=
  qcl2 侧 `_scratch/research/qcl2-engineering-tests-20261230.md`（工程 test 卷，2026-12-30 自
  qcl2zh-vs-lmc 卷 §7.7 拆出独立成卷）。
5. **待验证面（挂账，未实测禁写成事实）**：
   - [ ] qcl2zh JVMTI 断点在捆绑 jre8 上的实际开销/死锁面（断点挂起语义在 Pojav fork 进程的表现）——待活体。
         2026-12-30 加注：本挂账升为**敏感面 issue 的证据件**（替换论证的开销基线），优先级随替换提案走。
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
- lmc-agent-integration.md：LMC=唯一汉化引擎拍板**不改**；~~qcl2zh 路线入对照卷候选（3.5 挂账①）~~
  → **2026-12-30 改判：qcl2zh 拟替换**——我方计划以类 LMC 方案（javaagent、绘制期查表、零写版本 jar）
  替换 QCL2 侧 qcl2zh 的 JVMTI native 路线；对照卷专题降级为替换设计输入。注意功能面差：qcl2zh 承载
  文本+手动选档+（1.0.1 起）声音物化三个域，LMC 只对应文本域——选档/声音的 javaagent 等价方案是
  替换设计案的前置挂点。
- **2026-12-30 替换判决落卷**（qcl2 侧案卷 `_scratch/research/qcl2zh-vs-lmc-20261230.md`）：
  ① **文本域=值得取代**（扩版模型 SHA 白名单 174 条 vs 形状指纹、NDK 四 ABI vs 单 jar、miss 遥测、
  断点开销未测即换即销账①——置信级=静态全链+QCL1 壳实证，QCL2 壳活体待验）；
  ② **选档/声音域=LMC 无对应物，不可整卷一步替换**；
  ③ **分阶段路线成立**：qcl2zh 原生支持 `mode=8`（AgentFiles.option L100：style=en_US 时只挂选档/声音腿、
  文本腿自灭）——LMC 接文本 + qcl2zh 退居 mode 8 的共存形态零改造可用，且两腿注入面正交
  （断点入口 early-return 先于织入钩，文本腿二选一，其余共存无冲突）；
  ④ 敏感面纪律不变：意愿探水 issue 先行，本判决暂不落任何对外文本。
  ⑤ **拆分工作开工（2026-12-30 用户拍板）**：§7.5 过度整合诊断落为拆分设计专卷
  （qcl2 侧 `_scratch/research/qcl2zh-split-design-20261230.md`）——六耦合点实码锚、刀 0-4 序列
  （构建粒度→数据/代码分离→jar 分域→native 分域→Catalog 行分域）、issue 升级为**两级阶梯**
  （首选文本腿→LMC／备选三域拆构件，机制全留）。定性：拆分≠替换，敏感度更低且刀 0/1 为两案共同前置；
  意愿未明禁 PR 纪律不变。
  ⑥ **落地精简形态拍板（2026-12-30 用户，同日改定）**：LMC 上 QCL2=引擎面全保
  （FrTransformer+ASM+profile 路由+Unifont）、语言面 26→2（zh_CN+zh_TW，zh_TW 963 OK 零翻译债）、
  词典**三类注释面必剔**（`#` 行+src_keys 治理注记列+class 裁决列——案卷号直引散布列值内，
  只扫行首挡不住=案卷经构件泄漏红线；过滤只剔行与列不改值）。**LMC 仓原样不动**——
  精简发生在拷贝进 qcl2 侧的动作（2026-12-30 用户口径校准：落地形态=**「给仓丢一个 reference」**，
  形态类比 appletfix_src——游戏侧 jar 惯例，归属定性见记账⑧改错注；上游演进**手动重拷即可**，
  脚本化工具=可选升级非前置）。**语言扩展口必留**：
  机制全保只裁数据、词典禁编译期内嵌、两列 tsv=语言扩展 ABI
  （加语=过滤出件零引擎改动）——对外形态=「随包两语、可扩 N 语的引擎」；详见 vs-lmc 卷 §5.5。
  ⑦ **选档域修正（2026-12-30 用户点名，实锤）**：选档实为**两脸**——列表/存读链（listmaps.jsp 死）对应
  **legacyfix-attic `LevelListHandler/LevelLoadHandler/LevelSaveHandler` 三件套**（URL 层，
  `LevelListHandler` 回 `<gameDir>/levels/levels.txt`；`IndevAntiPiracyHandler` 并覆盖在线校验脸），
  非仅 QCL2 自有 saveslist jar；文件对话框死窗对应 indev_saveload_fix ↔ QCL2 `tools/cacio_patch`。
  列表面三层形态（生态级，2026-12-30 用户点名 `docs/qcl2/中文补丁与手动选档.md` 改判归属）：
  URL 喂层（legacyfix，原 UI 保留）/ **类替换层=一代（QCL1）遗骸路**——PojavLauncher 接线注释是
  `★★★ 1.4.5` 版本号（§1.7 搬运同款）、payload 不在仓不在 git 历史、qcl2zh README L47「不需要原来的
  改类工具」+doc L51「一代改类补丁勿叠加」双锚弃用（改类换 UI+7 版分 jar+VerifyError 案均归一代教训）/
  **外挂面板层=QCL2 现役唯一活路**（doc L8「面板接管原选档列表」，44 版白名单 SHA-256 口径，
  末位 in-20100223；早期 4 个 Indev 样本「有联网列表无本地读写」只开文字面）。
  → 原判「QCL2 内 saveslist×picker 双通道并存」**推翻**，相关活验挂账出清；选档腿纯 Java 对应物=
  legacyfix URL 层+saveload_fix 两件套，QCL2 自家无第二条路。面板劫持位在**入口按钮层**非 URL/列表屏，
  listmaps.jsp 本身 QCL2 零动作（doc L8 自认关面板则列表照旧死）→ legacyfix URL 层价值定形=
  **补「不接管」档**（让原版界面路活），非替代面板；legacyfix 试探 issue 未来按此温和措辞。
  劫持层模型 L1 入口按钮（面板）/L2 列表屏喂数据（改类↔URL 层）/L3 对话框（saveload_fix↔cacio_patch）：
  面板比我们**前一层**=最大接管重建体验，与 saveload_fix 非同层竞品而是两条路线——
  「选档腿退役」技术面成立、产品面驳回（接管档体验无等价合成物），收窄 issue 不带退役暗示。
  **可学经验（§7.7 定调）**：L1 层位是好产品决策（一机制吃两脸+体验重建+失效半径干净），
  但载具捆错（帧入口断点=每帧 VM 挂起，织入+形状指纹可零 NDK 同效）——我方选档 javaagent 等价件
  靶形改定：**取 L1 层位、换 LMC 载具**，不移植断点+信箱协议本体。
  → 选档腿理论上也存在整条退役路径（两脸交既有更便宜通道合成），但 Level* 三件套同挂 legacyfix 链
  （未拍板敏感线），策略雷扩大不缩小：issue 主张**硬限文本腿**（换引擎或拆构件两级阶梯，见上⑤），
  选档两脸对应物清单只作内部弹药。
  详案卷 `_scratch/research/qcl2zh-vs-lmc-20261230.md` §7.6 修正段。
  ⑧ **拆分模块命名定谳（2026-12-30 用户拍板）**：构件层三谱=**text / saves / audio**，
  **zh 只留伞层**（目录名、日志 tag、doc 品牌）。text 论据三条：构件层 zh 历来=三域整体
  （assets/qcl2zh/ 装全部、单 .so 担三域——tag 层的「ZH 只挂文本面」不覆盖构件层）；
  改名在刀 2/3 零成本（拆分 diff 自带全部触点，刀 0/1 阶段禁独立改名 commit）；
  **语言中立匹配⑥的语言扩展口**——zh 名历史准确（QCL1 legacy_cn 原搬、词典未换、只有中文），
  但构件叫 zh 会把「只有中文」焊死，与「随包两语、可扩 N 语」叙事矛盾。
  saves 保留裸名（legacysaves 讨论过、目前不动；oldsaves 否——作者「旧版」英文词通篇 legacy 零处 old，
  域歧义由补丁伞语境承担，一代 qcl_saves_*.jar 裸名先例无指代事故）。
  刀 0 build 目标第一天即用终态词（--text/--saves/--audio/--all），后续零改名。
  LMC 源码件目录=**l10n_src/（仓根）**——名随构件名 l10n-agent.jar 词根（用户改定：
  appletfix_src↔qcl_appletfix.jar 的配对规则=目录名跟构件名，legacymc_src 配项目名破例，否）。
  ★依据改错（2026-12-30 用户点名+QCL1 复核）：
  appletfix_src QCL1 1.4.0 就在场（reference 仓 git log f0e0ed9）、AlphaVanillaTweaker 系作者自家编写
  （§26「QCL 自编」脱罪段）——「外来源码披露先例」定性作废；成立的是**机械形态**类比=作者对
  **游戏侧注入 jar** 的惯例（仓根裸源码+仓外自编+烘焙件进 assets/game/ 消费），LMC agent jar
  同款消费路径直接套用，归属差异由包名原样+出处声明承担；外来代码真正先例=PojavLauncher/
  （Gradle 模块形，LMC 不宜——JRE8 目标/游戏侧消费）。third_party_sources/=纯许可 notices 面排除，
  tools/legacymc/ 无先例排除。详拆分卷 §4.5（含仓根源码模块区实扫、tag 按域锚、[QCL2-ASSETS] 归属）。
  ⑨ **刀 0 本机原型完成（2026-12-30，未 push）**：`pr/qcl2zh-build-targets` @ d2f52cc 单文件 +48/-29——
  build.py 步骤级门控（--text/--saves/--audio→jar+Payload 零 NDK、--native→.so×4、默认 --all 向后兼容、
  NDK 前置校验），验证五面绿。★附带取证：javac 复现性坐实（13/13 条目内容全同）；
  **bridge.jar 容器字节=zlib 敏感**（三个 zlib 均复现不出，条目 CRC 全同仅 deflate 异）——
  作者 --check 环境自洽≠跨环境可核，同时是刀 1（数据/代码分离）最强实证论据。详拆分卷 §5。
  ⑩ **PR-A 上线（2026-12-31，三态=草案 PR）**：ALLEN201123/QCL2 **#1** draft——刀 0 域目标单文件件，
  正文动机/改动/已知事项（zlib 主动披露）/验证（作者环境预期+外部机器实跑双轨）/范围声明五段，
  红线自检过单（提交树仅 build.py）。沟通面并行（用户直谈）；**转 ready/被拒/merged 各自记账**，
  合了即删分支。后续：#1 有回应→落收窄 issue+刀 1 原型追加或另单。
  ⑪ **刀 1 上线并入 PR-A（2026-12-31，三态仍=草案 PR）**：commit `8285552` 追加至 #1 分支——
  co-locate 零 native 路落地（§5.5 定谳原样执行）：build.py jar 只装 classes+两数据件出 jar 成独立
  asset（Payload 键 5→7）、Bridge.setup 改兄弟文件读（两闸保留）、AgentFiles 抽 stage+新增 coinstall、
  README 复核句同步。**zh.c/.so×4/option 格式/check_alpha 零改动**（提交树核验 8 文件、零私有件）。
  验证：check_alpha --classic-only PASS 830（ClassicSmoke 即兄弟文件路径等价覆盖）、--check --text
  自洽往返、新 jar 26829B（11 条目无数据件）、AgentFiles javac 类型检查过。**PR 标题同步改为覆盖
  双刀**（原默认取首 commit 名——用户点名问题）+正文重写为动机/两 commit 改动/已知事项（zlib+
  作者再生诉求+LIMIT 117KB 余量提示）/双轨验证/范围出处五段。真机回归（五局活验）未做，随挂账⑤。
  ⑫′ **PR-A 真机回归补做（2026-12-31，arm64 实体机，in-20100223 一局）**：刀 1 co-locate 装载链
  真机闭合——option 串 jar 摘要目录=新值 `75d6e7e2…`、`[QCL2-ZH] font data ready; mode=1`+
  `[QCL2-SAVES] ready`+`[QCL2-AUDIO] effects=476 skipped=0 limit=false` 三腿全中（代理域同串生效）。
  噪音定性：图标路 NPE×2=appletfix 注入器面，与 qcl2zh 无关（细节见拆分卷 §5.6）。
  工程注记：小米系拦 USB install（push+手装绕过）；游戏默认目录=公有 `QCL2/.minecraft`、
  agent 根=私有 `app_qcl2_classic/`、日志=Android/data debug。
  ⑫ **PR-A 转 ready（2026-12-31，三态=送审待批）**：私域预沟通到位（用户确认「可以转 Open」）→
  `gh pr ready` 落痕，#1 进入正式评审通道（draft→ready=两段式第二段完成）。后续记账点：merged/被拒/
  评审意见（若要求补真机证据→五局活验升为前置）；转正时技术闸门全绿（双 commit 在位、MERGEABLE、
  提交树零私有件）。

## 5. 参与维护开工账（2026-12-30）

1. **fork 落地**：`CreatorCSIE/QCL2-Seashoreliaze`（parent=ALLEN201123/QCL2，main 同步至 Alpha 1.0.2
   `7a80a0f`）。本机 clone remote 已重配：`origin`=fork（唯一 push 目标）、`upstream`=作者仓
   （**push URL 置 DISABLED-pull-only**），main 跟踪 upstream/main 并快进至 1.0.2。
2. **上游 1.0.1/1.0.2 增量判读**（397 files, +8638/−7337）：1.0.1=legacy sound resources
   （`tools/qcl2zh/java/dev/qcl2/zh/LocalAudio.java` + `native/audio.h`——qcl2zh 线扩到声音物化，
   与主账 §14 s3 死链议题交叠，提案前先核覆盖面）+ launch checks + Android 7 x86；
   1.0.2=导航刷新/liquid glass opt-in/小屏修复。
   ★ **核心链路复核无变化**：AlphaVanillaTweaker 4 处仍在、`PojavMinecraftActivity` 键盘仍
   keyCode==4 hack（`SOURCE_KEYBOARD` 0 命中）、launch/pojav + RendererPicker +
   legacy_launch_template.json 对 1.0.0 **零 diff**——§1 定罪清单对 1.0.2 原样成立。
3. **无 CI 改判**：`.github/` 仅 ISSUE_TEMPLATE；`tools/qcl2_release.py` L1 自述
   "No token, signing key, Git write, deployment or scheduled job"——**无 CI=有意决策非疏漏**。
   验证型 workflow 属可 PR 面但须先 issue 问意愿；release/signing 面禁触。
4. **qcl2 侧 AGENTS.md 已落**（`<projects>/qcl2/AGENTS.md`，勿提交，已入 `.git/info/exclude`）：
   身份/remote/一 PR 一短分支/三态记账/口头软同意禁写成事实/中性对外文本 六戒 +
   本机路径表 + 构建环境实探 + 版本取证戒律摘要 + 首攻挂点表。
5. **环境缺口挂账**：~~qcl2zh native 重编要求 NDK **27.3.13750724**，本机只有
   25.2/27.2.12479018/30.0.16248370——动 qcl2zh 构建前先装或走「不带 --check」口径~~
   → **2026-12-30 作废降级**：qcl2zh 拟换类 LMC javaagent 方案（纯 Java，零 NDK），27.3 缺口仅在
   「重编/逐字节核对存量 native 构件」时才需要，替换路线下不再补装；
   渲染线 trace 重编仍用 30.0.16248370。
6. **首攻序（建议，待用户拍板）**：①键盘链路 PR、②gl4esquad 语义 PR（两枚实证级、零架构冲突）→
   ③cacio 源码化、④legacyfix 链路 draft/issue 探水（前置=挂账③静默死复现）。
   **qcl2zh→类 LMC 替换为独立敏感线**：不入首攻序，单走 issue 意愿探水（§3.3 敏感面），
   设计前置=选档/声音两域的 javaagent 等价方案 + 挂账①开销基线。
7. **案卷交接指令（2026-12-30 用户拍板）**：qcl2 侧调研以本仓现有 research 案卷为经验输入
   （已定罪坑不重踩、已实证结论引卷号）；成立 qcl2 侧自有案卷
   `<projects>/qcl2/_scratch/research/`（已 exclude，一专题一卷），判决与三态进展回写本主账；
   ★ **我方案卷禁入 PR**——push/开 PR 前 `git log --name-status upstream/main..HEAD` 核验零私有件，
   对外文本只出单点报告不转述案卷本身（细则见 qcl2 侧 AGENTS.md §6）。
8. **★附带发现（2026-12-30，qcl2zh 对照案卷 §4）：QCL2 alpha 带疑崩=appletfix×LW1.5 签名漂移**——
   烘焙 `qcl_appletfix.jar` AVTI 调 `loadIconsOnFrames:()V`（javap 实扫），官方件对榫（libraries.minecraft.net
   实下 `_scratch/libs/`，SHA1 合钉值）：**LW1.5 VTI 只有 `(File)V`，`()V` 自 1.6 在场**，而
   `launchWrapperVersionFor` 给 alpha 钉 1.5 → 与 QCL1 案①同构首发崩（AVTI 该调用无 try/catch）。
   「alpha 实测可用」注记系 1.3.8 语境、appletfix=1.4.0 引入——疑 1.4.0 回归。**待 AVD 活验（a1.2.6 一局）**；
   坐实即独立单点 issue 候选（修复候选=alpha 切 1.6 或 appletfix 反射调带参形），与替换题解耦先走。
