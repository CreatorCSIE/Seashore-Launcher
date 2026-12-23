# 工单：Bug6-Bug9 新案批（2026-12-23 用户汇报，立案待诊）

> 分诊约定：延续「Zink 预言机」模式——Zink 下不复现 ⇒ gl4es/兼容层锅；两底座都复现 ⇒ 才查游戏侧/启动器层。

## Bug6：inf-20100630 启动 StackOverflow（inf-20100629 则 freeze）——已改判结案（根因=AppletLauncher 双开，见文末「改判轮」；原「AWT 死锁+双线程竞态」为下游机制）

- 版本：装机件为 `inf-20100630-1835` 与 `inf-20100629`（真机 versions/ 实测，注意与 unlist_versions.json 的 `inf-20100630-1/-2` 命名不同，装机走的是烘焙表 id）；
- 源码面修正：分析仓实际已有 src-minecraft-infdev-20100629 / -20100630-1 / -20100630-2 源码树+client.tiny（早前「无源码树」记录作废）；实装 jar 已拉取（原 research/bug6-forensics/inf20100630-1835.jar，javap 行号表核对过；2026-12-24 取证清理时删除，可经烘焙表 url 重取：files.betacraft.uk/launcher/assets/versions/inf-20100630-1835.jar）。

### 定罪证据链（2026-12-23 21:38 实机 freeze，SIGQUIT 线程 dump：research/bug6-forensics/inf20100630-freeze-run.log L283+）

1. **死锁三角**（dump 直接证据）：
   - `Minecraft main thread #18`：`aw.run(SourceFile:527)`（= startGame catch → `displayUnexpectedThrowable("Failed to start game")`，javap 行号表偏移 17-28 证实）→ `r.a(SourceFile:44)`（MinecraftAppletImpl 的 removeAll+PanelCrashReport）→ `Container.removeAll` → `s.removeNotify`（CanvasMinecraftApplet）→ `Component.removeNotify` **持有 `Component$AWTTreeLock`** → `CacioComponentPeer.dispose` → `Window.dispose` → `EventQueue.invokeAndWait` 等 EDT；
   - `AWT-EventQueue-0`：执行 `Window$1DisposeAction → Window.removeNotify` **BLOCKED 等同一 AWTTreeLock**（被 #18 持有）→ 互等成环；
   - `Minecraft main thread #16`（原始游戏线程）：`aw.run(SourceFile:544)` = **deawt 注入的 `canvas.setSize(dW,dH)`**（legacyfix DeAwtPatch.java L231，注在 isCloseRequested 调用点后的主循环里）→ BLOCKED 等 AWTTreeLock，陪葬。游戏画面就此冻结。
