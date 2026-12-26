# 批 5 方案书 · UI 向 Zalith Launcher 2 设计语言靠拢（View 体系 MD3 换肤）

> 状态：**已拍板（2026-12-17，四决策点见 §5）· 开工中（5a 起）**。路线前提已调研（ZL2 源码克隆至 `reference/ZalithLauncher2`，gitignore 覆盖）。
> 纪律同前：编码→`.\build.ps1`→装机→AVD 验证→汇报拍板提交→plan.md 入册。

## 1. 背景与目标

- 用户对 FCL 原生 UI 接受度低，明确偏好 Zalith Launcher 2 的「UI+动画、组整洁」。
- 首批移植四面（用户多选确认）：**主页/左栏导航、设置页（外观优先）、游戏管理/下载列表、全局转场动画**。
- 目标 = 移植 ZL2 的**设计语言**（MD3 色板体系 + 分组卡片 + 逐项入场动画 + 统一转场），**不搬它的代码**。

## 2. 调研结论（为什么不能直搬）

| 面 | ZL2 | Seashore | 结论 |
|---|---|---|---|
| UI 栈 | Jetpack Compose + material3 1.5.0-beta02（MaterialExpressiveTheme 为 1.4+ API） | 传统 View/XML | 组件源码直搬=API 不存在 |
| 工具链 | AGP 9.3 + Kotlin 2.4 | AGP 7.2.2 + Kotlin 1.8.22（FCL 1.3.4.4 钉版基座） | 硬升级=全仓构建链风险，否 |
| minSdk | 26 | 26 | ✓ 一致，MD3 组件无底线障碍 |
| 许可 | GPL-3.0 | GPL-3.0 | 即便参考代码也兼容；本方案零代码搬运，更干净 |

**ZL2「组整洁+动画」五机制**（解剖存档）：
1. 种子色 → materialKolor 生成全套 MD3 tonal palette（DYNAMIC/预设/CUSTOM 三态）；
2. 设置/下载页统一骨架 `Row(左 TabMenu 分组导航 + 右内容区)`，分组项 NavigationRailItem；
3. 逐项入场 `Modifier.animated()`：位移+缩放+透明度级联（SwapTimeline）；
4. 全局转场 `rememberTransitionSpec()`：按「动画速度档位」设置生成 fade/slide，挂导航宿主；
5. 取色入口收敛：一个「颜色主题」枚举卡 + 自定义色，其余全从种子推导。

## 3. 路线：View 体系 MD3 换肤（**整体替换，禁止缝合**）

**总策略**：Material Components 1.12（compileSdk 34/AGP 7.2 兼容）+ 全局直切 Material3 主题 + 种子色链接入批 4 已收口的 ThemeEngine 唯一色源。

**★替换纪律（用户拍板，批 4 FCL 路线的教训）**：批 4 是「把 FCL 主题组**缝**在 QCL 旧皮上」——双皮共存，用户仍不接受。本批起，**凡改造的页面必须整面换成 ZL2 设计语言**：
- 主题 parent **全局直切** `Theme.Material3.DayNight.NoActionBar`，不用 Bridge 妥协态（代价：未改造页面也吃新主题，5a 必须全页面回归而非只看新页）；
- 同一页面内**禁止** QCL 旧控件皮（launcher_button_gray/launcher_view_light_gray 系）与 MD3 组件混排——改造即整页重做，含全部行、按钮、弹窗；
- 视觉 diff 基准从 FCL 原件**换成 ZL2**：AVD 常驻安装 ZL2 release APK，逐屏对照截图验收（延续批 4 方法学，参照物替换）。

### 批 5a · 主题地基（先行，其余全依赖它）
- `QCL/build.gradle` 加 `com.google.android.material:material:1.12.0`。
- 应用主题 parent：`Theme.AppCompat.Light.NoActionBar` → **`Theme.Material3.DayNight.NoActionBar`**（★不用 Bridge——Bridge 是双皮妥协态，违反替换纪律；切后存量 AppCompat 控件自动获得 MD3 底色，但旧自定义 drawable 页面需逐页回归）。
- values-night/themes.xml 同步；1.5.0 的 QCLDialogTheme 双属性教训（`android:alertDialogTheme`）保留并适配 MD3 dialog 样式；49 处 `android.app.AlertDialog.Builder` 调用点逐一核对新主题下的可读性。
- **种子色链**：ThemeEngine 主色（批 4 `currentThemeColor`）→ material-color-utilities（Google 官方 Java 实现，Apache-2.0）生成 primary/secondary/tertiary/surface tonal palette → 运行时覆盖主题 attr + 喂 `ThemeRefreshUtils` 链尾（复用 FCL 改色→QCL 跟色单向链，**不新增色源**）。
- 验收面：**全页面清单回归**（主题全局切换波及每一页，含游戏内浮层/启动等待页/引导页）+ 亮暗切换 + FCL 改色跟色回归（批 4 五面全重跑，色源链未动）。

