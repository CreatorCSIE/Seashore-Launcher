# 路线差集盘点 · QCL 换肤 vs rebase Zalith Launcher 2（2026-12-19）

> 背景：批 5（QCL 基座 MD3 换肤）做到 5d 时用户质疑路线本身。本文按拍板「只做差集盘点再定」产出数据，供路线决策。
> 盘点方法：git diff 基线切分（138dceb=QCL 1.5.9 一次性导入 commit）+ `reference/ZalithLauncher2` 全仓源码特征检索 + `reference/Quanta-Craft-Launcher` 上游对照。

## 1. 自家改动总账（导入后 23 笔 commit 的构成）

| 层 | 体量 | 内容 | rebase 时的命运 |
|---|---|---|---|
| **A. 自家逻辑层** | ~12 文件 <250 行 + 2 个 .so | 渲染器集成（RendererCompat ss_gl4es 注册、QCLApplication bytehook、JREUtils 映射）、libss_gl4es.so（arm64/x86_64）、品牌剥离、信箱路径回退、水印清除、build.ps1 | **平移**（Kotlin 重写量极小） |
| **B. fcllibrary 组件层** | 270 文件 +45371 行（纯移植，零自家逻辑改动） | 批 1 试点 + 批 2/3 页面框架/浏览器全家桶 | **作废**（ZL2 Compose 原生取代） |
| **C. UI 换肤层** | Java 45 文件 +920/-916；res 62 文件 +4392/-3377（另 5d 未提交 49改+8新） | 批 4 主题链退役 + 批 5a–5d MD3 换肤 | **作废**（ZL2 原生即目标形态） |

**结论 1：真正「Seashore 独有且不可弃」的逻辑资产只有 A 层——不足 250 行 + 一个 .so fork。** B+C 层（约 5 万行）全部是「让 QCL 长得像 ZL2」的代价，rebase 后归零但换不来任何 ZL2 没有的东西。

## 2. 功能差集：QCL 有而 ZL2 没有的（rebase 真实移植面）

逐项对 `reference/ZalithLauncher2` 检索实证（关键词命中数）：

| 功能 | QCL 侧体量 | ZL2 侧现状 | 判定 | 成本 |
|---|---|---|---|---|
| **老版本通道**（Classic/Indev/Alpha/Beta，0.0.14a_08、in-20100223、b1.7.3） | LegacyArchiveInstallTask 505 行 + LegacyChinesePack 1031 行 + pojav 包 2104 行 + PojavLauncher 模块 29 文件 9792 行 + assets cn_* 补丁包 | **零支持**：indev/preclassic/27v 全 0 命中；版本面仅现代 manifest + Legacy Fabric（≈1.0 起） | **唯一硬骨头** | **高** |
| 公告 | Announcement.java + MainUI 接线 | 无（Announce 0 命中） | Compose 小重写，或砍（可换 ZL2 生态的更新通知） | 低 |
| 存读档信箱桥 | QclFileBridge + 游戏侧 qcl_saves jar 协议 | 无对应 | 随老版本通道走（老版本读档刚需） | 中（随主项） |
| 合规提示 | ComplianceNotice.java | 无 | 平移/重写皆易 | 低 |

## 3. 差集翻案：曾被判定「需 Compose 重写」、实际 ZL2 原生已覆盖

批 5 之前的 rebase 代价评估把下列项记为「自家 UI 功能需重写」，**本次检索证明全部误判**：

| 功能 | ZL2 原生对应（命中实证） |
|---|---|
| 整合包导出 | `game/version/export/platform/CurseForgePackExporter.kt`、`MCBBSPackExporter.kt`（比 QCL ModpackExporter 371 行更全，多平台） |
| 控制器编辑（button/rocker_style、activity_control_pattern） | 独立模块 `InputMap/`（24 文件命中）+ `LayerController/`——ZL2 自己的控制器体系，比 QCL 面更新 |
| 多人联机 | `game/version/multiplayer/`（33 命中） |
| 下载收藏 | `game/download/addon/favorites/FavoriteProjectsRepository.kt` |
| 皮肤/形象管理 | `game/account/wardrobe/`（LocalSkinUtils/SkinModelType 全套） |
| 渲染器体系 | `game/renderer/Renderers.kt` 已含 GL4ESRenderer/NGGL4ESRenderer（与 ss_gl4es 同源血统）+ `plugin/renderer_v2/RendererConfig.kt` 插件化挂载——**libss_gl4es.so 入库比 QCL 侧的 JREUtils 反编译 switch 补丁更干净** |
| 种子色链 | materialKolor 原生（批 5a Md3Palette 做的事是它的 Java 复刻） |

## 4. 两条路线总账

### 路线甲：QCL 基座继续换肤（现状收口）
- 剩余施工：5d 回归提交 + 5e 转场批；96 旧皮面底账里账户/弹窗/控件系 ~60 面尚未整页重做。
- 天花板（5d 已实证）：ListView 回收致入场动画不可靠、49 处平台 AlertDialog 吃不了 Material attr、ThemeRefreshUtils 命令式重染与 ?attr 双轨——**永远逼近而非等于 ZL2**。
- 隐性债：换肤 commit 每多一笔，与 QCL 上游（reference 已在 1.7.0，导入基座 1.5.9）分叉越深，未来同步/rebase 成本单调上涨。

### 路线乙：rebase ZL2
- 直接获得：原生 Compose MD3 UI（用户目标形态）、活跃上游、渲染器插件位、导出/控制器/联机/收藏/皮肤全部现成。
- 作废：批 2–5 全部（~5 万行），但其中 B 层本就是移植件、C 层本就是仿品——**沉没成本，不是资产**。
- 真实代价收敛为**一个子系统**：老版本通道（~13k 行 Java + Pojav 模块 + assets 补丁包）在 ZL2 的 Kotlin/Compose 架构上重建。两条技术路线待 PoC：
  - 乙-1 **模块嫁接**：PojavLauncher 模块本就是独立 gradle 模块，整模块挂进 ZL2 仓 + LegacyArchiveInstallTask 逐文件 Kotlin 化（ZL2 下载器架构同构，可对照翻译）；
  - 乙-2 **原生重建**：走 ZL2 自己的 Launcher.kt 启动管线（它已在设 POJAV_* 环境变量、Pojav 血统 natives），补 old manifest 拉取 + legacy jar 安装 + legacyfix 注入。
- 工具链跳跃：AGP 7.2→9.3、Kotlin 1.8→2.4、Java→Kotlin——对 <250 行的 A 层资产是小事，对 13k 行老版本链是主要工作量。

## 5. 建议

**差集数据站在 rebase 一边**：换肤路线花 5 万行买「像 ZL2」，rebase 花一次 PoC 直接「是 ZL2」，且唯一风险项（老版本通道）恰好可以小成本证伪——

**建议动作：批 5 冻结在 5c（5d 不提交），先做老版本通道嫁接 PoC（1 个验收点：ZL2 基座装机 → 安装并启动 b1.7.3 + 0.0.14a_08，ss_gl4es 渲染正确）。**
- PoC 通过 → 转 rebase 路线，QCL 仓归档；
- PoC 失败 → 回路线甲，把 5d 捡回提交、做完 5e，接受天花板并停止追上游。

PoC 期间 QCL 侧零损失（现状可构建可装机），LegacyChinesePack 退役（批 6 已拍板）在两条路线下都成立。

## 6. 决策记录（2026-12-19 拍板）

1. **路线：认可「乙-PoC」方向——先做老版本通道嫁接 PoC 再定 rebase，但本轮不施工**（用户拍板「支持 PoC，但现在不做」）。PoC 工单挂起，启动时机由用户另令；开工前本文 §2/§4 的两条技术路线（乙-1 模块嫁接 / 乙-2 原生重建）为既定探索序。
2. **5d 未提交改动：先不处理**（保持工作区冻结原样，命运等 PoC 结果或用户新令再定）。
3. 公告、合规提示的保留/砍除：随 rebase 定案时再议，本轮不拍。
4. 批 5 排程状态：冻结在 5c（已提交 3fca9da），5d/5e 不再推进，直至路线终裁。

## 7. PoC 执行记录（2026-12-19，用户另令开工）

**工作位**：`reference/zl2-poc`（ZL2 2.8.2 裸 clone 拷贝，gitignore 覆盖，未提交）。

### 7.1 落地改动（全部 <100 行，验证 A 层资产平移成本）

| 改动 | 位置 | 说明 |
|---|---|---|
| 阿里云镜像注入 | settings.gradle.kts | dl.google TLS 断连的环境对策，非产品改动 |
| SSGL4ESRenderer | game/renderer/renderers/SSGL4ESRenderer.kt | 照抄 NGGL4ES 参数（rendererId=opengles3、lib=libss_gl4es.so、LIBGL_GL=31 等），约 60 行 |
| 渲染器注册 | Renderers.kt addRenderers 首位 | 1 行 + import |
| libss_gl4es.so | ZalithLauncher/src/main/jniLibs/{x86_64,arm64-v8a}/ | 从 PojavLauncher/src/main/jniLibs 直接拷入 |

**结论：QCL 侧 A 层核心资产（渲染器集成）在 ZL2 的插件位体系下重写量约 60 行，比 QCL 的 JREUtils 反编译 switch 补丁干净。**

### 7.2 工具链门（通过）

AGP 9.3/Kotlin 2.4 构建通过，前置：ANDROID_NDK_HOME=ndk/25.2.9519653、cargo-ndk 4.1.2 + 4 个 Android rust target。产物 ZalithLauncher-Debug-2.8.2.apk（426MB）装机 AVD（com.movtery.zalithlauncher.v2.debug，与参照 .v2 共存）。

### 7.3 验收结果

**b1.7.3 —— 全通过（零移植代码）**：
- 下载-游戏→远古版 tab 原生安装（755 文件），无任何老版本通道改动；
- 版本配置选 Seashore Renderer + Internal-8（捆绑 jre-8 在 Java 下拉可见）；
- 启动进主菜单：logo/泥土背景/按钮全正常，进世界地形/树/水面/天空全正常，阴影三角为 gl4es 已知瑕疵（与参照版一致）；
- 证据链：logcat `Renderer loaded: Seashore Renderer (opengles3 - 3f0a2b71…)`；游戏进程 maps 含 `libss_gl4es.so`（APK jniLibs 路径）+ Internal-8 `libjvm.so` + lwjgl 3.3.3（lwjglx 桥）。

**c0.0.14a_08 —— 启动/渲染通过（手工推文件，未写一行 ZL2 代码）**：
- 用 QCL 的 legacy_launch_template.json 合成版本 json（launchwrapper 1.6 + AlphaVanillaTweaker + pre-1.6 资产索引，classic jar 取 betacraft），连同 launchwrapper-1.6.jar 手工 push 进设备 `.minecraft/versions|libraries`；
- ZL2 VersionsManager 自动识别版本（日志 `Identified and added version: c0.0.14a_08`），选中即启动；
- 游戏直入世界渲染正常（0.0.14a_08 硬编码分辨率致画面占左下象限——**预期现象，用户判定交 legacyfix-attic 后续处理，不阻塞验收**）；
- 前置资产复用：pre-1.6 资产索引/对象由 b1.7.3 原生安装顺带下齐，无需移植 LegacyArchiveInstallTask 的资产下载面。

### 7.4 PoC 判据结论

1. **乙-2 原生重建路线成立**：b1.7.3 零改动全通；classic 证明 ZL2 启动管线（minecraftArguments + launchwrapper + lwjglx + 手工 json）能吃合成版本，缺的只是「安装通道」——即把 LegacyArchiveInstallTask 的 json 合成 + jar 下载 Kotlin 化（资产面已被原生覆盖，实际移植面远小于 13k 行粗估：核心是 legacy_version_archive.json 清单 + 模板合成 + jar 拉取，约数百行级）。
2. ss_gl4es 渲染器在 ZL2 插件位体系 60 行落地，A 层资产平移无风险。
3. classic 窗口分辨率 → legacyfix-attic（后续项，非路线障碍）。
4. 未验证项（转线后一期补）：信箱存读档桥、公告/合规提示取舍、arm64 真机性能。

## 8. 启动链设计拍板 + Attic versions/info 调研（2026-12-19，PoC 后追加）

### 8.1 三条拍板（用户）

1. **实例+版本安装面结构对齐 ZL2**：versions/<id>/{json,jar} + libraries + VersionsManager 扫描 + pre-1.6 资产原生——不照搬 Attic 桌面自有安装面（其 dataDir 平铺 jar + bin 池 classpath 弃用）。
2. **老版本启动链抛弃 launchwrapper，纯 legacyfix-attic agent 链**；**DeAWT 默认关闭**（已实证 DeAWT 对手机端无收益）。
3. Attic 的 versions/info 安排需具体调研 → 本节 8.3。

### 8.2 纯 legacyfix 链可行性取证（成立）

- **agent 本体不依赖 launchwrapper**：legacyfix-attic README——LaunchWrapper 注入按 `sun.java.command` 门控（仅游戏真走 Launch 主类时生效），classpath 上存在 launchwrapper jar 不再短路直接补丁矩阵；MultiMC/Prism 文档即纯 `-javaagent` 用法（无 launchwrapper）。
- **Attic 桌面实测链形状**（packages/runtime/src/launch.ts）：classic/preclassic/4k 主类 = `uk.betacraft.legacyfix.applet.AppletLauncher`，indev+ = `net.minecraft.client.Minecraft`；**legacyfix jar 双上**（L336 `-javaagent:<jar>=<gameDir>` + L345-350 同 jar 进 classpath，否则主类不可加载）；Applet 子类型由 `--appletClass` 宿主注入（4k→M、rd 代按 jar 探测）。
- **DeAWT 手机端无收益实证**：README fullscreen addon 复核结论——DeAWT 下 agent 侧任何窗口操作到不了游戏窗（bounce-back/blank-frame/no-op 三连），全屏归启动器侧管；Android/lwjglx 本来就是启动器 surface，deawt 关掉零损失，还避开 QCL 实测的「deawt 致左下小窗」根因（qcl-android-shell.md §14/E3）。
- 附：PoC 的手工 json 是 launchwrapper 变体（证明 ZL2 管线能吃合成版本），**生产合成模板改纯 legacyfix 变体**——mainClass/库池/参数三处字段替换，安装通道结论不变。

### 8.3 Attic versions/info 安排调研结果

| 面 | 形状 | 文件 |
|---|---|---|
| 清单 | `parseVersionList()` 解 Betacraft `version_list.txt` → VersionRef{id, displayName, compileDate, releaseDate, era, installed, protocol}；ERA_TABLE 分 pre-classic/classic/indev/infdev/alpha/beta | packages/runtime/src/betacraft.ts L35-123 |
| `.info` | Java properties（v1 ReleaseJson 字段集）：url/sha1、release-date、compile-date、proxy-args、launch-method、protocolVersion、base-version、custom、file-ver → `infoToVersionJson()` 出 Mojang 兼容 VersionJson + betacraft 扩展块 | packages/runtime/src/info.ts L47-81 |
| 主类推导 | `LAUNCH_METHOD_MAIN_CLASS` 数据表按 **launch-method 键控**（非版本 id 判断）；未映射值显式报错不静默兜底 | info.ts L14-39 |
| agent 挂载 | `AgentMount{form: javaagent\|coremod\|mod, path, appliesFrom/appliesTo, quirk, args}`——**挂载决策进数据不进代码**，quirk 名对齐 legacyfix 补丁 id（classic-resize/intel/…） | packages/core-spec/src/version.ts L74-117 |
| 资产 | `VERSION_ASSET_ROWS`（id 正则→资产索引）+ `ASSET_INDEXES`（files.betacraft.uk 索引 URL） | packages/runtime/src/legacyAssets.ts L16-108 |

**可借鉴纪律**（结构对齐 ZL2 的前提下）：launch-method 键控主类表、AgentMount 数据化挂载决策、缺什么补什么 + 数据缺口显式报错。

> **⚠️ ③ 修正（2026-12-19 用户指正，未定论）**：上表只是 Attic 侧形状描述。「ZL2 格式 json 的数据源归属（.info 还是 betacraft v1 指标）」与「Attic 实例/版本解耦 vs ZL2 版本级隔离的模型差」两点未评完，不能下「可借鉴」结论。ZL2 版本层实证见 §8.5。

### 8.4 转线后一期施工要点（ZL2 对齐形态）

- 合成版本 json：mainClass=AppletLauncher/Minecraft；库池 = 官方 b1.7.3 骨架**去 launchwrapper**，加 legacyfix jar 库条目（本地/直链 url，ZL2 libraries 下载面天然把 jar 送上 classpath，替代 Attic 手工双上）；minecraftArguments = `${auth_player_name} ${auth_session} --gameDir ${game_directory} --assetsDir ${game_assets}`（+合成期一次性判定的 `--appletClass`）。
- JVM 参数面（ZL2 javaArguments 配置，转线一期验证）：`-javaagent:<lf.jar>=<gameDir>`、`-Dlf.assetsDir`、`-Dlf.version`、`-Dlf.deawt.disable`（默认）、`-Dlf.iconnoop`、`-Dlf.gl4esquad`、<b1.6 加 `-Djava.util.Arrays.useLegacyMergeSort=true`；addon 面 `-Dlf.addons=`（gamemodeswitch/quitgame/fullscreen 按形态选挂）。
- 待验证：早期 indev 无 main 的 jar 探测（probeIndevEntry 等价物，放合成期）、classic 多人 proxy-args（betacraft.uk:11702）在 Android 网络面、ZL2 对本地库 url/文件协议的下载器兼容性。
- **★批 F 收口记录（2026-12-27）**：① indev 无 main 探测——**随批 C 已闭**（烘焙期 appletClass 物化+AppletLauncher 不读 Main-Class，[AppletLauncher.java L19/L58]；本条此前系重复挂账，正式标注）。② proxyArgs——**死字段转正已施工**：LegacyInstall.buildProxyArgs 合成期注入 jvm 面（Attic launch.ts L301/L305 语义对齐）——host-only 补 `-Dhttp.proxyPort=11702`（烘焙表 284 条全 host-only=v1 缺陷形状，Attic info.ts L9-12 定罪）、无 proxyArgs 条目回落 DEFAULT 两件套、恒附 nonProxyHosts 白名单（textures.minecraft.net 走代理=404 皮肤缺失，Attic L96-101）；模板加 `__PROXY__` 占位+注释④；静态重放 JSON 合法+编译绿。**活体验收挂真机轮**（代理生效/登录不秒退/皮肤直连——即「Android 网络面」终判）。注意：**classic 多人联机（连服务器）另账**——Attic 做法=启动前询问连服，与本 proxyArgs HTTP 代理面无关，勿混销。**多人连服另账裁定（2026-12-27 用户点破）**：不做 Attic 式询问——ZL2 现成 QuickPlay 设置栏语义已是「填则自动连、空则不问」（`LaunchArgs.addQuickPlayServer` L133-162，无 quickPlay 能力版本走 `--server/--port` 老格式）；legacyfix 消费链已备（`GameArgs.java` L248 认 `--server`、`DeAwtPatch.java` L188-191 `getServerAddress→setServer` 自动入服）。待活体两细节：① `ServerAddress.DEFAULT_PORT=25565` 对 classic BC 代理服未必适用（连接失败首嫌）；② 合成 json 形态下 `isQuickPlayMultiplayer` 判定落 else 支实证。验收随批 F 件 2 真机轮并测。③ 本地库 url/文件协议兼容——**随批 C 已闭（重复挂账，2026-12-27 标注）**：批 C 验收绕行段=宿主原件 push `libraries/<gav>/` 重跑秒过校验（本地件消费实证，plan.md L51）+§8.11 libraries 池语义接点实证；**批 F 三件全清，唯活体验收（件 2 代理面+多人连服两细节）挂真机轮**。

### 8.5 ZL2 版本层实证（③ 复验，2026-12-19，zl2-poc 源码取证）

**已钉死的形状**：

| 面 | 实证 | 文件 |
|---|---|---|
| json 落点 | 只认 `versions/<id>/<id>.json`（存在且可解析才算有效版本）；安装/复制同路径；支持 `inheritsFrom` 父版本合并（库/参数去重规范化） | VersionsManager.kt L160-188/L303-340、VersionInfoParser.kt L54-145 |
| 未知字段命运 | 双解析入口都只取声明字段（VersionInfoUtils 抽识别字段；GameManifest 全量反序列化）→ **json 里塞自定义扩展块 = 运行时无效**；磁盘文件除安装/复制外不被重写（扩展块会留盘但没人读） | VersionInfoUtils.kt L70-99/L151-195 |
| 版本配置面 | `versions/<id>/ZalithLauncher/version.config`（GSON 序列化 VersionConfig：isolationType/jvmArgs/gameArgs/javaRuntime…），整合包可预置该文件 | VersionConfig.kt L200-231/L317-357 |
| 隔离语义 | 隔离开 = gameDir 即 `versions/<id>/` 本身；关 = 共享 `.minecraft` 根。saves/resources 随 gameDir 走 | Version.kt L199-206 |
| 参数拼接 | LaunchArgs：全局 jvmArgs + 版本 jvmArgs + 版本 gameArgs 顺序追加；minecraftArguments 占位符替换含 `${game_directory}/${game_assets}` | LaunchArgs.kt L68-124 |

**推论（对老版本安装通道设计）**：

1. **legacyfix 挂载信息没有 json 扩展块通道**——正确落点是安装期把决策**物化**进 `version.config` 的 jvmArgs（`-javaagent/-Dlf.*`）与 json 的 minecraftArguments（`--appletClass` 等 gameArgs），或 sidecar 到 `versions/<id>/ZalithLauncher/` 下自管。AgentMount「决策进数据」在 ZL2 侧的等价形态 = version.config 物化，而非 Attic 式运行时决策表。
2. **数据源归属仍未定**（③ 核心悬案）：mainClass/参数的推导走 (a) 安装期拉 `.info` 解 launch-method（Attic 式，数据表键控，但需 .info 解析器+在线依赖）；(b) 内置快照清单 + id 前缀判定（QCL 式，离线可用，Attic 批评的「版本 id 判断」形态）；(c) 混合：内置清单（QCL legacy_version_archive.json 本就有 infoUrl/jarUrl/category）+ 安装期 .info 补字段。**待用户拍板。**
3. **隔离模型差未评**：Attic 实例与版本解耦（versions 池共用）vs ZL2 版本级隔离（gameDir 可落 versions/<id>/）——影响 legacyfix jar 本体落位（启动器 dataDir 单份 vs 版本目录复制）、`-javaagent` 绝对路径在隔离开关切换下的稳定性、`-Dlf.assetsDir` 语义。

### 8.6 拍板更新：legacyfix jar 走 libraries 池语义（2026-12-19，用户）

