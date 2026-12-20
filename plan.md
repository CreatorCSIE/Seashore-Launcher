# Seashore-Launcher 施工计划（ZL2 rebase 线）

> 决策权威 = [research/zl2-rebase-delta.md](research/zl2-rebase-delta.md)（差集盘点 §1–§5、拍板 §6、PoC §7、启动链设计 §8.1–§8.9）。
> QCL 基座时代的计划全文归档于 `qcl-base` 分支的本文件；渲染/启动链调研结论仍在引用 [research/qcl-android-shell.md](research/qcl-android-shell.md)。

## 历史线速览（QCL 基座时代，2026-10-31 ~ 2026-12-19）

- **Phase 0 调研**：QCL 画像、渲染三案定罪（C3F 色块 typo / 阴影三角数据面 / listdraw sizeof）、legacyfix×Android 存活面、launchwrapper 陷阱（纪要 §1–§16、§31–§36）。
- **Phase 1 脚手架**：QCL 1.5.9 落库 + 品牌剥离（`com.seashore.launcher`）+ x86_64 AVD 构建链 + 修复件挂载三版本设备验收 + 全新 clone 一条命令复验（2026-11-03 收口）。
- **Phase 1.5 换肤线**：FCL 1.3.4.4 组件层批 1–3 + QCL 主题链退役（批 4）+ MD3 换肤批 5a–5c；5d 冻结。
- **路线终裁（2026-12-19，案卷 §6）**：换肤 5 万行买「像 ZL2」，rebase 一次 PoC 直接「是 ZL2」——转线。QCL 工程主体出清（307ef8f，全史留 `qcl-base`），ZL2 2.8.2 种子迁入仓根（edfbb30）。

**跨线存活资产**（rebase 后仍在用）：libss_gl4es.so（Seashore-Renderer fork 产物）、SSGL4ESRenderer 注册件、渲染三案根因结论、legacyfix-attic 补丁矩阵、MS 登录 client-id 备案、Indev_saveload_fix 三件留底。

## Phase 1.5 · rebase 建仓（当前段）

### 已完成

| # | 事项 | 凭据 |
|---|---|---|
| 1 | 差集盘点 + 路线拍板（乙-PoC → 转线） | 案卷 §1–§6 |
| 2 | 工具链门：AGP 9.3 / Kotlin 2.4 / NDK 25.2.9519653 / cargo-ndk 4.1.2 + 4 Rust target，本机出包通过 | 案卷 §7.2 |
| 3 | 老版本通道 PoC：b1.7.3 原生装机启动全通（零移植代码）；c0.0.14a_08 合成 json 直启；ss_gl4es 渲染器插件位 60 行落地 | 案卷 §7.3/§7.4 |
| 4 | 启动链设计拍板：实例/版本面对齐 ZL2 · 纯 legacyfix agent 链弃 launchwrapper · DeAWT 默认关 · 烘焙表+version_list 热更 · ZL2 token 接线 · Releases 端点 · MousePatch 门控 · FileDialog 替游戏作答 · 汉化进 libraries | 案卷 §8.1–§8.9 |
| 5 | ZL2 2.8.2 种子迁入仓根（1740 文件；PoC 四件随迁；上游 debug keystore 挡外；.gitignore 并规则） | `edfbb30` |
| 6 | 命名终裁：cacio 补丁定名 **Indev_saveload_fix**（目录/产物同名，类 FQCN 保留） | `006a907` |
| 7 | README / plan.md / THIRD_PARTY_NOTICES 三件套重写转 ZL2 线 | 本 commit |

### 施工序（后续批次，开工各待用户令）

**批 A · 构建复验 ✅（2026-12-19 已过）**：main 仓根 `assembleDebug` BUILD SUCCESSFUL（增量 2m16s；首轮守护进程中途死机重跑即过）→ `ZalithLauncher-Debug-2.8.2.apk` 426MB（与 PoC 轮等体积），包名 `com.movtery.zalithlauncher.v2.debug`、四 ABI 齐，包内 `libss_gl4es.so`（arm64 6.52MB/x86_64 6.97MB）+ caciocavallo 全套实证。AVD 冒烟五项全过：装机 Success → 启动判活（MainActivity 置顶、crash 缓冲净）→ 首页完整（警告卡/离线账号/`c0.0.14a_08` 版本卡）→ 下载页**远古版 tab 可点可用**（筛出 1.0.0-rc 系；判读：tab 为多选筛选 chip，需取消正式版勾选才见远古列表）→ 版本配置页「当前选择项：**Seashore Renderer**」+SFPEW 开关在位。装机教训一笔：426MB 大包 install 与 gradle 构建并发抢 CPU 曾致 qemu freeze（重启即愈），**装机与构建串行跑**。

**批 B · 品牌剥离 ✅（2026-12-19 用户拍板「全量迁 com.seashore.*」，本轮施工）**映射表：