### 批 5b · 设置页整页重做（外观页优先）
- **照 ZL2 骨架重建设置页**：`Row(左分组 TabMenu 导航 + 右内容区)`（对应其 SettingsScreen/DownloadScreen 同构骨架），行组 → `MaterialCardView` 分组，组标题+组内行统一 padding/分隔线 spec；旧设置页布局文件整页替换，不缝不混排。
- 外观页首个落地（用户点名），其余设置页跟进。
- 验收面：AVD 逐页截图 vs ZL2 基准图（ZL2 APK 装上 AVD 当常驻参照，同批 4 FCL diff 方法学、参照物换 ZL2）。

### 批 5c · 主页/左栏导航 MD3 化
- 左栏导航项选中态 → MD3 pill indicator 样式（drawable 层实现，不引 Compose）；按压态 ripple 统一。
- 背景/壁纸与导航透明度关系按 MD3 surface tint 层次重排。
- 验收面：主页截图对照 + 左栏改色跟色回归。

### 批 5d · 游戏管理/下载列表卡片化 + 逐项入场动画
- 列表行 → 卡片化（MaterialCardView）；`RecyclerView` 挂 LayoutAnimationController/自定义 ItemAnimator 模拟 SwapTimeline 级联（位移+缩放+透明度，入场错峰 ~30ms/项）。
- 下载进度行 MD3 linear progress 样式。
- 验收面：列表滚动/进入动效录屏或连拍截图；性能面（老设备掉帧）观察项。

### 批 5e · 全局转场动画 + 动画速度档位（**后置**：§5 决策 2——首批只做 5a–5d，5e 另起收尾批）
- Activity/页面切换统一 overridePendingTransition（或 ViewPropertyAnimator 自绘）fade+slide 规格；弹窗 scale+fade 统一。
- 仿 ZL2 `launcherAnimateSpeedLevel`：外观页加「动画速度」档位（关/慢/标准/快），存 LauncherSetting，全局读取。
- 验收面：转场连拍、档位生效、关闭档=零动画。

## 4. 风险与约束

- **全局直切 Material3 的冲突面**：QCL 大量自定义 drawable（launcher_button_gray 等）与 `?attr/colorPrimary` 系引用在旧主题下未改造的页面会显旧但不显坏；风险在 49 处 `android.app.AlertDialog` 与 values-night 存量——5a 必须全页面清单回归，发现破页当场记入批 5b+ 重做清单（顺势消灭旧皮，符合替换纪律）。
- **动态取色**：Android 12+ 系统 DynamicColors 可选做（开关制），12 以下走 material-color-utilities 种子推导，行为统一更可控。
- **FCL 钉版纪律**：`com.tungsten.*` 包名不动；ThemeEngine 在 fcllibrary 内，色源链改动全部落在 QCL 侧。
- **AVD 未启动**：5a 开工前先把 AVD 拉起 + ZL2 APK 装作视觉基准（release 可从 GitHub Releases 拉）。
- 偏离钉版处一律 ★注释；每子批独立拍板提交。

## 5. 决策记录（2026-12-17 拍板）

1. **色板种子**：保留 Seashore 自家「斑驳森林」色系作默认种子，MD3 tonal palette 推导体系照搬 ZL2。
2. **动画范围**：首批只做 5a–5d 静态换肤；5e（转场 + 速度档位）后置为收尾批。
3. **DynamicColors**：做成可选开关、**默认关**（Android 12+ 生效；关态全版本统一走 material-color-utilities 种子推导）。
4. **子批顺序**：严格按 5a→5b→5c→5d 执行（5e 收尾批另排），每子批独立拍板提交。

→ 排程联动：批 6（LMC 集成 + LegacyChinesePack 退役）已拍板但排队在批 5 全部收口之后（见 lmc-agent-integration.md §6）。

