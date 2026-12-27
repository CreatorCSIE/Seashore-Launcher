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

**施工结果（2026-12-20）**：五件套全落——① `tools/legacy_bake/bake.js`（287 条，遮蔽 45/别名 14/探测归位，cache 不进 git）；② 数据层 `LegacyArchive.kt`+Type 扩五枚举+isLegacy+别名搜索+双向让位+version_list 热更；③ UI era 徽标五分支（en/zh-rCN/zh-rTW）+ModifyVersion 挡 legacy+Addons 屏分流；④ 安装通道 `legacy_launch_template.json`+`LegacyInstall.kt`+GameInstaller 分派+Downloader/LaunchArgs 小改（jvm 补 `${game_directory}/${assets_root}` 两键）；⑤ 装机三点验收全绿（c0.0.14a_08 全屏 classic 世界、in-20100223 indev 主菜单、b1.7.3 合成遮蔽链 BTAF 主菜单）。装机实证三修正钉板案卷 §8.12：DeAWT 条件挂载（AppletLauncher 形态禁挂 disable）、资产面交 legacyfix 原生（模板去资产字段）、`-Dlf.proxy.levelServer=local` 关卡首次询问（黑屏真凶=JOptionPane 到不了屏）。**classic 分辨率悬案判早复开、已修**（案卷 §8.13：竞态根因=事件先于订阅+请求值覆写权威值；修复 A+B=GLFW stub 注册重放+电平对账，修复 C=lwjglx `Display.java` 最小覆写入仓 `lwjglxPatched` 重打进 jar——lwjglx 自此进补丁面，纪律同 GLFW.java：仓内只放覆写源文件、★注记、上游 fork 链浅克隆留底 reference/ 不入 git）。**批 C 挂账**：~~GitHub Release `26.12-attic.11` 发布~~ **已发版销账（2026-12-20）**——烘焙表常量已改钉 release 附件实测值（sha1 `6b5ee12d…`/1121676B，≠本地构建件），真实下载链端到端验收过（清场装机→GitHub 拉取→sha1 校验→c0.0.14a_08 全屏渲染）；legacyfix-attic 仓 IconNoopPatch 修复已 commit（`0ca46e6`，桌面影响面论证=零）；indev 深层触控映射、键盘通道判读；**设置页轮补 levelServer 设置项**（用户拍板：默认 local 不动，设置项仅作在线存档出口——弹窗在 Android 不可见，小白无从应答，黑屏即死局）。**修复 D/D2 + b1.7.3 两现象定案（案卷 §8.13，2026-12-20 晚）**：D/D2=`Display.create()` 初值按 `glfwstub.windowWidth/Height` 播种 + Applet 形态 `parent.setSize` 补全（双版本 jar 重打装机，b1.7.3 主循环首帧即全屏）；splash 段 854×480 两态=游戏侧 Applet 视口字段初值（原生 main 桌面路径本身即 Frame+Canvas+Display.setParent 架构），~~用户拍板接受现状销案~~ **同晚改判「放弃接受现状」→ ViewportSeedPatch 随 `26.12-attic.13` 发版（.12 曾崩 classic VerifyError，`35308f1` 中段插桩修复；案卷 §8.13 执行记录，烘焙表已改钉，装机三点全绿销案）**；Quit Game 冻结=~~paulscode CommandThread 自旋，疑 AVD 特异~~ **真机复判复现（150+s 定格，免 Root 三件套取证）+ 根因翻案（案卷 §8.13 翻案段）=链回归**：退出语义一直藏在 legacyfix DeAwtPatch（run 后 `System.exit(0)` 三件套），§8.1 拍板挂 `-Dlf.deawt.disable` 时把它连坐关掉（LW/QCL 时代 DeAWT 开着故正常；LW 1.5/1.6、mio.Wrapper 反汇编自证无 exit 尾巴）。**修复路线改判：attic 侧拆独立退出补丁（交接单已拟转用户），看门狗降级兜底缓做，daemon patch 出局（治不了真机睡死形态），QuitGameAddon 不用（applet 链专用）**。**Quit 冻结第三层根因=资产布局错位（26.12-21，用户拍板「启动器层先保」：attic 第二单不发、看门狗暂搁）**：pre-1.6 索引 `map_to_resources:true` 让 ZL2 把老资产写成键路径布局，游戏/legacyfix 只认 `objects/xx/hash`——缺件即自旋源。施工三处（模板加 `__ASSET_*__` 占位资产面字段 / LegacyInstall 以烘焙表 assetIndex 块填值 / loadAssetsDownload 对 map_to_resources 强制 hash 布局，★注记只影响老链），静态验证全绿（合成 json 重放合法、APK 内容对账）。**AVD 装机验收挂账→真机销案（26.12-22）**：AVD 两轮实为 qemu DNS 代理死、装机卡认证前置（面板 12.97MB=准备段占位显示，非计划缺资产）；**真机端到端全绿**——清场重装 752/753 文件 49.89MB 实数、`pre-1.6.json`+468 唯一 hash 件全落、click/explode 命中，进世界渲染正常（阴影三角干净，截图 `research/evidence/b173-realdevice-002111.png`）→ 手点 Quit → `:game` 收尸+日志 `Stopping!` 正常退出序列，**§8.13 三层根因全闭环**。新险记档：legacyfix jar GitHub Release 单候选源（国内装机必挂，根治待拍板）；AVD 端 .14 为污染件（重推宿主原件方可复跑）。