| 面 | 从 → 到 |
|---|---|
| 主包/namespace | `com.movtery.zalithlauncher` → `com.seashore.launcher`（含 LWJGL/patches 两件） |
| 子模块包 | `com.movtery.{cardgrid,colorpicker,guide,inputmap,layer_controller,petlib}` → `com.seashore.{…}` |
| applicationId | `com.movtery.zalithlauncher.v2(.debug)` → `com.seashore.launcher(.debug)`（`.v2` 后缀摘除，debug 保 `.debug`） |
| gradle 品牌面 | `launcher_name=SeashoreLauncher` / `launcher_app_name=Seashore Launcher` / `short=Seashore` / `url_home=CreatorCSIE/Seashore-Launcher` / `oauth_client_id=77b8ff69-…`（备案案启用）/ 版本线 `0.1.0`/`1` |
| UrlManager | 项目/社区/更新 feed → Seashore 仓（**更新 feed 暂 404 良性**，Seashore-Info 通道随发版轮建，★注）；weblate/native 插件 releases=上游生态面保留（★注） |
| JNI | `Java_com_movtery_*` 符号 + RegisterNatives 类名串 + PetLib/rust/jni.rs 同步替换 |
| **保留面** | Terracotta=`net.burningtnt.terracotta`（vendored 上游）；关于页 MovTery 署名 + 版权头（GPL 致谢不可剥）；模块目录名 `ZalithLauncher/`、类名 `ZalithLauncher.kt`、`AppTheme.ZalithLauncher`=内部标识（同 qcl.cfg 纪律，减 diff 噪音）；mipmap 图标（自建归批 G）；`default_*_password`（签名件已挡仓外，发版轮换） |

施工法：目录 `git mv` + 六模式精确替换（`com.movtery.zalithlauncher`/`com/movtery/zalithlauncher`/`com_movtery_zalithlauncher` 特例先行，`com.movtery.`/`com/movtery/`/`com_movtery_` 通例殿后；已排 `github.com/movtery` 误伤面=零）。验收=assembleDebug + 新包名首装冒烟（首页标题/警告卡出 Seashore Launcher、设置渲染器条目在位）。

**施工结果（2026-12-19）**：1016 源文件+测试源集三处（test/java、test/resources、CardGrid/Guide test）全迁；`SeashoreLauncher-Debug-0.1.0.apk` 出包（全量 10m50s），badging 验 `package=com.seashore.launcher.debug / versionName=0.1.0-debug / label=Seashore Launcher`。AVD 冒烟全过：装机→启动零崩→引导页全品牌（含《Seashore Launcher 用户/隐私协议》标题）→组件解包安装（caciocavallo 通道活）→设置-渲染设置「当前选择项：**Seashore Renderer**」。施工中另修四处：① **foojay-resolver 0.8.0→1.0.0**（上游钉版引用 Gradle 9.5 已移除的 `JvmVendorSpec.IBM_SEMERU`，toolchain 供给一触即炸——潜伏雷，批 A 未触发因走本地 JDK）；② **legal 资产改宗**：`assets/legal/` 四份 md+data.json 的 ZalithLauncher2/ZalithTeam/作者邮箱 → Seashore Launcher/CreatorCSIE/GitHub issues（法律文档主体声明不能替别人署名；**发版前需人工终审**，挂批 G）；③ **LWJGL merged jar 重打**（`:LWJGL:lwjgl-3.3.3/3.4.1:jar` 回写 assets，GLFW 类引用刷为 com/seashore，否则运行时 cursor 钩子断链）；④ 外部 jitpack 插件 ID `com.movtery.buildkeys` 回滚（非本仓包面）。残留 movtery=致谢面（关于页作者卡/头像/爱发电/上游赞助 feed），按拍板保留。

**批 C · 老版本安装通道（一期主线）✅（2026-12-20 三点验收全绿）**：LegacyArchiveInstallTask 的 Kotlin 化——核心 = 烘焙表（legacy_version_archive 清单内置，version_list 热更）+ 合成 json 模板（纯 legacyfix 变体：mainClass=AppletLauncher/Minecraft、库池去 launchwrapper 加 legacyfix 库条目、`--appletClass` 合成期一次性判定）+ Betacraft jar 拉取进 ZL2 安装面（`versions/<id>/{json,jar}` + VersionsManager 扫描 + pre-1.6 资产原生复用）。JVM 参数面按案卷 §8.4 清单挂 VersionConfig。**下载 UI 随批调整（案卷 §8.10 已钉板）**：远古 chip 内 era 徽标（Type 枚举扩 PreClassic/Classic/Indev/Infdev/RC）、RC/变体一期全进、默认筛选态维持上游、old 段 BC 清单遮蔽 manifest（45 同 id+14 别名吸收+2 真单边剔除）、1.0+ 官方优先双向让位、`onVersionSelect` 按来源分流安装任务、热更直拉 betacraft.uk。验收 = 0.0.14a_08 / in-20100223 / b1.7.3 三点装机直启、渲染正确（**b1.7.3 验合成遮蔽链**，非 PoC 官方 launchwrapper 路径）。