## 6. 全页面清单底账（5a-0 实证，2026-12-17）

> 用途：①5a 主题全局直切后的回归验收面（逐组过，破页当场记入本表「5b+ 重做」列）；②「残留 FCL 码/旧皮」的总账——凡命中旧皮 drawable 的页面即 5b–5d 的重做对象，改即整页，不缝不混排。
> 命中口径：旧皮 = 布局内引用 `launcher_button_*`/`launcher_view_*_gray` 系 drawable；FCL 面 = 布局内引用 `com.tungsten.fcllibrary` 自定义 View/组件（钉版区，跟随种子色链，不算残留）。

### 6.1 Activity 面（Manifest 11 个）
| Activity | 主题 | 基类 | 备注 |
|---|---|---|---|
| MainActivity | 应用主题 | FCLActivity | 宿主全部 BaseUI 页面 |
| RuntimeInstallActivity | Theme.QCL.Boot | AppCompatActivity | 5a 需核对 Boot 主题在 MD3 下的 windowBackground |
| FileBrowserActivity | 应用主题(继承) | FCLActivity | fcllibrary 钉版区，FCL 面 |
| MicrosoftLoginActivity / ImportControlActivity / ControlPatternActivity / ExitActivity / PojavMinecraftActivity | 应用主题 | AppCompatActivity | Pojav=游戏内浮层，必回归 |
| JarLaunchActivity / LevelFileChooserActivity / CrashReportActivity | 应用主题 | **android.app.Activity** | ★裸 Activity 吃 MD3 主题只有 `android:` 系属性生效，AppCompat/Material 控件不可用；5a 回归重点观察 |

### 6.2 旧皮命中面（96 布局 = 5b–5d 重做总账）
- **主页/导航**：ui_main、ui_main_new_right（ui_main_new / ui_main_new_left 未命中，结构较新）
- **游戏管理/下载**（重灾区，38 个）：ui_game_manager×5、ui_download×8、ui_install_*×10、ui_version_list 系 item_local_version/item_save、dialog_install_*×4、dialog_copy_version、dialog_rename_version、item_download_*×5、ui_mod_update、dialog_check_mod_update、item_mod_update、dialog_local_mod_info、item_local_mod、dialog_edit_download_name
- **账户**（14 个）：ui_account、item_account、item_profile、dialog_select_profile、dialog_add_*×7、dialog_verify、dialog_relogin、dialog_offline_skin、dialog_microsoft_skin、item_authlib_injector_server、dialog_add_authlib_*×2
- **设置**（8 个）：ui_setting、ui_setting_about/donate/download/exterior/feedback/global_game/universal、dialog_select_server_type
- **弹窗/通用**（20 个）：dialog_download、dialog_edit*×5、dialog_add_view、dialog_add_fast_text、dialog_update、dialog_update_launcher、dialog_outdated_warning、dialog_launch_count、dialog_select_keycode、dialog_child_visibility、dialog_manage_*×3、dialog_create_*×3、dialog_edit_*（control 系）、dialog_hin2n_menu、dialog_lab_*×6、item_content_list、item_fast_text、item_datapack、ui_manage_datapack、view_group_keyboard
- **控件/其他**：ui_multiplayer、ui_export_package_*×4、ui_export_world、ui_add_game_directory、ui_jar_launch、item_button_style、item_rocker_style、dialog_create_button_style/rocker_style、dialog_edit_button/rocker/child、dialog_create_child、dialog_manage_child、activity_control_pattern、item_control_pattern

### 6.3 FCL 钉版面（12 布局，不算残留，跟随种子色链）
activity_file_browser、item_file_browser、dialog_alert、dialog_color_picker、dialog_edit(FCL)、dialog_full_edit、dialog_full_image、dialog_item_selection、item_check_box_tree、item_text、fcl_item_spinner_dropdown、ui_lab
+ fcllibrary 包 ~50 类（FCL* 自定义 View 全部 ThemeEngine 自绘染色，批 4 色源链已收口，5a 种子色链挂链尾即跟色）。

### 6.4 中性面（未命中旧皮亦非 FCL，~43 布局）
ui_main_new、ui_main_new_left、ui_lab 外的 lab 系、ui_download_favorite、ui_download_resource 部分 item、spinner 系、dialog_loading、dialog_install_update 等——5a 后仍需回归（主题全局切换波及每一页），但多数只吃 `?attr` 引用，预期无损。

