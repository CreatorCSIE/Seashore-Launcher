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