**施工结果（2026-12-20）**：五件套全落——① `tools/legacy_bake/bake.js`（287 条，遮蔽 45/别名 14/探测归位，cache 不进 git）；② 数据层 `LegacyArchive.kt`+Type 扩五枚举+isLegacy+别名搜索+双向让位+version_list 热更；③ UI era 徽标五分支（en/zh-rCN/zh-rTW）+ModifyVersion 挡 legacy+Addons 屏分流；④ 安装通道 `legacy_launch_template.json`+`LegacyInstall.kt`+GameInstaller 分派+Downloader/LaunchArgs 小改（jvm 补 `${game_directory}/${assets_root}` 两键）；⑤ 装机三点验收全绿（c0.0.14a_08 全屏 classic 世界、in-20100223 indev 主菜单、b1.7.3 合成遮蔽链 BTAF 主菜单）。装机实证三修正钉板案卷 §8.12：DeAWT 条件挂载（AppletLauncher 形态禁挂 disable，classic 分辨率悬案随之闭）、资产面交 legacyfix 原生（模板去资产字段）、`-Dlf.proxy.levelServer=local` 关卡首次询问（黑屏真凶=JOptionPane 到不了屏）。**批 C 挂账**：~~GitHub Release `26.12-attic.11` 发布~~ **已发版销账（2026-12-20）**——烘焙表常量已改钉 release 附件实测值（sha1 `6b5ee12d…`/1121676B，≠本地构建件），真实下载链端到端验收过（清场装机→GitHub 拉取→sha1 校验→c0.0.14a_08 全屏渲染）；legacyfix-attic 仓 IconNoopPatch 修复已 commit（`0ca46e6`，桌面影响面论证=零）；indev 深层触控映射、键盘通道判读；**设置页轮补 levelServer 设置项**（用户拍板：默认 local 不动，设置项仅作在线存档出口——弹窗在 Android 不可见，小白无从应答，黑屏即死局）。

**批 D · Indev_saveload_fix 构建**：以 v145 简版为底去 QCL 耦合 → 编译补丁 jar → 入 `assets/components/caciocavallo/` 搭 `-Xbootclasspath/p` 通道（jar 排序决定类解析优先级，施工期验）。验收 = in-20100223 存读档替游戏作答生效。

**批 E · LegacyMCLocalization 通道**：库坐标进合成 json `libraries`（url=GitHub Releases、sha1/size 随烘焙表）+ 第二条 `-javaagent`；烘焙表不加 localization 字段（门控在 agent 自身）。

**批 F · §8.4 残留探针工单**：早期 indev 无 main 的 jar 探测（probeIndevEntry 等价物，放合成期）· classic 多人 proxy-args（betacraft.uk:11702）Android 网络面 · ZL2 下载器对本地库 url/文件协议兼容性。

**批 G · 悬案收口**：公告/合规提示取舍（rebase 定案轮已议面，终拍随批 B）· 信箱存读档桥必要性复核（ZL2 无对应，Indev_saveload_fix 已覆盖 indev 存读档主诉求）· arm64 真机性能 sanity · release 签名 keystore 自建（上游 .jks 已挡外）。

## 挂账（继承自 QCL 时代，仍有效）

- **账号线·MS 登录 client-id**：`77b8ff69-e48f-4a72-ae7d-f6fb8490b477`（Seashore 自建 Azure 应用注册，公共客户端流，不配 secret）。**批 B 已启用并验证**：gradle 品牌中枢内置 → 生成物 BuildKeys 解码实证=备案 id；MicrosoftAuthenticator 三处消费单点收敛无硬编码漏网；流形态 device_code+/consumers 与注册吻合。**AVD 实号登录已过（2026-12-19，用户截图）**：微软账号入列+皮肤渲染正常——device-code 全链（AAD 设备码→Xbox→MC 档案）用 Seashore AppID 闭环。
- **键盘输入通道**：缺口在派发链非 lwjglx 兼容层（QCL 时代 lwjglx diff 实锤）；ZL2 侧 InputMap 体系是否已解，批 C 装机验证时顺带判读。
- **渲染器 Fork 线**：独立仓 `CreatorCSIE/Seashore-Renderer`（工单以其 plan.md 为准）；主仓接口面 = jniLibs 内置 + 插件位注册（已随种子落地）。
- **legacyfix-attic 发版轮**：**★发 `26.12-attic.11` Release（含 IconNoopPatch setBody 修复，批 C 烘焙表已钉该版 url/sha1，未发版装机链 404）**、测试脚手架出清、s3 文件级 handler、a1.1.1 版本门、`lf.qcl` 预设退役；`lf.gl4esquad` 内化（§35 阴影三角，Android 专属）。

## 纪律（全线有效）

1. 案卷先行：设计悬案钉板进 zl2-rebase-delta.md 再施工；代码大动作前对账，不擅自扩面。
2. ★注释标一切偏离上游/钉版的改动（cherry-pick 零冲突面 + 审计可读性）。
3. commit 前缀 `type(phase1.5):`；committer=Trae AI。
4. `reference/` 上游源码永久不入库（戒律 #3）；品牌资产自建，GPL 允许代码继承不自动允许商标。
5. 上游同步纪律：ZL2 主线活跃，自家件尽量增量落位（新文件/注册点单行），为未来 rebase 上游留低冲突面。