## 7. 批 5a 执行记录（2026-12-17 实机验证）

### 7.1 落地内容
- **依赖**（QCL/build.gradle L289-296）：material 1.11.0→**1.12.0**；新增 **com.materialkolor:material-color-utilities:1.1.0**（Google 官方 Java 实现的 materialkolor 转发，Apache-2.0；★选 1.1.0 因 JVM 腿编译于 kotlin-stdlib 1.8.20 严格合钉版，1.2.9+ 要 1.9.x 顶破钉版）。
- **主题**（values/themes.xml + values-night/themes.xml）：parent 直切 `Theme.Material3.DayNight.NoActionBar`（无 Bridge）；删 M2 系 colorPrimaryVariant/colorSecondaryVariant（全仓零引用核实）；铺全 M3 token→md3_*；colorAccent 保留（存量 ?colorAccent + ThemeRefreshUtils 兜底链）；QCLDialogTheme/MenuStyle/Boot 不动（平台 AlertDialog 吃不了 Material 主题对象——1.5.0 教训延续）。
- **静态色板**（新文件 values/md3_colors.xml + values-night/md3_colors.xml）：种子=斑驳森林 #865D58，SchemeTonalSpot(contrast 0) 离线推导 35 token，亮暗成对。
- **种子色链**（新类 QCL/.../utils/ui/Md3Palette.java）：ThemeEngine 主色（唯一色源）→ 31+ 走 **DynamicColors.applyToActivityIfAvailable + setContentBasedSource(seed)**（material 官方内容取色，内部同为 SchemeTonalSpot + 框架级资源覆盖）→ 挂 ThemeRefreshUtils 链尾 + MainActivity.onCreate 初值。

### 7.2 运行时覆盖机制实证（AVD API 34）
- `Resources.Theme.setColor` = hiddenapi **黑名单**（getMethod NoSuchMethodException）；dereflection 旁路被 Android 12+ caller 边界修复堵死——两路全灭。
- `DynamicColors` 硬门禁 31+（sub-31 no-op，字节码实证）。
- **material ColorResourcesTableCreator 对同一 Theme 二次应用抛 AIOOBE**（官方设计=创建期一次性应用）→ 定案：31+ 种子变更走 **recreate()**（防抖 400ms）；26–30 普通 getMethod 尽力而为，失败退静态板。
- 验证日志链（实机）：`seed changed → recreate` → `DynamicColors content-based applied seed=ff7797cf` → `resolved colorPrimary=#FF3E5F93`（偏离静态板 #904A43，覆盖生效实锤）。

### 7.3 回归结果（截图存 $TEMP/shot5a/ 01–45）
- **全页面清单**：主页/设置(全局游戏)/外观×4 屏(含 FCL 主题区)/游戏管理/版本列表/下载/Lab/多人联机/添加账户面板/FCL 取色盘——**零破页、零崩溃**。
- **亮暗切换**：主题模式→暗色：左栏翻主色暗档 #4E77C1、白字清晰、卡片对比正常。★观察项：recreate 动画中途有 1–2 帧黑屏（截图 31 曾误判破页，3s 后复查正常）——5b 可考虑给 Boot 系 windowBackground 过渡优化。
- **FCL 改色跟色**：取色盘改色→链尾触发→recreate→MD3 色板重推导→左栏/状态栏跟色，全链通。
- **AlertDialog 面**：46 文件全走 QCLDialogTheme（40 平台+6 AppCompat+0 Material 血统），取色盘/弹窗白底黑字实测正常。
- **ZL2 基准**：2.9.3 x86_64 已装 AVD（reference/ 归档 APK），引导页/组件安装页/主页截图入库——5b 逐屏对照的常驻参照就位。

### 7.4 遗留与污染说明
- **FCL 对照装（com.tungsten.fcl）主色被误改**：回归中取色操作曾串窗到 FCL（hex 字段现值 FFFFFFFF）。对照装已完成使命（FCL×LMC 案卷收口），不影响 Seashore 本体配置（Seashore 种子实测仍 FF7797CF 原值）；如需还原在 FCL 外观页重置即可。
- 裸 `android.app.Activity` 三面（JarLaunch/LevelFileChooser/CrashReport）本轮未实机触达（需启动游戏链路），5b 顺路补验。
- Md3Palette 现带 3 条 I 级诊断日志（applied/resolved/recreate），拍板提交前可留可删——建议留（低频，排障有用）。