**定调**：合成 json 的 libraries 条目语义与 ZL2 完全一致——legacyfix-attic 以普通库坐标（`uk.betacraft:legacyfix:<ver>`）入 json，**条目不删**；安装通道把它经标准库下载面**回填到 libraries/**。一举解决 §8.5 悬案 3 的 jar 落位问题。

**ZL2 源码支撑（zl2-poc 实证）**：

| 事实 | 证据 |
|---|---|
| libraries 池挂游戏根，隔离开关不影响 | GamePathHome.kt L33-36 `getLibrariesHome(gameHome)=<gameHome>/libraries`；隔离只切 gameDir（Version.kt L199-206），versions 共读一池——**恰是「版本共用一个 libraries」的 ZL2 原生形态**，与 Attic 实例解耦殊途同归 |
| 库条目自动上 classpath | LaunchArgs.generateLibClasspath L322-335：`getLibrariesHome + artifactToPath` 拼接——**AppletLauncher 主类可加载，Attic 手工「classpath 双上」在 ZL2 即 libraries 原生语义** |
| 启动缺库=静默跳过 | LaunchArgs L308-310 `Ignored non-exists file` → **不回填就哑崩，安装通道必须负责 legacyfix jar 下载落池**（正合拍板） |
| `-javaagent` 路径稳定性 | 池路径 = `<gameHome>/libraries/uk/betacraft/legacyfix/…`，隔离切换不变；version.config jvmArgs 安装期写绝对路径即可（多游戏目录场景随 gameHome 归属，天然一致） |

**残留待办**（③ 仍未全定论）：
- 数据源归属（.info vs v1 指标 vs 混合）——悬案 2 原样保留，等 `.info` 字段覆盖度盘点；→ **已由 §8.7 定案**
- legacyfix-attic 构件的获取端点固化：GitHub Releases（`<upstream>-attic.<n>` 命名）作 url 源，sha1/size 随清单快照内置；nightly（Actions artifacts）仅取证用不进产品链；→ **§8.7 采纳**
- `-Dlf.*` 参数值（assetsDir/gameDir/version）在安装期物化 vs 启动期解析的选择——assetsDir 随 gameHome、gameDir 随隔离态，**建议 jvmArgs 用 ZL2 占位符或启动期拼装**，转线一期 PoC 定。→ **已由 §8.7 定案（token 显式接线）**

### 8.7 悬案 1/3 终裁（2026-12-19，用户）

**悬案 1 定案：(b) 构建期预解析 + version_list 驱动表热更。**

- **主路径**：工具期一次性拉全 betacraft `.info`（QCL legacy_version_archive.json 258 条为键集），构建期解析并烘焙内置表：`id → {launch-method, mainClass, appletClass*, jar{url,sha1,size}, assetIndex{id,url,sha1}}`（*早期 indev/rd 代 jar 探测同样构建期完成，安装期零探测——§8.4 待验证项被方案消掉）。
- **热更通道**（用户补充钉板）：betacraft `version_list` 视为可热更数据（不发新版启动器）——运行时 diff 清单发现新 id → **仅对新 id 拉 .info** → 经内置 launch-method 映射表扩展本地表缓存；未知 launch-method 值 → 显式报错不静默兜底（Attic 纪律保留）。**消费路径唯一（查表），供源两个（内置+热更缓存）**——(c) 的双路径税不付而收益全收。
- **逃生舱**：自定义版本走 ZL2 原生语义「versions/<id>/<id>.json 有效即可启动」（VersionsManager.loadVersion L160-188 实证），长尾需求绕开安装通道。

**悬案 3 定案：ZL2 token 显式接线，全进合成 json。**

- `-javaagent:${library_directory}/uk/betacraft/legacyfix/<ver>/legacyfix-<ver>.jar` 进 `arguments.jvm`（ZL2 jvm 面原生替换 `${library_directory}`，LaunchArgs L258；agent 的 gameDir 参数面 premain 不消费，裸传即可——Agent.java L91 实证）；`-Dlf.*` 开关常量同入 jvm 面。
- 资产面（用户质疑「assetsindex 是 legacyfix-attic 决定」的处理）：legacyfix 消费链三级回退 `-Dlf.assetIndex` → 游戏参数 `--assetIndex` → `resolveIndex(lf.version)`（GameArgs.java L136-143/L240-247）；**方案取显式二级**：minecraftArguments 追加 `--assetIndex ${game_assets}/indexes/<id>.json`（ZL2 gameArgs 面 token，L366），与 json.assetIndex 字段**同源表条目**——构造性保证「ZL2 下载声明」与「legacyfix 消费路径」永远同 index，resolveIndex 隐式回退被遮蔽。职责切分：ZL2 下载 index+主 objects；legacyfix 运行时仅自补 index `custom` 段（AssetUtils.downloadAssets L248-309）。
- version.config jvmArgs 留空为用户自定义面；隔离/gameHome 切换由 token 天然正确。

**悬案 2（获取端点）**：legacyfix-attic 构件 url = GitHub Releases（`<upstream>-attic.<n>`），sha1/size 随表内置；nightly 仅取证不进产品链。

### 8.8 Mouse 事实钉死 · legacyfix mouse 矩阵适用边界（2026-12-19，minecraft-verification-analysis 双树对照）

**MousePatch 适用边界（修正早前「治早期 classic」误记）**：门控是类形状非版本表——`findMouseHelperClass` 要求 Minecraft 有「类型构造器首参恰为 java.awt.Component」的字段（GameClasses L456-471）；`MouseHelper` 类首现 **indev 20100131**（`net.minecraft.client.MouseHelper`，ctor(Component)，public int a/b=deltaXY），alpha 代延续（`net.minecraft.src.MouseHelper`）。classic 两树逐字段核过（Robot/Cursor/Canvas 均不匹配）→ `PatchUnapplicableException("No MouseHelper found")`，Patcher L103-104 记 Unapplicable 干净跳过——**MousePatch 覆盖面 = 20100131 起 MouseHelper 代，默认开、无需我们接线；对 classic 全代不生效**。

**双树鼠标路径钉死**（src-minecraft-0.0.13a_03 / 0.0.14a_08 可读树）：

| 版本 | applet 分支（我们链的实际路径，AppletLauncher→appletMode=true） | 判定 |
|---|---|---|
| ≤0.0.13a_03 | `f2=Mouse.getX()-width/2` 绝对偏移当 delta + `setCursorPosition` 归心（Minecraft.java L560-576）；getDX 读后覆盖=死代码 | **故障面**：触屏坐标传送+归心不即时 → 偏移累积/饱和 ±w/2 × 0.15°/px → 灵敏度过高、视角跳变 |
| 0.0.14a_08 | notch 重构：applet+parent → AWT `MouseInfo`+`robot.mouseMove` 归心（显式翻 Y）；非 applet → getDX/getDY（L564-584）；Entity.turn 增益仍 0.15——**修的是输入源不是常数** | 无问题（Pojav 完整 JDK 的 AWT 经 X 桥可用，与实感一致） |
| indev 20100128 | look 在 EntityRenderer L146 纯 getDX/getDY 相对路径 | 无此病 |

**新增残留（处置未定，用户拍板转探针）**：legacyfix 全矩阵对 ≤0.0.13a 的 applet 绝对偏移分支**零覆盖**——唯一绕开机制是 DeAwtPatch 的 `appletMode=false` 强置（DeAwtPatch L72-73），而 §8.1 已拍板 DeAWT 默认关。候选处置：(a) 仅 ≤0.0.13a 按代开 deawt（AgentMount appliesTo 数据化，吃 deawt 窗口面副作用）；(b) legacyfix-attic fork 自补 patch（照 transformMinecraft 形状把 applet 分支 getDX/getDY 化，几十行）；(c) 接受故障面，表里标 quirk 提示。

**探针判据（转线一期，AVD/真机）**：默认链（classic-resize 开、DeAWT 关）下实测 ≤0.0.13a 系鼠标手感——确认 classic-resize 修正窗口形态后绝对偏移故障是否仍现（含 setCursorPosition 在 lwjglx 触屏注入下的归心有效性）；据此再裁 a/b/c。MousePatch 本身在此代恒 Unapplicable，探针对象是「鼠标处置方案」而非该补丁。

**§8.8 追加改判（2026-12-19，用户静态发现 + 复核成立）**：

- **发现**：ClassicResizePatch 恰好命中 0.0.13a 系 applet 鼠标分支读的同一对字段——故障面静态面已被其顺带覆盖，非「零覆盖」。
- **静态链五环**（0.0.13a_03 实证）：① 字段探测「boolean,int,int」三连正中 `fullscreen/width/height`（Minecraft.java L43-45）；② 适用门通过（MinecraftApplet 存在；getDesktopDisplayMode 排除线在 in-20100110，此代早于）；③ **关键环**：原挂点 `if(parent==null && Display.isCloseRequested())`（L229）在 applet 模式本短路，但 removeCanvasCloseRequestGuard（ClassicResizePatch L156-205）把 Canvas 字段读后的 IFNULL/IFNONNULL 改写成 POP+NOP+NOP——短路拆掉，调用点每帧无条件执行；④ 替换体 L85-86 `this.width=Display.getWidth(); this.height=Display.getHeight()` 位于 run() 循环、render() 之前，同帧生效；⑤ 鼠标分支 L565-571 的偏移与归心用的正是这两字段——硬编码分辨率的「中心错位」项被钉成实际 Display 尺寸后消失，delta 退化为上次归心以来的真实位移。
- **降级结论**：a/b/c 三案降为探针失败备胎；探针工单收窄为唯一运行时假设——**lwjglx 触屏注入下 `setCursorPosition` 归心是否即时生效**（生效→手感正常；失效→偏移仍按触摸位移累积，correct center 也救不了）。

### 8.9 FileDialog 修复面 + 汉化通道（2026-12-19，清 QCL 工作面轮追加）

**FileDialog 病根改判（可读树 + QCL 工具头注实证）**：

- 表症=QCL 档案记载的 `CacioFileDialogPeer` 三连 NPE（postInitSwingComponent 无条件 `new File(getFile())` 等）；**根症=「无窗」**——cacio AWT 窗口在安卓无实体（`CacioWidgetPeer.setZOrder: NOT YET IMPLEMENTED`），null 修好对话框也画不出来。产品终态非 ASM null 保护，而是 **peer 替换「替游戏作答」**：不显示窗口，直接设 file/directory 答案（读=目录内最新文件；存=自动起名 世界/世界2/…，重命名归启动器存档页），让游戏模态循环正常返回自行写盘。
- **活死窗口（minecraft-verification-analysis 全代扫描）**：

| 段 | FileDialog | mclevel 存/读 | 判定 |
|---|---|---|---|
| in-20100128 及更早 | 无（文件 GUI 未出现） | — | 无关 |
| indev ~20100202 → in-20100223 | GuiLevelDialog/GuiLoadLevel/GuiSaveLevel | **活面**：`PlayerLoader.save(world, fos)` 真序列化（indev 20100202 L35-43） | 修复的价值全在此窗 |
| infdev 20100227 → 20100325 | 同三件 | **死面**：存=`FileOutputStream` 开闭零写入+`PlayerLoader.load()` 只进全局档；读=流零消费+`setLevel(null)` 清世界（inf-20100227 L128-137） | 修好 UI=开放陷阱 |
| inf-20100327+ / alpha / beta 全代 | 0 命中 | SessionStorage 目录制 | 无关 |

- **拍板（用户）**：**不做版本门控统一注入**——死面边界维护成本 > 死 UI 暴露风险（活死窗口仅 7 版长尾，且死面需用户主动点 Save file 才触发）。
- **ZL2 侧取证**：捆绑 `cacio-shared-1.10-SNAPSHOT.jar` 同病（javap 全类零 IFNULL、三连无条件调用）；其 ResConfHack.jar 是 DNS 注入器不含 peer 补丁；注入通道原生=Launcher.kt L581-586 `cacioClassPath`（Java8 线 `-Xbootclasspath/p` 挂 CACIO_8 目录全部 jar）——补丁 jar 入 `assets/components/caciocavallo/` 即搭车（jar 排序决定类解析优先级，施工期验）。
- **工具留底**：`tools/indev_saveload_fix/`（PatchCacio.java 早期 ASM 件 + CacioFileDialogPeer.java 534 行 QCL 增强版 + CacioFileDialogPeer_v145.java 159 行无启动器依赖简版——rebase 移植以简版为底、去 QCL 耦合）；信箱脚手架（qcl/、game_src/）与 out 产物随 QCL 线删，qcl-base 分支留全史。
- **UI 生态论证（2026-12-24 用户设计轮）**：QCL 线的文件选择是**第三座 UI 孤岛**——独立 `FilePicker/` 模块（tungsten 系 ListView 选择器）+ `LevelFileChooserActivity extends android.app.Activity`（裸 Activity 程序化拼 LinearLayout/ListView，batch5 重皮账已列旧皮不可达面），桥接=反射 findActivity + 硬编码 FQCN 字符串 + `startActivityForResult` + 系统属性信箱 `qcl.pickedfile`，且自家注释承认游戏进程无 ActivityThread 的 Pojav 硬限制——样式不随主题、重皮不覆盖、通道为私有协议，即「UI 生态断裂」。我方对应面：游戏侧对话走 ZL2 原生 filemanager（Compose MVI，`FileManagerEventService` 独立 `:filemanager` 进程，装机 logcat 实证在跑）——同一套 UI 生态、同一事件总线，主题/重皮/国际化自动覆盖，闭环成立；QCL 的 FilePicker 模块与 LevelFileChooserActivity 不随移植带入。
- **命名终裁（2026-12-19 用户拍板）**：补丁定名 **Indev_saveload_fix**（替暂称「cacio 补丁 / legacy_filedialog_fix」；产物 jar 同名）。名指**价值面**（indev 活窗存读档），不改「统一注入不门控」拍板——不构成版本边界，inf-20100227+ 死面照注（另设死面豁免边界需额外维护，已议否）。类 FQCN `sun.awt.peer.cacio.CacioFileDialogPeer` **保留**：bootclasspath 同名覆盖通道要求类名与 cacio 原件一致，命名权在产物/目录层而非类名层。

**汉化通道改道（legacy_cn 退役的接替面，用户拍板）**：

- 账不变：LegacyChinesePack/legacy_cn 退役（§5 批 6 已钉，两条路线皆成立）。
- 接替=姊妹仓 **LegacyMCLocalization**（`<projects>/LegacyMCLocalization`，v0.2.8 已发版）：独立 agent jar、独立 premain，注入面 Classic→Beta/RC，绘制期查表+字形层内嵌，零写版本 jar——与「合成 json 不改游戏件」纪律一致。
- 通道=**进 libraries**：库坐标入合成 json `libraries`（url=GitHub Releases、sha1/size 随烘焙表内置，悬案 2 同款）→ 安装期回填 libraries 池 → `arguments.jvm` 加第二条 `-javaagent:${library_directory}/…`（多 javaagent 链式合法，悬案 3 token 接线复用）。版本门控在 agent 自身（行为指纹+era 表），烘焙表**不加** localization 字段。

**★批 D 施工轮补记（2026-12-27，修复面翻案）**：本节活死窗口表按 **AWT FileDialog** 扫描，classic 段（c0.30）判「无关」——**错**。实证 c0.30 离线存读走 **Swing JFileChooser**（`src-minecraft-0.30/com/mojang/minecraft/gui/`：LoadLevelScreen.java L77-93「Load file...」→SwingUtilities.invokeLater(LoadLevelScreenThread)；LoadLevelScreenThread.java L16-47 `new JFileChooser()+FileNameExtensionFilter("Minecraft levels","mine")`+showSave/showOpenDialog、L37 `i7==0` 仅 APPROVE 消费；SaveLevelScreen.java L38-47 保存路 loadLevel(File) 对 `.mine` 幂等补后缀）。且真 JFileChooser 在 cacio 下 JDialog 画不出（`setZOrder NOT YET IMPLEMENTED`）→showDialog 永阻塞 EDT=**静默卡死**（无异常无日志，游戏停「Selecting file..」）——c0.30 存读档同样是修复刚需。故批 D 终态=**双挂点**：AWT 线 `CacioFileDialogPeer`（indev/infdev `.mclevel`）+ Swing 线 bootclasspath 替 `javax.swing.JFileChooser`（c0.30 `.mine`），两线共用信箱协议与 filemanager 挑选面；施工全账见 plan.md 批 D 段。**教训固化**：「替游戏作答」补丁的挂点普查必须逐版本读一手调用树（GUI 类→对话框构造），**严禁按 era 类推**——AWT 面零命中 ≠ 无文件对话框依赖，Swing/AWT 双 toolkit 在早期版本并存（本表当年即栽在此）。另记取消语义（验收轮用户抓出「点取消也会读一次」）：显式取消必须尊重（AWT `setFile(null)`/Swing `CANCEL_OPTION`，两线游戏侧判空/判 APPROVE 实证安全），fail-open 回退仅限 watcher 缺席/超时。

### 8.10 下载 UI + 老版本去重定案（2026-12-19，批 C 预研轮，用户四拍）

**ZL2 下载页现状**（`ui/screens/content/download/game/SelectGameVersionScreen.kt`）：`VersionFilter` 四多选 chip（release 默认勾/snapshot/aprilFools/old）→ `isType` 过滤（Unknown 兜底归 old）；数据源=`MinecraftVersions`（piston-meta manifest_v2 日缓存+BMCL 镜像 → `mergeUnlistVersions` 合本地烘焙 `assets/game/unlist_versions.json`）；条目=图标+id+类型徽标（`LittleTextLabel`）+summary+releaseTime+wiki 链（`getVersionComponents` 按 `MinecraftVersion.Type` 映射）；点击=`onVersionSelect`→GameInstaller 官方管线。批 A 冒烟「远古 tab 需取消正式版勾选才见」根因=filter 初值 `release=true, old=false`。

**betacraft v1 混合路线实证（用户指正方向，源码+数据双取证）**：

- 清单=`files.betacraft.uk/launcher/assets/version_list.txt`（290 行，反引号分隔 `id\`otherName\`compileMs\`releaseMs\`[protocol]`，覆盖 preclassic4/classic28/indev23/infdev27/alpha48/beta47/1.0-1.5.2 及 rc/pre 变体~110；无 1.0+ 周快照，13w02a.info=404）。
- **v1 根本不合 Mojang manifest**：`Release.java` `VersionRepository{BETACRAFT, CUSTOM}` 二值，`loadVersions` 清表只读 BC list——BC 清单即 1.5.2 前唯一权威源。撞名在 v1 内部不存在；「混合」在 `.info url:` 层：b1.7.3/a1.2.6/1.0.0/1.4.7/1.5.2 的 url 指 launcher.mojang.com 官方 jar，classic/indev 才指 files.betacraft.uk 自有 jar。
- v1 对 b1.7.3/1.0.0 走 `launch-method:indev` 直主类（无 launchwrapper）；**官方 b1.7.3 json 反而带 launchwrapper:1.5**（mainClass=Launch，实测 piston-meta）——PoC 轮 b1.7.3 原生直启实为 launchwrapper 链。
- v1 真去重=「本地 vs 在线」：`offlineVersionList()` 把与在线清单撞 id 的本地裸 jar/.info 剔除，在线优先。

**撞名总账（manifest old 段 61 × BC 290，jar sha1 金标准全核）**：

| 类 | 数 | 处置 |
|---|---|---|
| 同 id 撞名（b1.7.3/a1.2.6 等） | 45 | **BC 合成链遮蔽 manifest 条目**（用户拍板：v1 精神，old 段链形 100% 统一纯 legacyfix；jar url 照 .info 取官方件） |
| 别名撞名（同构建双 id） | 14 映射 | 显式别名表吸收进 BC 条目，manifest id 进搜索面不自显 |
| 真单边（BC 无此构建） | 2 | **不保留**（用户拍板：v1 不保留我们也不保留，290 条 .info 全扫零命中实证） |

14 条别名表（全部 sha1 复核，烘焙表内置 `manifest_aliases` 数据行）：rd-132211→pc-132011 · rd-132328→pc-132128 · rd-160052→pc-152252 · rd-161348→pc-161148 · rd-20090515→pc-161148（一 BC 条目双 manifest 别名）· c0.30_01c→c0.30-c-1900-renew · c0.0.11a→c0.0.12a-dev · c0.0.13a→c0.0.13a-dev · b1.4→b1.4-1634 · b1.3b→b1.3-1750 · a1.2.1→a1.2.1_01 · a1.2.2a→a1.2.2-1624 · a1.2.2b→a1.2.2-1938 · a1.2.3_01→a1.2.3_01-0958。

真单边 2 条定性：a1.1.0=官方**重编译构建**（与 BC a1.1.0-101847/-131933 三字节互异、自报串同为 `Alpha v1.1.0`）；a1.0.14=官方**checksum 更新版**（与 BC -1603/-1659 字节互异）。alias≠同名——别名表只收 sha1 同判者，「同名不同构建」严禁混入。

**下载 UI 四拍（用户）**：

1. **呈现**：不新增 chip，「远古版」chip 内做 era 分类（Attic 式），档位=**era 徽标**——`MinecraftVersion.Type` 扩 PreClassic/Classic/Indev/Infdev/RC 枚举 + `getVersionComponents` 徽标/图标映射，列表 releaseTime 倒序混排。
2. **范围**：RC/变体（1.0.0-rc、1.x-pre、愚人节件等 ~110 条）**一期全进**。（★§8.10 补注·2026-12-20：愚人节数据事实——BC 清单愚人节恰=2.0-preview/red/blue/purple 四条（version_list L287-290，protocol release_90-92 即 1.5 代，legacyfix ≤1.5.2 存活面内；2.0-preview BC 行 compileMs=0、jar 指 vault），烘焙后 era=release/indev 直主类；manifest_v2 **零**愚人节条目（cache 实证 type 分布仅 release/snapshot/old_beta/old_alpha），四条无同名撞让、以 BC 条目进远古段；Red-34/Blue-33 等后续愚人节件走 ZL2 `unlist_versions.json` 独立通道与本段无涉。快照同理：BC 无周快照（13w02a.info=404），1.5.2 前快照唯一源=官方 manifest，保留 release/snapshot/愚人节面即「1.0+ 官方优先」让位规则的另一侧——legacyfix 通道顶到 1.5.2，其上版本本就走 ZL2 官方链。）
3. **默认态**：维持上游（只勾正式版，不动 `VersionFilter` 初值）。
4. **双向让位**：old 段（id<1.0）BC 清单为准（遮蔽+吸收+单边剔除，manifest old 条目全不显示）；1.0+ 段官方优先，BC 同名条目合并时跳过。

**施工接缝（并入批 C 工单）**：烘焙表=`assets/game/legacy_version_archive.json`（290 行重快照 + `manifest_aliases` 14 行 + category/note 字段，同 `unlist_versions.json` 结构位）；热更=直拉 version_list.txt（用户拍板不经 Seashore-Info 中转），合并点=`MinecraftVersions` 与 `mergeUnlistVersions` 同构第三注入；路由=`onVersionSelect` 按条目来源分流 LegacyArchiveInstallTask；验收点 b1.7.3 改验**合成遮蔽链**（非 PoC 官方 launchwrapper 路径）。

**★周快照归属与镜像取证轮（2026-12-26，排列问题勘查→jar 对账→命名三轴）**：

- **unlist 原生覆盖翻案**：ZL2 自带 `unlist_versions.json`（205 条，zkitefly 源）snapshot 段=**11w47a→13w12~ 周快照系 66 条**+2.0 彩版 3+错标 `1.2` 1，另有 old_alpha 88/old_beta 16/现代隐藏 31（unobfuscated/combat/pending）。`mergeInto` 的 officialIds 含 unlist → **BC plain 周快照早已被让位**——「70 条洪顶」系模拟漏算 unlist 的误报（已纠）。old chip 实际泄漏=dev 后缀周快照 17 + `1.x-pre` 系 13 + `1.0.0-tominecon` 1 + `12w15a` 1（unlist 缺此件，zkitefly 有档=BC 净补）。
- **jar 字节对账（70/70 全清）**：63 条 BC 件与官方档案 sha1 全等（11w47a 双宿主实哈希 `4e327918` 互证）；6 条 dev 后缀条 sha1=官方终版件（**纯重复别名**，如 `13w02a-101431`=`e9a57e8d`=官方 13w02a）；10 条真中间构建+`13w12~-1439`（=`66d6c6b5`=zkitefly `13w12-`）官方无对件。**BC 周快照未魔改**，移档无「冒充官方件」风险。
- **日期对账**：70 条 compileDate 与 id 自带 ISO 周编码全对账，零缺零偏（值域 2011-11-24→2013-03-19）——snapshot chip 内按时间自然混排即正确（官方段 4 件错标 `1.3`/`1.4`/`1.4.1`/`1.4.3` 落 BC 带中间属时间轴真形）。
- **档案资产登记**：`zkitefly/unlisted-versions-of-minecraft`（194 件，官方 json+jar 双镜像）；`MCPHackers/BetterJSONs`（manifest 2353 条，覆盖全被删版本）；`vault.omniarchive.uk/archive/java/client-<era>/`（官方存储命名，含 `-launcher` 历史变体形，`client-preclassic/rd-132211-launcher.jar` 实测 200）；piston `v1/packages/<sha1>/` 官方 json 对象不删。BC v2 端点：`launcher/v2/assets/version_manifest_v2.json`（291 条 trim_at=1.7.10）+ `jsons/<id>.json`（ImprovedJsons）。
- **命名三轴定调（用户裁定）**：列表 id 轴=**BC 体系权威**（era 前缀/dev 时间戳/连字符统一，优于官方 rd- 无语义形与下划线混排）；镜像存储轴=官方命名系公约数（`rd-132211-launcher.jar` 形）；**OmniArchive 具备 jar 镜像源资格**——将来 fallback=烘焙表 per-source url 数据行（表=三轴物化交点：列表 id 用 BC 形、`manifestId` 挂在册形、`jar.url` 存实际存储形），零代码改动，一期不接。
- **待拍板**：①sha1 级去重（剔 6 条重复别名 dev 条，含 `13w12~` 活例；乙案=留 unlist 官方件走官方链）；②真 dev 10+pre 13+tominecon 归 snapshot chip（`isLegacy` 不动，legacyfix 链）还是留 old。
- **★排列拍板落地（2026-12-26 真机验收轮，用户三令）**：
  - **Snapshot 路由**：`typeFor` 加 `SNAPSHOT_SHAPE`（`^\d{2}w\d{2}` 周快照系含 dev 后缀 ∪ `^\d\.\d+(\.\d+)?-pre` pre 系）→ era=release 命中者归 **Snapshot chip**（徽标「快照版」，`isLegacy` 不动照走 legacyfix 链）；**豁免留远古**=`1.0.0-rc*`（era=beta 分支 RC 徽标）+ `1.0.0-tominecon`（RC）；净补件 `12w15a`（unlist 缺、zkitefly 有档）随周快照形进 Snapshot。
  - **sha1 去重（乙案）**：对账修正——与官方终版字节全同的 BC dev 别名条实为 **10 条**（`12w05a-1542`/`12w17a-1424`/`12w32a-1533`/`12w39a-1243`/`13w02a-101431`/`13w03a-1647`/`13w04a-241349`/`13w05a-1538`/`13w06a-1636`/`13w12~-1439`，早前「6 条」是把 DIFF 侧误当重复侧），全进 `MANIFEST_EQUIV` 让位 unlist 官方形（bake.js 同源同步）；真中间构建 6 条（`12w05a-1454`/`13w02a-110047`/`13w03a-1613`/`13w04a-281033`/`13w05a-1504`/`13w06a-1559`）保留。
  - **era 纠档**：`inf-20100629`/`inf-20100630-1340`/`-1835` 三条 alpha→**infdev**（BC id 前缀=代码族权威，bake.js ERA_FIXUPS 加 `inf-` 规则与运行期 eraForListEntry 前缀优先同模型；烘焙表直接改行免重烘）。
  - **2.0 系日期核正（用户史实核查）**：`2.0-preview`=**2013-03-22**（烘焙表 compile/release 改 `1363910400000`，bake.js DATE_FIXUPS 同步——原钉的 4 月 1 日系误把正式版整点日当 preview 日）；彩版三条=**2013-04-01**（`unlist_versions.json` releaseTime 改掉 zkitefly 合成形 `2013-03-20T05:00:0X-05:00` 三条差一秒造数痕迹；`time` 字段保留原值）。愚人节 chip 内排序随之还原史实序（preview 在彩版之下）。**时间戳升级（同轮 MCPHackers 对源）**：zkitefly 造数坐实=三条仅差一秒+`-05:00` 时区；BetterJSONs manifest 有真值（preview `03-22T18:54:18`、red `04-01T19:34:32`、blue `19:40:10`、purple `19:44:32`），unlist 三条 releaseTime 已换 BJ 精确值（同日序 red→blue→purple 史实入排序）；BJ 另见 `-lwjgl3` 变体系列（未接，挂观察）。
  - **BJ 日期权威位裁定（2026-12-26 全量交叉）**：周快照 70 条 BJ 收 63（缺=dev 别名形）**零 >24h 分歧**；老段抽验 177：104 秒级全等/53 ≤24h/3 条 far 全可命名体系差解释（renew 重传日等）。结论=**日期权威=BJ×BC 双源交叉面**；BC 条目排序主键维持 compileDate（jar 戳直读+ISO 周全绿）；BJ 权威位三用=unlist/官方通道件日期修正源、烘焙表审计参照、热更缺日期 fallback。单源失配裁决序：**jar 内嵌编译戳 > BJ 上传日**。preview 时刻随此裁定改 `1363978458000`（03-22T18:54:18，撤零点生造形）。
  - **Snapshot 路由 regex 修正（真机复验轮）**：Kotlin `Regex.matches()`=全串匹配，初版 `^\d{2}w\d{2}|^\d\.\d+(\.\d+)?-pre` 漏掉全部带后缀形（pre 13 条+周快照 dev 条滞留远古 chip）——补 `[a-z]?(-.*)?`/`(-.*)?` 后缀段后 83 条全中（70 周快照+13 pre），远古 chip 仅剩 rc 系+tominecon。
  - **b1.x dev 系归属与时间语义（用户裁定 2026-12-26）**：`b1.2_02-dev-20110517` 族 16 条留远古 Beta 徽标——Snapshot 语义边界=11w47a 周快照制+官方 `1.x-pre` 命名法，beta 代具名测试构建不外扩。该条 compile=**00:00 UTC 哨兵**（jar 无编译戳字符串实测、BJ 缺档；日期=BC id×vault 文件名双源一致）——与 zkitefly 造数性质不同（日期对+时刻未知 vs 日期本身错），维持不改。时区注记：UTC 存储 +08 渲染下真实时刻件会跨日显示（preview 显 03-23、彩版显 04-02），与官方 manifest 现代件同款行为，不特判。
- **徽标文案裁定（2026-12-26 用户）**：era 徽标 zh 档撤纯翻译——`前古典版/古典版/开发版/无限开发版` → **原词 Pre-Classic/Classic/Indev/Infdev**（zh-rCN/zh-rTW，基准英串本即原词；其余 locale 回落基准）；`RC/变体`（RC/Variant）措辞废弃 → **RC**。`Alpha 版/Beta 版` 维持（官方 old_alpha/old_beta 分类同构，合规先例）。

**★愚人节四条改判（2026-12-26，用户实机观察落码）**：上条补注「四条无同名撞让、以 BC 条目进远古段」被证伪且语义不科学——unlist 通道已带官方 `2.0_blue/red/purple`（zkitefly json，愚人节 chip 可见），BC 连字符形 `2.0-red/blue/purple` 与之 **jar sha1 逐一相等**（`8da6087e`/`a9add3b4`/`ab9e3500` 实测对官方 version json downloads.client）=同构建纯镜像，却因形异名躲过撞名让位与 `allAprilFools` 匹配，以 RC 徽标漏进远古 chip（duplicate）。改判三件：①彩版三条进 `LegacyArchive.MANIFEST_EQUIV`（BC→unlist 异形让位，1.0.0→1.0 同款；bake.js 同源表同步加行——bake 面 manifestById 不含 unlist，实际拦截在运行期）；②`2.0-preview` 保留 BC 条目（唯一源，jar=vault.omniarchive.uk，官方通道无件），`allAprilFools` 入表 `AprilFoolsType.2_0` → typeFor 命中愚人节档，从远古 chip 迁走；安装仍 `isLegacy`→legacyfix 链（1.5 代件射程内；**不入 unlist**——官方 preview json 是 launchwrapper 链，违 old 段纯 legacyfix 统一拍板）；③BC 愚人节条目呈现对齐官方面（toMinecraftVersion 补 summary/urlSuffix 取 catalog）。

### 8.11 批 C 施工设计（2026-12-19，预研二轮：QCL 参照修正 + ZL2 接点实证全录）

**QCL 参照修正（LegacyArchiveInstallTask 505 行精读）**：QCL 通道=launchwrapper 变体——**无 legacyfix、无 `--appletClass`**（applet 子型探测在自带修复版 1.6 注入器 AlphaVanillaTweakInjector 内部：先 `net.minecraft.client.MinecraftApplet` 后 `com.mojang.minecraft.MinecraftApplet`，仅 1.6 有回退→lw 版本按代选 1.5/1.6）。移植只取**过程纪律**：`.info` 只解析 `url:` 单字段；jar 下载 3 次重试 + http/https 双候选轮转；`isUsableJar`（PK 魔数+≥1KB，Betacraft 空响应是真实场景）；依赖失败不回滚不报错（启动检查补）；取消删半截 jar 不算失败。字段面不照抄——纯 legacyfix 链是新设计。

**ZL2 接点实证**：

| 面 | 实证 | 文件 |
|---|---|---|
| 安装链 | DownloadGameScreen→GameInstaller.installGame（TaskFlowExecutor）→MinecraftDownloader.getDownloadTask→`commonScheduleDownloads(gameManifest,…)`——下载面全消费 GameManifest（Java 类 Gson 反序列化），**合成 json 可直接喂标准 jar/libraries/assets 下载管线** | GameInstaller.kt L88-150/L610-623、MinecraftDownloader.kt L134-223 |
| 混合 json | `arguments.jvm` 独立读（L286）；game 面 `minecraftArguments` 优先、`arguments.game` 兜底（L382）——**老式 minecraftArguments + 新式 arguments.jvm 混用合法** | LaunchArgs.kt |
| jvm token | varArgMap 有 `${library_directory}/${classpath}/${natives_directory}/${version_name}`，**无 `${game_directory}/${assets_root}`** → 需补 2 键（★注：否则 `-javaagent=…=${game_directory}` 只能安装期物化绝对路径，隔离/gameHome 切换即破）；game 面 token 全（L359-366） | LaunchArgs.kt L249-261 |
| classpath | jvm 面无 `${classpath}` 时自动 `-cp` 追加；libraries 按 json 列 + clientJar 殿后——**legacyfix「agent+classpath 双上」ZL2 原生满足**（§8.6 复验）；缺库静默跳过（L308-310）→ 安装通道必须负责回填 | LaunchArgs.kt L250-335 |
| sha1 容错 | DownloadTask `sha1.isNullOrBlank()` 即跳校验——**BC 自有 jar 烘焙期不必全量补 hash**（mojang objects url 的 sha1 免费内嵌） | DownloadTask.kt L75-81 |
| 扫描 | 只认 `versions/<id>/<id>.json` 有效（§8.5 已钉）——合成 json 的扫描/启动零改动 | VersionsManager.kt L160-188 |
| 镜像改写 | client/library url 均过 `mapBMCLMirrorUrls()`——非 Mojang 域（betacraft/GitHub）预期原样透传，**施工期抽验** | BaseMinecraftDownloader.kt L120/L184 |

**构件面**：legacyfix=`CreatorCSIE/legacyfix-attic` Releases `26.12-attic.10`（坐标 `uk.betacraft:legacyfix:26.12-attic.10`，jar 1121525B，sha1 从本地 build/libs 计算入表）；addon 五件同 tag 已发——**一期只挂 agent 本体，addon 链挂后单**（★注）。

**施工设计（五件套）**：

1. **烘焙表** `assets/game/legacy_version_archive.json`（生成脚本 `tools/legacy_bake/bake.js`，node 一次性可重跑）：290 条 `{id, otherName, era, launchMethod, mainClass, jar{url,sha1?,size?}, infoUrl, compileDate, releaseDate, proxyArgs, protocol, appletClass?}` + `manifestAliases` 14 行（§8.10 表）+ legacyfix 构件常量块。**assetIndex 全表钉 pre-1.6**（★注偏离 §8.7 per-entry 设计：BC v2 索引 objects 不在 Mojang CDN、ZL2 对象下载面只认 piston-data；per-era 索引=体积优化非正确性，挂后单）。`appletClass` 构建期 jar 探测烘焙（§8.7 消探测纪律延续，MinecraftApplet 双 FQCN 试名）。
2. **数据层** `game/versioninfo/LegacyArchive.kt`：烘焙表加载（进程内缓存）+ version_list 热更（运行时拉→diff 新 id→仅新 id 拉 `.info`→本地缓存文件扩展；未知 launch-method **显式报错**）；`MinecraftVersion.Type` 扩 `PreClassic/Classic/Indev/Infdev/RC`；`MinecraftVersion` 加 `isLegacy` 来源标（分派判据，替代 QCL `.info` 后缀判——ZL2 形态更干净）；`MinecraftVersions` 第三注入：manifest 的 old_alpha/old_beta **全剔** + BC 条目注入 + 1.0+ 同名 BC 条目跳过（双向让位）。
3. **UI 层**：`getVersionComponents` 加 5 分支（新 strings key×5；图标暂复用 img_old_grass_block/img_old_cobblestone/img_command_block，自建图标批 G ★注）；搜索过滤面扩 otherName+manifestAliases（rd-132211 可搜到 pc-132011）。
4. **安装通道** `game/download/game/LegacyInstall.kt`：模板 `assets/game/legacy_launch_template.json`（**纯 legacyfix 变体**重写：mainClass=AppletLauncher（classic/pre-classic）/Minecraft（indev+）；minecraftArguments=`${auth_player_name} ${auth_session} --gameDir ${game_directory} --assetsDir ${game_assets} --assetIndex ${game_assets}/indexes/pre-1.6.json`（+AppletLauncher 段 `--appletClass <表值>`）；arguments.jvm=`-javaagent:${library_directory}/uk/betacraft/legacyfix/<ver>/legacyfix-<ver>.jar=${game_directory}` + `-Dlf.assetsDir=${assets_root}` + `-Dlf.version=<id>` + `-Dlf.deawt.disable` + `-Dlf.iconnoop` + `-Dlf.gl4esquad` +（id<b1.6）`-Djava.util.Arrays.useLegacyMergeSort=true`；libraries=官方 b1.7.3 骨架去 launchwrapper/jopt/asm/twitch + legacyfix 条目）→ 合成写 tempClientDir → MinecraftDownloader 加 public `getDownloadTaskForManifest` 入口（小重构 ★注）→ GameInstaller 复制/隔离收尾。分派：GameDownloadInfo 带 isLegacy → getTaskPhase 分流。
5. **验收**：0.0.14a_08 / in-20100223 / b1.7.3（合成遮蔽链）三点装机直启渲染正确 + 键盘输入通道顺带判读（挂账项）。

### 8.12 装机实证三修正 + 黑屏悬案结案（2026-12-20，批 C 验收轮）

终版合成链（模板+烘焙表+attic.11）三点验收全绿后钉板。证据图 `<scratch>/seashore-c/final_{c0014,in223,b173}.png`。

**修正一：DeAWT 条件挂载（推翻 §8.1「一刀切默认关」）**。判据=主类形态：`AppletLauncher` 形态**禁挂** `-Dlf.deawt.disable`——disable 下 AWT 落 Cacio 离屏，游戏画面永不到达 Android surface（黑屏）；`Minecraft` 主类形态维持关（§8.1 实证无收益）。LegacyInstall 合成期按 mainClass 前缀分流（`__DEAWT__` 占位）。副产物：classic 硬分辨率左下象限问题随终链**消失**（deawt 桥 + classic-resize 补丁全屏渲染）——§7.3 挂 legacyfix-attic 的「classic 分辨率」悬案视为已闭。

**修正二：资产面交 legacyfix 原生，模板去资产字段**。`--assetIndex` 路径式/名称式 legacyfix 均不识别 Mojang pre-1.6 索引；GameArgs 按 `-Dlf.version` 自解 BC 日期索引拉 betacraft。故模板**不带** assets/assetIndex 字段与 `--assetIndex` 参数，ZL2 侧零资产下载（推翻 §8.11-4 的 assetIndex 设计行）。

**修正三：iconnoop × lwjglx VerifyError → agent 必须 ≥26.12-attic.11**。attic.10 release 的 IconNoopPatch 用 insertBefore 塞裸 return，而 lwjglx `Display.setIcon` 返回 int → `VerifyError: Method expects a return value` 杀游戏线程（模板挂 `-Dlf.iconnoop` 起即触发）。attic 仓已修（setBody 分返回类型），产物 `26.12-attic.11`（sha1 `810168bb7aba89d4442867c9636d034a7113ff87`，1121698B）。烘焙表 LEGACYFIX 常量块已刷 attic.11 重烘（287 条不变）。**发版硬依赖**：~~GitHub Release `26.12-attic.11` 未发前 url 404~~ **2026-12-20 已发版销账**——release 附件实测 sha1 `6b5ee12d`/1121676B（**≠本地构建件**，attic.10 前科复验成立），常量改钉 release 值重烘后走真实下载链端到端验收：清场→UI 装机→GitHub 拉取 sha1 校验过→c0.0.14a_08 全屏渲染。IconNoopPatch 修复已入 attic 仓（`0ca46e6`），桌面影响面论证=零（不挂参数补丁不加载；挂参数 no-op 语义不变，仅 int 变体从必崩修正为正常返回桩）。

**黑屏悬案结案（非 agent 回归）**：c0.0.14a_08×终版链黑屏根因=`AppletLauncher.main → LevelProxyConfig.promptIfNeeded`——无 `-Dlf.proxy.levelServer` 且无 `<gameDir>/legacyfix/level-server.txt` 时弹 Local/Online 首次询问 JOptionPane；Android 弹窗到不了屏=主线程永久阻塞（线程 dump 实锤：main WAITING 于 AWTTreeLock@WaitDispatchSupport.enter，EDT 空转；EGL 60fps 空转 swap=黑屏指纹）。仅 AppletLauncher 形态中招（indev+/beta 主类不走此路，故三点中只 classic 崩）。修复=模板 jvm 面钉 `-Dlf.proxy.levelServer=local`（数据化、零文件残留；要在线存档删参数或写 level-server.txt 皆可）。★后续设置页调整轮补一个 levelServer 设置项（用户拍板：默认 local 不争——小白遇弹窗黑屏不知所措；设置项是给知道自己在要什么的人的出口）。二分过程曾误疑新 agent 回归：旧 release jar 回推后崩 VerifyError（修正三），真凶才浮出。

**验收补记**：b1.7.3 合成遮蔽链 json 形状审计全对（mainClass=Minecraft/零 launchwrapper/deawt.disable 挂/client=官方 jar+objects 内嵌 sha1）；in-20100223 触控菜单跳转活；键盘通道判读仍挂账（indev 深层触控映射一并挂）。

### 8.13 classic 象限竞态根因 + A/B/C 修复链（2026-12-20，插桩取证→stub 修复→lwjglx 入补丁面）

**§8.12「classic 分辨率悬案已闭」判早，复开并已修**。装机插桩实证（<scratch>/seashore-c/，instr_r1-6）钉死三事实：① native 第一枪 `changeMonitorSize` 恒先于 createWindow，窗口出生=屏真尺寸（2400×1080），「出生 0」假设出局；② 象限尺寸=游戏请求值 640×480——lwjglx `Display.createWindow` 里 `displayWidth = mode.getWidth()` 覆写权威值，native 第二枪永不到达时无纠偏（左下象限渲染+拉伸）；③ 全屏轮=第二枪到达触发派发（竞态非确定性）。根因=**事件先于订阅 + 请求值覆写权威值**双叠加。

**修复 A+B（GLFW.java stub，3.3.3/3.4.1 双落，★注记）**：A=`glfwSetWindowSizeCallback`/`glfwSetFramebufferSizeCallback` 注册即重放（判据 `cbfun!=null && mGLFWWindowWidth!=0 && mGLFWWindowMap.containsKey(window)`，晚订阅者补发已达事件）；B=`glfwPollEvents` 开头电平对账（遍历 `mGLFWWindowMap`，lastDispatched 与权威值不符即 `internalWindowSizeChanged`，边沿丢事件兜底）。验证=插桩形态 4 有效轮全屏（fix_r3/V1/V3/V5，V5 实证 B 先投+迟到枪被 SkipDedup 吞）；**干净无桩版复验两轮全绿**（clean_r1/r2）。

**修复 C（lwjglx 入补丁面，B 形态=最小覆写）**：分仓（Amethyst→FCL→ZL2 fork 链）是「重构建+追上游+共享产物」三事逼出，我们三不占；仓内已有 GLFW.java 源码覆写先例。施工=`Display.java` 双版本入仓（`LWJGL/<ver>/src/main/java/org/lwjgl/opengl/`，**按分支切源**：3.3.3 钉 `wip/rebase_3.3.3 @ 5a85b23b`、3.4.1 取 `wip/rebase_3.4.1`，两分支补丁位同构、仅 getPixelScaleFactor 差异，装机 jar 与分支对版实证=该符号 3.3.3 有/3.4.1 无）+ ★两处：① `windowSizeCallback.invoke` 直写 `displayWidth/Height`（旧路只存 latest* 等 processMessages 消费，create→首帧 update 留 640 空窗）；② `Window.setCallbacks()` 换序到 `displayWidth = mode.getWidth()` **之后**（让 A 的注册重放成为最后写者）。构建=`lwjglxPatched` Jar 任务：原 lwjgl-lwjglx.jar 剔 `Display*.class` + 注入编译覆写版回写 assets（Display 与 LWJGL2 同类同 jar，不进 merged jar，classpath 拓扑零变化）；lwjgl-lwjglx.jar 仍留 excludedModules 名单（merge 排除面不变，doLast 原样拷贝改由任务接管）。留底=reference/lwjgl3 浅克隆（blob:none+sparse，gitignore 外仓不入 git）。

**C 版验证**：c0.0.14a_08 两轮（fixC_r1/r2）全屏、日志 640 命中=0（修复前恒 1）、`No window pointer found: 0` 栈=既有上游现象（游戏线程建窗前调 setDisplayMode，旧日志同在，非回归）；in-20100223 indev 主菜单全屏 111fps；b1.7.3 用户目测启动态零过渡中（装机自动化轮两次未达启动按钮，转人工）。AVD 事故一笔：连跑多轮叠加残留进程 qemu freeze，纪律=**每轮验完即 force-stop 清场**。

**b1.7_03 目测两现象确诊（2026-12-20 晚，修复 D/D2 装机轮）**：

*现象1 splash 段 854×480 两态——Display 层治不了，判游戏侧*。b1.7_03 是 Applet 模式（`Display.setParent(Canvas)`，主循环按 Canvas 尺寸对账 resize）。游戏内部视口字段初值=applet 请求 854×480，**splash（Mojang logo）在主循环之前**用该初值渲染视口→小窗；主循环第一轮才 resize 全屏。修复 D（Display 初值播种）+D2（canvas 播种）只覆盖主循环段，splash 段残留已实测确认。消除需游戏侧 patch 构造尺寸（legacyfix patch 面）。~~**用户拍板（2026-12-20 晚）：接受现状不修**——splash 段几秒小窗可接受，游戏侧 patch 有 splash 拉伸风险且收益小。本现象销案。~~（同晚改判「放弃接受现状」→ 立项 ViewportSeedPatch，见下「执行记录」）

*classic 640×480 初态核查（2026-12-20，用户实测「还在」→ 探针连拍定案）——**§8.8 覆盖判定收窄***。探针实证（burst 连拍 + LF/FINE 日志）：`classic-resize - Applied`、guard 摘除、`GLFW: Set size 2400×1080` 全链路正常，**进世界后全屏**；但 **"Generating level" 加载屏阶段仍左下 640×480 小窗（~3-6s）**。机制=b1.7.3 splash 同构：classic `MinecraftApplet.init()` 构造实参硬编码 `new Minecraft(this, 640, 480)`，加载屏渲染在主循环 `while(!isCloseRequested)` **之前**，而 ClassicResizePatch 对账点就在该调用处——**主循环段覆盖成立，pre-loop 加载屏段不覆盖**（§8.8「同帧生效」判定仅对主循环内成立，收窄）。消除需 patch MinecraftApplet.init 构造实参（legacyfix 侧，与 b1.7.3 splash patch 同权重）——按用户对现象1 的「接受现状」判例，同型 transient 建议一并接受，待拍板。附带发现：classic 游戏线程首跑恒 `IllegalStateException: Display must be created`（Keyboard.create，lwjglx 时序）后二跑成功恢复——独立挂账观察项。`--width/--height` 注入方案二次作废（AppletFrame preferredSize 只影响 canvas，加载屏读的是构造实参）。

**pre-loop 视口初值修复立项（2026-12-20 晚，用户改判「放弃接受现状」→ legacyfix-attic 新补丁）**：

**设计：`ViewportSeedPatch`（id=`viewport-seed`，一补丁两作用面）**
- **语义**：类加载期把游戏侧 pre-loop 视口字段初值播种为屏真尺寸。与 `classic-resize` 正交共存——seed=构造期初值（治 splash/加载屏段），resize=主循环逐帧对账（治运行期漂移），互不干扰、无顺序耦合、不改 classic-resize 门。
- **平台门（Android 启用、桌面零影响）**：`shouldApply` = Android 指纹（`System.getenv("AWTSTUB_WIDTH")!=null` 或 `os.version` 以 `Android-` 开头——ZL2/Pojav 系注入实证）&& `-Dglfwstub.windowWidth/Height`>0（启动器恒下发）。桌面 Betacraft 两条件皆不满足恒 Unapplicable。
- **作用面 A · classic 加载屏**：ExprEditor `edit(NewExpr)` 拦截 MinecraftApplet.init() 内 `new Minecraft(applet, 640, 480)`，宽高实参换 seed。形状容错匹配（(Applet,int,int) 且后两实参为常量推送），不硬编码混淆名。
- **作用面 B · b1.7.3 splash**：`net.minecraft.client.Minecraft` 构造器 `insertAfter` 覆写 gameWidth/gameHeight（复用 classic-resize「boolean,int,int」三连字段探测法）为 seed。门=字段形状命中，避免与面 A 双打。
- **开关纪律**：`def=true`，自动带 `-Dlf.viewport-seed.disable` 出口（Patch 基类语义）。
- **发版链**：attic commit → 发 `26.12-attic.12` → 烘焙表钉新 release 附件实测 sha1/size（纪律禁本地值）→ 三点回归（c0.0.14a_08 加载屏直全屏 / b1.7.3 splash 直全屏 / in-20100223 无回归）+ 桌面影响面=零论证。
- **风险预登记**：① classic 各小代构造形状差异（容错匹配兜）；② beta insertAfter 被后续赋值覆盖需实测（splash 在构造后主循环前，理论安全）；③ classic 首跑 `Keyboard.create` IllegalStateException 独立挂账不在本面。

**ViewportSeedPatch 执行记录（2026-12-20 深夜，attic 侧施工发版 + 本侧改钉）**：

- **设计修正（jar 实证，交接单「需实证点」①出局）**：面 A（NewExpr 常量推送拦截）**证伪**——c0.0.13a→b1.7.3 全部 applet `init()` 构造实参均为 `getWidth()/getHeight()` 调用结果，无常量推送。收敛为**单面**：boolean,int,int 三连字段探测（同 ClassicResizePatch 法）+ 对「确有 PUTFIELD 宽度字段」的构造器（`assignsIntField` 字节码门，防误打不赋视口的构造器）`insertAfter` 尾部覆写为 seed。平台门（AWTSTUB_WIDTH/os.version=Android-* && `-Dglfwstub.windowWidth/Height`>0）、`def=true` 带 `-Dlf.viewport-seed.disable` 出口、与 classic-resize 正交、桌面影响面=零——均按原设计。
- **落地**：attic commit `b2c9066`（ViewportSeedPatch.java 166 行 + Patcher 注册 1 行）；静态验证五 jar javap（c0.0.13a / c0.0.14a_08 / c0.0.20a_02 / in-20100223 / b1.7.3）构造尾 SIPUSH seed→PUTFIELD 到位。
- **发版**：`26.12-attic.12` 主 jar Release 附件实测 **sha1 `b38227d21f89637e010b3008f6d96717139370ca` / 1125679B**（下载件 sha256 与 GitHub digest `416294d6…` 对账一致）；烘焙表 `legacy_version_archive.json` + 源头 `tools/legacy_bake/bake.js` LEGACYFIX 块已改钉 .12。
- **装机三点回归（2026-12-20 深夜，d-3）**：**b1.7.3 ✅**（viewport-seed Applied、classic-resize 正确 Unapplicable、Mojang splash 直全屏 `reg2_b173_10.png`、主菜单全屏，现象1 销案）；**in-20100223 ✅**（Applied、无 VerifyError、indev 主菜单全屏 30fps `reg2_in223_12.png`，无回归）；**c0.0.14a_08 ❌ 硬回归**——`VerifyError: com/mojang/minecraft/c.<init>(Ljava/awt/Canvas;IIZ)V "Incompatible type for getting or setting field"`，游戏线程 init 即死（`reg3_game.log`）。
- **classic 崩因实证（`-Dlf.dumpClasses` 取补丁后字节码，`patched_c.txt`）**：该构造器原码尾部有 `258: astore_0`（catch AWTException 的 handler **把异常对象写进 slot0 覆写 `this`**）后接独立 `return`；javassist `insertAfter` 把 aftercode 合并到共享尾，验证器在汇合点把 local0 并集为 Object → `putfield a:I` 被拒。注入指令本身形状正确（`aload_0; sipush 2400; putfield a:I` 成对，字段探测 a/b 无误）——b1.7.3/indev 构造器无此 handler 形态故无恙；**静态 javap 验形抓不到这类数据流问题，需过一遍 JVM 验证器**（如 `-Xverify:all` 加载或装配期验证）。
- **修复方向建议（交 attic 侧定夺）**：弃 insertAfter，改 CodeIterator 在**原码首个 `putfield <width>:I` 之后**插桩（主路径中段，local0 恒为 this，无汇合污染）；或复活 NewExpr 面（applet init 的构造点实参虽非常量，`$_ = new MC($1, seedW, seedH, ...)` 替换本就不要求常量推送）。
- **钉版决定（待用户拍板）**：classic 装机链被 .12 打崩——建议烘焙表+bake.js **暂回 .11** 保 classic 可启动，待 `26.12-attic.13` 修复再改钉。

**26.12-attic.13 修复轮（2026-12-20 深夜，用户转单即修即发，三点复验全绿销案）**：

- 修复 commit `35308f1`「mid-body code insertion」= 交接单方向 1：弃 insertAfter，改在构造器主路径首个原码 `putfield <width>:I` 之后 CodeIterator 插入 seed 赋值（local0 无汇合污染）。
- Release 附件实测 **sha1 `81f6217ad36ed552cb9136cbc27ddd9e559198b3` / 1126309B**（sha256 与 GitHub digest 对账一致）；烘焙表+bake.js 已改钉 .13（.12 钉版作废，未走「暂回 .11」备选）。
- 装机三点复验（清版本重装走新链，证据 `<scratch>/lf12/r13_*.png`）：**c0.0.14a_08** `Generating level` 加载屏直全屏（`r13_c0014_10.png`，640 小窗根除）+ 世界渲染 33fps（`r13_c0014_16.png`）+ 无 VerifyError，**现象2/classic 640 悬案销案**；**b1.7.3** 主菜单直全屏 56fps 无角落小窗（`r13_b173_11.png`，现象1 维持销案）；**in-20100223** 主菜单全屏 35fps 无回归（`r13_in223_12.png`）。
- 装机插曲一笔：AVD 重装后曾入 freeform 小窗态干扰点按，`user_rotation=1`+关自动旋转恢复；**纪律补：装机轮前验 `screencap` 尺寸=2400×1080 且应用全屏**。
- 挂账不变：classic 首跑 `Keyboard.create` IllegalStateException 观察项；Quit freeze 修复路线待拍板（真机复判优先）。

*现象2 Quit Game 冻结——线程转储实证，根因=paulscode CommandThread 用户态自旋*。证据链（quitdump_v3/，75 轮 1s 间隔全线程表）：
- 日志序列：`Stopping!` → `SoundSystem shutting down...` → `Error in class 'SoundSystem' / Command thread did not die! / Ignoring errors... continuing clean-up.`（SoundSystem 发 QUIT 命令后等 CommandThread 死亡超时放弃）。
- 线程表时间线：点击后某轮起，无名 Java 线程 `Thread-3`（TID 5051）转 **R 态并持续自旋 3.5+ 分钟不退出**；同期游戏主线程回 `do_epoll_wait`（main 已返回）、其余线程全睡；线程数 63→60（3 个游戏线程正常退出，唯独它不走）。
- CPU 采样：utime 4 秒 +433 ticks ≈ **单核 100% 忙等**（syscall=running，非内核阻塞）——与 CommandThread 卡在 native OpenAL 调用轮询（AVD OpenSL ES 堵，早期日志 `pthread_mutex_lock_timeout_np returned 110`）一致。
- `debuggerd -b` 两轮均 tombstoned 超时无法附加（进程对 dump 请求无响应，佐证 native 忙等持锁形态）。
- 非 daemon 的 CommandThread 不走 → JVM 不退 → 画面定格最后一帧，直到启动器退出链 killProgress 才收尸（实测 12~75s）。
- 副产物：assets 缺 ogg `2fe092579d9637e2d160319820ee08e60a237bb7`（标题音乐），CodecJOrbis 报错非致命，但 shutdown 栈显示 CommandThread 死亡前还在处理该 newSource 命令，或为自旋诱因之一。
- **判**：疑 AVD 特异（OpenSL ES 堵），真机复判前不动手术。修复候选：(a) 真机验证；(b) 启动器退出看门狗（游戏 main 返回后 N 秒未退强制 jvmExit）；(c) patch paulscode CommandThread 为 daemon（游戏侧，重）。
- **拍板（26.12-21）**：路线 (a) 真机复判先行，暂不动手术。判据：真机 b1.7.3 进世界→Quit Game，正常 1~3s 内进程收尸退场＝AVD 特异确诊，(b) 降级为可选兜底挂账；真机同样定格（>8s 或需手动杀）＝复现成立，转 (b) 看门狗施工（接线点已勘明：`Launcher.launchJavaVM` 阻塞在 `VMLauncher.launchJVM`，监控线程以日志 `Stopping!` 武装、N 秒未返回强制 `ZLNativeInvoker.jvmExit(0,false)`；注意本案卷 L372 教训——触发器别依赖日志实时性，复判取证以秒表+进程存活为准）。复判取证包：收工时间实测 + `versions/b1.7.3/SeashoreLauncher/latest_game.log`（看有无 `Command thread did not die!`）。
- 取证方法论一笔：`latest_game.log` 写入有缓冲，**日志 grep 触发器不可靠**（检出 Stopping! 时进程可能已死）；正确姿势=点击后立即无条件高频抓 /proc 线程表。kill -3 会打挂 AVD，用 /proc wchan+state+utime 采样即可定位自旋线程。

*现象2 真机复判执行 + 根因翻案（26.12-21，免 Root 真机 zircon/23090RA98C/Mali/Android 16，`com.seashore.launcher.debug` 手装）*：
- **复现成立，非 AVD 特异**：b1.7.3 主菜单 Quit Game（00:37:52 日志 `Stopping!`→`Command thread did not die!`）→ 00:40:22 复查进程仍活（**定格 150+s**），两轮 screencap 字节级一致（`<scratch>/quitreal/r1_now.png`/`r2_now.png`）。免 Root 取证姿势：`pidof`+`top -H -b -p`+`run-as cat` 三件套够用。
- **形态差异**：真机 61 线程全睡无自旋（AVD 是 CommandThread R 态单核 100%）——同判据不同死法，都卡「JVM 等一个不死线程」。
- **根因翻案（用户指方向「LW 链路正常」引发取证，链回归确诊）**：
  - LW 上游对照：launchwrapper 1.5/1.6（libraries.minecraft.net jar 反汇编）`Launch.main = new Launch().launch(args); return`，**无 System.exit**（1.6 异常路径连 exit(1) 都没有）；LegacyLauncher（1.12 版）同样无；`mio.Wrapper`（ZL2 捆绑，我方链实际入口，日志栈 `Minecraft.main←mio.Wrapper.main:21`）正常路径也无 exit——**wrapper 尾巴不是差集**。
  - b1.7.3 本体（minecraft-verification-analysis 可读树 `src-minecraft-beta-1.7.3/net/minecraft/client/Minecraft.java` L1467-1518）：`main→startMainThread` 起非 daemon「Minecraft main thread」即返回，唯一合法退出=`GameWindowListener.windowClosing`（shutdown→join→`System.exit(0)`）。
  - **真差集=DeAwtPatch 的退出三件套**（legacyfix-attic `patch/impl/lwjgl/DeAwtPatch.java` L37-42/L207-217：run 后 `System.exit(0)`、run 异常 catch `exit(1)`、update SHUTDOWN_HOOK=AL.destroy+Display.destroy+exit(0)）。`Patch.getSetting()` 门控=`lf.deawt.disable`（`patch/api/Patch.java` L54-68），我方 `LegacyInstall.kt` L76-80 对 Minecraft 主类形态传 `-Dlf.deawt.disable`（§8.1 拍板关 DeAWT）→ **DeAwtPatch 整体不 apply，退出补丁被连坐**。QCL/LW 时代 DeAWT 开着，退出修复搭便车所以正常——**关 DeAWT 时把退出语义一起丢了，属我方链回归**。
  - 旁证预测（可装机验）：classic 形态 DeAWT 强制开（AppletLauncher 黑屏案 §8.12），其 Quit 退场应不受此病。
- **修复路线改判**：根治=attic 侧把退出三件套从 DeAwtPatch 拆成独立补丁（不受 deawt 门控，deawt 开时去重），交接单已拟转用户；(b) 看门狗降级为兜底缓做；(c) patch paulscode CommandThread 为 daemon（legacyfix-attic 游戏侧，重，且真机若无此病则白打）。QuitGameAddon 不用（用户判：纯 applet 链 quitgame 按钮专用）。

*现象2 `.14` AVD 复验轮（26.12-21 凌晨，`exitAfterRun` 验证+第二层根因）*：
- **装机陷阱一笔**：烘焙表改钉只作用**新装版本**——AVD 存量 b1.7.3 的合成 json 仍指 .13 库（日志 `Loading agent (26.12-attic.13)` 露馅）。免重装修复=推 .14 jar 进 `libraries/uk/betacraft/legacyfix/26.12-attic.14/` + sed 版本 json 改钉（4 处）。
- **架构更正**：ZL2 游戏跑在**独立进程 `:game`**（非 UI 进程），取证必须 `ps -A | grep ':game'` 取 pid；且该 JVM 不给 Java 线程设 comm 名（CommandThread 显示为 Thread-N），「Minecraft main thread 消失」是命名假象，认线程要靠 utime 累积画像。
- **补丁验证全绿但不充分**：`-Dlf.debug` 实证 `exit hooks installed (hookUpdate=false, exitAfterRun=true)`；`-Dlf.dumpClasses` 拉最终字节码 javap 确认 run() 每条返回路径前挂 `System.exit(0)`、addCatch exit(1) 在位。
- **第二层根因=资产缺口引的 cleanup 死锁**：`newsound/random/click.ogg`（objects 段登记、三索引皆有）未进对象池 → CodecJOrbis 装载失败 → CommandThread 在 CommandQueue 无限重试自旋（R 态，utime 5081/4s+463 实证）→ 游戏线程 cleanup 后段 `AL.destroy()` 卡 alsoft 锁（futex_wait）→ **run() 永不返回 → exitAfterRun 鞭长莫及**。补推该 ogg（sha1 对账+7046B）后 Quit Game **正常秒退**——`.14` 退出链本身无罪。
- **legacyfix 资产面疑点**（待 attic 评估）：`AssetUtils.downloadAssets` 只遍历 `custom` 段（L267），主 `objects` 段靠代理按需拉取——拉取失败（AVD 网络史）无重试兜底？且 CommandQueue 对缺文件应设失败上限而非自旋（健壮性）。
- **看门狗 (b) 复活论据**：「Stopping!」位于 `shutdownMinecraftApplet`（可读树 Minecraft.java L462），**存盘在前声音清理在后**→ 以 Stopping! 为武装点、N 秒未退强杀 `:game` 数据零损失，可兜一切 cleanup 死锁变体（含真机 OpenAL 怪病）。是否上线待拍板。

**第三层根因=资产布局错位（26.12-21，用户拍板「启动器层先保」：attic 第二单不发、看门狗暂搁）**

- **真因**：官方 pre-1.6 索引声明 `map_to_resources:true`（`launchermeta…/pre-1.6.json`，sha1 `3d8e5548…`/74091B），而 `BaseMinecraftDownloader.loadAssetsDownload` 对该标志走**键路径布局**写 assets 根；游戏与 legacyfix 只认 **hash 布局** `assets/objects/xx/hash`。装机实证：assets 根有键布局文件（music/lang/icons…），objects 池仅 251 目录/1234 文件（legacyfix 代理按需拉），`click.ogg`(`2f/2fe09257…`) 缺 → 即上文 CommandThread 自旋的缺件来源。**布局错位=缺件的机制根因**，非 legacyfix 拉取失败。
- **施工（本侧，三处）**：① `legacy_launch_template.json` 加 `assets`/`assetIndex` 字段（`__ASSET_*__` 占位符）；② `LegacyInstall.composeVersionJson` 用 `LegacyArchive.assetIndexBlock()`（烘焙表顶层块，单一数据源）填占位；③ `loadAssetsDownload` 对 `isMapToResources` 强制 hash 布局落 `objects/`，★注记只影响老版本链（现代索引无此标志），`isVirtual` 键路径分支不动。
- **静态验证全绿**：本地重放占位替换 → 合成 json 合法，`assets=pre-1.6`、`assetIndex` 四字段对账烘焙表；`assembleDebug` 通过；APK 内 `assets/game/legacy_launch_template.json` 含新字段、烘焙表 `assetIndex` 块在位。
- **装机验收未过（挂账，取证卡点三条）**：AVD 重装 b1.7.3/c0.0.14a_08 后，下载任务总大小恒 **12.97MB**（不含 ~2600 objects 的体量），且 `assets/indexes/` 只有 legacyfix 自拉的 `20100212.json`、无 `pre-1.6.json`，`assets/objects/` 为 0，`cache/temp_game/.minecraft/versions/` 空 → **合成链疑似未生效**。取证障碍：① 该轮 `files.betacraft.uk` DNS 解析失败（DoH 亦不通，日志 `version_list hot-update failed (offline?)`），老资产索引源不可达；② 免 root 下 `strace -f` 附加后 10s 内零文件 syscall，无法定位写入路径；③ UI 自动化在远古老版本详情页不稳定（返回键易退出到桌面，误触「启动游戏」拉起 `:game`，已 force-stop 清场）。
- **下一步判据（复跑前须先满足）**：网络可达 `launchermeta.mojang.com`/`files.betacraft.uk`；装机后先看任务总大小是否跳到 objects 全量体量、`assets/indexes/pre-1.6.json` 是否落盘、`assets/objects/xx/2fe09257…` 是否存在；再手点 Quit 验 1~3s 收尸 + classic/indev 三点回归。
- **预取源覆盖对账（26.12-21，用户提出「官方 assets 可能不给 b1.7.3 注册 resources」→ legacyfix-attic 语义+双索引 diff 钉死）**：
  - **legacyfix 消费语义**（`common/…/proxy/assets/AssetUtils.java`）：运行期索引=`GameArgs.getAssetIndexPath()`（**BC 日期索引**，非官方 pre-1.6）；`initAssets` L188 按该索引 hash 拼 `objects/xx/hash`（hash 布局实锤）；`downloadAssets` L267 **只主动拉 `custom` 段**（url 缺省才回落 mojang，BC 全带 resources.betacraft.uk 直链）；`GameDirPatch` 仅路径重定向**无按需拉取兜底**——objects 段缺件=结构性缺（click.ogg 事故的机制本体）。
  - **b1.7.3 双索引 diff 实测**（官方 pre16.json × 设备端 legacyfix 自拉的 20100212.json）：BC objects 70 键中 **69 键与官方同 hash**（含 click.ogg `2fe09257…`）；唯一键级缺口 `newsound/random/explode.ogg`(`9e22b5ae…`/12808B) **=官方 `newsound/random/old_explode.ogg` 同 hash 同尺寸**——objects 池按 hash 寻址、键名无关 → **官方 pre-1.6 全量预取对 BC objects 段覆盖=100%**，custom 段 4 文件（calm1-3/bow）legacyfix 自理。**施工设计不改**。
  - **验收轮待办**：其余 era（classic/indev/alpha）的 BC 日期索引 hash 覆盖率批量对账（bake.js 拉各索引 diff pre-1.6 objects，预期同 b1.7.3 结论；若有真缺口条目，预取列表需并入）。
- **二轮复跑定性（26.12-21 晚，「再跑一遍」轮）**：AVD 网络半死（qemu DNS 代理死，`-dns-server` 重启无效；app 侧 ResilientDns DoH 时通时断，mojang/xsts/minecraftservices 域全不可达）→ 装机链**两轮均卡死在准备段（认证/manifest 刷新），从未进入下载计划阶段**。定罪证据：两轮面板数字**逐字节相同**（11.11MB/12.97MB 86%）且 strace 零 openat/零 connect——**12.97MB 是准备段占位显示，与任务真实内容无关**，前轮「12.97=资产没进计划」的疑点作废。**离线全链路仿真（宿主网，复刻新 loadAssetsDownload 逻辑跑 live pre-1.6.json）**：sha1 `3d8e5548…` 对账烘焙表 ✓；objects=**749 键/47.2MB**（判据修正：装机任务真实总量应 ~60MB 级，非前记 44MB/2600 文件）；`map_to_resources:true` → 全部落 `assets/objects/xx/hash` ✓；click.ogg(`2f/2fe09257…`)、BC explode 同物 `old_explode`(`9e/9e22b5ae…`) 覆盖 ✓。**代码链静态面全部钉死，端到端验收唯一阻塞=网络环境**（换网好时段或真机复跑；判据=任务总量 ~60MB 级 + `indexes/pre-1.6.json` 落盘 + `objects/2f/2fe09257…` 存在）。
- **真机端到端实测（26.12-22 凌晨，O7QCBIZLBMQOUSLB，新 APK 23:59 装）**：**预取链全绿**——清场重装后面板实数 `752/753 文件, 48.82/49.89MB`（与离线仿真口径吻合：749 资产键去重 468 件 + jar/json/libs），`assets/indexes/pre-1.6.json`（74091B）落盘、`objects/2f/2fe09257…`（click.ogg）与 `objects/9e/9e22b5ae…`（explode 同物）双双命中、468/468 无缺件——**AVD 两轮没跑到的段，真机一次跑穿**。
- **★生产面新险（真机实锤）**：最后 1 件卡死=**legacyfix jar 单候选源**——烘焙表 url=`github.com/CreatorCSIE/legacyfix-attic/releases/download/...`，`mapBMCLMirrorUrls` 不映射 GitHub Release 域 → 国内网络到不了 GitHub 下载链的用户**装机必挂在这件**（日志 `All 1 candidate source(s) failed`，任务报 `Failed to download the game!`）。验收绕行=宿主拉原件（sha1 `76c48460…` 对账 ✓）push 进 `libraries/…/26.12-attic.14/` 重跑秒过校验。**根治待拍板**：jar url 加镜像候选（ghproxy 系）或随 APK 内置兜底件。
- **AVD 污染件一笔**：AVD 端 `.14` jar 实测 sha1 `8b5c2f37…`/1134614B ≠ 钉值（前轮推送环节被污染），**AVD 复跑前须重推宿主原件**；真机侧无此问题。
- **真机 Quit 验收（26.12-22 00:2x，销案）**：进世界（沙地/水面/玩家正常，FPS 179，**阴影三角干净**——`-Dlf.gl4esquad` 随合成 json 生效实证，截图 `research/evidence/b173-realdevice-002111.png`）→ 手点 Quit → `:game` 收尸、`latest_game.log` 尾部 `Stopping!`→`SoundSystem shutting down...` 正常退出序列（非 freeze 非强杀）。**§8.13 三层根因全部真机闭环：①退出链（ExitAfterRunPatch）✓ ②资产缺口（预取链）✓ ③布局错位（hash 布局落盘）✓**。收尸精确秒数因设备中途掉线监视数据污染未取（体感秒退，无 freeze 复现）。classic/indev 真机抽验可选（AVD 三点回归 .13 全绿 + .14 分支实证已覆盖风险面；真机 versions 现仅 b1.7.3）。

**官方×BC 资产共存态定调（2026-12-26 讨论，`reference/legacyfix` 源码复核）**：

- **撕裂根源在官方重发布**：官方老版本 .json 清一色 `assets: pre-1.6` 单索引，legacyfix 运行期只认 BC 日期索引（`GameArgs.getAssetIndexPath()`）——同一版本两份「资产真相」，非我方造成；
- **分层定调**：**池层**=官方 pre-1.6 ∪ BC 各 era 索引特有件（hash 寻址、键名无关，b1.7.3 实测 69/70 同 hash+explode 同物系巧合非契约）作预取；**视图层**=BC 日期索引（运行期消费权威）；json 的 `assetIndex` 字段语义降级为**预取 hint**。「全面官方化」路径写死不通：custom 段（calm1-3/bow）官方池没有，直接结构性缺件；
- **官方层保险评级=半层**：保文件面（池落盘后 99% 消费不碰网）+ sha1 对账锚（BC 活体上游可被识破）；不保视图面（BC 域名挂→日期索引拉不到，池再全也不知道铺什么键）+ 不保 custom 段。**转正动作（待施工）**：BC 各 era 日期索引进烘焙表（url+sha1 钉值）随预取落 `assets/indexes/`，需核 attic `initAssets` local-first 行为；配套下载链加 BC 回落候选（objects 同名 hash 天然可用，与 L407 legacyfix jar 镜像同模式）；
- **legacyfix 反哺机制源码钉死**（`proxy/assets/AssetUtils.java`）：`initAssets` 按索引键→hash 把 `objects/xx/hash` **物化成 `resources/<键路径>`** 老布局 + `GameDirPatch` 注 java.io 路径重定向，缺件回落 `resources.download.minecraft.net`——**`resources/` 是派生缓存、池才是真相**；
- **★语义债降级**：官方 `map_to_resources:true` 本意即「游戏从 resources/ 键路径读」，legacyfix 物化恰好在游戏可见层实现同语义（源用 hash 池）——我方「强读 hash 布局」未违背官方 json 意图，官方意图由 legacyfix 运行期代偿；§3 记债从「语义冲突」改记「存储布局单侧押注（已闭环）」。

## 8.14 早期 classic（c0.30）两 bug：lwjglx 输入 create 硬检查 + Robot 光标 no-op（2026-12-22）

**真机现场**（用户报「0.30 启动不了」+「早期 Classic 十字准星对准方块偏移」，后者指认典型 LWJGL3 坑，参照桌面侧 `M:\LWJGLC` 对话导出件 `N:\LWJGL3 兼容层任务交接.md`）。

**Bug1 定罪（真机日志实锤）**：`java.lang.IllegalStateException: Display must be created.` @ `org.lwjgl.input.Keyboard.create(Keyboard.java:326)` @ `com.mojang.minecraft.l.run()`——lwjglx 上游 `Keyboard.create()`/`Mouse.create()` 均为 `if (!Display.isCreated()) throw` 硬检查，而 legacyfix Applet 形态游戏不调 `Display.create()`（displayCreated 恒 false）→ 主线程直接炸。**修复=启动器层 lwjglx 覆写面扩两文件**（钉 `wip/rebase_3.3.3 @ 5a85b23b`/`wip/rebase_3.4.1` 分支切源，纪律同 Display.java：仓内只放覆写源+★注记）：放宽为 `if (!Display.isCreated() && Display.getWindow() == 0L) throw`——宿主 GLFW stub 窗口在即放行（键盘焦点挂宿主窗，GLFW 回调不依赖 displayCreated 标志）。`lwjglxPatched` 注入面扩 Display/Keyboard/Mouse 三类×双版本；jar 字节码已验双条件在位。附带真机日志第二例 `FileNotFoundException: level.dat`（c0.30 单人档不存在，游戏侧 catch，非阻塞）。

**Bug2 定罪（字节码+源码对账，修复层待拍板）〔★2026-12-22 已翻案，见下「§8.14 后续」〕**：c0.30 主循环 recenter 走 **`java.awt.Robot.mouseMove`**（`l.class` 字节码 L1785 `getfield v:Ljava/awt/Robot`+`invokevirtual mouseMove`；`new Robot()` L231 有 catch），而拾取用 `Mouse.getX()/getY()` 绝对坐标（L1924）——headless Caciocavallo 下 Robot.mouseMove **no-op** → 虚拟光标（`input_bridge_v3.c` cursorX/Y，`glfwSetCursorPos` 直更，通道本身健康）停在最后触点 → 拾取射线打偏 → **高亮方块偏移至准星下方**。与桌面侧 `M:\LWJGLC` 同构（那边 Robot 不搬真光标，同因同症状；桌面修复=真 Robot+MouseInfo 同步读，触屏无 OS 光标不可照搬）。**启动器侧无干净修复面**（改不了游戏字节码；Caciocavallo Robot 预编译 jar 覆写走 `-Xbootclasspath/p` 属高危面）——**天然解=attic 侧 MousePatch 扩 Robot.mouseMove→Mouse.setCursorPosition 重定向（第二张交接单，待拍板）**。注：MousePatch 在 c0.30 上 `Unapplicable: No MouseHelper found`（早期 classic 无独立 MouseHelper 类，recenter 内联在 Minecraft 主类）——交接单需同时覆盖「无 MouseHelper 形态的 Minecraft 类 Robot 重定向」。

### §8.14 后续（2026-12-22~25，Bug1/Bug2 收口 + 翻案记录）

- **Bug1 已修已验**：Keyboard/Mouse.java 双版本覆写入仓+★放宽（`Display.getWindow()!=0` 放行），`lwjglxPatched` 注入面扩三类×双版本，jar 字节码已验；真机 c0.30 可启动。
- **Bug2 翻案+真凶结案**：Robot.mouseMove no-op 假说**非现行犯**——真根因在 **gl4es GL_SELECT CPU 仿真**：`copy_gl_array` 把 size=3 位置展开成 4 分量时 w 补 0（texcoord 版补 1，通用版漏）→ `vector_matrix` 平移列整项清零 → 变换退化 `P·R·v` → 远处块经负 w 翻号镜像进拾取窗 → 高亮套偏。修复落渲染器侧 render.c（w=1 补丁 + w 门 + z 带 + 近平面裁剪 + 三维 Liang-Barsky 一族），v9 终判全绿+用户实测拾取跟准星（截图 `research/evidence/bug2-v9-final-check.png`），定罪链全卷 `workorder-bug2-gl-select-pick.md`。Robot recenter 议题降级为潜在账（症状已消，attic 交接单不必开）；启动器侧零改动。
- **同域连带结案**：Bug3（边界纹理模糊，渲染侧）、Bug8/9（云错位+fluff 移动跳动，渲染侧 STAGE_MATRIX 归属+FPE 精度族，含轮2 定罪翻案）修复全落 Seashore-Renderer，终版 so+APK 装机复验通过，无探针终版冒烟全绿（2026-12-25 用户实测销账）——详见 `workorder-bug6-9-batch.md`「Bug8 残留终判与结案」。两仓已 commit（渲染仓 `60016fe`，启动器仓 `d9804b0`）。

## 8.15 era 徽标图标轮（2026-12-26，批 G 提前兑现·Indev 首件）

**背景**：用户实机观察现有暂用复用（Indev/Infdev/Beta 同圆石、Classic/Alpha 同草块）→ 讨论分配原则 → 结论=现成件池对七档 era 穷尽，硬配即自创。

**纪律三条（本轮定）**：①era 徽标只从「无语义归属」通用件选，**品牌件禁入**（`img_chicken_old`=LiteLoader 吉祥物，留 LiteLoader 接线归位；`img_divine_feather`=自家功能件）；②跨档禁复用（钻石块已归愚人节档，不得借给 Alpha）；③无硬史实锚不配（铁砧=正式版件、箱子=Indev 期件、青金石被否——三连否后承认池内无解）。

**出路=批 G 提前**：iso 自建管线（用户点破：纹理解包任一时代 jar terrain.png，苔石全系 Indev 在场）。规格源 `minecraft.wiki Help:Isometric_renders`（浏览器代理实读）：**dimetric 2:1（非 true isometric）、画布 300×300 空白不裁、亮度顶 0.98/左 0.80/右 60.8%、无 AA、禁缩放插值、PNG 透明**。教训入账：生态有成文规范时先读规范，勿拿现有件反推家规自创管线。

**管线**：`tools/era_icons/make_icons.py`（terrain.png + 0 基行列 → 300×300 iso 件）。形制对 `img_old_cobblestone` 实测校准：内容 bbox x16-283/y1-298、菱形 2:1、侧高 164；两轮修正——①采样改精确逆映射+floor（根除 `*15.5` 偏差取整的纹理像素不均 artifact）；②内外判定改**像素中心 (+0.5)**（底尖 3px 不对称 → 2px 对称，对齐 stone 惯例；grass 底 4px 亦合法——恒的是偶数对称非具体宽度）。现有件**无描边层**（边缘亮度实测 92-96，早前「≈78 灰描边」系单点采样误读，撤回）。

**Indev=苔石定案**：源 `in-20100223.jar` terrain **(2,5) 1 基**（用户箭头指认；书架 (2,4) 右一格；0 基=(2,4)）。终版入 `drawable/img_old_mossy_cobblestone.png`，`SelectGameVersionScreen` Indev 分支换图。Classic/Pre-Classic/RC 现有件用户认可不动。

**待拍**：Infdev/Alpha/Beta 选块（候选：Infdev=基岩；Alpha=铁矿/沙砾？；Beta=用户思考中；或 Beta 沿用圆石保「石头世界」印象）。

**追加（同日二轮）：Pre-Classic 换产线件**。用户考据：rd 代「cobblestone」概念未生，terrain 第 2 格 stone 即后世 cobblestone 纹理的前身（1.x 石纹更替后旧纹被回溯定义为圆石）——命令方块件是 1.x 穿越形制，撤。源 `pc-132128.jar`（用户初报 161148 系笔误，该代纹理已改）terrain **(0,1) 0 基**（首格 grass 用户判无代表性弃），出 `drawable/img_old_stone.png` 接线。与 Infdev/Beta `img_old_cobblestone` 近亲撞脸问题挂 Beta 轮一并裁（用户「beta 之后再裁」）。注：Snapshot chip 上游件仍用 command_block，异 chip 无撞。

**追加（同日三轮）：Infdev=砖块**。用户查 Infdev 在册新增（基岩/黑曜石）无一适合（黑曜石紫撞钻石块、基岩灰撞圆石系），裁「从既有块选」——砖块（**Classic 0.26 Survival Test 已有**，复用 in-20100223 terrain 第 8 格，0 基 (0,7)），出 `drawable/img_old_bricks.png` 接线。远古 chip 配色现状：老 stone 灰/草绿/苔石灰绿/砖红，Alpha/Beta 待裁避撞。

**追加（同日四轮）：RC 定案不换**。~~`img_minecraft` 实为主菜单草丘全景裁块~~ **翻案（用户指正，实图复核）**：`img_minecraft`=**现代草方块 iso 件**（侧面带绿裙边=1.8+ 纹理形制），非全景图——文件名误导。RC/Release 共用此件；与 Classic/Alpha 的 `img_old_grass_block`（无裙边旧纹）构成「双草块」近亲对，但裙边有无恰是时代纹理演进的正确表达（RC=1.0 前夜≈现代纹，Classic=旧纹），**用户裁：维持复用不换**。

**追加（同日五轮）：Alpha=地狱岩**。候选链全录（多轮用户裁决）：南瓜（a1.2+ 尾段+有脸纹 (7,7) 与无脸侧纹 (7,6) 分格、顶面异纹需 `--top-tile`——工艺+代表性双疑）→ 铁矿（**否**：熔炉冶炼=Indev 20100219 开启，抢功）→ 切石机（**我方生造翻车**：wiki 实证老切石机=PE Alpha v0.6.0 专属方块，Java 侧仅 terrain 死纹理从未激活——「无锚不出口」纪律反照自身）→ 钻石矿（**否**：Indev 20100128 terrain 已在）→ 雪块/冰（wiki 锚干净：雪块=Java a1.0.5 正式加入，但用户判「不足以形成代表」）→ **定案地狱岩 (6,7)**（a1.2.6 terrain；裁决轴从「全段贯穿」切到「**时代头条**」——下界=a1.2.0 Alpha 最响招牌；(6,8)=灵魂沙备查）。出 `drawable/img_old_netherrack.png`，OldAlpha 分支换图。

**追加（同日六轮）：Beta=活塞，批 G 图标项收口**。源 b1.8 正式版 terrain（首抓误中 b1.8-dev 已重解）。候选：书架（b1.8 附魔）/羊毛（b1.4）/蛋糕（b1.8，用户候选——**非完整方块**破坏全家福形制，弃）→ **定案活塞**（b1.6 转正=Beta 红石机械头条；顶 (6,11)/侧 (6,12)/底 (6,13) 三面异纹，iso 视角底面不可见）。产线扩 `--top-tile r,c` 参数（南瓜轮预告的多面科目由活塞正当化）。出 `drawable/img_old_piston.png`。**双页同步换图**：`SelectGameVersionScreen`（下载列表）+ `VersionsManageElements.getGameVersionIconRes`（版本管理页）——顺带实证 `img_chicken_old` 在 L1045 已接 LiteLoader 图标位，品牌件禁入纪律再添旁证。七档终态：Pre-Classic=老 stone / Classic=旧草块 / Indev=苔石 / Infdev=砖块 / Alpha=地狱岩 / Beta=活塞 / RC=与 Release 共 `img_minecraft`（现代草块，裙边=时代演进正确表达）。`img_old_cobblestone` 自此无引用（上游件保留不删）。

## 9. 实体键盘/鼠标直通接口设计（桌面等效操控，2026-12-20 拍板）



**现状盘点（代码实证，修正「就差鼠标」误判）**：实体鼠标链路并非缺失，ZL2 原生已配齐端到端；本节做的是契约成文 + 三个真缺口立项。

- 键盘直通：`VMActivity.dispatchKeyEvent`（状态机：textInputMode 文本态/直通态/IME 呼出键绑定；Tab 焦点拦截；鼠标右键→KEYCODE_BACK 系统行为补偿 L777-786 转 sendMouseRight）→ `EfficientAndroidLWJGLKeycode`+`LWJGLCharSender` → `CallbackBridge.sendKeycode/sendChar` → native → GLFW key/char 回调。「接入大半」成立。
- 鼠标直通：事件入口 `TouchInput.kt`——SOURCE_MOUSE 判源（L897）、抓取态相对位移 AXIS_RELATIVE_X/Y + historical 累积（L647-669）、滚轮 AXIS_VSCROLL、按钮态机 `CapturedMouseButtons`（L719，触控板双指手势亦覆盖）→ 注入面 `CallbackBridge.sendCursorPos/sendCursorDelta/sendMouseButton/sendScroll`。
- **抓取闭环的驱动权在游戏侧**（非启动器自锁）：游戏 `glfwSetInputMode(GLFW_CURSOR_DISABLED)` → GLFW.java stub（3.3.3 L1353）→ `nativeSetGrabbing(true)` → native → `CallbackBridge` L61 `ZLBridgeStates.changeCursorMode(CURSOR_DISABLED)` → `SwitchableMouseLayout.isCaptured` → `SimpleMouseCapture` = `view.requestPointerCapture()` + `OnCapturedPointerListener`（API 26+ 系统 view 级捕获，失焦自动释放）→ 相对位移 × mouseCaptureSensitivity → sendCursorDelta。
- 上游同线维护佐证：lwjgl3 fork 链 HEAD（`5a85b23b`）即 GLFW 侧键 4/5 越界丢失修复——实体鼠标直通正是 Amethyst→FCL→ZL2 链路的活跃维护面。

**接口契约（三层，后续施工纪律）**：

1. **L1 事件源层**：入口唯二——VMActivity dispatchKeyEvent + SwitchableMouseLayout/TouchInput 指针流。SOURCE_KEYBOARD / SOURCE_MOUSE / SOURCE_MOUSE_RELATIVE / SOURCE_TOUCHPAD 全数收敛，不开新入口。**补记（2026-12-27 手柄盘点轮）**：上游实存第三入口=GamepadEvents（SOURCE_GAMEPAD/JOYSTICK，映射模式+SDL 直出双路，端到端完工态零施工债）；对 legacy 远古版仅**映射模式**有效（折叠进键鼠注入面收敛 L3；直出模式无消费者——远古游戏不查 gamepad API，GLFW stub 常量在位即证），直出仅对现代版/带 loader 场景有意义。AVD 无虚拟手柄，实测并入蓝牙外设轮。
2. **L2 模式状态机**：CURSOR_ENABLED（自由/绝对）↔ CURSOR_DISABLED（抓取/相对）。驱动权 = 游戏 glfwSetInputMode（单一真值源）；启动器仅联动释放（文本输入激活 `!textInputActive` 互锁、窗口失焦、弹窗）。PhysicalMouseChecker 只影响指针可见性与默认形态，不改驱动权。
3. **L3 注入面**：CallbackBridge 为唯一写入点——sendCursorPos（绝对，必经 mapToGame）/ sendCursorDelta（相对×灵敏度）/ sendMouseButton / sendScroll / sendKeycode / sendChar。禁止绕过 L3 直捅 native。

**三个真缺口（本批施工/挂账面）**：

1. **零实证 → AVD 抓取失效已实锤（2026-12-20 用户实测）**：AVD 上游戏抓取态下「移动鼠标不转视角、按住滑动才转」。机制=抓取请求后常规 hover 链路被关（TouchInput L484 `mouseEventModifier(disabled=requestPointerCapture)`），而 captured listener 收不到事件，只剩触摸路。**根因精化（用户判据，2026-12-20）**：QEMU 机器模型本身支持鼠标锁定/相对指针设备（拿它装桌面系统即靠此），Android 模拟器是 QEMU fork + 自研 Qt 前端，缺的是「宿主光标 grab + 宿主鼠标→guest REL 设备」这条宿主侧映射（疑为官方有意回避不稳定面）；guest 侧 REL 通路其实在（console `send event EV_REL` 可注入）。**设计补案=位移三级降级链**：① 相对轴 AXIS_RELATIVE_X/Y（capture 生效）→ ② **hover 差分兜底**：capture 请求了但 `view.hasPointerCapture()==false` 时，不关常规路，对连续 ACTION_HOVER_MOVE 坐标做差分→sendCursorDelta（AVD/不支持 capture 的外设由此获得「直接移动鼠标=转视角」的桌面等效；屏边钳制致转停为已知可接受代价）→ ③ 触摸按住滑动（现状路）。附带修雷：L662 把 `event.x` 直接当位移，仅对 SOURCE_MOUSE_RELATIVE 合法（x/y 即位移），绝对鼠标无相对轴误入则视角跳飞——该分支需加判源 `isFromSource(SOURCE_MOUSE_RELATIVE)`。自动化测试钩子：emulator console `send event EV_REL`（官方文档：模拟外部鼠标移动与滚轮）注入相对事件验 ①/②路。右键→KEYCODE_BACK 补偿路 AVD 已可用。
2. **mapToGame 与窗口尺寸权威性**：绝对坐标变换依赖 `currentGameDisplayLayout`（游戏权威尺寸）——与 classic 左下象限竞态同根，640×480 形态下鼠标必漂。**C 路线（lwjglx displayWidth 直写补丁）是 classic 桌面等效体验的前置**，本批验收随 C 后联测。批 C 挂账的「键盘通道判读、indev 深层触控映射」并入本批一并清。**AVD 三限制定罪结案（2026-12-27 免外设轮，均非启动器代码问题，不修）**：① **indev 专属漂移**——AVD 上 indev 游戏空间被钉为宿主窗口逻辑尺寸（宿主 150% DPI：窗口物理 1920÷1.5=1280→漂移系数 1.875=2400/1280；窗口拖大后系数随动），污染通道=`egl_bridge.c pojavInit` 以 `ANativeWindow_getWidth` 覆写权威尺寸，QEMU GLES 仿真 surface 跟随宿主窗口；**classic 实测 1:1 无漂移**（大按钮系自带 guiScale=2，鼠标游戏内自除，链路自洽）；真机无宿主窗口概念不受影响，但 §9-2 本体的 640×480 形态漂移仍随 C 路线收。② **freeze**——游戏渲染线程在 surface 切换后停摆（guest 侧 105s 零帧提交、音频线程 3.4s 循环空转、Android UI 线程存活），伴随 `Incompatible renderer → Seashore Renderer` 回退与 EGL no-current-context 前科；真机无此现象，AVD GPU 仿真问题。③ **宿主键盘丢时长**——AVD 桌面键盘模式（event13 qwerty2）把按键投递为 DOWN/UP 间隔 ~0.1ms 的瞬时 tap（捕获模式切换亦无效），按住类输入（WASD 移动）AVD 环境性不可测，随蓝牙键盘到货真机补；单按/文本注入路全绿（`input text`→名字框 ✓、退格 ✓、ESC indev 菜单返回 ✓；classic 名字界面 ESC 无效=GuiNewLevel 老代码未处理，非通道问题）。
3. **逃生门（h-5 已落地，2026-12-27）**：「锁定鼠标在 Android 侧不合理」的顾虑对现状不成立（view 级 capture、系统托管、失焦自动释放、游戏请求驱动——非桌面式全局锁），但仍设用户出口。**拍板改点**：开关 UI 不放主设置页，放**游戏内菜单**（GameMenuSubscreen 虚拟鼠标 tab）——逃生门必须会话内可达（抓取失效时鼠标可能已废，只能触摸点菜单球自救）。落地=存储 `ControlSettings.disableMouseCapture`（bool，默认关=现状行为）；闸门收在唯一请求点 TouchInput `SimpleMouseCapture(enabled = requestPointerCapture && !disableMouseCapture)`——开启后 launcher 永不 requestPointerCapture，中途切换随 enabled 变化自动 releasePointerCapture；不抓后 `hasPointerCapture()==false` → ②级 hover 差分/绝对路自动承接（§9-1 降级链已铺好），视角退化为按住滑动/差分转，系统指针恒可见。字符串 en/zh-rCN/zh-rTW 三语（其余语种随翻译轮）。**真机行为验证通过（2026-12-27 用户实测，O7QCBIZLBMQOUSLB）**：抓取态会话内开开关即释放指针、差分/按住滑动转视角正常，关回恢复抓取。本条全清。

**验收判据（真机+OTG 键鼠）**：c0.0.14a_08（C 后）/ in-20100223 / b1.7.3 三点——绝对模式准星跟手不漂；游戏抓取后视角连续不甩飞；滚轮切物品栏；侧键 4/5 映射；WASD+聊天 IME 往返（直通态↔文本态切换不漏键、不回弹）。
## 10. 按键布局权威模型设计（2026-12-24 拍板；2026-12-26 差分裁定修正，见「布局差分裁定修正」节）

**议题**：触控按键布局能否由 MC 做权威数据驱动，对不同版本键位均可适配？

**拍板：三层权威模型，MC 只对 action→键 权威**

| 层 | 来源 | 权威内容 | 状态 |
|---|---|---|---|
| L1 | 字节码提取的 per-version profile（机器生成，非手写表） | 动作集、默认键、options 存储键名、可用性 | 挂账，待脚本原型 |
| L2 | options.txt overlay | 用户改键差异 | 已在位（MCOptions FileObserver 热更 + refreshKey） |
| L3 | 运行时 dump 真实 KeyBindingList | 含 mod 新增键的实际生效绑定 | Phase 3 愿望单（lwjglx 补丁面在手，成本低） |

**权威切分铁律**：MC 拥有 action→键，启动器拥有 屏幕→action。布局文件只存 action ID（InputMap `key_key.forward` 体系），**永不快照原始键码**；用户在游戏内改键，布局标签自动跟随。

**options.txt 非完全权威（四理由）**：① 只存"游戏注册过的绑定"子集，classic 干脆零键位项；② 存储键名跨时代漂移（`key_Forward:17` → `key_key.forward:17` → `key_key.forward:key.keyboard.w`）；③ 绑定表外的硬编码动作（F3、双击 sprint、鼠标语义）永不出现；④ 老版本点 Done/退出才落盘，mod 键要首次保存才写入。→ **默认值与动作集的真权威在代码常量**（用户方法，抽查实证）：

- `src-minecraft-infdev-20100618/net/minecraft/client/GameSettings.java` L23-33：`new KeyBinding("Forward", Keyboard.KEY_W)` 一行同时给动作集+默认键+存储键名（`key_<description>` 式），并暴露 0618 独有动作 `Save location(RETURN)/Load location(R)`——手写表极易漏。
- `src-minecraft-alpha-v1.0.5/net/minecraft/src/GameSettings.java` L34：`keyBindings[]` 数组才是该版本动作全集的权威声明（扫描以数组为准，字段面有 private 陷阱如 keyBindChat）。
- classic 0.30：无 KeyBinding 类，键散在 `Minecraft`/`InputHandler` 的 case 常量与 GameMode 鼠标语义——唯一权威即代码常量。

**L1 提取方法（挂账待开工）**：提取脚本扫 `minecraft-verification-analysis/src-minecraft` 反混淆树——有 KeyBinding 的版本正则 `new KeyBinding\("(.+?)", Keyboard\.(\w+)\)` + `keyBindings[]` 数组收全集；classic 单独规则抽 case 常量+鼠标语义；输出 per-version JSON 进 launcher assets。适配新版本=跑一遍脚本，可复现。若直接从字节码提取（不经反混淆树），常量是裸数字，仍属 LWJGL2 体系，`Lwjgl2Keycode` 现成可转 GLFW。

**按键布局调整（用户拍板）**：仅**按键位置微调**（既有控件默认坐标小调），动作集结构不动。背景注：现默认布局面向现代 MC 动作集、**覆盖不全老版本**——legacy 覆盖不靠改默认布局，靠 L1 profile 可用集：该版本不存在的动作不进控件库、默认布局自动隐藏缺项；版本私有动作（0618 Save/Load、a1.x Toggle fog）由 profile 补增量控件。

**布局差分裁定修正（2026-12-26，用户指认「单布局+隐藏」两缺陷后重议）**：

- **缺陷认定**：①单布局须装全时代动作并集（估 25-30 控件）→ 布局文件胖、屏幕留洞、编辑器噪声高（违背小白友好）；②各时代差异是**簇重构非增删**（classic 重心=鼠标+快捷栏、infdev=E 背包+视角、beta+=疾跑/列表），隐藏表达不了位置重心迁移。
- **键位年代表（2026-12-26 扫描 `minecraft-verification-analysis/src-minecraft` 9 棵树；★口径注：可读树=语义级取证，键码/存储名最终权威在 javap jar，与 L1 提取口径一致，本表不补 javap）**：

  | 时代 | 权威形态 | 动作集要点 |
  |---|---|---|
  | classic 0.30 | 无 KeyBinding 表，`Minecraft.java` 硬编码 | ESC 暂停、**F5=开关下雨**、**TAB=生存拔箭**、**1-9 快捷栏**、SHIFT；无背包/丢弃/聊天/雾键。**带内注（用户指认）**：0.0.18a_02 前换方块**只有**数字键（1-9 或 1-4、6）——数字键簇是唯一切换入口，模板必含且置显眼位；0.0.19a 起有物品栏 palette 可点选，数字键降为快捷（增强非替代，不拆带） |
  | 0.31c→infdev 0618→a1.0.5 | GameSettings 11 键（**十一个月零变化**） | WASD/跳/**Inventory=I**/Q/T/`fog=F`/`Save=RETURN`/`Load=R`；无 sneak、无 Tab 列表；硬编码 F11 全屏 |
  | a1.2.6 | 10 键 | 砍 Save/Load，**+Sneak=LSHIFT** |
  | b1.7.3 | 10 键，`key.forward` 式+裸数字码 | **Inventory I→E 漂移实锤**；Minecraft.java 出现 F1/F2/F3/F7/F8 |
  | b1.8.1 | 14 键 | fog 死；**+attack(-100)/use(-99)/pickItem(-98) 鼠标伪码入表 + playerlist=TAB**。注：b1.8-pre1 另有 **F6/F8/F9 临时调试键**（pre1 树 F 系=F1/F2/F3/F5/F6/F7/F8/F9/F11，b1.8.1 收敛为 F1/F2/F3/F5/F7/F11）——**不入设计**，见剔除口径 |