**批 D · Indev_saveload_fix 构建 ✅（2026-12-27 真机双线验收全绿）**：v145 简版为底去 QCL 耦合成 jar 入 `assets/components/caciocavallo/`，`Launcher.kt` cacioClassPath `sortedByDescending` 把本 jar 钉到 `-Xbootclasspath/p` 首位（真机日志 `[Seashore-cacio] 补丁类被加载` 实证通道活）。**施工期翻案（案卷 §8.9 补记）**：修复面不止 AWT——**双挂点** = ①`sun.awt.peer.cacio.CacioFileDialogPeer` 替身（indev/infdev `.mclevel`，AWT FileDialog 无窗病根）；②`javax.swing.JFileChooser` 替身（classic c0.30 `.mine`，一手调用树 LoadLevelScreen→SwingUtilities.invokeLater→LoadLevelScreenThread `new JFileChooser()+FileNameExtensionFilter("Minecraft levels","mine")` 实证走 Swing 非 AWT；真 JFileChooser 在 cacio 下 JDialog 画不出（setZOrder NOT YET IMPLEMENTED）→showSave/showOpenDialog 永阻塞 EDT=静默卡死「Selecting file..」零日志）。**信箱协议**（peer↔`PickWatcher`，目录=filesDir/pick）：`req-<id>.properties{mode,dir,exts,title}`（.tmp→rename 原子写）→ `ack-<id>`（watcher 应答即写，仅存在性）→ `resp-<id>.properties{dir,name,file,ext,cancel}`；ACK_TIMEOUT=4s / RESP_TIMEOUT=180s；exts 从游戏自设 FilenameFilter/FileNameExtensionFilter 提取（教训：`setFile("*.mclevel")` 通配预置不可当答案）。**取消语义（验收轮抓出并修，用户报「点取消也会读一次」）**：显式取消=尊重玩家——AWT 线 `setFile(null)`（游戏侧 GuiLevelDialog L28 `getFile()!=null` 判空实证安全）、Swing 线返回 `CANCEL_OPTION`（LoadLevelScreenThread L37 `i7==0` 仅 APPROVE 消费）；watcher 缺席/超时/响应件不可读才 fail-open 回退自动作答（读=目录最新匹配件；存=唯一同 ext 沿用主名否则「世界/世界2…」）。**目录语义两线统一**=seashore.gamedir/saves，gamedir 注入自 `version.getGameDir()`——天然跟随全局版本隔离闸门（开→`versions/<id>/saves`，关→全局 `.minecraft/saves`），与 chdir/日志头/watcher rootDir 同源。**filemanager 挑选面**=FmPickScreen（Compose，主题/i18n 自动覆盖）+ FileManagerActivity pick 路由 + `launchPick` EXTRA 面 + 三语 `fm_pick_*`。**回退路验证口径（用户拍板）**：watcher 与 peer 同 `:game` 进程无法单独 kill 实测，采代码逻辑保证入账（mailboxDir null/写失败→直落回退；waitUntil 超时→回退→scheduleClose，双线静态复核无死等路径）。**真机验收（O7QCBIZLBMQOUSLB）**：c0.30 Swing 存+读双过（mmm.mine 202KB 落盘）；in-20100223 AWT 存+读双过（mana.mclevel 233.1KB 读回进世界确认）；取消回归双线通过；截图留底 `research/evidence/indev-20100223-{save,load}-picker.png`。**教训一笔**：「替游戏作答」类补丁挂点必须按版本读一手调用树，勿按 era 类推——§8.9 旧表按 AWT FileDialog 零命中判 classic 段无关，漏掉 Swing 面即此坑。**批 G 挂账「信箱存读档桥必要性复核」随批 D 销账**（挑选面=filemanager pick 模式已实施并验收）。