2. **双「Minecraft main thread」来源**：`MinecraftApplet.shutdown()` 里 `mcThread.join(10000L)` **超时后无条件 `mcThread=null`**（join 不抛异常也置空）；旧线程若被 AWTTreeLock 卡住 10s 未退出，下一次 `CanvasMinecraftApplet.addNotify → startMainThread()` 守卫失效 → 起第二个游戏线程。
3. **触发链**：deawt 重写的 `Display.setParent`（DeAwtPatch L289-304）做 `frame.setVisible(false)` + FrameHider 强隐监听 → Cacio 窗口 hide/removeNotify 翻动（EDT 上持 AWTTreeLock 调 applet.shutdown→join(10s) 阻塞 EDT）→ 与 #16 的 setSize 互锁 → 超时双开 → #18 startGame 再遇 `Display.create` ISE（0629 日志 13:06:07 实锤同款：`IllegalStateException: Display.create() already owned by thread Minecraft main thread`）→ crash-panel removeAll → 终态死锁。
4. **SO 变体**（12:53 那次）：同一窗口翻动风暴的另一种时序——resize 回调链 `PumpEvents→windowSizeCallback→parent.setSize→(Cacio 同步派发)→游戏 resize→Display.update→processMessages→glfwPollEvents` 重入爆栈（HotSpot SOE 栈打印截断只剩 7 帧，throw 点 GLFW.java:1310 callJV(PumpEvents)）。**SO/freeze 二象性=同一竞态**，与本结论自洽。
5. 排除项：gl4es/Zink 预言机不参与——纯 Java/AWT/补丁层；★Seashore 修复 B/C/D 非锁持有者，非本案根因（但回调里的 parent.setSize 属同族重入面，修时应避免加宽）。
6. **deawt 态澄清（用户质询轮）**：本案非「deawt.disable 态」也非启动参数错——LegacyInstall.kt L79-83 设计：AppletLauncher 形态恒不传 `-Dlf.deawt.disable`（§8.12 黑屏实证），0618/0629/0630 日志均 `deawt - Applied`。「DeAWT 默认关」(§8.1) 仅对 main-class 形态成立。
7. **0618 存活真因（结构差异，非时序运气）**：0618 同样双开+ISE（zink-inf20100618-game.log L218，线程 B create 抛 ISE），但其 run() 启动块 catch(Exception) 走 `printStackTrace + JOptionPane.showMessageDialog + return`（0618 Minecraft.java L308-311）——线程 B 停尸于隐形模态/退出，**从不持 AWTTreeLock**，线程 A 独占上下文活得好好的（L225 起 GL 信息继续打印=线程 A）。0630 重构后启动块改 startGame catch→`displayUnexpectedThrowable→mainFrame.removeAll()`（aw.run:527→r.a:44），removeAll 持 AWTTreeLock 跨 `Window.dispose→invokeAndWait`=**确定性死锁环**（frame displayable 即必死，非概率竞态）。0629 同构（待 dump 复核，日志 L263 已有同款 ISE）。
8. viewport-seed A/B 终判（21:48 轮，inf20100630-noseed-dump.log）：`-Dlf.viewport-seed.disable=true` 生效（patch 列表已无 seed），**死锁 dump 与 seed-on 轮逐帧一致**（527/544 行号不变）→ viewport-seed 彻底无罪（连放大器都不是）；#16 的 setSize 来自 deawt 注入本身（两轮一致），与 seed 无关。
9. deawt 态终确认：本轮日志 `deawt - Applied`，JVM Args 无 deawt.disable；AppletLauncher 形态设计性强制开 DeAWT（LegacyInstall L79-83，§8.12 黑屏实证），dump 中 aw.run:544 的注入 setSize 为运行时铁证。「不用 DeAWT」仅对 main-class 形态成立。修复方案 A+B 在 deawt-applied 态内实施，方向不变。

### 桌面端为何无害（用户质询轮 2，已实证）
- 设备实装 cacio-shared-1.10-SNAPSHOT 反汇编（research/bug6-forensics/cacio-peer-javap.txt L257-278）：`CacioComponentPeer.dispose` L229-234 = `platformWindow.dispose(); if (proxy!=null) proxy.dispose(); CacioToolkit.disposePeer(...)`；`ProxyWindow extends java.awt.Window` 且不覆写 dispose（javap 已证）→ 行 231 的 `proxy.dispose()` 直接派发 `java.awt.Window.dispose`，与 dump 帧吻合。
- 桌面 JDK：canvas peer dispose 只销自身 native peer，**不级联 Window.dispose** → 无 invokeAndWait 环节，removeAll 从游戏线程跑也安全；浏览器/启动器 applet 生命周期又常在 EDT（doDispose 内联分支）。
- 结论：0630 teardown 的锁序错误在桌面是「潜伏无害」，Cacio 的「组件=真窗口」建模把 peer dispose 级联成 Window.dispose，**在 Android 上必死**。锅=游戏 teardown 线程模型（先天不良）× Cacio peer 级联（引信）；修复面在 legacyfix（A/B），不动 Cacio jar。

### 修复方向（legacyfix 侧，本仓可做）

- A. `displayUnexpectedThrowable`/teardown 的 `removeAll` 改 EDT 执行（invokeLater 包裹），游戏线程不在持 AWTTreeLock 时 invokeAndWait——直接拆死锁环；
- B. `MinecraftApplet.shutdown()`：join 超时后判 `mcThread.isAlive()`，活着则不置空（堵双开）；
- C. （可选）deawt `setParent` 的 `setVisible(false)` 翻动在 Cacio 上评估是否必要，能免则免。
- 验证面：0630/0629 冷启动进主菜单+退出不冻；0618 回归。