- **裁定（二次修正，用户否决「一带一布局」+重叠实证）**：~~4 套分带模板~~ → **单布局 + 带增量层**。重叠实证：摇杆/跳跃/潜行/鼠标键/ESC/背包/Q/T/F5 等核心 8-9 件**全带 100% 重叠**（背包 I→E 是 action ID 不变、标签跟 profile），每带真增量仅 2-5 键——为 15% 差异复制整套资产不值。形态：
  - **基座层**（全带常驻，位置唯一）：移动摇杆+跳跃/潜行+鼠标左右键+ESC+背包+Q/T，肌肉记忆完全统一；
  - **带增量成层**：数字键簇（classic 必含，见年代表带内注）、Save/Load（0.31-a1.0.5）、playerlist/F3（b1.8+）等各自成层，层加 `bandTags` 字段（缺省=全带，向后兼容），启动时**按带激活**——不激活=整层不存在，**无空洞**；增量层置预留位（顶部功能行/右上），classic 重心差由层位置补偿；
  - 成本账：全并集 ≈20 件、任意时刻上屏 ≈12 件；编辑器按当前带过滤层（层面板现成）；用户编辑=单套资产。
  - IN_MP/IN_SP 场景差分与 `bandTags` 同机制（层标签正交维度），T/Tab 多人层为首个客户。
  - **★bandTags 定性裁决（2026-12-27 用户质疑「约束过强？玩家自选怎么办」+确认）**：bandTags=**建议层，非权限层**——①运行时零强制（布局本质是键映射，选错最坏=死键无反应，无害；launcher 不做也不做「布局×版本」校验）；②bandTags 只做两件事：**首次自动绑定**（版本带命中且玩家从未手动选过布局时预填带布局，替代现预填全局 default 的行为）+ **布局列表徽章/排序**（匹配当前版本的卡片加「适配」角标排前，不隐藏任何其他布局）；③优先级链=**版本手动绑定 > bandTags 自动预填 > 全局默认**；玩家自建布局（无 bandTags 字段）永远全版本可选、永不告警——bandTags 是布局的自述属性，不是版本的准入白名单。**反例做法明确排除**：按带过滤可用列表、非带内布局置灰。层激活（L542）是布局文件内部机制，与玩家选布局的自由正交，不构成约束。