**批 E · LegacyMCLocalization 通道**：库坐标进合成 json `libraries`（url=GitHub Releases、sha1/size 随烘焙表）+ 第二条 `-javaagent`；烘焙表不加 localization 字段（门控在 agent 自身）。
→ ★施工对表（2026-12-26 开工轮）：终拍修正=LMC 条目**不进**版本 json libraries（防 LW URLs 双副本），下载器直挂文件任务落池 + LaunchArgs 池路径手工挂 `-javaagent`；UI 改案=三档圆选择（关闭/跟随启动器语言/自定义 26 语折页，键恒非空），其余见方案书 §3 对表注。施工已落码（烘焙表 lmc 块/LmcGate/LmcMode+LmcLanguage 设置/选择器/两消费点），待装机验收。
→ ★UI 三轮改案（2026-12-26 装机验收轮，用户拍板）：三档圆选择废弃，改**图形 API 同款折页**（ListSettingsCard：标题+摘要+当前值 chip+竖排单选）；全局页 LMC 卡**并入首卡组**（自定义版本信息之下，position 随 CUSTOM 动态 Middle/Bottom 保圆角）；**版本级覆盖**新增=VersionConfig `VersionLmcMode{FOLLOW_GLOBAL/OFF/FOLLOW_LAUNCHER/CUSTOM}`+`lmcLanguage`（Gson/Parcel 尾追加）挂 版本配置页·自动加入服务器之后（同款折页）；消费链=LmcLangs.resolve(config) 档/语各自独立回退全局、LaunchArgs 传 version.getVersionConfig()、Downloader 判档=版本覆盖优先（config 存在才读，免凭空建档）。AVD 装机形态验收全绿（默认/展开/CUSTOM+语言折页/版本页两态）。
→ ★UI 四轮+强制 Unicode（2026-12-26，用户拍板）：标题改**远古版多语言支持**（26 语面，非仅汉化；摘要=对 1.1 以前游戏提供多语言支持；「汉化语言」→「本地化语言」）；**强制 Unicode** 开关落 LMC 卡组末位（全局 SwitchSettingsCard / 版本三态 StatefulDropdownMenuFollowGlobal，OFF 档隐藏）。消费端实证=LMC `uni=` 键（本地仓 e:\4k\github-projects\LegacyMCLocalization HEAD=6c32c1c=v0.3.0，L10n.java L212-217：force/on 强制开、off 强制关、不传=按语面自动[拉丁开/非拉丁系统字体]，v0.2.3 裁决 2026-12-12；banner `uni=` 可验；LMC 参数面查证优先走本地仓）。链=GameSettings.lmcForceUnicode(默认关)+VersionConfig.lmcUnicode(SettingState)→LmcLangs.resolveUni 三态优先落全局→LaunchArgs 勾选追加 `,uni=force`。AVD 两页形态验收全绿。
→ ★批 E 五轮·案 F json 豁免（2026-12-26 真机轮，用户拍板「走F」）：真机首测暴露两题——① GitHub 单源国内直连必超时（agent jar 永不下池，功能对无代理用户=不存在；**镜像源用户拍板暂不处理，留收口前工单**）；② 自建下载只挂安装通道且失败不重试=已装版本永久无汉化。翻案回收四轮「LMC 条目不进版本 json」口径（防 LW URLs 双副本顾虑让位于自愈刚需）：**lmc 构件注入版本 json libraries（legacyfix 豁免同构）**——`MinecraftDownloader.ensureLmcEntry` 在 commonScheduleDownloads 库枚举前统一注入（官方/烘焙/启动 VERIFY_AND_REPAIR 三链一钩，旧 json 下次校验自动补条目=免重装自愈；inheritsFrom≠null 跳过；**不再按设置档位门控**，OFF 语义收窄为启动参数零痕迹）；落盘=字符串级注入（★Gson 回写禁用：getAssetIndex 合成 getter 会污染资产面）。classpath 卫生改由 `filterLibrary` 按坐标剔除保证（javassist 裸包名防 mod 冲突，agent 仅 -javaagent 装载）；两 runBatchDownloads 调用点补 `acceptFailure=::acceptLmcFailure`（路径特征宽容 lmc 失败，fail-open 不阻断，且防系统性熔断误伤整批）。scheduleLmcAgentDownload 删除。编译过，待真机验收（注入日志/旧 json 升级/缺件不拦/推 jar 后织入）。
→ ★批 E 五轮真机验收全绿（2026-12-26 深夜，用户截图）：注入面=c0.30/in-20100223 旧 json 校验期自动补条目（日志实证，免重装自愈成立）；fail-open=GitHub 失败仅警告不拦启动（实证）；**jar 实为 22:37 已下载成功**（池内 1,404,999B，校验链 reusable 未删=sha1 对账过——此前 skipped 话术误导）。**真机抓出四轮盲区并修**：LaunchArgs 跑游戏进程、烘焙表未在该进程加载 → peekLmcArtifact 恒 null 漏挂——修复=GameLauncher.launchGame 装配前 `LegacyArchive.lmcArtifact()` 唤醒表（幂等）。修复版 in-20100223 启动无 skipped 日志+中文上屏截图确认（留底 `research/evidence/lmc-in20100223-realdevice.png`：选项页全中文化，186FPS）。**批 E 接线收口**。遗留工单：① GitHub 单源国内必挂（镜像候选源，用户拍板缓做）；② b1.7.3 真机未装（白名单另一档，验收面已由 classic/indev 覆盖）。

