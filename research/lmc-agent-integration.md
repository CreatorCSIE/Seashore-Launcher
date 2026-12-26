# 批 6 方案书 · LMC 本地化引擎集成 + LegacyChinesePack 退役

> 状态：**已拍板（2026-12-17，四决策点见 §6）· 待开工**——开工前置：**批 5 全部收口**（决策 4）。决策前提（2026-12-17 定调）：Seashore 走自己的开发路（批 5 UI 重皮），**QCL 的 LegacyChinesePack 屎山在本仓没有位置**；LMC（LegacyMCLocalization javaagent）= 唯一汉化引擎。
> 依据：LMC × Android 全案实证见 LMC 仓库案卷 `docs/compatibility/qcl-android-coexist-20261216.md`（T1/T2/T6 已验，H5 判决收口）。

## 1. 为什么集成归 Seashore、剥离不归 LMC

层级分工：**启动器管「用谁汉化」，agent 管「怎么汉化」**。LMC premain 反向覆盖 jar 属层级倒挂（与宿主重打拉锯、只便宜自己）。Seashore 作为自家分叉，直接在源头不装屎山、只挂 agent——一步到位，无需任何共存/剥离机制。

### 1.1 FCL 对照 · 「无 LegacyChinesePack」的启动器现成形态

> 参照系：`reference/FoldCraftLauncher`（main = `1.3.4.3+11`，与钉版组件 1.3.4.4 同源近邻）。全部为源码树静态实证。

1. **屎山零存在**：全树 `LegacyChinese|ChinesePack|cn_lang|langKey` 零命中；`assets/game/` 只有净基建件（MioLaunchWrapper / MioLibPatcher / log4j 配置 / 版本表），无任何 cn_* 语言资产。
2. **UI 本地化=标准 Android 资源体系**：`values-{de,fa,in,ja,pt-rBR,ru,tr,uk,vi,zh,zh-rHK,zh-rTW}` 13 语系；`LocaleUtils` 用 SP `launcher.lang` int 枚举，**0=跟随系统语言**、12 语直选——与 §6 决策 3 同款形态，选择器数据模型可直接借鉴。
3. **游戏侧零干预**：全树无 `--lang` 装配；现代版靠 `-Duser.language=` + 游戏自带 lang 资产（`DefaultLauncher` L191/L423）；远古版（b1.7.3/a1.2.0——FCL 认识其家族：`GameVersion` "Beta "→b 归一化、`ReleaseType.OLD_ALPHA` 在册）=纯原文，无补丁、无字体 hack、无本地化 agent。
4. **agent 架构≠本地化 hack，FCL 即现成反例**：远古版启动链 MioLaunchWrapper（首启从 assets 解到 filesDir，`LauncherHelper` L213——§3「照 MioLibPatcher 模式」的原始出处）+ MioLibPatcher（`-javaagent:` 接入、`MioLibPatcherManager.isEnabled()` opt-in 开关，`DefaultLauncher` L215-218），agent 内容全是 mod/现代库功能补丁（sodium/smoothfont/TTS，LMC 案卷案③附带发现 #2 已证其对远古 FR 零触碰），本地化为零。
5. **classpath 卫生天然正确**：`DefaultLauncher` L220-230——`-cp` = MioLaunchWrapper + 游戏 jar + LWJGL，**agent jar 从不入 cp**。但注意（实机改判，案卷㉞发现 A）：案③式副本**并不因此消失**——LW 1.5 `Launch` 构造器把系统 CL URLs（含 -javaagent jar）整体继承进 LaunchClassLoader，副本=结构性必然，FCL 上照样出。cp 卫生只减暴露面，LMC T6 交棒才是刚需。

**对照结论**：
- 「无 LegacyChinesePack 照跑远古版」是业界现成形态，不是 Seashore 特有冒险——§2 退役清单有先例背书。
- FCL 的代价=远古版永远纯英文（它对游戏本地化整体弃权）。LMC 21 语面恰好补上这一格：**Seashore 目标形态=FCL 的干净源码 + FCL 没有的本地化引擎层**。
- §3 集成规格三要点（构件内置、agent 不入 cp、选择器跟随系统）在 FCL 均有现成对照实现，非发明。

### 1.2 FCL × LMC 实机对照（2026-12-17，AVD 实测，LMC 案卷㉞ `fcl-android-glyph-20261217.md`）

FCL 1.3.4.4 x86_64 装机挂 `l10n-agent.jar` 跑 b1.7.3 + a1.2.0_02 两带，战果三条：