- **原「L1 可用集隐藏」降级**为防御性兜底（布局出现本版本不存在的动作→置灰），不再是版本适配主机制；带内私有动作（0618 Save/Load 级）由**带增量层**承接（静态随布局文件，免去了原「profile 加载时 merge 注入控件」的格式外能力——该 merge 方案作废）。
- **场景差分（T/Tab 多人可见案）**：`VisibilityType` 三值扩五值（+`IN_MP/IN_SP`，与 IN_GAME/IN_MENU 做 AND），**布局文件格式不动**（editorVersion 不升）。供值=「初值+运行期覆盖」两段：
  - 断代实证（同上树扫描）：**classic→infdev 游戏内无连服 UI**（0618 仅 GuiSelectWorld，MP 全靠 `--server` 启动参数）→ 初值即终值，零信号源；**a1.0.5 起 GuiConnecting 进游戏内**（a1.2.6 加 GuiMultiplayer 列表）→ SP/MP 成运行时状态，启动判法失效；
  - **窗口标题通道判死**：legacy 全系 `Display.setTitle` 为启动一次性静态串，无运行时改标题（现代 MC 的标题嗅探在此不存在）；
  - 信号三档：**①手动档先出货**——T/Tab 归「MP 层」，复用现成 `switch_layer`（GUI 键同机制），零工程；**②legacyfix 钩子=终解**——`createNewMultiplayerClient` 置位/`disconnect()` 清位写标志，每时代一钉点，agent 补丁面在手成本低（与 L3 同源）；**③`/proc/self/net/tcp` 轮询**（同进程 JVM，看服务器列表端口的 ESTABLISHED）=免补丁降级替身，侧信道会漏非默认端口，仅当 ② 不可用时。