**批 E 工单要点（2026-12-26 rebase 收口轮拍板入账）**：
- **闸门=家族白名单谓词**：rc2 系/1.0/1.0.1 合并为单一 "1.0" 桶（用户实证 1.0.0-rc2 末构建≈1.0，agent 形状探测同视）。
- **数据源=结构化字段**：烘焙表 era 字段（LegacyArchive.kt L76/L200-216）+ 官方 type + isLegacy 标，**勿用版本 id 字符串比较**。
- **落码=单谓词两处共用**：`LmcGate` 供 MinecraftDownloader libraries 注入 + LaunchArgs `-javaagent` 装配共同消费，并与设置开关相与。
- **对表改写**：LMC agent HEAD 参数面已无 `version=` 参数（L10nAgent.java L11-13 实证，路由全在 FrTransformer 形状探测 quad/amp/beta-§ 带）——方案书 §3「版本参数传家族名」旧口径需改写后再开工。
- **回归项**：重试路径必须保留旗标（LMC 放启动参数末位，宿主自有 agent 之后）。
- **UI 挂载点临时（收口轮补记，2026-12-26 用户口径）**：全局 LMC 卡挂「自定义版本信息」之下、版本级挂「自动加入服务器」之后，均为**临时位**——终案=页末单开**「老版本支持与补强」栏+card**，届时与 legacyfix-attic 的 addon（levelServer 设置项等）一并归拢调整。