1. **宿主面全绿**：FCL 不丢旗标、两带首发即活（QCL 的 appletfix×LW1.5 漂移崩不存在，T2 补桩在此 no-op）、`-Duser.language=zh` 传了游戏仍纯英（弃权形态实机坐实）。另：FCL 官方标注 Krypton Wrapper 不支持 alpha 带（需「无视风险」放行）——**Seashore 258 版长尾在 FCL 系没有对应物，LMC 独家面比预想更大**。
2. **双副本=LW 1.5 结构性必然**（案卷㉝案③可选加固销案）：见 §1.1 第 5 条改判——Seashore 侧 cp 卫生照做，但验收预期按「副本必在、T6 交棒兜底」设定。
3. **字形腿爆雷 → T8 成批 6 硬前置**：glyph=on 干净宿主首跑=全屏文字消失（FR_INFO 未随 T6 交棒→`glyph-bind-skip`→`DISABLED@glyph-width`，渲染核已换页未上传+width 返 0，两带同爆）。**LMC T8 修复并复跑验收（两带中文上屏+VERIFIED+calls>0）之前，批 6 不开闸。**
   → **2026-12-17 晚改判：T8 已修+AVD 双带复验 PASS，开闸条件满足**。两带 `T8|mirror`+`glyph-bind=`+页上传流（15/16 页含 CJK）+calls>0+中文上屏无错位全绿；`VERIFIED` 行判为 QCL Compatible 路径专属、FCL 宿主不适用（等价证据=glyph-bind+页上传）。详见案卷㉞复验实录。批 6 仍按排程排队在批 5 全部收口之后。

## 2. 退役清单（LegacyChinesePack 及其卫星件）

| 件 | 位置 | 处置 |
|---|---|---|
| `LegacyCnPatch` / `LegacyCnLangInjector` / `LegacyCnExtra` / `LegacyFontTest` | QCL/launcher | 整删（★注释记录退役批号） |
| `assets/cn_*` 逐版汉化资产包 | QCL/src/main/assets | 整删（数据表已移交 LMC 仓作词典源） |
| `qcl_lang.txt` 语言态 + 游戏内 QclLangScreen（`qcl_cn_font.jar` 语言切换腿） | 启动链/游戏 jar | 删接线；游戏 jar 腿随补丁退役不再注入 |
| `LauncherSetting.langKey` 消费面 | 设置页/启动参数 | 退役，替换为「LMC 语言选择器」（off/跟随系统/21 语直选，见 §3） |
| 启动参数里的 cn 注入段 | PojavLauncher 装配处 | 替换为 `-javaagent:lmc-agent.jar=…`（见 §3） |

⚠️ 与批 5b（设置页整页重做）有交叠——已拍板（§6 决策 4）：**批 6 不预先动设置页**，LegacyChinesePack 逻辑层与 UI 行统一在批 5 全部收口后随批 6 一并退役，同页只改一遍。

## 3. 集成规格（LMC agent 上链）

> ★批 E 施工对表（2026-12-26，案卷 §8.9 终拍修订本节旧口径）：
> ① 构件不再走「assets 内置 + 首启解包」——改**烘焙表表级 `lmc` 块**（bake.js 常量，v0.3.0 实测 sha1 `47962d5a…`/1,404,999B），安装期由 MinecraftDownloader 按 LmcGate 闸门挂下载任务落 libraries 池（GitHub 直链不走 BMCL 镜像）；
> ② `-javaagent` 路径=池绝对路径（`LmcGate.poolFileOf` 坐标推导，两消费点单一事实源），非 filesDir；`diag=` 不传（诊断腿不进产品链）；`mode=zh` 实证仅为 banner 标记位（L10n.java L171 无行为分支）；
> ③ 语言面 v0.3.0=**26 语**（旧口径 21 语作废；zh_CN/zh_TW/lzh+23，LmcLanguage 枚举与 LMC 仓 dicts 清单同源钉死）；
> ④ 「版本参数传家族名」**作废**——agent HEAD 无 `version=` 参数（路由全在 FrTransformer 形状探测）；闸门=启动器侧 `LmcGate` 家族白名单谓词（id+type 结构化字段，1.0 桶走 GameVersionNumber 数值比较，非 id 字符串比较）；
> ⑤ 版本 json 的 libraries **不加** LMC 条目（jar 经 json 条目会进 LW URLs 造双副本，classpath 卫生从源头断）——只挂文件下载任务 + LaunchArgs 末位手工装配；末位装配序/重试保旗标纪律照旧执行。
> ⑥ ★UI 拍板（2026-12-26 用户改案）：设置页=游戏设置页独立卡组（首卡组下方），`EnumSettingsCard` 三档圆选择（**关闭 / 跟随启动器语言 / 自定义**），自定义档下挂 26 语折页（`ListSettingsCard`，默认简体中文、语言键恒非空）——§6 决策 3「跟随系统」语义升级为**跟随启动器语言**（启动器自身处跟随系统档时才落系统 locale 兜底）；下载判档按 `lmcMode≠OFF`（FOLLOW_LAUNCHER 落无词典语言仍进池，切语言免重装）。