- **profile 范围剔除（用户拍板）**：F11 类**桌面专属键不进 profile**（Android 全屏归启动器 deawt 层，游戏内为死路径）；**调试用键同口径剔除**（b1.8-pre 的 F6/F8/F9 类——pre1 树 F 系含 F6/F8/F9，b1.8.1 收敛消失，随预发布消亡的非玩法面）；鼠标伪码（attack/use/pickItem）单列走 `launcher_event` 通道，勿塞 MC 键位驱动（坑账②同源）。

**既有地基（链路已搭一半）**：InputMap 语义 action ID 常量（`key_key.forward` 风格）；launcher 侧 `mapToKeycode/mapToControlEvent` 已兼容 `key.keyboard.*` 字符串与 LWJGL2 数字双格式；`MCOptions` 已监听 options.txt 热更。

**坑账**：① `KeyBinding("Forward",…)` 的 description 是存储键名非语义 ID，description→action ID 对齐表需一次性人工审（Forward→MOVEMENT_FORWARD），之后机器用；② 挖掘/放置等鼠标动作不在 keybindings 体系，classic 左键=放置+破坏一键双职责——这部分永远启动器权威，勿硬塞 MC 数据驱动；③ 若既有布局文件存过原始键码，需一次迁移。

**施工面（挂账，开工各待用户令；2026-12-26 按上方修正改写）**：① 提取脚本 + JSON schema 原型（0.30/0618/a1.0.5/b1.7.3 四棵树验证；产出须逐行复现键位年代表，F11 类剔除、鼠标伪码单列）；② **默认布局现代化：单布局+带增量层**（基座层全带常驻，增量层挂 `bandTags` 按带激活；替代原「分带 4 套模板」与更早的「单布局+可用集隐藏」两版）；③ 布局文件 action ID 审计/迁移；④ `VisibilityType` 扩 IN_MP/IN_SP + 启动初值注入 + MP 层手动开关（② 钩子与 ③ 轮询缓议，随带模板落地后再排）。与批 H（实体键鼠）同域不同面，互不阻塞。

**批 I 初步（2026-12-27）：pre-0.0.11a 键位布局落地**：

- **键位取证（`minecraft-verification-analysis` 四棵 pre-classic 可读树，LWJGL2 裸数字码）**：
  - 移动：pc-132011 `Player.java` L65-79——**WASD(17/31/30/32) 与方向键(200/208/203/205) 双路**（pc-132128/152252/161148 同型，pc-161148 `Player.java` L24-39）→ 摇杆默认 `directionEvents`（WASD）直接可用；
  - 跳跃：SPACE(57) 或 LBRACKET(219)（同 Player 锚）；**无飞行/潜行/疾跑**（canLock=false 依据）；
  - 存档：ENTER(28) 四版全有（pc-132011 `RubyDung.java` L239-242 等）；~~回生：R(19)=resetPos 四版全有~~ **★修正（2026-12-27 复核）**：pc- 四树 grep `KEY_R`/裸码 19/resetPos **零命中——R 在 pre-classic 不存在（死键）**；R 回生实际 **c0.0.11a 起**才有：0.0.11a `Player.java` L19、0.0.12a_03 L21（`isKeyDown(KEY_R)` 持续式）、0.0.13a_03 `Minecraft.java` L458（`getEventKey` 触发式）；
  - 纹理选择（=唯一切换入口，§10 带内注吻合）：pc-152252 `RubyDung.java` L158-169 数字键 **1-4**（码 2/3/4/5→纹理 1/3/4/5）；pc-161148 L161-175 **+6**（码 7→纹理 6）；pc-132011/132128 无（固定 tile 1）——带并集=**1/2/3/4/6**，前二版为死键（可接受，带布局取并集）；
  - 鼠标：**左键(0)=放置、右键(1)=破坏**（四版一致，与现代相反）；**★断代修正（2026-12-27 用户指认+复核）**：该语义**仅 pc- 四版独有**——c0.0.11a 起模型翻转：左键=执行当前 `editMode`（0=破坏/1=放置，`handleMouseClick` L257-298），右键=**切换破坏/放置模式**（L311-312），未抓取态首击=grabMouse（L304-305）；editMode 制贯穿 0.0.12a_03 L284/357、0.0.13a_03 L335/408、0.0.20a_01、0.30 L1541/1546。→ 布局鼠标键标签最终定为 **FCL/ZL2 符号 ×/○/■（中性，不做功能文字）**使全带通用（用户拍板：鼠标键位从不需要动或改接线），语义差异写入布局 description；
  - **不存在面**：聊天 T/背包 E/F3/F5 雨/TAB/Shift——均不入布局；G(34) 生僵尸=调试键，按 §10 剔除口径不入；无聊天→IME 按钮亦不放。
  - **★ESC 警示（用户指认+源码复核，2026-12-27）**：pre-classic **ESC=纯退出游戏**——主循环 `run()` 每帧 `Keyboard.isKeyDown(1)→return` 直接终止（pc-161148 `RubyDung.java` L121/L139；pc-132128 L105/L123 同型；早前「载图跳过」读法作废）。无暂停菜单可退，**布局绝不放 ESC 键**（误触=闪退且丢未存档进度），退出统一走 ≡ 菜单。**启动器侧既有 ESC 注入路盘点（本带全等同杀进程，批 I 后续须逐路裁决）**：①系统返回键——菜单球显示态 back→ESC 注入（GameScreen L881-892；菜单球隐藏态=back 开菜单，安全）；②物理/虚拟键盘 KEYCODE_BACK→GLFW_ESCAPE 映射（EfficientAndroidLWJGLKeycode L52/L135）；③手柄 B/Start 默认映射含 ESC（GamepadMap L48/L57——本带接手柄即一按退游戏）；④虚拟键盘面板 Esc 键（Keyboard L91，用户主动按，语义上=桌面等效，可留）。真机冒烟先验 ①② 实际行为（返回键退游戏后进程收尾/launcher 回场是否干净）。**★ESC 分带修正（2026-12-27 复核，「本带全等同杀进程」收窄）**：纯退游**仅 pc- 四版**（无条件 `isKeyDown(1)→return`）；c0.0.11a/0.0.12a_03 ESC=`&& (appletMode‖!fullscreen)` 守卫下 `releaseMouse()`——无退游无菜单（0.0.12a_03 `gui/` 仅 Font.java，PauseScreen 不存在），fullscreen 态干脆无响应，**注入路最坏=脱抓取，无害**（**★c0.0.12a-dev 真机实测 2026-12-27：按 ESC 纯脱鼠标抓取，无害钉死**，我方启动走守卫为真分支）；c0.0.13a_03 起 ESC→releaseMouse→`setScreen(new PauseScreen())`=暂停菜单（L450→L318，**有益**，下一带布局上屏候选）。→ 四条注入路裁决改**按带分级**：pc- 带需拦截改道，c0.0.11a/0.0.12a 带可放行，c0.0.13a+ 带求之不得。