**Ornithe gen2 全系化观察（2026-12-27 核查轮入账，留底 reference/ornithe-installer-rs + ornithe-standard-libraries 浅克隆）**：起因=CreativeRedo（本地同级仓，Classic~1.0.0 创造形态 javaagent）「转 Ornithe mod 即免启动器接线」假设核查，结论修正如下——
- **旧结论作废**：meta **v2** 端点 loader game 下界=b1.7 是过时口径；现行 **v3/gen2**（`meta.ornithemc.net/v3/versions/gen2/{game,intermediary,fabric-loader}`）game=intermediary=816 版（c0.0.12a_03 起全系），**indev 段 loader profile 实拉 200**（in-20100223 → mainClass=`net.fabricmc.loader.impl.launch.knot.KnotClient` + fabric-loader 0.18.4 + sponge-mixin 0.17.0+mixin.0.8.7 + `net.ornithemc:calamus-intermediary-gen2:<ver>` + ASM 9.9，inheritsFrom=`<ver>-vanilla`；基座 json 仍 launchwrapper.Launch 形 + LWJGL `2.9.4+legacyfabric.15` 自家 fork）。
- **成熟度=stable 旗标分层**：installer UI 显示下界 a1.0.1_01 非能力下界，是 game 清单 `stable` 过滤（a1.0.1_01/a1.2.6=true；in-20100223/inf-20100627=false 实验态；classic 段 profile 在但最生）。OSL 0.28.0（gen2）模块矩阵已铺穿全系（keybinds 下界 c0.0.23a_01、entrypoints in-20091223、lifecycle-events inf-20100630）——**API 层先于 loader 转正，全系化是正在逐段转正的进度条**，值得盯 stable 面下探事件。
- **对 CreativeRedo/接线案的净结论**：① alpha 段今日可 mod、indev/infdev 实验态可试、classic 通道在；② agent→mixin 转型=重写非换壳（锚表/形状匹配动态优势在 mod 编译期模型下缩水，丢失版本无 tiny 表即无 mod 版）；③「免接线」仍不成立——启动器侧需建一次 Ornithe 通道（knot+calamus+mixin 库群+LWJGL fork 换皮为自家 stub/gl4es 面），但一次建线全系 mod 受益，性质=通用 mod 生态入口，与「老版本支持与补强」栏同盘棋；④ 连带：maven.ornithemc.net / ornithemc.net 端点同陷 GitHub 单源工单的国内直连问题域，镜像方案届时一并考；⑤ **我方 javaagent 通道必须保留支持（用户口径）**——Ornithe 只对 MC 原始件建 profile（`inheritsFrom=<ver>-vanilla` 血统），我们的 legacyfix 合成链/非原始件形态（Betacraft 件、探测归位丢失版、`-renew` 类变体）不在其覆盖内；LMC 式 `-javaagent` 直挂仍是通用底道，Ornithe mod 通道（若立项）=增量入口，**两通道并存不互替**。
- **OSL 金矿四则（收口轮补记）**：① **per-era 实现带=现成钩子点位图**——Localization 五带（a1.0.1_01~a1.2.6 / b1.0~11w48a / 11w49a~1.5.2 / 13w26a~18w01a / 18w02a~1.14.4）逐带标出混淆时代 lang 加载靶类（Language/LanguageManager/Locale/SimpleResourceAccess mixin 名），可与 LMC 形状探测选型交叉审计；② **LMC=同逻辑的 agent 侧超集**——OSL README「给原生无本地化的版本补本地化能力」即 LMC 项目定义，但 OSL alpha 带零 mixin（alpha 原生无 lang 文件系统，只给 mod 提供 API=能力层），LMC 直译游戏自身硬编码文本=体验层成品，且任意 jar 形态可挂；共存冲突面收窄=b1.0+ 的 lang 加载钩子层（alpha 段不碰）；③ **NetworkingAPI 六带双侧**——a0.1.0~a0.2.1 / a0.2.2~a0.2.8 两条 **alpha server 带**（a0.2.2=老 packet 协议换代官方断代）+ a1.0.16~a1.2.6 client 带 + b1.0~13w39b + 现代两带，`entrypoint_client/server_init` 双挂=服务端 mod 明面支持；④ **server 面成体系**——manifest `latest.classic_server=c1.10.1/alpha_server=a0.2.8`、game 清单 env=server 条目、installer `/server/json` 端点、calamus 覆盖 server jar 混淆，与烘焙表 c0.30-s 系/批 F classic 多人挂账可对表。

**批 F · §8.4 残留探针工单**：早期 indev 无 main 的 jar 探测（probeIndevEntry 等价物，放合成期）· classic 多人 proxy-args（betacraft.uk:11702）Android 网络面 · ZL2 下载器对本地库 url/文件协议兼容性。