## 8. 批 5b 执行记录（2026-12-18 实机验证，用户拍板验收）

### 8.1 落地内容
- **设置页骨架**（ui_setting.xml 整页替换）：顶部横 tab 条 → **左 108dp 导航栏**（图标 pill 选中态 + 组名，ZL2 SettingsScreen 同构），6 个 tab id 原样保留；亮暗态走 `res/color/` 两个 selector，pill/条目/输入框/图格底色 = 4 个新 MD3 shape drawable（md3_chip_bg/dialog_item_bg/field_bg/nav_item_bg/slot_bg），规格统一收敛 `values/settings_md3.xml`。
- **七面整页重做**（MaterialCardView 分组 + MaterialDivider + 全 `?attr` MD3 色引用，零旧皮 drawable）：exterior（外观，用户点名优先）/ global_game / download / about / donate / feedback / dialog_select_server_type（平台弹窗吃不了 `?attr`，走 values(-night) 成对色资源）。
- **死页清除**：ui_setting_universal.xml（无 Java 引用且 include 属性损坏）、ui_setting_help.xml（空壳）删除。
- **运行时链保护**：SettingUI 增 selectTab（state_activated 选中态）；ThemeRefreshUtils 对 `tag="md3"` 视图跳过命令式重染（防双染）；FontColorUtils 加 colorOnSurface 基准（字体颜色自定义在新页继续生效）。
- **回归中当场修两处**（二轮构建验证）：① 值胶囊空文本画空圈 → `UniversalGameSettingUI.setChipText` 统一赋值口（空值 GONE），game_directory_text/control_layout/check_update_state 全接入；② 6 个设置子类 onStart/onStop 硬挂 `launcher_button_white/parent` 旧 tab 高亮 → 全删，选中态归 selectTab。
- **构建提速**（gradle.properties）：`org.gradle.parallel/caching=true` + daemon 堆 8G（机器 32G）——增量构建 1m36s。

### 8.2 回归结果（截图 $TEMP/shot5b/ s01–s30）
- 六页逐屏 ✓、服务器类型弹窗 ✓、文件选择页（FCL 钉版区，顺路触达）✓。
- 亮暗切换 ✓（夜间卡片/文字/开关全对）；改色链 ✓（蓝→粉→黄→还原 ff7797cf，新页全量跟色，日志+截图双证，种子已还原）。
- 面板色功能对已 MD3 化设置页不再生效（改即整页纪律的自然结果，用户验收知悉）。

### 8.3 遗留
- 裸 `android.app.Activity` 三面（JarLaunch/LevelFileChooser/CrashReport）仍需真实启动游戏链路触达——**移交批 6 启动链回归一并过**。
- 用户观感确认：当前仅设置页为 ZL2 形态，主页/左栏/账户/游戏管理仍 QCL 形态——即 5c/5d 排程对象，无意外。

## 9. 批 5c 执行记录（2026-12-18 实机验证，用户拍板验收）