- **位置参照**：ZL2 默认（=我方 `default_layout.json`）右簇 PRI/SEC(7614/8690×5480)+跳(8690×7080)、摇杆(1121×7953, size 3417)、顶行 2289×1100 簇、GUI(10000,0)；FCL 默认=`FCL/src/main/assets/controllers/00000000.json`（0–1000 系：顶行工具排 Esc/F3/T/Input/Enter/BackSp y=0、右侧动作簇、左下方向件）——两参照的「顶行功能排+右侧动作簇+左下移动件」骨架一致，本布局从之。
- **产出**：`ZalithLauncher/src/main/assets/pre_classic_layout.json`（editorVersion 12）：gui 层（GUI 切层球）+ func 层（顶行 Save=ENTER/R 回生，`start`/`end` 拼接式外侧全圆中缝直线；数字 1/2/3/4/6 改**底部居中一排** 1500 正方形 `rounded`——用户判顶行版撕裂后改案，仍合「显眼位」注）+ act 层（FCL 斜列：○(右键)上悬、×(左键)+■(跳跃)并排在下，位置与 ZL2 默认簇大体平齐；**标签用 FCL/ZL2 符号 ×/○/■ 不做功能文字**——鼠标键位全带接线不变，语义按版本翻转（pc- 左放右破 / c0.0.11a+ 左执行右切换）写进布局 description 而非按钮）+ move 层（摇杆 WASD、canLock=false）。分发接线：`ControlManager.unpackBundledControls`（`bundledLayouts` 清单，`checkDefaultAndRefresh` 缺文件补发，overwrite=false 不覆盖用户编辑）；按版本选用走现成 VersionConfigScreen 布局绑定。**按带自动切换（bandTags，§10 施工面②）未做**——当前为手动选用预设。
- **~~覆盖扩展至 c0.0.13a_03~~ → ★带界修正（2026-12-27 用户指认 0.0.13a 有 ESC 菜单+三树复核）**：数字键集合 0.0.11a（`Minecraft.java` L343-360）/0.0.12a_03（L415-431）/0.0.13a_03（L462-479）与 pc-161148 完全同集（键 1/2/3/4/6→纹理 1/3/4/5/6）——键位面确实到 13a_03 不变，**但带界应止于 c0.0.12a_03**：c0.0.13a_03 起 ESC 语义换代（见下 ESC 分带图），暂停菜单首现=下一带设计对象（其布局应上 ESC/暂停键）。本布局按钮在 0.0.13a_03 仍全活（真机截图实证 `research/evidence/pre-classic-0.0.13a_03-realdevice.png`：Enter 存档/R 回生/数字/×○ 键面俱在），只是非本带设计边界。0.0.13a_03 新现 **KEY_F=循环视距**（`(drawDistance+1)%4`，L490-493）——留给下一带布局考虑；Y/G 照旧调试剔除。死键矩阵更新：数字簇=pc-132011/132128 死；R=c0.0.11a 前（pc- 四版）死。
- **状态**：**收口（2026-12-27）**——布局编辑器多轮观感校验+真机手感轮全通过（终版：顶行 [R][Enter] start/end 拼接、数字簇底部居中 1500 正方形、×○■ FCL 斜列右移 400 定位 (7850/8650×4900/7050)、■=跳跃 ZL2 位、符号标签中性化）；APK+布局已推 AVD+真机；待 pc-161148 实跑冒烟（数字换纹理/ENTER 存档/R 回生/摇杆移动/×○ 语义按版）。**★后续（同轮）**：本布局被 classic_13a 版通吃方案取代，**已下线**（assets 删除、`bundledLayouts` 摘除、设备存量文件清除，用户拍板 2026-12-27）——其全部设计资产（坐标/样式/死键矩阵）由 13a 版继承。

- **0.0.13a 带变体落地（2026-12-27）**：`ZalithLauncher/src/main/assets/classic_13a_layout.json`=pre_classic 布局其余不动+顶行扩三连——**Esc 键新增置最左**（`GLFW_KEY_ESCAPE`，(0,0)，`start`；行序 [Esc][R][Enter]，R=default 中缝、Enter=end，2026-12-27 用户调整）。依据：0.0.13a_03 ESC=releaseMouse→`setScreen(new PauseScreen())`（L450→L318），安全且为唯一暂停入口。`ControlManager.bundledLayouts` 已登记，APK+布局已推两台。**收口（2026-12-27）**：编辑器观感+真机操作验收通过，0.0.13a 带键位布局定稿。**终改（同轮）**：+**G 键**（生僵尸，`GLFW_KEY_G`，(0,1100)=Esc 正下方，`rounded` 独立件）——**pre-0.0.14a 全带布局就此收口**（13a 版通吃：pc- 带 ESC 真机实测=正常退出回启动页，进程收尾干净，「退游雷」降级为「唯一退出口且收尾安全」；11a/12a 带 ESC=脱抓取无害；数字/R 死键位可接受）。
- **★新案（2026-12-27）：pc- 带僵尸模型动画卡死（真机自测五条）**：①僵尸正常滑步走（位置 tick 活）仅 model 四肢/起伏僵；②破坏粒子正常；③**Zink 渲染器同样卡**→与 gl4es 无关，排除 display list 矩阵烤死；④0.0.23a_01 也卡、**0.24 起（动画改 tick 驱动的新语义）不卡**；⑤滑步=时间源问题非渲染。→ **主嫌：`Zombie.render` 的 `time=System.nanoTime()/1e9*10+timeOffs` 进 float 后精度量化冻结**——Android nanoTime=开机起算 ns，设备连跑数日时 time 量级冲到 ~4e6+，float 步进 0.25~0.5 > 帧间 Δ0.167 → sin 参数多帧不变=全冻；桌面短 uptime 不复现，0.24+ 不走 nanoTime 故免疫（④吻合）。**验证法：重启手机立即跑 pc- 版——动画应回（且呈量化跳动）**。**★定罪轮（同日插桩+ELF 取证，工单 `workorder-bug11-nanotime-epoch.md`）**：[ZDBG] 实锤 `nanoRaw=1.798e18`＝**epoch 基数**（本 Android OpenJDK-8 构建 `1.8.0_482-internal` 的 nanoTime 走 CLOCK_REALTIME，非 boot 基数；重启无效因 epoch 恒巨大）；`fTime` ulp=2048 恒定→四肢全冻，yaw/位置（tick 驱动）对照全活。**修正**：早前「libnpt=nanoTime 修补」误判——ELF 导入表实锤其为 **iconv/locale 字符集修补库**，无 hook nanoTime 能力。副产战果：**dlopen 依赖序修复**（`Launcher.kt` 预加载 libtinyiconv）复活 `libinstrument`→**l10n 汉化 agent 全程上线**（entries=963，此前 `L10N|DISABLED` 哑火）。修复面三选一待拍板（甲换 runtime 验时钟源——设备现有 Internal-8/17/21/25 四档可测/乙 install 期 class patch/丙接受）。**★结案（同日甲案）**：切 Internal-17 复跑——`jvm=17.0.21.1`、nanoRaw=boot 基数 2.1e13、ulp=0.0625、`arm0.xRot` 逐采样摆动、游戏正常启动、l10n 照挂，动画恢复（微跳=原教旨量化）；乙/丙作废。遗留决策：legacy 默认运行时是否改指 17+（`javaVersion.majorVersion=8` 过滤面放宽）待拍板。**★★终修（同日深夜，librt shim 甲案）**：上游根因终钉=jdk8u482-ga `clock_init()` 被 Android 假 `librt.so` stub 短路、构建仓补丁 RTLD_DEFAULT 兜底漏挂 dlsym 失败分支（详见 workorder-bug11 §Bug11b 上游根因终钉）；本仓以 `native/librt_shim.c` 编 `jniLibs/arm64-v8a/librt.so` 转发 shim 落地，真机 Internal-8 复测动画正常+`No monotonic clock` 警告清零，四重闭环；「默认改 17+」降级为可选优化。
- **0.0.14a+ 带取证（0.0.14a_08 树，2026-12-27）**：数字键扩 **1-9**（`Minecraft.java` L493-497 循环 `i1 + KEY_1`→`creativeTiles[i1]`，九种：rock/dirt/stoneBrick/wood/bush/log/leaf/sand/gravel，L78）——1/2/3/4/6 不够；**★RETURN 语义再变**：`setSpawnPos+resetPos`（L488-490=定点重生），且全树无 `attemptSaveLevel`/`level.save`/`SaveLevelScreen`=**0.0.14a_08 无存档功能**——14a+ 变体需数字簇扩 9 键+**Enter 位标签维持「Enter」不改名**（用户拍板 2026-12-27：名键一致优先，语义差异（存档→定点重生）玩家自知，与 ×○ 符号中性化同理），留待下轮设计。

## 11. 版本带欠账盘查：2.8.2 → 2.9.3（2026-12-24 立案）

**背景**：种子迁入钉 **ZL2 2.8.2**（11-06 发布，`edfbb30`）；上游 5 周内连发 **2.9（11-29）/ 2.9.1（12-05）/ 2.9.2（12-06）/ 2.9.3（12-12）** 四档，compare 实数 **251 commits / 300+ 文件（API 截断，实际更多）**——本文全部差集研究口径停留在 2.8.2，已构成系统性欠账。batch5 轮仅装过 2.9.3 APK 当视觉参照，工程盘查未做。

**与我方 ★改动面直接重叠的上游变更（冲突热区）**：

| 热区 | 上游动作 | 我方对应改动 |
|---|---|---|
| 渲染器系统 | `Renderers.kt`/`MobileGluesRenderer.kt`/`RendererInterface.kt` 全改，新增 `LoadedRenderer.kt`/`SimpleRendererInfo.kt`（#2259 启动时显示渲染器信息），`RendererConfigSession/Store` 重构 | 我们的 configSpec 全家桶（multidraw 有序选项等）与 `supportsSfpewByDefault` 面 |
| 启动链 | `GameLauncher.kt`/`GameLaunchFlow.kt`/`JvmLauncher.kt`/`LaunchArgs.kt`/`handler/*` 全动 | ★LegacyInstall 注入面 + SFPEW 注入（GameLauncher L491-502） |
| 下载引擎 | `Fetcher.kt` +52/-1（2.9.1 #2366「下载超时后任务不可中断」修复）、`BatchDownloader/TaskBatch/MinecraftDownloader` 动 | **Bug7 修复区（FileSink/DownloadTask）同文件邻域**；上游 #2366 或与我们 retryLimit 隐患评估相关 |
| GLFW/SDL 桥 | `LWJGL/3.3.3+3.4.1 GLFW.java` +77/-18（2.9.1 #2346 GLFW→pojavexec Functions 指针路由）、`SdlBridge.kt`、**`libs/SDL-release.aar` 二进制换件**（#2363 SDL 更新 + 2.9.3「SDL OpenGL ES context 兼容性修复」） | ★sdl_hook.c、gl4es/MG 的 SDL  EGL 路径——2.9.3 的 ES context 修复与我们渲染线直接相关 |
| 设置持久层 | `AllSettings.kt` **删除拆分为 6 文件**（#2240） | 我方所有新增 setting 挂载点 |
| 内置 JRE | 四档全更（Internal-17: 17.0.10→**17.0.21.1**、21→21.0.13.1、8→1.8.0_482） | 老版本 AWT/legacyfix 跑的正是这套 JRE，行为可能随 JDK 补丁漂移 |
| 版本目录 | `assets/game/versions.txt` +20/-1 | 烘焙表对账基线 |

**其他值得吃的上游件**：2.8.1 #2177 内置组件 SHA-1 manifest 校验（我们 components 注入面受益）；2.9.1 #2356 Java 环境损坏回退；2.9.2 #2381 上游自己 revert 了「导致部分系统崩溃」的实验件——提示 2.9.1 带雷，追平目标应 ≥2.9.3。

**同步策略选项（待定夺）**：
- **甲·整带 rebase 到 2.9.3**：一次吃满，但热区全撞——我方 ★改动需逐区重落（渲染器/启动链/下载引擎三处是硬骨头），工程量≈一次小型 rebase 建仓；
- **乙·定向 cherry-pick**：只吃 SDL ES context 修复（2.9.3）、GLFW 路由（若与 PoC 冲突面小）、Fetcher 中断修复、JRE 更新；欠账继续滚，冲突面最小；
- **丙·先盘后决**：clone 上游打 `2.8.2..2.9.3` 逐 commit 热区标注卷（尤其 MobileGluesRenderer/GLFW/SDL 三处的 patch 原文），再定甲/乙——补上「基础研究落后」的欠账本身。

**纪律沉淀**：rebase 路线的可持续性取决于追平节奏——建议本轮定了策略后，把「上游版本带盘查」固化为周期性动作（上游月更 2 档的节奏）。

### 11.1 实地盘查发现（2026-12-24，`reference/ZalithLauncher2` 已更 2.9.3=`a82ffd63b`，本地 git 净 diff 口径）

compare API 的 300 文件是「历史触碰面」，**tag 间净 diff 才是真冲突面**，实测小得多：

| 热区 | 净 diff（2.8.2→2.9.3） | 判读 |
|---|---|---|
| **FileSink.kt（Bug7 修复区）** | **零漂移** | 上游没碰；我们的修复无冲突 |
| Fetcher.kt | +53：不可达源 300s TTL 黑名单+候选排序（防每文件吃连接超时） | 与 Bug7 正交，纯增益，建议吃 |
| MobileGluesRenderer.kt | **+4**：`getMinMCVersion`——SFPEW 关→最低 1.17（1.17 前无 FPE） | 上游自己确认了 SFPEW=老版本兼容来源（与我方矩阵判读互证）；增量小，建议吃 |
| Renderers.kt | +4：`setCurrentRenderer` 返回 RendererInterface | 琐碎 |
| GameLauncher.kt | **+106（最大热区）**：初始化即设渲染器（f6f8327c6）+渲染器信息展示+JRE 回落+PanVK | ★SFPEW 注入面（L491-502）落在此文件，重落主战场 |
| GLFW.java | +95：限帧忙等修复+内核唤醒补偿+解绑防护（c33cff53f）；**PR#2346 Functions 路由已 revert（6d0d288d4）** | 2.9.1 的激进重构上游自己回滚了（2.9.2 #2381「部分系统崩溃」）；剩余为稳态修复，对 legacy 路径是红利非冲突 |
| SDL-release.aar / lwjgl-3.4.1-natives.aar | 二进制换件（f6436a441 **SDL OpenGL ES context 兼容性修复**+c6e233d82 JNI 注册/设备枚举+0570d599a shaderc SPV 符号） | **2.9.3 的 SDL ES context 修复与 gl4es/MG 渲染线直接相关，最高优先吃** |
| 设置持久层 | AllSettings 拆 6 文件（#2240） | 机械性大改，我方新增 setting 挂载点需迁移 |
| JRE assets | 四档 tar.xz 全更（17.0.10→17.0.21.1 等） | 老版本 AWT 行为基线漂移，追平后需回归 0618/0630 |

**策略更新**：净冲突面收敛到 GameLauncher.kt(+106) + 设置层拆分迁移 + JRE 回归三处，比 compare 初判乐观——**甲（整带 rebase 到 2.9.3）可行性显著上升**；即便走乙（cherry-pick），必吃件清单=SDL aar 换件、Fetcher、getMinMCVersion、GLFW 限帧修复、JRE 更新。

**同期 reference 军械库状态**：`reference/MobileGlues`（HEAD `e341beb`，源码线停在 2.0.1 RELEASE，无 tag）+ `reference/SimpleFPEWrapper`（HEAD `566fb5f`，LGPL-3.0 官方仓，早前「无源」误判已正）——Bug10 审计与 SFPEW 交互案（probe -1 降级）均有源可依。

## 12. Ornithe 无头安装线（2026-12-26 拍板）

- **拍板**：Ornithe loader **全无头安装流程**做进启动器，给老版本（classic→b1.7.3）提供 mod 接口；1.0+ 段维持 LF 现接线。此单价值=完成桌面版 Attic 没做到的一件事——Attic 走 BetaCraft v1（.info 数据驱动）安装面，与 Ornithe 的 profile-merge 安装流不适应；我方 ZL2-native 安装面（versions json + libraries + `FabricLikeVersions` 基类）恰是对的形状。
- **生态事实（2026-12-26 官网核读）**：ornithemc.net / maven=**maven.ornithemc.net** / GitHub=OrnitheMC；**自带 installer fork（v0.5.6）**——无头流=拉 loader profile json → merge 版本 json → libraries 下载，与 LF meta v2 流程同型；工具链族=Feather（映射）/Calamus（跨版本中间层）/OSL（轻量 API）/Ploceus（Loom 插件）；覆盖 **pre-classic rd-132211 → 1.14.4**，与我方烘焙表射程重合（pc-132011=rd-132211 别名正好在册）。
- **四个硬点（上轮讨论结论，施工须解）**：① profile 库池**剥 lwjgl\* 条目**（LF 魔改件 `2.9.4+legacyfabric.17` 实证见 `research/bug7-forensics/v2-a1.0.1_01.json`，与 lwjglx/GLFW 链 native 冲突——Android 特有工序，桌面启动器无此问题）；② **legacyfix-attic × Knot 共存**：agent javassist 全局变换、老版本原版类运行期保持 notch（remap 只在 mod 侧），理论域不撞——但 agent 主类/`sun.java.command` 门控在 KnotClient 下需真机重验（launchwrapper 门控同族问题）；③ **版本 id 对账**：烘焙 id（`pc-132011`/`in-20100223`/`inf-20100618`）vs loader meta game id——QCL「LF 版本名对不上」同款坑（batch 卷 L623），`manifestAliases`+version-alias.csv 扩到 loader 维度；④ **网络面**：`meta.legacyfabric.net` 真机代理可达已实证；Ornithe maven/meta 可达性 + BMCLAPI 镜像覆盖未查（legacyfix jar 单源同模式处理）。
- **★Attic 源码钉死（2026-12-26，`<projects>/Attic-Minecraft-Launcher`，同级目录非 reference/）**：「不适应 Ornithe」判定**成立**——
  - `packages/runtime/src/info.ts` L47-80：`.info`（Java properties）→ VersionJson 合成，**无任何 loader profile fetch/merge 逻辑**；
  - `packages/runtime/src/launch.ts` L333-344：classpath=版本 jar + `bin/` 池，**无 maven libraries 解析下载入口**（profile merge 的第一块地基就不存在）；L263-290：扩展面走 `-Dlf.addons` agent 通道；
  - `packages/runtime/src/mods.ts` L161-204：Attic 老版本 mod 主路=**base jar + mod jar rezip 合并**（jar 合成语义，非加载器语义）；
  - `packages/core-spec/src/version.ts` L74-97：AgentMount（`javaagent|coremod|mod`）挂载决策数据化——**结构上把「补丁/挂载」当第一公民，loader profile 无位可插**；
  - `packages/runtime/src/legacyAssets.ts` L151-164：资产索引优先级链（.info→BC v2 表→version_data regex）纯 BC 数据表驱动，同族佐证。
  - **可借鉴回流**（与 ZL2 Fabric 安装流互鉴方向）：AgentMount 的「挂载决策进数据不进代码」+ `base-version` 键控 mod 兼容判断（mods.ts）值得进我们的 loader 安装器设计；反向 ZL2 的 profile-merge/libraries 下载面正是 Attic 缺的那半条腿——**互鉴成立且各缺一半**。