**批 G · 悬案收口**：公告/合规提示取舍（rebase 定案轮已议面，终拍随批 B）· ~~信箱存读档桥必要性复核~~ **随批 D 销账（2026-12-27：挑选面=filemanager pick 模式已实施并真机验收）**· arm64 真机性能 sanity · release 签名 keystore 自建（上游 .jks 已挡外）。
→ ★启动图标定稿+接线（2026-12-27）：路线=草图（左崖右浪）→ AI 抽卡六轮不收敛 → **转 SVG 矢量化母版**（`research/icon-drafts/export/{full,fg,mono}-1024.svg`+`raster.js` 重导出链，resvg 光栅→PIL 切密度）；定稿形态=双脊线标（崖：顶横+凹扫+竖落；浪：三拱），每脊三层（主脊渐变 `#35D6E8→#2E86AB`、右上 ±36 偏影 40%、左下 ±36 淡回声 17%，斜二测纵深轴统一）+暗底 squircle `#141926`+中心冷光晕。接线面=mipmap 五档 webp 双套（round=圆裁）、adaptive foreground/monochrome 五档 PNG（旧 ZL2 立方矢量 XML 出局）、`ic_launcher_background` 改钉 `#141926`、splash 补底色层（前景已透明化）。★与 AML 路线差注记：其管线=AI 位图母图+tauri icon 链（线标亦非矢量），我们改走 SVG 母版=改色/改版/多尺寸零成本。资源编译+出包+真机装机三绿；桌面/splash 终验用户自验通过。
→ ★图标残账三轮收口（2026-12-27，用户拍板「接受现状销案」）：真修两笔——① **应用内 logo 面漏换**：`drawable/img_launcher.png`（旧 ZL2 图）换新定稿 full 图（512px，squircle 透明角），一处生效三处（EmptyLoadingScreen 加载页/WelcomeScreen 引导页/AboutInfoScreen 关于页）；② **系统 splash 纯方**：`splash_launcher.xml` 旧版满幅方块底色（系统 splash 不走 adaptive 遮罩）→ 220dp 定尺寸+52dp 圆角 shape（AOSP 等合规面生效）。**不可修账定罪**：HyperOS「拉起前占位帧」=系统图标统一引擎对 app icon **全出血渲染**（前景 1.5× 出血、资源圆角与 splash API 均被无视——红圈实验 drawable 在该帧零出现；删 adaptive 换 legacy webp 亦方），与系统图标形状设置（实测圆角/圆形档）无关；ZL2 同病隐形——其 adaptive 底色 `#FFE08F` 与占位背景同色系，我方深色 tile 对比暴露。**排查教训三笔**：MIUI 任务快照会冒充「实时渲染」（跨三版构建截图像素级同 md5，划掉最近任务卡片清快照后才见真帧）；占位帧取证用 screenrecord+ffmpeg 抽帧（screencap 连拍 300ms/张错过 ~1s 窗口）；HyperOS adb input 注入与 am start 受「USB 调试（安全设置）」权限闸（拒绝时报错误导）。实验轮改动已复原（adaptive 结构=color 底+art-only 前景+monochrome；splash 圆角版与 img_launcher 新图为保留净收益）。

**批 H · 实体键鼠桌面等效操控（接口契约已钉板，案卷 §9）**：链路 ZL2 原生已配齐（含 view 级 pointer capture 抓取闭环，驱动权在游戏 glfwSetInputMode），施工面=① **位移三级降级链**（案卷 §9-1，AVD 抓取失效已实测实锤：相对轴→hover 差分兜底（`hasPointerCapture()==false` 时开常规路做坐标差分）→触摸按住滑动；附带 L662 判源修雷）+ AVD/真机全链路实证（console EV_REL 做自动化注入钩子）；② mapToGame 权威尺寸验证随 C 路线后联测（与 classic 象限竞态同根）；③ 设置页「禁用抓取」逃生门随批 G 设置页轮。批 C 挂账的键盘通道判读、indev 深层触控映射并入本批清账。