- **构件**：`lmc-agent.jar`（fat，~1.2MB）入 `assets/game/`，首启解到 filesDir（照 MioLibPatcher 模式，我们自家代码可控）。GPL-3.0 兼容 ✓，发版需附 LMC 源码获取途径（THIRD_PARTY_NOTICES 加条）。
- **参数**：`-javaagent:<filesDir>/lmc-agent.jar=lang=<语言码>,mode=zh,log=<filesDir>/debug/lmc-miss.tsv,diag=<debug构建开关>`
- **★21 语面定位**（LMC v0.2.3 起 fat jar 内置 zh_CN/zh_TW/lzh+18 语，各面 925~964 行）：本集成不是「汉化开关」而是**远古版本地化引擎**——设置项=语言选择器（`off/跟随系统/21 语直选`），启动时按系统语言→`lang=` 映射（Seashore 现成三语名称串的 locale 基建顺势扩表）；Unicode 腿由 agent 按语面自动处理（拉丁面自动开、非拉丁默认关，用户裁决 2026-12-12 已内置），启动器零干预。
- **★版本参数传家族名**（b1.7.x / a1.2.x…），精确版本号会 premain 抛异常 → **JVM abort**（§12 血案 + 本案卷再证：本捆绑 JRE8 对 premain 异常零容忍）。Seashore 版本表已有 category/家族字段，映射现成。
- **旗标装配序**：LMC 放启动参数**末位**（宿主自有 agent 之后）；Seashore 自家启动链可控，无 QCL 重试丢旗标问题——但**重试路径（若有）必须保留旗标**，作为本仓回归项。
- **classpath 卫生**：agent jar **不得**混进游戏 `-cp`/LW URLs——LaunchClassLoader 子优先会造空副本（案③双 L10n 副本教训，LMC T6 已自愈，但我们从源头避免）。装配处加断言/审查。
- **环境硬约束备忘**（全部来自 AVD 实证）：本 JRE 禁 retransformable transformer；`getAllLoadedClasses` 在 ART 上极慢（诊断腿别依赖）；`/sdcard` FUSE 路径 agent 加载已证可行，但 filesDir 更稳。

## 4. 验收面（AVD 主力台，现场即插即验）

1. **b1.7.3**：banner 链 `L10N|premain → FR|sj → VERIFIED`，中文上屏（LMC 措辞），字形无错位（LMC 页集接管——注意：无 QCL 补丁态时 LMC glyph 腿应自装，验 `glyph=on` 路径）。
2. **a1.2.0**（alpha 带）：T2 守卫路存活 + 类常量烘焙态不再存在（我们不注入它），LMC 全量接管。
3. **c0.0.14a_08 / 0.0.14a_08**（classic 带）+ **inf-20100618**（indev 存读档回归，别破信箱桥）。
4. **QCL 覆盖外版本**（如 pc-132011/rd-* 任选）：LMC 独家汉化的立项正脸场景。
5. 关开关回归：纯英文零痕迹、零旗标。
6. miss 表落盘 + 设置页开关持久化。

## 5. 风险与挂账

- **LMC 版本表覆盖度**：agent 侧混淆名/家族表须覆盖 Seashore 全 258 版清单（LMC 仓 Phase 2 账）；集成前抽验三带代表版即可，长尾随 LMC 迭代。
- **字形腿 Android 首验**：~~处女地预警~~ **已应验（2026-12-17 案卷㉞）→ 已修复并复验 PASS（同日晚）**：FCL×LMC 实机 glyph=on 首跑全屏文字消失（T8 缺陷，LMC 侧修）；T8 件双带复跑中文上屏+glyph-bind+页上传全绿（案卷㉞实录）。**批 6 开闸前置已清**，Seashore 侧等批 5 收口后动工。
- **启动等待页/崩溃界面**：agent 相关故障的可见性（premain 异常=abort 无 hs_err，靠 native log 兜底——§12 已录）。
- 上游 QCL 通报（cn 无真 OFF + 重试丢旗标）走 LMC 案卷 T3，不占本仓工。
- 提交纪律照旧：`feat(phase1.5):`/`chore(phase1.5):` 分笔，★注释，build.ps1→装机→AVD 逐项→拍板。

## 6. 决策记录（2026-12-17 拍板）

1. 批号归属：**独立批 6**——loader 收窄/快照识别 cherry-pick（QCL v1.7.0 来源）不并批，另起候批待拍。
2. agent 构件：**APK 内置**——`lmc-agent.jar` 入 `assets/game/`，首启解到 filesDir（+1.2MB，离线可用）。
3. 选择器默认值：**跟随系统语言**——locale→21 语面映射，zh 系自动中文；批 6 落地时设置页已是批 5b 重做形态，分组顺势嵌入。
4. 退役时机：**等批 5 全部收口再动**——LegacyChinesePack 逻辑层与 UI 行都在批 6 一并退役，批 5 期间设置页零改动。

→ 排程结论：批 6 工单已定稿但**排队在批 5 收口之后**；当前关键路径回到批 5。