- **接线形态定稿（2026-12-26，用户两轮指认 + 代码复核修正）**：版本管理列表的「可安装 mod category（与原版相对）」机制真身=**库坐标探测**——`VersionInfoUtils.detectModLoaders` L201-284 扫版本 json `libraries` 按坐标打 `LoaderInfo` 标（`net.fabricmc:fabric-loader` 基座 + `net.legacyfabric:intermediary`/`babric:intermediary-upstream` 三岔改判 L276-283；forge/quilt/optifine 各分支），`ModifyVersionScreen.installedLoaders`（L194）消费——**非 inheritsFrom 条目本身**（那只是安装形态）。**Ornithe 现状=探测表全盲**（loader 坐标 `dev.ornithe.loader:*` 无分支，装了当原版），接线量=一个 `when` 分支 + `ModLoader` 枚举 + LoaderInfo→loaderSupports→mod 下载页 platform=`ornithe` 过滤器（Modrinth 已有 Ornithe 标签，实证：Legacy OptiFabric/Fabricated Legacy Forge）——**安装流管装上、探测分支管认出，两处解耦各改各的**。供给面预期=ornithe 标签件集中 b1.7.3，classic/indev 段空池，勿当第一步生态目标。老版本特有注意：①三层继承链（Ornithe profile→合成 json→jar/assets）`VersionInfoParser` 须吃得住，`minecraftArguments`/assetIndex 从合成层透传；②profile 覆盖主类成 KnotClient——正是硬点② agent 门控真机重验的具体复现形态。卸载=删条目回落原版（非合并模式红利，Attic rezip 不可逆）。
- **供给侧归因修正（2026-12-26 用户指正）**：「国内没人接 Ornithe/BTA」≠「国内没老版本 mod」——真实原因是需求被**直接改类范式**接走（改好的 jar 整包/class 替换/客户端补丁，国内老版本与私服生态主流解法），该范式天然无需 loader。推论：①Attic rezip（mods.ts）=改类范式的工程化，其不接 Ornithe 是**范式站队**不止结构不适配；legacyfix 同族（运行期版）；②§12 线价值定位改写=非「满足存量需求」，是**引入此前不存在的可组合接口**（多 mod 共存/单独禁用/可卸载/版本声明，rezip 给不了）；③成功指标相应=「b1.7.3+ 在 Android 首次具备可组合 mod 能力」，非 mod 装机量（范式迁移有惯性）。
- **javaagent 通道分界（同轮拍板倾向）**：legacyfix agent=平台层（退出/资产/渲染/输入，常驻，不承担 mod 语义）+ tweaks 类走 addons 入口露出；Ornithe=功能 mod 层（mod 列表只放容器件，勿混排 agent 件）；双写冲突（agent 补丁 × mod 混改同一方法，如 OptiFabric 系 × 我方渲染补丁）解法照抄 Attic AgentMount 纪律——挂载矩阵进数据表 + 冲突科目门控。
- **老版本带 loader 版图收齐（2026-12-26，用户定带界：特化覆盖面上界 1.5.2，版本全能形态维持）**：**Ornithe**（rd-132211→1.14.4，全带唯一打穿，§12 主线）／**Risugami ModLoader**（Risugami=作者 handle，英文圈通称 Risugami's ModLoader，即中文圈「ModLoader/API 模组」本体，非新 loader；射程经 MCArchive 原件页核正（2026-12-26 用户指认）=**官方 a1.1.2_01→1.6.2**（alpha a1.1.2_01~a1.2.6+beta 全段+1.x 至 1.6.2，1.6.4 起社区 unofficial），带内有效段=**a1.1.2_01→1.5.2**（带上界截断；「官方终点=带上界」旧论据作废，上界定夺回归纯生态理由=1.6+ 有 LF 现接线；b1.7.3→1.5.2 段事实标准，zip class 覆盖=改类范式的存量本体，BC 26.12 仍单列）／**Legacy Fabric**（带内仅 1.0-1.5.2 段）／**Babric/BTA**（b1.7.3 点，装机带件纪律见下条）。**LiteLoader 出局不进老版本策略**：射程 1.5.2→1.12.2，带内只触 1.5.2 一点且项目已死——枚举分支仅服务现代段常规支持。待议项：ModLoader 存量是 b1.7.3-1.5.2 最大 mod 池，其安装（zip 注入，天然 rezip 范式）是否做自动安装通道，视 Ornithe 线后用户信号再定。**范式映射补钉（2026-12-26 用户指认）**：ModLoader 的 class 覆盖与已退役 QCL LegacyChinesePack（写 jar）同属「写 jar」范式家族——退役 LegacyChinesePack 的理由（不可逆/破坏版本完整性/与隔离冲突）原样适用，in-place 注入形态**直接排除**。**范式代际论据（2026-12-26 用户指认）**：Forge/Fabric 走 mixin 注入恰是对 ModLoader 纯改类四病（同类互斥/无冲突检测/版本锁死/不可逆）的两代演化——Forge 第一代=coremod ASM+事件钩子（原名 Forge ModLoader，FML 为取代而生），第二代终点=Mixin partial（方法级共存+target 显式报错）+intermediary 映射层（Calamus 在 Ornithe 侧同职）+删件即卸载；Fabric day-one 建在 Mixin 上、Forge 近年收编，演化方向收敛。§12 价值定位由此理论化=**把演化线终点代直接搬进 b1.7.3 段**；ModLoader 缓做判据升级为范式代际（被两代接替的祖先形态），国内改整包 jar 范式同冻结在祖先代；legacyfix/汉化 agent 选型自照=同站演化线「非写 jar」侧。若将来做 ModLoader，唯一合法形态=Attic mods.ts 的 rezip 语义（base jar+mod 类合成**新版本 id 条目**，原 jar 不动，卸载=删条目），代价照抄 Attic 债（组合不可逆，mod 单独禁用/卸载=重合成——恰为 Ornithe 可组合接口的反面教材）。**第三路线（同轮用户提议+可行性钉板，优先级仍排 Ornithe 后）**：ModLoader 本体可拆=库（ModLoader.class 静态方法集+反射扫 mods/ 实例化）+薄钩子层（Minecraft/GuiIngame/EntityPlayer 等少量类里的静态调用点，有限集=事件总线插桩）——把钩子从「重编译覆盖」换成 **javassist 运行期注入**（legacyfix 同款机制，工具链零新增）即成「API 仿真层」：零写 jar+可卸载+存量兼容。先例=ModLoaderZ（中文圈 1.5.2/1.6.4）/ModLoader-Reloaded 系已证明走得通；**原始帖一手取证（2026-12-26，minecraftforum 1272333，Wayback 可达，Cloudflare 挡直连）**：①作者明示「feel free to decompile this」=仿真路线原作者背书；②首帖自带官方物料三件套=Decompile Fixes zip+MCP Mapping gist+**Javadoc zip**（仿真层接口契约有现成规格，取证工单不从裸反编译起步）；③官方 New Launcher 教程=复制目录改名 `1.6.2ML` 后**仍往副本 jar 注入 class**（同轮用户纠偏，初读「新版本条目同构」作废）——复制品=破坏性替换的备份卫生（配 FAQ「卸载=从备份恢复/删 bin 重下」），**恰是写 jar 范式不可逆的原生实证**（连作者都需自建回滚）；我方「新版本 id 才合法」纪律为自发明，与作者工序形似神异（他把副本当备份，我们把副本当合成产物）；④API 契约=Inherit BaseMod+`mod_` 前缀主类+Javadoc；FAQ 两大故障面（忘删 META-INF 卡加载/SHA1 digest error）零写 jar 仿真层天然免疫=又一体验论据；**桌面反例实证（同轮用户报告，两轮修正定稿）**：ModLoader 起不来按启动器代型分层——**Prism/MultiMC=必然失败**（严格 sha1 校验+自动重下，jar-mod 确定性蒸发）、**PCL/HMCL=偶发失败**（校验/自动修复条件性触发，「某些情况」真身）、**忘却的旋律=正常**（老式 jar 修改模型与 ModLoader 同年代）——归因两面（META-INF 已排除——bin 时代历史故障面，现代场景签名早删且启动器不看 jar 内签名）：①主因=版本 json sha1 校验→改过的 jar 被删重下（注入静默蒸发）②次因=实例目录语义/手工副本 json 不被现代解析器吃；忘却的旋律=老式 jar 修改启动器活化石，工作模型与 ModLoader 同年代故无事。推论：仿真层两面相全免疫（jar 不动→校验过；启动器合成版本条目→json 语义自洽；论据升级）；**我方自查**=ZL2 跑 `skipGameIntegrityCheck` 同源校验（Version.kt L196），老版本合成 json 的 client 条目**烘焙表必须带真 sha1**（Betacraft×OmniArchive 双源对账产出），否则重演「校验失败→重下→mod 蒸发」——进施工面⑤对账表科目。**ModLoader 社区案例三件（同轮，桌面实证图在案）**：①FCL#296（Android，a1.1.2_01~1.6.2 卡「ModLoader 初始化中」，维护者归因「要 Java 7」）；②ModloaderFix-b1.7.3 仓=修 `URI is not hierarchical` 的完整替换版 ModLoader（民间仿真雏形，README 手删 json `downloads.client` 段=①面脚投票）；③**用户 PCL 桌面实证（b1.7.3/Win11/Java 1.8.0_431/LWJGL 2.9.0）**：崩栈 `URI is not hierarchical @ ModLoader.init(ModLoader.java:809) ← addAllRenderers(183)`。结论：a) **FCL「Java 7 墙」归因证伪**（Java 8 跑到 init 才崩=逻辑 bug 非类版本墙，FCL 侧=同族扫描码在 Android classloader/URI 形态的另一表现）；b) **世代分岔实锤**：b1.7.3 代 zip 的 init 有 `new File(jar:URI)` 型 mods 扫描、a1.1.2_01 代无（前轮不复现）——各时代 zip=不同实现；c) 仿真层免疫面+1：崩溃点=「ModLoader 自找目录/扫资源」环节，仿真层把 mods 扫描接回启动器侧（gameDir 走 agent 参数）则该环节整体消失，环境差异（桌面/Android/JRE）全无关化。取证工单物料+=ModloaderFix 仓（修复源码+MCP4.3 工序）+栈行号 diff 对照（init:809/addAllRenderers:183）。**同 bug 族第三实例（2026-12-26 用户带回社区 1.2.5 原生桌面报障）**：Win8.1/Java 1.8.0_51/官方 1.2.5/ModLoader 1.2.5，崩 `URI is not hierarchical`@`init:884`←`addAllRenderers:189`——①纯桌面原生环境亦炸=「与启动器/Android/JRE 无关」彻底坐实，唯一变量=ModLoader 自定位×类装载形态（故障名单加入原生桌面，偶发面宽于「启动器差异」）；②行号三代三形状（a1.1.2_01 无扫描不复现／b1.7.3 809/183／1.2.5 884/189）=世代分岔再添一证；③**放置形态假设（待反编译实证）**：init 若走 `getResource` 型自定位——类在 jar 内→`jar:file:…!/…` 必炸，类以散文件目录上 classpath→`file:…/` 层级化→正常——此一条可串起「Prism/MultiMC 必然／PCL/HMCL 偶发／忘却的旋律正常」全谱，忘却的旋律（1.2.5 代国内整合客户端，用户记忆不炸）最合理解释=ModLoader 类放置形态不同（散类/目录式装载）。工单物料+=1.2.5 代原件 zip（init:884 反编译）+忘却的旋律客户端类放置形态取证（可得则做）。**产品面推论（用户首句「mod 放在哪里需要指明」）**：「放置形态」在存量世界是决定崩不崩的变量非文档细节——仿真三件③（mods 扫描接回 agent gameDir）的加强论据：sim 装机后该变量对用户彻底消失；rezip fallback 路线则相反，放置形态决定生死、工序必须钉死。**忘却的旋律启动器实物取证（同轮，用户供 `reference/mclauncher.exe`，闭源；脱壳工作件 `build/forensics/mclauncher/`）**：PE32 GUI/UPX（已脱）/C++（zlib unzip 0.15+Google JSON）/2014-09-08 版/v1.0.0.0；更新面 `updatemc.mcsky.net/launchernew/*`（java32/64 捆绑分发+natives+gameupdate/forgeupdate/foupdate(Forge+OptiFine)/repack/retexture.ini）+前代 `newmcl.googlecode.com`（Google Code 时代项目名 newmcl）。老段启动形制（=用户「2011~2012 语义」实物钉）：外部 javaw+`-cp "bin\minecraft.jar;bin\lwjgl.jar;bin\lwjgl_util.jar;bin\jinput.jar"`+`-Djava.library.path=bin\natives`+`-Xincgc`+**直主类无 wrapper**；另有现代面（1.6+ Mojang json token/libraries/assets virtual/legacy/Twitch auth/FML ignore flags）两面并存。**归因升级（放置形态→启动链形态）**：正常档机理=plain -cp 全 `file:` 层级化 URL，`new File(url.toURI())` 必成；崩溃档=launchwrapper LaunchClassLoader jar-in-jar（`jar:file:…!/…` 非层级化）——与账上已知互证闭合：官方 b1.7.3 json mainClass=Launch（§8.10 实证）→Prism/MultiMC 必炸；PCL/HMCL 偶发=走不走 Launch；FCL/QCL legacy 通道=launchwrapper 1.6 链（#296 同源）；a1.1.2_01 无扫描码不参与分岔。**变量=启动链形态非启动器品牌**。**机制钉死（同轮用户追问「确定是launchwrapper？」，本地 `<projects>/LaunchWrapper`=mcphackers fork 源码实证）**：变量精化=**vanilla launchwrapper 1.x vs fork vs 无**——fork `LaunchClassLoader.java` 有显式 `// ModLoader fix` 块（L455-476：资源 URL 为 `jar:file:…!/…` 时剥壳改写 CodeSource location 为 plain `file:` 再 defineClass）+L41 注释「URLClassLoader is required to support ModLoader loading mods from mod folder, as well as Forge」（保持 URLClassLoader 继承治强转族）——**URI 族+强转族两科目 fork 一并修**，同链实现者把 ModLoader 兼容写成显式修复=最强反证背书。分派复核：Prism/MultiMC/FCL/QCL legacy=官方 maven LW 1.5/1.6→炸✓；mcphackers fork→不炸；忘却的旋律=无 LW→不炸✓。**待钉降级**：fork 修复作用点=CodeSource ⇒ init:884 URL 取源强证据指向 `getProtectionDomain().getCodeSource()` 系（getURLs 遍历/getResource 两候选弱化），反编译降为确认步骤。**炸点行号钉死（同轮，vanilla LW 1.5/1.6 原件 jar（libraries.minecraft.net，sha1：1.5=5150b9c2…／1.6=4ea0aca9…）×CFR 反编译+javap LineNumberTable 换算，工作件 `build/forensics/lw-vanilla/`）**：**1.5 与 1.6 炸点零漂移**（findClass/findCodeSourceConnectionFor/Launch.<init> 字节码与行号表逐项全同，差异仅 Tweaker/injector 面与本炸无关）——①**URI 族毒源=`LaunchClassLoader.findClass` 源 L170**：`new CodeSource(urlConnection.getURL(), signers)`，URL 取自 `findCodeSourceConnectionFor` **L243** `findResource(name)`——jar 内类必返 `jar:file:…!/xxx.class`；**修正**：1.5/1.6 **无 ManifestReader**（1.12 才有），classpath URL 列表本身是干净的 file:（`Launch.<init>` L25 直拷系统 loader getURLs），毒只在**逐类 CodeSource 构造**这一环——JDK 原生 URLClassPath.JarLoader 的 codeSource=jar 文件 URL（file: 层级化，plain -cp 正常档的另一半机理），LW 绕开 URLClassPath 自起炉灶造成行为漂移；消费端=ModLoader.init b1.7.3:809/1.2.5:884 `new File(codeSource.getLocation().toURI())`。②**强转族炸点=`Launch.<init>` 源 L24** `(URLClassLoader)this.getClass().getClassLoader()`（Java 9+ AppClassLoader/Android 定制 loader→CCE，先于①触发）。③fork 修复作用点=CodeSource 改写 ⇒ 与「消费端读 codeSource」互证闭环。**我方含义**：§8.1 弃 LW 后此题本就不存在；若未来通道需回引 LW（tweaker 类 mod），**mcphackers fork 为唯一合法形态**。**ModloaderFix 方案对比（同轮，`build/forensics/modloaderfix` 实仓核对）**：其修复=**消费端字符串手术**（`src/minecraft/net/minecraft/src/ModLoader.java` L688-714：原 `new File(codeSource.getLocation().toURI())` 改 `URLDecoder.decode(getPath())`+`replace("jar:","")+".jar!"`截断+getAbsolutePath，标注「fixed by coffeenotfound @ 2017」）——**单点修复全文件仅一处**：被注释原炸行=L688（=栈 init:809 的反编译偏移位），决定行=L693 `.toURI()`→`.getPath()`（`URL.getPath()` 对 jar: URL 返纯字符串永不抛，L696-698 字符串剥壳+截断、L709 `new File(String)` 绕开 URI 解析）；微观注记=真炸的一直不是 `URL.toURI()`（jar 是合法 URI scheme，构造不抛，得 opaque URI）而是 `new File(URI)` 要求 file: scheme——作者 L705 日志行自己还留着 `.toURI().getPath()` 照样活着（opaque getPath 返空串），**修复没消灭错误数据源、只绕开消费它的危险 API**=「消费端容忍」范式的微观样本。**绕路的结构性原因（同轮用户「原来是绕路」收拢）**：非技术水平而是**范式射程**——改类范式辖区=自己可重分发的类，毒源 `LaunchClassLoader:170` 住在 libraries 池的第三方 LW jar 里不在辖区内，「只绕不拆」是分发形态逼出的唯一选项；对照=agent 范式辖区=运行期全部字节码，故 fork 能到产生端改写 CodeSource——**同一 bug 两范式修复层级差一整层**，范式代际论据在单案例上的再实证；我方链辖区=启动链本身（弃 LW 让毒源不存在+仿真三件③让消费端不需要存在）。分发形态=纯改类范式全套（MCP4.3 反编译→重编→reobf→**完整 ModLoader.class 重分发**，安装教程=复制版本目录/新 id/换 jar=rezip 语义，README 自证「complete version of Modloader」）。五轴区别：修复层（消费端容忍 vs 产生端 fork 改写 vs 结构性消灭=弃 LW/仿真三件③）／范式（改类四病保留 vs 非改类侧）／覆盖（**单点**——只治 init 自定位 URI 族，`Launch.<init>:24` CCE 与 ModLoader 自身反射 `URLClassloader.addURL`（L1078-1083，Android PathClassLoader 必死）均未治 vs fork 全量 codeSource 消费者一次治 vs 我方两族整体消失）／版本策略（**每版一仓**（仓名自带 -b1.7.3，809/884 行号异实现不可移植）vs 单 jar 变体容器+数据表）／分发（补丁原码重分发（版权最重，ModLoader 无 license 仅「Shoutout」礼节）vs 姊妹仓重实现）。**稳健度梯度**：消灭输入（仿真三件③）>协议级容忍（fork）>字符串级手术（ModloaderFix）——后者仍是祖先范式内最佳单点补丁，且自带新裂缝（URLDecoder 把 `+` 解成空格=query 语义误用于路径；`.jar!` 截断对嵌套 jar 残留）。**反哺两点**：①其 src=公开唯一 b1.7.3 代 ModLoader 可读源（MCP4.3+修复注释）=仿真库面重实现的原始语义参照（工单物料「ModloaderFix 仓」首受益方）；②连认真修 bug 的社区最终也走 rezip+class 替换=「存量解冻结在祖先代」最强社会学实例。**兼容性注记**：与我方链正交兼容——其手术对 clean file: URL 是 no-op，用户塞其 fix jar 进弃 LW 通道行为一致，无冲突科目。**产品红利（与 §8.1 拍板 2 互证）**：弃 launchwrapper+纯 legacyfix agent+直主类=我方 legacy 链天然即「忘却的旋律正常档」，存量 ModLoader 原件 rezip 进我方通道**无仿真也不炸**——启动链解运行形态问题（已拍板覆盖）、仿真层解安装形态问题（零写 jar/可卸载），两层正交各管一半。**深扫修正与补账（同轮追加，strings/GBK/UTF-16 全量扫）**：①**修正 D 判**——全二进制 `ModLoader`/`launchwrapper` 零命中、`mods` 仅 Forge 报错文案一处 ⇒ 正常档机理**非**「散类目录装载」（前判作废），而是**启动器完全不干预**：存量 rezip 进 `bin\minecraft.jar`+plain `-cp` 全 file: 层级化+直主类，init 扫描取不到非层级 URI——正常档三条件=jar 内 rezip×plain classpath×无 wrapper，且「正常」是启动器什么都不做的自然结果（比特殊处理更强）。②**时间线修正**：PE 戳 2014-09-08 不可信——auth 解析面含 `twitch_access_token`（Mojang 响应属性=XBL/Twitch 链接期 2020-2021 才有）⇒ 实际构建≥2020；自更新链 `checkversion→\mclauncher.bat→del %0` 自替换解释旧壳新芯。③技术栈：UI=**Ex_DirectUI**（国产开源 Win32 库，`Ex_DirectUI_MsgBox` 符号实证）+zlib unzip 0.15+Google JSON+MSXML2.XMLHTTP（IE 引擎 HTTP）；全二进制**零中文字符串**（GBK/UTF-16 双扫无获，UI 文案在外置资源/bgskin 或裸壳构建）。④分发面补全：六路 ini 数据驱动通道（gameupdate/forgeupdate/foupdate/repack/retexture/java32/64）+`IsWow64Process` 架构探测→`mctemp\java.temp.exe` JRE 自分发+`count.php` 遥测+`\mclauncher\login` 凭据缓存——JRE 自分发↔ZL2 四档 JRE assets、ini 通道矩阵↔AgentMount 决策进数据、repack/retexture↔ZL2 整合包面，2011 系国产启动器与现代基座在设计上殊途同归。**同批交付定形（2026-12-26 用户提议+结构论证）**：仿真=「库重实现+纯注入」一个 agent 工件的两面，拆批=半成品（无注入的库=回调无人调生命周期死寂；无库的注入=插桩指向不存在类当场崩）——交付形态=汉化通道同模 `com.seashore:modloader-sim:<era>` agent jar 三件：①API 库面（BaseMod+静态方法集，Javadoc 契约复刻）②注入面（javassist 插桩矩阵数据表，原版类×方法×位置）③目录/扫描面（mods/ 发现接回 agent 侧 gameDir 参数，顺手根治 URI bug 族+classloader 强转族两免疫点）。**设计预警**：库面非单件——原版 ModLoader.class 直引当期 notch 类（net.minecraft.src.*，各时代签名异，即 Risugami 逐版发 zip 的原因），采**按时代编译库变体进数据表**（反射适配层弃：脆+慢），首批时代三点=b1.7.3/1.4.7/1.5.2，alpha 段扩否等取证数据；⑤mods 目录与 jar 同级（1.6.2 起）+SMP 不保证=客户端单人语义在册；供给活着=Modrinth 已有 `Risugami's ModLoader` platform 标签（CraftPresence b1.7.3 版实证）。落地形态：仿真层走**汉化通道同模**（独立 agent jar，mod 语义不进平台本体，版本门控在自身）+库本体自有 GAV+钩子矩阵进数据表（AgentMount 纪律，b1.7.3/1.4.7/1.5.2 钩点各异）；**覆盖边界写死：只救 extends ModLoader 型 mod，纯 class 覆盖型仍归 rezip**。首个硬数据工单（待令）：反编译 MCArchive 原件 mod_loader.zip（b1.7.3+1.5.2 各一）diff 同期原版类→枚举钩子点全集+按 MCArchive 目录统计 extends 型占比——两个数定工程量与回报；射程核正后 alpha 段（a1.1.2_01+）理论在册但 mod 密度极低，钩点扩段与否等占比数据再定。供给侧基础设施注记：**MCArchive（mod 档案）×OmniArchive（版本/客户端档案，`omniarchive.net/archive/java/client/`）同社区双子站**——前者=仿真路线物料+分母数据源；后者经核=**全时代树 jar 镜像**（preclassic→release+april-fools，含编译日期变体 b1.3-1733/b1.8-pre1-081459 与 PC Gamer Demo，命名可直接对烘焙表 id），**拍板进网络面=老版本 jar 双源互备**：主 Betacraft（file.betacraft.uk）不可达→切 OmniArchive，临时下线则反之（Fetcher 候选源序，与 BMCLAPI 镜像同族策略；施工面④网络科目扩一项）；sha1 对账两源互验。
- **仿真路线风险核算·分发×设计层（2026-12-26 用户点名，口径=分发和设计非语义保真）**：纯注入仿真路线风险不亚于自行 fork ModLoader，落点两层——
  - **分发层=自任上游**：仿真层必须占原始 FQCN（`net.minecraft.src.ModLoader`/`BaseMod`，mod 字节码按签名编译，改名不可行）→ 技术上是 clean-room 重实现、社区观感上是「我方分发的 ModLoader」；停维护=装机 mod 生态同死，无上游共担（对照 Ornithe 线我方仅接入者）。原帖「feel free to decompile」=学习背书≠同名重实现分发背书，ModLoader 历来有禁 repackaging 条款史——**核条款进取证工单科目**。对照翻案：**rezip 路线我方不分发本体**（用户自取 MCArchive 原件，我方只做合成工序），分发责任在档案站+用户——仿真在分发层比 rezip 更重，fork 与仿真同级（fork=背原码分发+原设计维护；仿真=背同名实现分发+冻结契约维护）。
  - **设计层=冻结契约+叙事自反**：逐分复刻 2010 实现 ⇒ 设计权与规格归属分离（责任我方、规格永停 2010，改动=破坏存量）=僵尸契约；四病之「版本锁死」由仿真层以「按时代库变体×钩点矩阵」形态自扛——范式代际论据（把演化终点代搬进老版本带）被此件自我否定=自造祖先代 loader；工程面 sim×legacyfix×Ornithe 三方共用变换通道，共存设计矩阵随件数增长。
  - **裁决影响（不推翻第三路线，收紧定位）**：①仿真层定性强化=可弃实验面+**不做生态承诺**（README Q4 措辞同构纪律）；②前置门=取证工单先核原帖 license 条款，条款明确敌意 → 仿真冻结、回落 rezip（新版本条目语义）——rezip 分发层干净这一点反向抬升其 fallback 地位。
  - **法务轴撤账（2026-12-26 用户点破，修正上条②与「自任上游」的适用范围）**：**Risugami ModLoader 无实际 DMCA 风险**——DMCA=投诉驱动，作者 ~2013 停更（enforcement 主体缺位）+原帖「feel free to decompile」明示善意+ModLoaderZ 等重实现公开十余年零 takedown 三件套；早前「背书=学习≠同名重实现分发」系过度保守读法。**工件对 Mojang 零版权面**：指纹表只含类名/描述符/access（事实性元数据非受保护表达），注入运行期作用于用户自有 jar，产物不含 MC 字节码；库面=API 重实现（我方表达式）非转载——「APK 成实现现场」旧论据精确化为「现场只有我方代码+坐标字符串」。连锁：①**前置门降级**=license 条款核从阻塞门降为尽调科目（仍做，同批物料成本≈0），仿真线无法律性停摆条件；②**分仓裁决维持但理由换轨**——法律论据撤下，全落工程轴（可弃面收敛/避 §11 热区/发版节奏）；③「自任上游」**风险不变**（维护责任问题非法律问题），设计层核算原样成立。**许可证裁决（同轮，建议 Apache-2.0 待终裁，详见设计案 §1）**：GPL 不适=上游无 license 停更作品，强传染声明反递「疑似衍作授权正当性」质疑面；**加强论据（用户确认）**=ModLoader 本体基于 MCP 反编译、zip 直含 MC 类重编覆盖件（原物自己再分发 Mojang 字节码+从未声明许可），我方工件零 Mojang 内容——「比原物更干净」为最强叙事；Apache-2.0 四对位=NOTICE 永久化/§6 商标不授予/专利明示/→GPL-3.0 单向兼容。
  - **分仓裁决（同轮用户问「需要分仓吗」）**：**需要，且形态已有全套先例**=汉化通道姊妹仓 LegacyMCLocalization（§8.9：独立 agent jar/独立 premain/独立发版，主仓烘焙表只挂 GAV+url+sha1）。三论据：①分仓=「可弃实验面」的物理形态——in-tree 则 git 历史永驻，前置门失败只能删仓/转私整仓处置、主仓删一行坐标，force-push 改写历史破全部 clone 且 fork 跟上游更麻烦，**takedown 面收敛到仓库边界**；②避 §11 rebase 热区——API 重实现×时代变体+javassist 注入源数百~千行入主仓=永久冲突面+APK 本身成「分发 ModLoader 实现」现场，分仓后主仓 delta 停在引用级；③发版节奏——时代变体迭代与 APK 解耦，烘焙表 sha1 更新即可（先例链同构：ss_gl4es 源出仓外仅 .so vendored 入仓）。**切分线**=钩点矩阵随本体进姊妹仓（实现细节=怎么钩），主仓只持挂载开关（是否钩=数据）——AgentMount 纪律照用。**澄清：分仓≠免责**（姊妹仓仍我方，自任上游风险不消失，变的是可逆性与 takedown 面）——建仓动作后置至前置门通过后，现阶段仅原则入账。
  - **形态校准（同轮，用户类比「像 CreativeRedo 那个写指纹的 javaagent 模组」+本地仓 `<projects>/CreativeRedo` 核对）**：仿真层结构上与 CreativeRedo 逐件同构（premain+织入引擎、per-era 指纹/锚表 jarSha1 键控、时代变体、独立仓+无 Maven 构建链+取证案卷母本）——**双向结论**：
    - **工程验证**：注入面最硬块（per-era notch 混淆名定位）我方已有完整解——锚表格式（`anchor-strategy.md`：禁硬编码混淆名、每字段可对回案卷/树/jar 行锚、无锚字段不得入表）+anchor-compiler（corpus_scan.py）+路线 A（Ornithe tiny 映射数据化）/路线 B（shape matcher）直接复用，**钩点矩阵=一张新式指纹表**；「每一处语义可溯源，禁自创」裁定=语义漂移/僵尸契约风险的对策同型（真源=MCArchive 原件字节码+Javadoc 契约）。**工具链改判**：最近自家先例=ASM+织入器（CreativeRedo/MCWorldAgent 形），替换早前「javassist legacyfix 同款=零新增」措辞（legacyfix 降为机制族参照非工具链首选）。**先例链两档（同轮用户补点，MCWorldAgent README 核对）**：agent 层同构（premain+ASM 9.7+织入器+无 Maven 链），指纹重量分档——MCWorldAgent=**重指纹档**（五元指纹表：类名+方法名+描述符+access+期望命中数；严格两遍式先验指纹再注入；不符整类跳过记 UNSUPPORTED；零静默错钩；对称压弹不新增控制流），CreativeRedo=轻锚档（锚表+strategy 枚举+shape matcher 兜底）。**仿真层注入面取重指纹档**：钩点=原版类内静态调用点有限小集，与 MCWorldAgent「往 World/Minecraft 织观测钩」同形（CR 锚表偏定位+策略选择，异活）；且「零静默错钩+UNSUPPORTED」即本条上节「钩点 miss=硬错不静默」的自家已实现形态——失败语义**无需外借 Mixin 哲学**，静默漂移风险由重指纹档直接封顶。**通道与版本化形态（同轮用户判断「大概率进 libraries 池，且一个适配多版」+机制复核，修正早前两处措辞）**：①通道=汉化 §8.9 同模全搭——库坐标入合成 json `libraries`（url=GitHub Releases、sha1 随烘焙表）→安装期回填池→jvm 加第三条 `-javaagent`（多链式合法性汉化已实证）；注入顺序守 MCWorldAgent 尾注入纪律（**sim 落 legacyfix 之后**，观测/仿真层建在修复层最终产物之上）；存储面顺 libraries 池恒共享=单坐标全时代共引用。②**GAV 修正**：`com.seashore:modloader-sim:<era>` 时代后缀作废，改单坐标+**era 移进 jar 内**（汉化同款「版本门控在 agent 自身」，烘焙表不加 era 字段）——注入面=五元指纹表全时代入表 premain 自配（MCWorldAgent 原模型）；库面技术前提=各时代同 FQCN 变体以资源字节嵌 jar、premain 选定后 `appendToBootstrapClassLoaderSearch`（Java 8 原生）注入 bootstrap 先于 app classpath 解析——**施工待验点**（取证轮顺验；失败回落多坐标分仓件，代价=烘焙表加 era 字段，通道其余不变）。③代价对冲：一 jar 多版=单次发版爆炸半径覆盖全时代，姊妹仓 CI 按时代锚批全跑对冲。
    - **项目警示**：仿真层非启动器配菜，是**又一个 CreativeRedo**——独立 Phase 链工程（骨架→分层落地→去指纹收口→语义改判，每 Phase 实跑锚批+证据卷）；工作量对冲=注入面小于 CR（钩点有限小集、无 L1/L2/L3 三层）+库面新增（BaseMod+静态方法集重实现，CR 无此面）。方法论整体移植：仿真层需自有「ModLoader 案卷」（MCArchive 原件逐 zip 钩点 diff=锚表母本）——**既有取证工单即该案卷首批**。组合子负荷（姊妹项目第 N 个）=真实约束，强化「Ornithe 后+可弃实验面+不做生态承诺」三定位。
- **★Babric×StationAPI 手机必带件（2026-12-26，用户带回 FCL 实机踩坑 + Modrinth 页核读）**：StationAPI 的启动/reload 屏**独立线程渲染+swap render buffer**，手机启动器侧 **LWJGL SharedDrawable 实现不完整** → 渲染即崩——件页明说「basically a requirement for playing on **any** mobile based java edition launcher」，点名 Amethyst/Zalith（**我方基座=Zalith 血统，同坑**）。解法件=**StationAPI's No Reload Screen**（前身 No Startup Screen，Modrinth 在架，b1.7.3，platforms=**Babric+Ornithe 双列**，client-side），装 StationAPI 必带否则崩。残留 bug：按 Escape 时材质包不重载（件 4.0 只修了「reload 未完按 Escape 卡死」）。**★SharedDrawable 缺陷源码级钉死（同轮取证，`build/forensics/` 克隆 StationAPI/lwjglx + 实发 jar 字节码 + pojaveexec C）**：运行期 org.lwjgl.opengl = 模块自带 Display.java（L439-457）+ `libs/3.3.3/lwjgl-lwjglx.jar` 组件（SharedDrawable/ContextGL/DrawableGL 真身；LF maven 2.9.4+legacyfabric.17 为纯桌面三分支实现，Android 不竞）。消费侧=StationAPI `ReloadScreenManager.openEarly()`：L62 SharedDrawable + L63 副线程 + L109 makeCurrent + L146 副线程 Display.update()。缺陷四层：①share group 真（jar ContextGL 三参构造→nglfwCreateContext→gl_bridge.c L93 真 eglCreateContext(share)）；②surface 假（mainWindowBundle 一次性占死 L133-137，共享 bundle 无 native surface→gl_swap_surface 走 **1×1 pbuffer** 分支 L116-119，reload 屏最好情况也不可见）；③**currentBundle 全局非 thread_local**（L144）+ pojavSwapBuffers() 无参（egl_bridge.c L216，Java 传句柄丢弃）→ 副/主线程经同一全局互换表面，撞 current-elsewhere → EGL_BAD_ACCESS → L164-169 从错误线程销毁重建主窗口 surface（「window has died」）；④checkAccess per-instance 门失效（共享实例 thread=null 放行）。桌面无事=wgl 真上下文+per-thread current+drawable 归属清晰；手机栈底层假设「一窗口=一 surface=一 currentBundle 全局」被同时打破；gl4es 双线程共享映射态再叠随机性。**裁决（同轮拍板）：装 Modrinth 件（伴随矩阵），不修 LWJGLX**——归属测试三问定层（缺陷层/改谁/离上游距离）：本案=第三方 mod 行为×手机 EGL 模型，mod 层件治；lwjglx Java 壳已真（share group/makeCurrent 路由），缺陷在 pojaveexec currentBundle 全局态+EGL 单 surface 约束+gl4es 线程安全，三层连坐且逆上游（GLFW.java L1121-1123 上游自收缩多上下文语义）；亦不用 legacyfix agent 补 StationAPI（违反 javaagent 通道分界：mod 语义不进平台层，防补丁矩阵随 mod 增殖）。**先例互证（用户注记）：gl4esquad=GL4ES-fix javaagent 移植进 legacyfix-attic（`-Dlf.gl4esquad`）——当年不 fork libgl4es 本体、修复放可控最低层，同纪律推出本案不碰基座 native**。落地=伴随矩阵一行：`StationAPI:* ⇒ 注入 StationAPI's No Reload Screen（env=mobile，platforms=babric/ornithe，源=Modrinth 标签件）`，agent 侧零改动；此根因链进伴随矩阵注释。**Java 17 需求核真（同轮，FCL 接入者说法判定=真，口径修正）**：卡 17 的是 **StationAPI 2.x**（`build.gradle.kts` L147/L196 `options.release=17`→class v61，JVM8 必 UnsupportedClassVersionError；README L23 官方口径+ Babric prism-instance 安装指南第 2 步同文），Babric loader 本体与 b1.7.3 原版仍 Java 8 可跑——实操「装 StationAPI 系=必须 17」成立。落点：①基座已备（Internal-17 + caciocavallo17 组件在册，PoC 的 Internal-8 只服务纯原版）；②伴随矩阵数据行扩 min-Java 列（`StationAPI:* ⇒ minJava=17`，MG getMinMCVersion 反向门控同族）——**执行面=版本级 VersionConfig 的 Java 选择**（PoC 实证 per-version 下拉可各选，全局 AllSettings 仅未设置时兜底），门控提示/自动切只写该版本配置、不改全局，与渲染器/键位/隔离同落版本配置层；③Java 17×legacyfix javassist 强封装（--add-opens 需求）未验证→进施工面④组合科目（b1.7.3×Ornithe×StationAPI×Internal-17）。**落点**：①版图行 Babric/BTA 点已补「装机带件纪律」引用；②§12 Ornithe 线供给面：StationAPI=BTA 生态主 API，其在手机侧可用性**取决于安装通道会不会自动带 NoReloadScreen**——AgentMount「挂载矩阵进数据表」纪律的现成用例（安装 StationAPI ⇒ 伴随注入，Modrinth 有 ornithe 标签件供给可达）；③启动器侧远期选项（挂观察不排产）：根因在手机侧 SharedDrawable 残缺，lwjglx/GLFW 桥补齐共享上下文是治本面，但啃基座 native 层，带件方案先吃。
- **全能×特化隔离纪律（2026-12-26，用户悬案「全能是否是特化障碍」收口）**：**不做能力隔离，通道隔离基座已天然完成**——`GameInstaller.getTaskPhase` L257 `isLegacy` 入口分岔独立 legacy 任务链（值源=烘焙表，LegacyInstall.composeVersionJson），现代走官方 manifest，两侧仅汇合于底层下载管线（=基座继承的设计意图非污染）；远古 tab 独立 UI 面。Attic 的「1.6+ 不做」是从零数据驱动的**零成本自然结果**，移植到基座模型需写减法代码（拦 manifest/UI 过滤）——减法本身违反「现代面不额外施工」，且减法全落 §11 热区把同步冲突面永久化。**唯一真隔离点是前向**（硬点① lwjgl 剥离：防现代库坐标渗入老 json）；反向不存在（classpath 按版本 json 自组 + 渲染器/键位/汉化全版本门控）。特化判据=「只为 ≤1.5.2 施工」非「跑不了 1.6+」；特化感如需强化走呈现层（默认 tab/排序/发版叙事），能力层不动。**存储层复核（同轮用户实机翻案+代码重钉，初版「四池随实例」判错已废）**：真实模型=**池恒共享 + gameDir opt-in 隔离**——libraries/assets 全取 `version.getGameHome()`（Version.kt L111=根目录字段，LaunchArgs L258/L265/L335/L369-371、BaseMinecraftDownloader L48/L50 同口径），**版本隔离开关（版本级 isolationType 三态←全局 AllSettings.versionIsolation L131）不碰这两池**；隔离只切 `getGameDir()`（L201-206：isolated→versions/<id>/，否则根/customPath）=saves/logs/**resources/（legacyfix 物化落点）**。互证回收：PoC「b1.7.3 顺带下齐 pre-1.6 资产、classic 复用」正是池共享产物（初版误读为实例隔离）。修正推论：①池共享无害且是上游有意去重（GAV/index id/hash 键，新老键空间不相交；同坐标不同内容防线=SHA-1）；②真坑在**非隔离模式多 pre-1.6 版本共享 root/resources/**（键路径同、内容随日期索引链异，跨版本覆盖/残留）→ **施工纪律：老版本侧安装默认开版本隔离**（resources/ 物化随版本，即实机的「手动开启资产隔离」），legacy 安装分支 createIsolation 生效性待施工钉死；③硬点①理由微调=渗漏件会进共享池成磁盘死重，但运行期污染仍由 json classpath 决定，剥离工序留合成期不变；④「独立实例」建议撤回（隔离旋钮本就版本级）；DIR_COMPONENTS 装级共享面结论不变。
- **ModLoader 线收工登记（2026-12-26 用户令）**：仿真线讨论闭环，产出**分仓设计方案** `research/modloader-sim-repo-design.md`（定位/仓库边界/三件一 jar 变体容器/五元锚表纪律/主仓挂载面/构建 CI/Phase -1~3+退出机制/待拍板三项）——状态=原则定稿、建仓待前置门；**仓名同日拍板=`Seashore-Risugami-Modloader`，GAV 对齐=`com.seashore:risugami-modloader`**（署名即出处与 §12 Risugami 消歧条同构；早前条目中 `modloader-sim` 字样为历史措辞，修正史留账——交付形态/单坐标无 era 后缀等结论不变）；**版本射程同日定案=`a1.1.2_01→1.5.2`**（与带内有效段重合，alpha 扩段问题消解、占比数据降为排期权重；段内作者未覆盖构建可补洞=净增量，覆盖矩阵源 `mcarchive.net/mods/modloader` 进取证工单；正式版在册承诺、快照不保证=无锚不入表的必然推论）。**设计案收口（同轮用户令）**：终稿含 mod 挂载分工（参数传根/目录传真相/readFromClassPath 不接）、时代双刻度（锚表按 build×库面按 API 世代，工单升六件 zip 全列矩阵居首）、指纹识别五步流水线、许可证建议态 Apache-2.0、tinydiff 修正（CI 已物化直取 maven，无自研走链）——开放项仅剩许可证终裁一句+Top-N 清单口径（建议并工单）。同轮拉 **`reference/ornithe-loader`**（OrnitheMC 官方源，HEAD `b5c776e` 2022-11-07 v0.1.2，ASM 9.3/Mixin 0.8.5，gitignore 覆盖）备 §12 施工面①④ 参照；**`reference/Feather`** 同轮入库（HEAD `249d8c4` 2026-12-23 活跃，**CC0**——映射 license 尽调科目即查即关；存储=tinydiff 对链但 CI 已物化发布（maven 全量 tiny 直取，无自研走链——同轮修正入设计案 §5；tinydiff 净价值=重建权 fallback 非依赖）。
- **施工面（挂账待令）**：① 端点与 profile 格式核对（meta API 形状 vs maven 直取 loader json，installer fork 的 server 端点顺路查）；② `OrnitheVersions : FabricLikeVersions` + 枚举 + UI 接线（抄改级）——含 **`img_loader_ornithe` 图标资产**（两消费点：DownloadGameModLoaderLists 安装列表项 iconPainter + VersionsManageElements.getLoaderIconRes 探测徽章，缺映射吃 defaultIcon；素材=ornithemc.net 站内徽记/GitHub OrnitheMC org 头像，指认性使用照 ZL2 Fabric/Quilt 先例，入 THIRD_PARTY_NOTICES 致谢）；③ lwjgl 剥离规则进安装器；④ 共存取证轮（b1.7.3×Ornithe×legacyfix 真机全链）；⑤ 版本 id 对账表；⑥ mod 伴随矩阵（StationAPI⇒NoReloadScreen 数据表化，手机侧必带件语义）。

### 11.2 rebase 执行销账（2026-12-26，2.8.2→2.9.3 合流完成）

- **完成形态**：分支 `rebase-2.9.3`，merge commit 终态 `1b145599a`（amend 链 7c80e1e6d→28527f344→b99bc0fad→1b145599a，后三笔为装机复验轮修复并入），parents=[`2.9.3` tag, `e87550c58`]，S 含 main 祖先 → 回 main 可 ff。三道闸=构建/装机冒烟/回归，全过前不 push（origin 与 up 都不推）。
- **热区重落实录**：冲突 14 件全解 + 2 件 8 字符标记暗雷（VulkanCheckRequest/TerracottaPrefs 从 2.9.3 tag 重刷）；GameScreen ★Bug2 改用 GameDisplayLayoutState API；AllSettings→ControlSettings/LauncherSettings 拆分适配；renderAWTScreenFrame 新签名；VulkanCapabilities+customDriver 并入。命名归一：白名单刷 29 文件（zalithlauncher/guide/inputmap/layer_controller/petlib 点/斜/下划线三形）+ note_weaver×9/MainVersionGuide/androidTest×3 git mv 迁 seashore 路径；外部面保留 `com.movtery.noteweaver`（库）与 `com.movtery.buildkeys`（插件 ID）；修早前轮泛 sed 误伤（NoteWeaverViewModel+两 test 回刷 movtery）。lwjgl merged jar×2 gradle 再生零 movtery 残留。keystore 坑一笔：上游追踪 zalith_launcher{,_debug}.jks、我方树删之、构建靠盘上未跟踪副本，merge 抹副本致 validateSigningDebug 炸——已从 2.9.3 tag 恢复盘上件；**未来再 merge 上游会重演，先 `git rm --cached` 或 merge 后立即恢复**。
- **★销账·更新 feed 回指（用户报「检查更新把上游 2.9.3 算新版本」）**：根因=merge 时 UrlManager.kt 整体取上游版——2.9.3 把更新通道改为 Zalith-Info 三源（GitHub contents + gitee + miawa，大陆网络镜像优先），批 B 品牌 URL 全被盖回。修复：三通道 + URL_PROJECT/URL_COMMUNITY 改指 Seashore 自有面（**注意新代码路径参数自带 `v2/` 前缀，URL_PROJECT_INFO 不再挂 `/v2` 尾段，与批 B 旧值形状不同**）；顺带修 Internal.kt `launcherName()` 上游字节数组暗雷（"Zalith Launcher"→"Seashore Launcher"，赞助弹窗/关于页显示名）与 gitee 通道 `seashore/Zalith-Info` 半吊子 sed 残留。验证=curl 三通道全 404（Seashore-Info 通道批 G 建立前 404 静默=良性既定口径）+ dex 无 Zalith-Info 残留 + 用户手动检查更新复验通过。**教训入纪律：merge 上游后必须 diff 品牌 URL 面（UrlManager/Internal 两文件为固定复查点）**。
- **★销账·装机版徽标压平（用户报「已安装的 alpha 及以下全是地狱岩」）**：根因=LegacyInstall 合成 json `type` 旧口径把 beta 以下全压 `old_alpha`，装机列表图标由 json type 驱动（`getGameVersionIconRes` 的 Classic/Indev/Infdev 五分支在装机侧永不可达）；下载页徽标走烘焙表 `typeFor` 另一条链所以无恙。修复三处=LegacyArchive 新增 `manifestTypeFor()`（与 typeFor 同源，era 细分 `pre_classic/classic/indev/infdev/rc/snapshot/old_alpha/old_beta`）+ checkVersionType 扩认五新值（官方 manifest 无此值，不污染下载面）+ LegacyInstall 改调。存量迁移：设备 25 已装版就地改 json（classic 7/indev 8/infdev 5，alpha 4+beta 1 本就该保留），烘焙表外=0、合成 json 无其它 type 字段误伤已验。用户复验通过。**未来新装即正确；教训=装机面与下载面双链数据源，凡徽标/筛选语义改动须两链同审**。
- **装机冒烟收口（2026-12-26 晚，用户手动+adb 取证）**：冷启存活/更新检查复验/装机徽标分代 全过；**GL4ES 腿=inf-20100618 单点 PASS**（用户拍板 0618 即够：世界 59fps 全正常，maps 实证 libss_gl4es.so+Internal-8 libjvm，同场并掉 r-5 JRE-8 档回归）；**classic 腿=c0.0.13a_03 PASS**（14a_08 已不在装机列表，用户以 13a_03 等效替代——同为 AppletLauncher 形态，全屏 249fps，§8.13 DeAWT 条件挂载+视口播种链 rebase 后完好，无 FATAL）；**现代正式版 SDL/GLFW 腿=用户拍板免验**（纯上游通道零自家 delta，挂账：本仓首触现代版启动时顺带看一眼 cursor 钩子）。三道闸全过。
- **遗留**：① PanVK/Vulkan 新设置面与 SSGL4ESRenderer 插件位共存验证；② 现代版首启顺带验 SDL/GLFW 通道（见上）；③ 回 main（ff）+ push 待用户点头。

## 13. 批 R：Robolectric 逻辑冒烟基建（2026-12-29，用户拍板「先部署，随后写 test 包」）

- **★应用面裁定（用户确认口径）**：只测逻辑层（合成期 json、proxyArgs、布局资产、补发语义）；**Compose UI 测不了**（Robolectric 官方不支持 Compose；观感回归可另立 Roborazzi/Paparazzi 案，Compose 行为=instrumentation `androidx.compose.ui.test.junit4` 已在册）；**native 面 JVM 不可行**——MMKV 安卓 `.so` 装不进 Windows JVM，设置持久化 round-trip 判归真机/instrumentation；dlopen libjvm/渲染/输入桥同口径。APK 零影响（testImplementation 不入包）。
- **部署三件**：`gradle/libs.versions.toml` robolectric 4.15.1；`build.gradle.kts` `testImplementation(libs.robolectric)`；★资源可见性=`tasks.withType<Test> { doFirst { classpath += files("src/main") } }`——Android 运行期由 AssetManager 把 `/assets/**` 映射进 `Class.getResourceAsStream`，JVM 无此映射；**配置期直接 `classpath +=` 被 AGP 覆写不生效（实测），doFirst 执行期追加才达 Robolectric 沙箱类加载器**；sourceSets 路线否决（src/main 424MB，assets 独占 178MB，拷贝不可接受）。测试基座纪律：`@Config(application = Application::class)` 绕开 ZLApplication 重初始化；裸 Application 的 `applicationInfo.nativeLibraryDir=null` 会炸 `PathManager.refreshPaths`（非空赋值），@Before 先钉假目录。
- **试点 `LegacyInstallTest`（9 用例，批 F 件 2 回归锁）**：host-only 补端口 11702（pc-132011）/显式端口保留不覆写（b1.7.3=11705）/无 proxyArgs 回落默认两件套（1.4.6 系）/nonProxyHosts 恒且仅一条/代理参数独立数组元素形状钉/DeAWT 条件挂载双向（Applet 禁挂+主类挂）/mergeSort b16 断代双向/占位符 20 枚剥净+`_comment` 剥净/`arguments.game` 恒空数组（LaunchArgs NPE 规避钉）。数据源=真实烘焙表 classpath 资源，不触网。
- **★试点首杀（真雷定罪，实测）**：工作树 `core.autocrlf=true` 落盘 CRLF，而 `_comment` 剥行正则尾锚 `,\n` 不匹配 `\r\n` → 剥行失效 → 注释内 `__PROXY__` 字面量被替换为带引号 jvm 片段 → **JSON 击穿**（Gson `Unterminated object path $._comment`）。批 F 前注释无占位符字面量故未爆；批 F 件 2 把 `__PROXY__` 写进注释+APK 从 CRLF 工作树打包=**真机验收轮必炸的潜伏雷**，本轮被逻辑冒烟直接命中。修复=`,\r?\n`（LegacyInstall 剥行正则，★注留码内）。教训入纪律：**注释含占位符字面量时剥行正则的行尾形状是承重结构，CRLF 双形态必须兼容**。
- **扩面 `BundledControlLayoutTest`（4 用例，批 I 收口资产回归锁）**：classic_13a_layout.json 过生产加载链（`loadLayoutFromString` 版本门+schema）+批 I 键位锚集合齐全（Esc/R/Enter/G/1/2/3/4/6/×/○/■+摇杆层）/default_layout 版本门仍过/`copyAssetFile` overwrite=false 用户编辑不被补发覆盖（ControlManager.unpackBundledControls 契约面）+overwrite=true 对照钉/controlLayout 设置项注册面（不触 MMKV 读写）。
- **跑测配方（本机）**：`ANDROID_NDK_HOME=D:/Android/Sdk/ndk/27.2.12479018` + `-x :PetLib:cargoBuild`（单测不消费 PetLib Rust 产物）；首跑拉 android-all jar（~百 MB，缓存后免）。
- **★既有红账核实（stash 复验=非本批引入）**：~~处置待用户裁~~→**同轮（2026-12-30）用户拍板三件全修，已收口，全量 `testDebugUnitTest` 绿门达成**：
  - ①`VersionCompareTest`：定性=**上游测试自身写错**（与上游逐字同构实锤，非我方 rebase 引入）。两对断言在任何全序下自相矛盾（L36/L49 系）；HMCL 语义=未知版本（Special.isUnknown）恒大于一切已知版本、同版本号全部快照低于 GA。**深挖第二层**：上游测试数据 `25.4` 系根本非合法年式版本（`MINIMUM_YEAR_MAJOR_VERSION=26`，GameVersionNumber L360-361 拒收→落 Special 字符串序），`testNewVsLegacy` 的 `25.4-snapshot-1 > 23w40a` 是「未知>一切」侥幸过门——三处一并改真实形状（26.4 系）+★注记；生产零改动。**红集漂移根因顺带定罪**：`Versions.<clinit>` 读 `/assets/game/versions.txt` 序表，JVM 类路径原本无映射→静态初始化 NPE 使全类红状随执行序漂 2↔4 案；批 R doFirst classpath 追加顺带喂表收敛=**该追加现为测试类承重墙**，已加 `testVersionsTableResourceVisible` 资源钉显式化。
  - ②`FileTest.testCalculateFileSha1`/`MurmurHash2IncrementalTest.testTwoWay`：上游作者私机路径地雷（硬编码 `F:\Download\geckolib-*.jar`）→fixture 化（空文件已知向量 `da39a3…`+大块随机内容对 JDK MessageDigest 互证；murmur 双向法自生成含剔除字节跨块界数据），彻底断外部依赖。
  - ③`EventWaitNativeTest`：环境探测假阳性——assume 只探「有编译器」，本机 mingw64 gcc 在但缺 GLFW 源码树头文件→编译炸。修法=非 Linux 编译失败降级 assume 跳过，Linux CI 硬失败纪律原样保留。
- **挂账**：观感回归（Roborazzi/Paparazzi）与设置持久化/Compose 行为轮各标独立案，未拍不施工；多人能力探测门（§10 追加裁定）施工时烘焙表 `multiplayer` 位的烘焙期物化逻辑可同型入本测试链。

## 14. Bug12：早期 alpha「找不到主类 Minecraft」——a1.0.6 断代定罪与烘焙表改判（2026-12-31，用户活体报障）

- **现象**：装机 a1.0.1_01 启动失败=找不到主类 Minecraft。疑点=合成 json 主类错（用户预期 MinecraftApplet 路）。
- **★取证链（verification-analysis 树 grep `static void main`，文件锚）**：`src-minecraft-alpha-v1.0.1_01` 与 `src-minecraft-alpha-v1.0.5` 的 Minecraft.java **无 main**；`src-minecraft-alpha-v1.0.6_01/net/minecraft/client/Minecraft.java` **有 main**（a1.1.0/a1.1.1/a1.1.2/a1.2.6 同有）→ **断代=a1.0.6 引入 `Minecraft.main()`**。a1.0.1_01 树在场 `net/minecraft/client/MinecraftApplet.java`（Applet 路可行）。
- **数据面定罪**：BC `.info` 对 a1.0.x 照抄 `launch-method:indev`（curl 实测 a1.0.1_01/a1.0.3/a1.0.5_01/a1.2.6 皆然）→ bake 表导 `net.minecraft.client.Minecraft` 直启。BC 桌面 v1 靠 `Wrapper.loadClass` 兜底探测救回（Attic wrapperDetector.ts L45 注释「v1 同构语义」自证），**我方显式合成 json 无兜底=必炸**。bake.js 原注释「alpha 信任 Minecraft.main（挂账复核）」的挂账假设本轮被活体证伪。
- **修法（数据化，零安装期探测）**：a1.0.6 前 alpha=7 条（a1.0.1_01/a1.0.2_01/a1.0.2_02/a1.0.3/a1.0.4/a1.0.5-2149/a1.0.5_01）mainClass→`uk.betacraft.legacyfix.applet.AppletLauncher`，appletClass 不注（候选表首项 `net.minecraft.client.MinecraftApplet`，AppletLauncher.java L13；GameClasses.findMinecraftAppletClass 以 fields>0 过滤空壳 L35；经 legacyfix 名映射命中混淆 jar）。纯混淆 jar（a.class 系）按名 zip 探测不可行→用版本界数据规则（bake.js §4.5 节+树锚注记），烘焙表直改 7 条同步落库。LegacyInstall 侧 DeAWT 条件挂载自动翻正（AppletLauncher 前缀→不注 deawt.disable）。
- **回归锁（批 R 链）**：LegacyInstallTest +2 案（a1.0.1_01=容器形态+无 --appletClass；a1.2.6=直启+deawt.disable 在场），11/11 绿。
- **待活体**：a1.0.1_01 真机装机复测（改判后首装或删 json 重装）；a1.0.6 本体树不在场（06_01 有 main 推定同族，标待验）。Attic 同数据同缺陷（其 probe 对混淆 jar 回 null 维持直启）——可提 issue 候选，随对外节奏。