## Bug6 改判轮（2026-12-23 22:26-23:33，attic.15 装包验证）——结案

### 改判结论：**根因 = legacyfix AppletLauncher 双开缺陷；原「shutdown join 超时=双开来源」系误判**

1. **装包反证链**：attic.15（Part A/B 运行时确认生效）装机后 0630 仍 crash（22:27 exit / 22:43 SIGSEGV）；23:03 轮 Part C 命中（`neutralized in s`，修掉初版 7 字节偏移 bug 后）仍 ISE——A/B/C 全开都拦不住，说明线程 B 来源不在 teardown 侧。
2. **真凶现形**：游戏日志 applet 参数读取成双（两实例各跑 init）但 `Main:` 仅一条 → [AppletLauncher.launch()](file:///E:/4k/github-projects/legacyfix-attic/common/src/main/java/uk/betacraft/legacyfix/applet/AppletLauncher.java) 的 fall-through：`--appletClass` 显式 launchEntry 成功后不 return，继续落入候选循环对同类再 launchEntry；而 `AppletFrame.launch()` 自上游 decd643 起就是非阻塞的（init/start 即返回，DeAWT 态连 setVisible 都跳过）。`mcThread` 是 per-instance 字段，实例级守卫天然拦不住跨实例双开。
3. **上游定性**：潜伏设计缺陷（fall-through 隐含「launchEntry 阻塞」假设，与实现矛盾）。上游从未触发：`--appletClass` 实际只用于候选表外的类（循环空转 ClassNotFound，不起第二实例）。桌面端同样零免疫——真双开照样被 exitAfterRun `System.exit(0)` 连坐，「桌面容忍」实为「没人走过这条路」。
4. **★Seashore 引信**：烘焙模板给 applet 形态无条件注入 `--appletClass`（[LegacyInstall L75](file:///e:/4k/github-projects/Seashore-Launcher/ZalithLauncher/src/main/java/com/seashore/launcher/game/download/game/LegacyInstall.kt#L75)），infdev 族取值恰=候选[0] → 每次启动必双开。不能反向撤参数：烘焙表 `com.mojang.rubydung.RubyDung`/`com.mojang.minecraft.RubyDung`/`"M"` 条目依赖显式指名。
5. **判决实验（两轮对照）**：
   - 23:08 轮（双开修复+A/B/C）：0630 正常进游戏，autosave/皮肤全绿，SIGQUIT dump「Minecraft main thread」恰 1；
   - 23:33 对照轮（`-Dlf.edtTeardown.disable=true`，只留双开修复）：**同样正常**——翻动风暴独立致死推演被否（hide 路径不级联 canvas removeNotify，removeNotify 仅 dispose 触发；原 EDT 边实为 B 的 crash-panel dispose 链牵出）。
6. **原定罪修正**：死锁三角/0618 幸存机制/Cacio peer 级联分析仍成立；唯「双开来源=shutdown join 超时置空」改判为「AppletLauncher 双开」。A/B/C 定位降级为下游伤害防护（B 场景真实存在但非本案线程 B 来源）。
7. **病态版本下界=inf-20100624（源码树普查实证，用户质询轮 3）**：startup catch 从 `JOptionPane`（停尸无害）切到 `displayUnexpectedThrowable`（removeAll+PanelCrashReport+validate，持树锁跨 invokeAndWait）发生在 0618→0624 之间——分析仓 13 个 ≤0618 infdev 树全部 dUT=0/JOpt=2，6 个 ≥0624 树（0624/0625-1/0625-2/0627/0629/0630-1/0630-2）全部 dUT=3/JOpt=0；0624 `MinecraftAppletImpl.displayUnexpectedThrowable` 与 0630 `r.a` 同形。推论：双开病态队列=烘焙表 infdev 0624+ 七条；classic/indev/早期 infdev 的 B 系无害停尸（0618 幸存非特例而是全族常态）；Part A 形状门天然覆盖 0624+ 全队列。

### 发版决议（用户拍板）

- **attic.16 = AppletLauncher 双开修复 + Part A（crash panel 转 EDT，崩溃 UX 保险：防真 crash 时 freeze 成整 UI 死锁）；Part B/C 撤除**。
- 本轮不在 legacyfix 仓落码（工作区现存未提交改动：EdtTeardownPatch Part C + AppletLauncher 修复，发版时按决议取舍——AppletLauncher 修复保留，Part C 撤除）。
- 发版后：重钉烘焙表（legacyfix 版本/sha1/size/url），真机还原正式件。

### 设备残留态（O7QCBIZLBMQOUSLB，发版前勿动）

- `libraries/uk/betacraft/legacyfix/26.12-attic.15/legacyfix-26.12-attic.15.jar` = 测试件（sha `317edf0c…`/1140425，双开修复+A/B/C 全量）；官方件备份 `*.bak`/`*.offcial.bak2`；
- 0630/0629 两份 version json 的 legacyfix 条目已改钉测试件 sha/size（0629 顺带从 attic.14 切到 attic.15）；两版 version.config：`jvmArgs=""`、`skipGameIntegrityCheck=ENABLE`（保测试件不被重下载）；
- **注意**：若手动关 skip 或重装，launcher 会按烘焙表重下官方件（无修复版）→ 0630/0629 回到必崩态。

### 未闭环项

- 0630 正常退出面、**0629 冷启动+退出、0618 回归**——待在测试件（或 .16 件）上补跑；
- 0629 原日志仅 ISE 旁证，无 freeze dump 复核（原工单第 7 条待办），改判后优先级降低（同根因）。

## Bug7：a1.0.1_01 等 alpha 资产下载死循环（启动器层）

- 症状：下载时反复重新下载、始终不成功；用户定性「启动器层问题」；
- **线索修正（2012-12-23 adb 准备轮）**：早前记的 `AssetVerify/AssetIndex 无映射表` 日志串经全面核查**不可靠**——zink-inf20100618-game.log 里并无这些行，且字符串在 legacyfix-attic.14 jar 全量解包扫描、Seashore-Launcher/legacyfix-attic/Attic-Minecraft-Launcher/LegacyLauncher 四仓源码 grep 均零命中（疑为压缩转写失真）。作废该假设链，以实机复现取证为准；
- 真机现状（O7QCBIZLBMQOUSLB）：versions/ 无 a1.0.1_01（从未装成）；assets/indexes 有 a1.0.14.json/20100212/20100607/pre-1.6 等；legacyfix attic.13+.14 jar 在 libraries/uk/betacraft/legacyfix/；
- 待办：①真机重下一轮 a1.0.1_01，同步抓 launcher logcat（非 game.log）钉「反复重下」的具体文件与触发点；②对账 assets/objects 落盘清单 vs 索引需求；③普查受影响索引集合（alpha 全族?）。

### 定罪轮（2026-12-23 23:49 实机取证，logcat-a101.txt）——根因=空串 sha1 被 FileSink 当真实校验

1. **取证链**：`TaskBatch: reusable=751 pending=2`（资产面全绿，仅 a1.0.1_01.jar + legacyfix jar 待下）→ a1.0.1_01.jar 5 轮 `Download started`、4 次失败，异常恒为 `ChecksumMismatchException: Checksum mismatch (SHA-1): expected=, actual=02c57723da508aab36455782904bfd6e3e1023e6`——**expected 为空串**：传输全程成功，收尾校验拿 `""` 比对必然失败 → 临时件删除 → 整批重来 → 用户感知「反复重下、始终不成功」；
2. **空串来源**：烘焙表 a1.0.1_01 条目 `jar` 无 sha1 字段 → LegacyInstall L103 `entry.jar.sha1.orEmpty()` 把模板 `__CLIENT_SHA1__` 替换成空串 → 生成的版本 json `"sha1": ""` → DownloadTask(sha1="") → FileSink.finish `if (expectedChecksum != null)` 判定成立（`"" != null`）走校验分支；
3. **语义分裂点**：跳过判定 DownloadTask.existingFileValid 用 `sha1.isNullOrBlank()`（空=不校验、放行），落盘校验 FileSink 用 `!= null`（空=校验、必死）——两层对空串语义相反；
4. **影响面普查**：烘焙表 287 条中 **137 条缺 jar.sha1**（alpha/beta 全族、1.5.2 前快照、2.0 demo 等，见 legacy_version_archive.json），203 条缺 jar.size——凡装这些版本必现死循环；
5. **「下载大小超过 total」伴生症状**：jar.size=-1 → 分母不登记该文件字节，传输期分子持续累加（失败回滚亦走分子负增量），采样窗口内分子可瞬时越过分母——显示层症状，随根因修复自然收敛，不单独立案；
6. **排除项**：Fetcher `RESTART_FREE` 的 `retryLimit++` 不消耗重试嫌疑（静态曾列头号疑点）本案无罪——日志无 416/续传不符，循环由校验失败+外层重试驱动；但该疑点作为潜在风险仍建议另行评估设上限；
7. legacyfix jar（有 sha1）单轮下成，无异常——对照组自洽。

### 修复轮（2026-12-24 00:00-00:30，A+B 已实施）

- **哈希源（用户指定）**：betacraft v2 清单 `https://files.betacraft.uk/launcher/v2/assets/jsons/`（ImprovedJsons v1.0.0，2026-06-07 版）；
- **A（代码）**：[FileSink.kt](file:///e:/4k/github-projects/Seashore-Launcher/ZalithLauncher/src/main/java/com/seashore/launcher/game/download/engine/FileSink.kt#L44-L53) 构造里空串 sha1 归一为 null，与 existingFileValid 语义对齐——防未来任何空哈希数据再引爆；
  - **fail-open 逃生门处置（用户质询轮，方案 2）**：归一为「不校验」是有意的 fail-open，构造处对空哈希打 `Logger.warning(TAG, "Blank checksum provided for ...; integrity check skipped")` 留痕——缺哈希数据可从日志审计，不静默裸奔；
  - 数据纯度复核：v2 仅作烘焙期索引/交叉验证，写入表的 sha1/size 全部经烘焙表原 url 实测/HEAD 复核（287/287 Content-Length 一致），运行时零新增源依赖；
- **B（数据）**：
  - 125 条：v2 同名清单直接给出 sha1+size；**137 条全部以烘焙表原 url 实测下载算哈希为准**，v2 值仅交叉验证（0 不一致，含 a1.0.1_01 与真机日志实测哈希逐字吻合）；
  - 12 条 v2 404 的靠「下载原 jar 自算 sha1 → 全量拉 313 条 v2 json 建哈希反查表」精确对账，**12/12 命中**（含用户预判 a1.2.0→a1.2.0-2057、b1.6-test_build_3→b1.6-tb3，及 b1.3-pcgamer_demo→b1.3-demo、b1.9-pre4-1434→b1.9-pre4-1435、12w32a-1533→12w32a-1532、13w02a-110047→13w02a-whitetexturefix 等改名/差分钟变体，见 v2-match-results.json）；
  - 66 条有 sha1 缺 size 的从 v2 补 size（sha1 复核 0 不符），b1.0.2 经 b1.0.2-0841 验证官方哈希一致后补齐；
  - **终态：287/287 全有 sha1+size**，烘焙表 url 一律未动（只补哈希与大小）；
- 脚本存档：research/bug7-forensics/{v2-probe.js, v2-probe-results.json, v2-match.js, v2-match-results.json, v2-backfill.js, v2-fill-size.js}；
- C（RESTART_FREE 循环上限）未做，留作独立加固项；
- 验证面：下载引擎单测（BatchDownloader/Fetcher/Stats 四套）**两轮全绿**（FileSink 归一后一轮、加 warning 后一轮）；真机重装 a1.0.1_01 待新 APK（携带 .16 烘焙表+补钉数据+FileSink 修复）。

### Bug6~7 结账与提交（待真机验收后执行）

- 待提交面（当前工作区）：
  - Bug6：legacy_version_archive.json + tools/legacy_bake/bake.js 改钉 attic.16（双开修复+Part A 件）；
  - Bug7：FileSink.kt（空哈希归一+warning）、legacy_version_archive.json（137 sha1 + 67 size 补钉）、本工单；
  - research/bug7-forensics/ 取证脚本与结果按需保留（工单已引用）；
- 真机验收清单（新 APK）——**2026-12-24 00:20-00:55 全部通过**：①a1.0.1_01 一次装成、无 ChecksumMismatch 循环（logcat-verify.txt 零失败，versions/ 落盘 jar+json，legacyfix=attic.16 实锤）✓；②进度不再超 total（size 全量补齐+HEAD 287/287 一致）✓；③0630/0629 冷启动进主菜单+退出不冻 ✓（注：首轮 0629「crash」系旧 .15 手工钉件未刷新的预期旧案，清 json 重装 .16 后通过）；④0618 回归通过（.16 装机态）✓。附带发现两条另立：TaskBatch 复用计数致 Completed-count mismatch 假阳性 warning；LegacyArchive 热更新 12w18a/19a/21a unmapped launch-method "DL_12w18a_19a" 跳过；
- 设备残留清理（验收同批处理）：attic.15 测试件目录、0630/0629 json 钉 317edf0c sha 的手工改动（新烘焙表应覆盖）、skipGameIntegrityCheck=ENABLE 恢复默认、jvmArgs="" 复原、*.bak/*.offcial.bak2 备份件处置；
- **后续待办（用户提出，另案，红线已核实）**：ZL2 README L53-54（GPLv3 §7(c) 附加条款）原文=「修改版本**名称**不得包含 ZalithLauncher 或缩写 ZL，不得使用易混淆近似名」；另 L13 作者点名有人冒名建站牟利，名义敏感度高。合规现状：分发名 `launcher_name=SeashoreLauncher`（gradle.properties L3）→ manifest label/APK 文件名/包名 com.seashore.launcher 全合规；源码 `Zalith Launcher 2` 版权头**必须保留**（§7(b)，上游 L58 反向红线）；残余仅内部标识（`AppTheme.ZalithLauncher` 主题名、`ZL*` 类名、模块目录 `ZalithLauncher/`）——严格讲不在 7(c)「程序名称」射程内。目录更名属彻底去歧义的谨慎项，非强制义务；若做，涉及 settings.gradle 模块名、gradle 路径引用、README/脚本，另立卷。

## Bug8：inf-20100618 立体云贴图错位（gl4es 有病，Zink 无）

- 定性：Zink 预言机已跑——仅 gl4es 复现 ⇒ 渲染器锅，转交渲染侧流程（Bug3 模式）；
- 嫌疑面（gl4es FPE/纹理路径）：云层 `glTranslatef` 动画偏移 + 纹理坐标滚动组合下，FPE 顶点变换精度/矩阵栈仿真偏差；或云纹理（far.png/clouds 半透明）NPOT/列表路径残留（Bug3 同族第二现场——查 0618 云是否也在 display list 内贴纹理）；
- 待办：①截图取证（错位形态：整体偏移/拉伸/滚动不同步）；②读 infdev-20100618 云渲染源码（RenderGlobal/SkyRenderer 前身）定提交路径；③按 Bug3 流程立渲染侧子卷。

## Bug9：inf-20100618 下雪粒子下落抖动（gl4es 相关，Zink 无）

- 定性：同上，gl4es 独有；
- 嫌疑面：粒子=立即模式小 quad，抖动（不平滑）典型根因：①FPE 顶点→窗口坐标舍入路径（gl4es CPU 侧 float→fixed 量化？）；②时间驱动位移的精度损失（partialTick 混入顶点前的量化）；③vsync/双缓冲时序（但 Zink 同帧率下平滑，排除显示端）；
- 待办：①录屏/连拍取证抖动幅度与频率（整像素跳 vs 亚像素抖）；②对照 gl4es FPE shader 顶点路径与 CPU 路径开关（LEGACYHINT/FPE 相关环境变量试验）；③并入渲染侧子卷。

## 立案状态

- Bug6：已结案（根因=AppletLauncher 双开；.16 已发版，改钉完成，回归面待新 APK 补跑）；
- Bug7：定罪+修复完成（空串 sha1 死循环；A 代码+B 数据），单测两轮全绿，待真机验收后与 Bug6 一并提交；
- Bug8/9 不变；
- 原「Bug6/7：启动器侧主责，本仓排查」仍成立。
- Bug8/9：渲染器侧主责（gl4es），定罪链在本卷做（源码+取证），修复转交渲染侧（同 Bug3 流程）；
- 优先级建议：Bug7（装机可用性）> Bug6（版本面）> Bug8 > Bug9。
