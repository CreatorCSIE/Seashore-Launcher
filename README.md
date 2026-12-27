# Seashore Launcher - 远古 Minecraft Android 启动器 (Legacy Minecraft Android Launcher)

`Seashore Launcher` 是一个**面向 Minecraft 早期历史版本（Pre-Classic、Classic、Indev、Infdev、Alpha、Beta 直至 b1.8 / 1.5.2）的 Android 特化启动器**——在手机上跑官方启动器早已不再提供、桌面端由姊妹项目 Attic 覆盖的那段历史。

**基座 = [Zalith Launcher 2 (ZL2)](https://github.com/ZalithLauncher/ZalithLauncher2)**（GPL-3.0，原生 Compose Material 3；种子 2.8.2 入仓，2026-12-26 已 rebase 同步至 **2.9.3**），以 **rebase 方式**继承其全部现代能力（下载/账户/整合包/控制器/联机/渲染器插件位），在其上补齐 ZL2 缺失的**老版本通道**——这是立项唯一硬骨头，也是路线差集盘点的结论（[research/zl2-rebase-delta.md](./research/zl2-rebase-delta.md)）。

**当前处于 Phase 1.5 施工段（2026-12-27 现况）**：QCL 基座线已归档（`qcl-base` 分支留全史）；ZL2 2.8.2 种子迁入主仓根（commit `edfbb30`）并完成首轮上游同步 **2.8.2 → 2.9.3**（三道闸全过，[案卷 §11.2](./research/zl2-rebase-delta.md)）。批 A–C（构建/品牌剥离/老版本安装通道三点真机全绿）、批 D（indev 存读档双挂点）、批 E（汉化通道接线收口）、批 H（实体键鼠直通）、批 I 初步（pre-0.0.14a 键位布局）已交付，运行时线 Bug11 结案（librt shim 治活 Internal-8 单调时钟）；批 F（残留探针工单）/批 G（悬案收口）在途。

名字取自"海岸"：远古版本是被主流潮水留在滩涂上的贝壳，这个项目负责把它们拾回来——与桌面端"阁楼（Attic）"同一收藏观。

<p align="center"><img src="docs/banner.png" alt="Seashore Launcher banner" width="100%"/></p>

> **免责声明**：本项目是独立开发的第三方开源启动器，并非 Minecraft 官方产品，未获 Microsoft、Mojang Studios 或任何第三方平台的赞助、认可或背书。
> *Independently developed third-party open-source launcher. Not an official Minecraft product; not approved or endorsed by Microsoft or Mojang Studios.*

它的核心理念是**基座继承 + 老版本补全 + 跨仓通道复用**：

```text
基座供给（ZL2，GPL-3.0）                    通道复用（Attic 桌面仓，数据与语义）
├── Compose MD3 UI + 渲染器插件位            ├── Betacraft 端点 / version_list 版本表
├── 捆绑 JRE 移植（8/17/21/25）+ lwjglx      ├── legacyfix-attic 补丁矩阵（纯 -javaagent 链）
├── caciocavallo AWT + 下载器/版本管理器      ├── 活死窗口 / AgentMount 决策纪律
└── 导出/控制器/联机/收藏/皮肤 原生现成        └── 汉化通道（LegacyMCLocalization 姊妹仓）
            ↓                                        ↓
   Seashore 补五件事：老版本安装通道 · Indev_saveload_fix · 渲染修复（Seashore-Renderer fork）
                        · 远古键位布局（verification-analysis 取证） · 运行时修补（librt/l10n 注入）
```

> **戒律**：与 ZL2 的关系 = **rebase 继承 + 上游可同步**（ZL2 活跃且老版本通道恰是其定位外，补全件提上游可谈）；与 QCL 线的关系已成历史（归档 `qcl-base`）。GPL 血脉允许代码继承，**不自动允许商标**：名字与图标等品牌资产自建。

完整决策案卷见 [research/zl2-rebase-delta.md](./research/zl2-rebase-delta.md)（差集盘点 / PoC 记录 / §8 启动链设计拍板全账），QCL 时代纪要归档于 [research/qcl-android-shell.md](./research/qcl-android-shell.md)，分阶段计划见 [plan.md](./plan.md)。

---

## 🌟 技术要点

- **老版本通道（本项目核心增量，乙-2 原生重建路线）**：不嫁接 Pojav 模块，走 ZL2 自己的 Launcher.kt 启动管线；合成版本 json（mainClass=AppletLauncher/Minecraft、库池去 launchwrapper、legacyfix jar 走 ZL2 libraries 下载面）+ Betacraft 档案 jar 拉取；数据面采**烘焙表内置 + version_list 热更**（§8.7 终裁）。PoC 已证 ZL2 管线能吃合成版本（`c0.0.14a_08` 直启）。
- **启动链拍板（§8.1/§8.2）**：**抛弃 launchwrapper，纯 legacyfix-attic agent 链**（`-javaagent` 直连，classpath 双上由 ZL2 libraries 面天然替代）；**DeAWT 默认关闭**（手机端无收益实证，且避开 QCL 实测的左下小窗根因）。
- **渲染器线**：Seashore 自家 fork **libss_gl4es.so**（Seashore-Renderer 独立仓，NG-GL4ES/Krypton 血统）走 ZL2 渲染器插件位体系——`SSGL4ESRenderer` 约 60 行落地（比 QCL 侧反编译 switch 补丁干净一个量级），注册置首为默认推荐位。渲染三案根因（C3F 色块 typo / 阴影三角数据面 / listdraw sizeof）QCL 时代已定罪，修复随 fork 走。
- **Indev_saveload_fix（§8.9 定名，批 D 已真机双线验收）**：存读档文件对话框修复件——终态非弹对话框，而是 peer 替换**「替游戏作答」**+ filemanager 挑选面（显式取消尊重，超时才自动作答），走 ZL2 原生 `-Xbootclasspath/p` 通道（`assets/components/caciocavallo/` 搭车，钉首位）。**双挂点**（施工期翻案）：① AWT `CacioFileDialogPeer`（indev/infdev `.mclevel`）② Swing `javax.swing.JFileChooser` 替身（classic c0.30 `.mine`——真 JFileChooser 在 cacio 下 JDialog 画不出=静默卡死）。教训入卷：挂点普查必须逐版本读一手调用树，严禁按 era 类推。
- **实体键鼠直通（批 H，案卷 §9）**：三层契约（入口/模式状态机/注入单点）下的抓取闭环——位移**三级降级链**（相对轴→hover 差分→按住滑动）+ 游戏内菜单「禁用鼠标抓取」逃生门（抓取失效时触摸自救）；键盘通道判读收口（注入路全绿，按住类待外设轮）。
- **按键布局权威模型（批 I 初步，案卷 §10）**：三层权威=per-version 字节码 profile（L1）/options.txt overlay（L2）/运行时 dump（L3）；铁律=布局只存 action ID 永不快照键码。首件交付：**pre-0.0.14a 全带统一布局**（`classic_13a_layout.json`，取证锚定 minecraft-verification-analysis 反混淆树——左放右破按版语义、数字簇 1/2/3/4/6 分界钉、ESC 按带分级 pc- 退游/13a 起暂停菜单；位置骨架参照 FCL/ZL2）；bandTags 定性=建议层非权限层（自动预填+徽章，零强制）。
- **运行时修补（Bug11，工单卷）**：① l10n/agent 库 dlopen 依赖序修复（tinyiconv 先行，汉化注入自此真挂上）；② **librt.so 转发 shim** 治活 Internal-8 单调时钟——根因终钉至 jdk8u482-ga Android 移植 `clock_init()` 被假 librt stub 短路（上游补丁 RTLD_DEFAULT 兜底漏挂 dlsym 失败分支），shim 入 jniLibs 借进程库搜索序抢位，僵尸动画开机即冻案就此闭环。
- **汉化通道（§8.9）**：LegacyChinesePack 退役，接替 = 姊妹仓 **LegacyMCLocalization**（独立 agent jar、零写版本 jar）；通道 = 库坐标进合成 json `libraries` + 第二条 `-javaagent`，版本门控在 agent 自身。
- **鼠标/窗口（§8.8）**：MousePatch 按 indev 20100131+ 类形状门控、classic 恒 Unapplicable；≤0.0.13a 故障面被 classic-resize 静态覆盖；探针单点 = `setCursorPosition` 归心有效性。
- **ZL2 原生白捡面**：整合包多平台导出、InputMap/LayerController 控制器体系、多人联机（Terracotta）、下载收藏、皮肤衣柜、materialKolor 种子色链——QCL 换肤线花 5 万行追的形态，基座即答案。

---

## 🧭 开发状态

| 阶段 | 内容 | 状态 |
|---|---|---|
| QCL 基座线（历史） | Phase 0 调研 / Phase 1 脚手架 / Phase 1.5 换肤批 1–5c | 🗄️ 已归档 `qcl-base` 分支（全史 + 可构建状态）；结论沉淀见两份案卷 |
| 差集盘点 + PoC | QCL 换肤 vs rebase ZL2 路线决策；老版本通道嫁接可行性 | ✅ 收口（2026-12-19，案卷 §1–§7）：A 层资产 <250 行平移无风险；b1.7.3 零改动全通；classic 合成 json 直启 |
| 设计拍板 | §8.1–§8.9 启动链/数据面/鼠标/FileDialog/汉化悬案 | ✅ 全部钉板入案卷 |
| **Phase 1.5 · rebase 建仓** | ZL2 2.8.2 种子迁入 main 仓根 | ✅ 已过（`edfbb30`，1740 文件；PoC 四件随迁；上游 debug keystore 挡外） |
| 三件套重写 | README / plan.md / THIRD_PARTY_NOTICES 转 ZL2 线叙述 | ✅ 本 commit |
| 品牌剥离 | `com.movtery` → `com.seashore.*` 全量迁移 | ✅ 已过（2026-12-19）：包名/applicationId/gradle 品牌中枢/legal 资产/JNI 符号全迁，新包 `com.seashore.launcher` 版本线 0.1.0，上游致谢面按 GPL 保留 |
| 构建复验 | main 根直接 assembleDebug（验迁入完整性） | ✅ 已过（2026-12-19）：426MB 出包 + AVD 冒烟五项全过（启动零崩、远古版 tab 可用、版本配置页「当前选择项：Seashore Renderer」实证） |
| 老版本安装通道 | LegacyArchiveInstallTask 的 Kotlin 化（烘焙表 + json 合成 + jar 拉取，数百行级） | ✅ 已过（2026-12-20 批 C：装机三点验收全绿，案卷 §8.12/§8.13） |
| **上游同步 2.8.2 → 2.9.3** | 首轮 rebase 合流（冲突 14 件 + 命名归一 + 品牌面重修） | ✅ 已过（2026-12-26，三道闸全过：构建/装机冒烟 0618+13a_03 两腿/JRE-8 回归，案卷 §11.2） |
| Indev_saveload_fix 构建（批 D） | 双挂点（AWT peer + Swing JFileChooser 替身）+ 信箱协议 + filemanager 挑选面 | ✅ 已过（2026-12-27 真机双线：c0.30/in-20100223 存+读+取消全绿） |
| 汉化通道（批 E） | LMC agent 注入版本 json libraries（免重装自愈）+ 第二条 `-javaagent` | ✅ 接线收口（2026-12-26 真机中文上屏；遗留=GitHub 单源镜像工单） |
| 实体键鼠直通（批 H） | 位移三级降级链 + 禁用抓取逃生门 + 键盘通道判读 | ✅ 收口（2026-12-27，案卷 §9；遗留=蓝牙键盘按住类外设轮） |
| 按键布局初步（批 I） | pre-0.0.14a 全带统一布局（源码树锚定取证 + FCL/ZL2 位置参照） | ✅ 初步收口（2026-12-27，案卷 §10；bandTags 机制、14a+ 变体在途） |
| 运行时修补（Bug11） | l10n dlopen 依赖序 + librt shim 治活 Internal-8 单调时钟 | ✅ 结案（2026-12-27，上游根因钉至 jdk8u482 Android 移植漏分支） |
| §8.4 残留探针工单（批 F） | 早期 indev jar 探测 / classic 多人 proxy-args / 本地库 url 协议兼容 | 📋 一期验证面 |
| 悬案收口（批 G） | era 徽标图标（iso 管线首件已兑现）/ legal 终审 / 设置页轮 / release 签名 keystore | 📋 在途 |

---

## 💻 开发环境要求

- **AGP 9.3 / Kotlin 2.4 工具链**（ZL2 上游钉版）：JDK 17+、Android SDK、**NDK 25.2.9519653**（`ANDROID_NDK_HOME`）、**cargo-ndk 4.1.2** + 4 个 Android Rust target（PetLib 等 Rust 子模块需要）——PoC 轮已实证此组合可出包。
- **主力开发台 = x86_64 AVD**；真机（arm64）= 发版 sanity。
- 网络面：`settings.gradle.kts` 已前置阿里云镜像（★注释标明=本机环境对策，非产品改动）。
- 渲染器 fork 线在独立仓 [CreatorCSIE/Seashore-Renderer](https://github.com/CreatorCSIE/Seashore-Renderer)（NDK 侧工单以该仓 plan.md 为准）。

---

## 🚀 仓库结构

```text
Seashore-Launcher
├── ZalithLauncher/              主应用模块（ZL2 2.8.2 血脉，含 SSGL4ESRenderer + jniLibs/libss_gl4es.so）
├── CardGrid/ ColorPicker/ Guide/ InputMap/ LayerController/ LWJGL/ PetLib/ Terracotta/   ZL2 子模块群
├── gradle/ gradlew* settings.gradle.kts build.gradle.kts          构建链（AGP 9.3 / Kotlin 2.4）
├── native/                      librt_shim.c（Bug11b 运行时时钟修复源，产物入 jniLibs）
├── tools/indev_saveload_fix/    indev 存读档修复件三留底（PatchCacio / CacioFileDialogPeer ×2）
├── plan.md                      施工计划（rebase 账本）
├── research/zl2-rebase-delta.md    路线决策案卷（差集盘点 / PoC / §8 拍板全账——决策权威）
├── research/qcl-android-shell.md   QCL 时代调研纪要（历史归档，渲染根因等结论仍在引用）
├── docs/                        banner 等品牌资产
├── reference/                   上游源码稀疏检出（QCL / ZL2 / FCL / Amethyst / legacyfix / gl4es 等，gitignore 不入库）
└── build/                       取证脚本与构件（gitignore 不入库）
```

构建（PoC 环境前置见上）：

```bash
./gradlew :ZalithLauncher:assembleDebug
```

`reference/` 大仓稀疏检出方式：

```bash
git clone --depth 1 --filter=blob:none --no-checkout <url> reference/<name>
git -C reference/<name> sparse-checkout set --no-cone '<源码目录模式>'
git -C reference/<name> checkout -f
```

---

## 🌐 Localization / 国际化

界面继承 ZL2 中文血脉（简中/繁中/英）。游戏侧远古版本汉化采**姊妹仓 LegacyMCLocalization 通道**（独立 agent、绘制期查表、零写版本 jar），替代已退役的 LegacyChinesePack 方案。

---

## ❓ 常见问题（FAQ）

### Q1：现在能装能用吗？

开发台与真机均可装可跑，一期主线已成片：老版本安装通道三点真机全绿（c0.0.14a_08/in-20100223/b1.7.3）、indev 存读档双线验收、汉化 agent 实挂上屏、pre-0.0.14a 键位布局出货、Internal-8 时钟已治活。仍非正式发布——批 F 探针工单、批 G 悬案（legal 终审/release 签名/设置页轮）收口前不出稳定版。

### Q2：和 Zalith Launcher 2 什么关系？

rebase 继承：ZL2 2.8.2 种子整体入仓根（现已同步至 2.9.3），Seashore 补其定位外的老版本通道 + 自家渲染器 fork + indev 存读档修复。ZL2 上游活跃，同步策略 = 保留上游可 cherry-pick/rebase 的改动纪律（自家件全部 ★注释标偏离）。

### Q3：和 QCL（Quanta-Craft-Launcher）什么关系？

历史基座。2026-10~12 曾以 QCL 1.5.9 为基座做换肤线，差集盘点证明「让 QCL 长得像 ZL2」需 5 万行而 rebase 直接「是 ZL2」，遂转线（案卷 §4/§5/§6）。QCL 全史 + 当时可构建状态归档在 `qcl-base` 分支；渲染三案根因等调研结论仍在案卷引用。

### Q4：和 Attic-Minecraft-Launcher 什么关系？

姊妹仓。跨仓复用 = 数据与通道（Betacraft 端点、版本表、legacyfix 补丁矩阵、AgentMount 决策纪律），**不复用代码和 UI**；两仓共享同一非目标（1.6+ 不做**施工承诺**——Attic 侧是功能排除，Seashore 侧现代版本能力随 ZL2 基座自然存在，见 Q5）。

### Q5：支持 1.6 及以上版本吗？

不做目标谱系承诺。基座 ZL2 本就支持现代版本，但 Seashore 的**特化价值面**收敛 Pre-Classic → b1.8/1.5.2，与桌面端 Attic 同一非目标；现代面随上游自然存在、不额外施工。

### Q6：远古版在手机上色块/天空三角/阴影三角？

两案均已根因定位且可修，**不是天花板**：色块/天空三角 = gl4es 上游一行步长 typo（`GL_C3F_V3F vert=4` 应 3，已修）；阴影三角 = 游戏预三角化零法线重复顶点的数据 bug（映射表 / `-Dlf.gl4esquad` 修复）。详见 [qcl-android-shell.md](./research/qcl-android-shell.md) §31–§35。

---

## 📄 许可证与版权声明 (License & Copyright)

- 本项目仅供 Minecraft 历史版本研究、怀旧与技术交流使用。
- 为了防止代码被恶意倒卖、闭源修改或注入恶意软件，本项目源码采用 **[GNU General Public License v3 (GPL v3) 许可证](LICENSE)** 进行强制开源（继承 ZL2 基座许可）。
  - **Copyright (c) 2026 CreatorCSIE. All rights reserved.**
- **血脉致谢与合规**：基座继承 Zalith Launcher 2（Copyright © 2025-2026 MovTery，GPL-3.0），并规划继承其执行栈上游（Pojav 谱系 / caciocavallo / LWJGL / NG-GL4ES / Terracotta 等，均 GPL 系或兼容许可）；完整义务清单见 [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md)。
- **第三方资产与商标免责声明**：
  - `reference/` 下的上游源码仅作本地研究用途，不随本仓库分发。
  - Minecraft 游戏资产、商标与品牌版权（含 Mojang/Betacraft 构件）归 **Mojang Studios / Microsoft** 及相关权利方所有，本仓库零入库、零分发。