**批 I · 按键布局权威模型（设计账见案卷 §10，2026-12-24 拍板）**：三层权威=L1 字节码提取 per-version profile（机器生成）/ L2 options.txt overlay（已在位）/ L3 运行时 dump（Phase 3）。铁律=布局只存 action ID、永不快照键码；默认布局面向现代 MC、老版本覆盖靠 L1 可用集。施工面=① 提取脚本+JSON schema 原型（0.30/0618/a1.0.5/b1.7.3 四树验证）；② 默认布局按键位置微调；③ 布局文件 action ID 审计/迁移。

## 挂账（继承自 QCL 时代，仍有效）

- **账号线·MS 登录 client-id**：`77b8ff69-e48f-4a72-ae7d-f6fb8490b477`（Seashore 自建 Azure 应用注册，公共客户端流，不配 secret）。**批 B 已启用并验证**：gradle 品牌中枢内置 → 生成物 BuildKeys 解码实证=备案 id；MicrosoftAuthenticator 三处消费单点收敛无硬编码漏网；流形态 device_code+/consumers 与注册吻合。**AVD 实号登录已过（2026-12-19，用户截图）**：微软账号入列+皮肤渲染正常——device-code 全链（AAD 设备码→Xbox→MC 档案）用 Seashore AppID 闭环。
- **键盘输入通道**：缺口在派发链非 lwjglx 兼容层（QCL 时代 lwjglx diff 实锤）；ZL2 侧 InputMap 体系是否已解，批 C 装机验证时顺带判读。
- **渲染器 Fork 线**：独立仓 `CreatorCSIE/Seashore-Renderer`（工单以其 plan.md 为准）；主仓接口面 = jniLibs 内置 + 插件位注册（已随种子落地）。**★首批修复已落工作区并真机复验（2026-12-22~25，未 commit）**：Bug2 select 仿真 w=1+近平面裁剪族（render.c）、Bug3 边界纹理、Bug8/9 云错位族（matrix.c/list.h/listdraw.c STAGE_MATRIX 归属、texture_params.c 批记录期 tmu 即时推进、fpe_shader.c varying+tmp_tex/tmp_tcoor 钉 highp）；定罪链全卷见 `research/workorder-bug2-gl-select-pick.md`、`workorder-bug3-boundary-texture-blur.md`、`workorder-bug6-9-batch.md`。探针已全清；**无探针终版冒烟全绿（c0.0.13a 拾取/拖拽、c0.30 键盘、a1.0.5/b1.7.3 主渲染，用户实测）**；两仓已 commit（渲染仓 `60016fe`，启动器仓 `d9804b0`）。首批修复线整账结清。
- **legacyfix-attic 发版轮**：~~★发 `26.12-attic.11`~~ **已发版销账（2026-12-20，IconNoopPatch setBody 修复）**；**`26.12-attic.12/.13` 已发版销账（ViewportSeedPatch，§8.13 执行记录；.12 崩 classic，.13=`35308f1` 中段插桩修复，烘焙表+bake.js 已改钉实测 sha1 `81f6217a…`/1126309B，装机三点全绿=c0.0.14a_08 加载屏直全屏/b1.7.3 无小窗/indev 无回归）**；**★新工单：退出三件套从 DeAwtPatch 拆独立补丁（Quit 冻结根治，交接单已转，等发版后烘焙表改钉+真机/AVD 双端验收）**；余：测试脚手架出清、s3 文件级 handler、a1.1.1 版本门、`lf.qcl` 预设退役；`lf.gl4esquad` 内化（§35 阴影三角，Android 专属）。

## 纪律（全线有效）

1. 案卷先行：设计悬案钉板进 zl2-rebase-delta.md 再施工；代码大动作前对账，不擅自扩面。
2. ★注释标一切偏离上游/钉版的改动（cherry-pick 零冲突面 + 审计可读性）。
3. commit 前缀 `type(phase1.5):`；committer=Trae AI。
4. `reference/` 上游源码永久不入库（戒律 #3）；品牌资产自建，GPL 允许代码继承不自动允许商标。
5. 上游同步纪律：ZL2 主线活跃，自家件尽量增量落位（新文件/注册点单行），为未来 rebase 上游留低冲突面。