### 9.1 落地内容（4 Java + 5 布局 + 6 新 MD3 drawable）
- **ZL2 主页规格调研**（源码 reference/ZalithLauncher2）：主页本身无左栏（顶栏图标组）；设计语言取 LauncherScreen `ActionMenu`——BackgroundCard（surfaceBright 玻璃、shapes.extraLarge=28dp、零阴影，卡内账号头像垂直居中+版本行贴底）+ ScalingActionButton（filled primary 全圆角通栏贴底）；左栏导航项沿用 5b 已验收的 NavigationRailItem pill 三件套。
- **左栏**（ui_main_new_left.xml 整页替换）：底板旧「ThemeRefreshUtils 命令式主题色 80% 实色」→ `md3_nav_panel_bg`（?attr/colorSurfaceContainer，MainActivity.inflateNewLayoutChrome 运行时 mutate().setAlpha(0xD9)≈85% 透壁纸）；根 tag="md3"，ThemeRefreshUtils.apply 左栏段（setBackgroundColor+tintNavIcons）对 md3 底板整段跳过。条目 → 64×36 pill 选中态（md3_nav_item_bg/icon/text 复用）——图标走 **background+backgroundTint**（非 src+tint）：MainUI.customTheme 的 Theme 目录 PNG 是 setBackground 覆盖，换 src 会双层叠加；MainUI.changeIcon 覆盖 PNG 后同步清 backgroundTint（彩色自定义图不被压单色）。
- **选中态联动（新增机制）**：`UIManager.syncNavSelection()`（传 this 而非 activity.uiManager——构造期该字段未赋值，首帧也要点亮）挂 switchMainUI 尾 / removeUIIfExist 尾 / MainActivity.backToLastUI / closeCurrentUI 四条栈变更链路 → `MainUI.updateNavSelection` 按 currentUI 对 8 个导航项 setActivated（二级子页归拢：管理系→版本设置项、下载系→下载项；账户页等无入口项则全清）。
- **右栏**（ui_main_new_right.xml 整页替换）：ZL2 ActionMenu 同构——MaterialCardView（surfaceContainerLow/28dp/零阴影）内 ConstraintLayout 装账号区（64dp 头像+titleSmall/labelSmall，垂直居中在上）+ MaterialDivider + 版本行（贴底，彩色版本图标不 tint，右 chevron）；启动按钮独立贴底 `md3_button_filled_bg`（filled primary 全圆角，onPrimary 字）——旧「浮壁纸 + qcl_nav_text 昼夜翻转色」补丁方案整体作废；`launcher_play_button` 旧 tag=tint_accent_color 摘除改 tag=md3。
- **公告卡**（ui_main_new.xml 整页替换）：qcl_button_gray → `md3_card_bg`；文字/分隔线/链接全 ?attr（onSurface 系 + outlineVariant + primary 链接）；「隐藏」→ `md3_button_tonal_bg` tonal 胶囊居中；展开/翻页 → 文字按钮形态。
- **旧排版清账**（ui_main.xml + activity_main 返回栏，§6.2「主页/导航」组 4 面全出账）：顶栏 → `md3_nav_panel_bg` 条（inflateMainUi 旧排版分支 setAlpha 0xCC）+ 条目 `md3_entry_bg`（surfaceContainerHigh 16dp）+ 白图标 backgroundTint onSurfaceVariant；启动按钮 → filled primary；qcl_back_bar → `md3_back_bar_bg` + 图标 tint（旧硬灰块 #B3545454 退役）。顺手修旧毛病：旧排版版本条目 no_version_alert_text 固定 26dp 裁副文案 → wrap_content。
- **新资产**：md3_nav_panel_bg / card_bg / button_filled_bg / button_tonal_bg / entry_bg / back_bar_bg 六个 shape drawable（全 ?attr，仅 Material 主题树）。

### 9.2 回归结果（截图 $TEMP/shot5c/ 01–16）
- **新排版主页 vs ZL2** ✓：左栏半透 surface 板 + 首页项蓝 pill、公告 MD3 卡（tonal 隐藏胶囊）、右栏白卡 + filled primary 启动钮，全 ZL2 形态。
- **切页选中态** ✓：设置→下载→回主页三跳 pill 全对（含二级页归拢）。
- **暗色** ✓：设置→外观→主题模式→暗色：暗底板/暗卡/浅色启动钮对比正常（测毕还原「自动」）。★ recreate 中 1 帧空窗（5a 已知现象，3s 复查正常）。
- **改色跟色** ✓：种子经取色盘改黄→橙棕，左栏 pill/底板、启动钮、状态栏全程跟色；「重置」还原 FF7797CF 蓝，终态截图复核 ✓。
- **旧排版** ✓：顶栏/条目/启动钮/悬浮返回栏全 MD3；26dp 裁切修复后副文案完整（二轮增量构建 35s 验证）；测毕排版切回新。
- **系统 uimode 夜间不驱动应用**（主题模式=应用内设置，非跟随系统时不响应）——既有行为，非本批引入。

### 9.3 遗留
- 下载页/版本列表页**内部**的分类 tab 条等仍是旧皮——5d（游戏管理/下载列表卡片化）责任面，本批不混改。
- 取色盘 hex 框在 adb 注入下偶发丢字/回车即提交（人工手输不受影响），未计缺陷。
- §6.2 底账更新：主页/导航组 4 面（ui_main / ui_main_new / ui_main_new_left / ui_main_new_right）+ activity_main 返回栏已出账；qcl_button_gray/qcl_launch_block_bg/qcl_nav_panel_bg 系旧 drawable 仍被其余 5d 页面引用，暂不删。
