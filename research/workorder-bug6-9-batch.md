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
- **源码树定罪轮（2026-12-24，src-minecraft-infdev-20100618）**：
  - 云渲染=`RenderGlobal.renderClouds` L599-744。**fancy 路径专属面**：TMU1 `/fluff.png` + `glTexGen(OBJECT_LINEAR)`（S=dot(v,(1,0,0,0))、T=dot(v,(0,0,1,0))，L619-622）+ **纹理矩阵滚动**（`glMatrixMode(GL_TEXTURE)`+scale 0.25+translate(d24,d26)，L626-630）；TMU0 `/clouds.png` 走普通顶点 UV；另有 `glColorMask(false)` 深度预 pass 两段式；
  - **fast 路径（L745+）三者全无**（无 TMU1/texgen/texmat）——**用户实测 FAST 正常 ⇒ 罪面锁定 fancy 专属子系统**；
  - gl4es 侧静态排查：fpe_shader.c L628-743 texgen+texmat codegen 数学自洽（OBJLINEAR 用 gl_Vertex 点乘平面、texmat 乘后除 q 正确）；fpe.c L1238-1252 texmat uniform 按 TMU 更新（getTexMat(i)）无明显洞；
  - 剩余嫌疑面（渲染侧接手）：①ObjectPlane uniform 的跟踪/更新（glTexGen(fv) 记录路径，fpe.c 的 ObjectPlane 侧）；②beginend 即时模式批处理 vs 列表 gen_tex_coords CPU 路径差异；③mediump 精度（同 Bug9，fluff UV 值域小时影响有限）；④glColorMask(false) pass 与 FPE shader 缓存键交互；
  - 零成本实验备选：`LIBGL_NOTEXMAT`（init.c L502）开/关看错位形态变化（需给游戏进程传 env 的通道）。
- 状态：定罪链=Zink 预言机 + FAST/FANCY A/B + 子系统映射完成，**可转渲染侧立案细查**。

## Bug9：a1.1.2_01 雪粒子下落不平滑（阶梯式）（gl4es 相关，Zink 无）

- **主体修正（2026-12-24 用户，三轮）**：①版本=**a1.1.2_01**（非 0618）；②现象=「下落不平滑」规律**阶梯跳格**（非随机抖）；③「独立方片」=`/snow.png` 白点图案在 UV 滚动中的视觉（quad 本身是静止格柱，不是 EntityFX 粒子）；与 fancy/fast 无关（b14 半径 5/10，不改动画机制）；
- **真实路径（src-minecraft-alpha-v1.1.2 EntityRenderer.renderSnow L431-491）**：`t = i18*2/8 + f22*2 + f24`，`f22=(rendererUpdateCount&511 + partialTick)/512`——下落动画=**UV 滚动**，每 tick 增量 2/512≈0.0039，UV 值域≈16-34；
- **头号理论：UV 精度量化**——mediump（10-bit 尾数）在 32 量级 ulp≈0.03 → **~8 tick 才跳一格 = 规律阶梯**，与现象精确吻合；桌面/Zink float32（ulp≈4e-6）增量远大于量化步长 → 平滑。gl4es 嫌疑点：fpe_shader.c texcoord varying 无精度限定（L29/L362/965）；Java→Tessellator→gl4es 顶点流均 float32 无罪；
- **决定性实验（试包已装机）**：`vgpu_precision=1` 强制全 highp 试验版（init.c L717 默认 0→1，★Seashore-debug）——a1.1.2_01 雪生物群系复测：阶梯消失 ⇒ UV 精度定罪（正式修复=精准钉 texcoord 链 highp，非全局）；依旧 ⇒ 精度族排除，转顶点流三点探针（Java 传入/gl4es 存储/重放值）；
- 历史注记：早期「0618 雨幕/EntityRainFX」分析系版本主体搞错，作废；0618 雨幕与 a1.1.2 renderSnow 同属「固定 quad+UV 滚动」家族，理论通用。

### Bug9 定罪收口（2026-12-24，highp 试验包双验证通过）

- **探针实锤**：`[SEA-SNOW]` 每帧首列采样（a1.1.2_01，4395 帧）——输入 t 时序**完全平滑**（Δt≈0.0008/帧，6ms/帧，无停顿段）→ Java/桥接侧无罪，量化在渲染下游；
- **根因（定罪）**：gl4es **FPE 内建着色器源码不含 `#version` 行** → vgpu/shaderconv.c `ReplacePrecisionQualifiers` L1528 `doesShaderVersionContainsES`=false **整体跳过精度注入** → 无精度声明的 ESSL100 片元着色器按规范默认 **mediump** → `fpe_shader.c` L362/L965 无限定符的 `_gl4es_TexCoord_%d` varying 被 mediump 插值量化：雪 t≈17 时 ulp≈0.017 vs 每帧增量 0.0008 → **约 21 帧才走一格 = 规律阶梯**；
- **vgpu_precision=1 试包无效的原因**：该开关在同一个被跳过的函数里（L1580 位于 L1528 早退之后），**FPE 着色器从未被它触及**——非精度族排除，系实验未生效；
- **修复（终版已装机）**：fpe_shader.c VS/FS 两处 texcoord varying 钉 **`varying highp`**（★Seashore 正式注释）；


```diff
--- a/src/gl/fpe_shader.c
+++ b/src/gl/fpe_shader.c
@@ -362 (fpe_VertexShader)
-            sprintf(buff, "varying %s _gl4es_TexCoord_%d;\n", texvecsize[t - 1], i);
+            sprintf(buff, "varying highp %s _gl4es_TexCoord_%d;\n", texvecsize[t - 1], i);  // ★Seashore(FPE着色器无#version, 精度注入被跳过, ESSL100片元默认mediump致UV量化: 钉highp修classic雪阶梯/云错位)
@@ -965 (fpe_FragmentShader)
-            sprintf(buff, "varying %s _gl4es_TexCoord_%d;\n", texvecsize[t - 1], i);
+            sprintf(buff, "varying highp %s _gl4es_TexCoord_%d;\n", texvecsize[t - 1], i);  // ★Seashore(FPE着色器无#version, 精度注入被跳过, ESSL100片元默认mediump致UV量化: 钉highp修classic雪阶梯/云错位)
```

（渲染器工作区已含此改动未 commit；终版 so/APK 即此代码构建。可在工作区直接 commit，或干净树按上 diff 落码。）
- **验证**：用户实测——a1.1.2_01 雪阶梯消失变平滑；**Bug8 云/TMU 纯白面位置错位一并修好**（fluff 的 OBJECT_LINEAR 生成坐标≈世界坐标 ±1024，mediump ulp(1024)=1 → 整格错位，同根同修）；
- **Bug8/9 并案结论**：同根=FPE 着色器缺精度声明 → FS 默认 mediump → texcoord varying 量化。Bug8 的 texgen/texmat 嫌疑面（NOTEXMAT 实验等）不再必要，矩阵跟踪静态核验无罪（matrix.c 按 `texture_matrix[active]` 分 TMU 存储 ✓）。

### Bug8 定罪收口

- 同 Bug9（并案），highp texcoord varying 修复后云错位消失（用户实测，含「纯白贴图面单纯位置错位」场景同修）。

### Bug8 残留：fluff 纹理移动时图案跳动（轻微，2026-12-24 用户报告）

- 形态：**相机移动时** fluff 图案逐帧微跳/抽动，静止不明显；错位主症已被 highp varying 修复；
- 已排除：主 UV varying 量化（已钉 highp）；`vgpu_precision` 族（对 FPE 无效同前）；
- 嫌疑分级（待探针定夺）：
  1. **重放时刻读活状态**：云绘制 batch 进 pending list 后走 listdraw.c `gen_tex_coords` CPU 路（L641-651），texgen 平面/texmat 读的是**重放时刻** glstate 而非调用时刻快照——pending 延迟 flush 时值已前进 → 移动时逐帧错位抖动，静止无差（与「移动才有」吻合度最高）；
  2. **CPU/GPU 双路 texgen 交替**：CPU 路（listdraw）与 shader 路（fpe_shader.c L705 `dot(gl_Vertex, ObjectPlane)`）float32 舍入有微差，移动时两路交替出帧 = 跳动感；探针：draw 时记录所走路径 + 生成 s 首元素时序；
  3. （同族潜在雷，非现行犯）`push_glTexGenfv` 裸指针记录（wrap/gles.h L6820-6828 `a3=params`）：任何版本若在显示列表编译态调 glTexGenfv(GL_OBJECT_PLANE) 即悬垂读——Bug3 同病，建议渲染侧补值拷贝防患；
- 状态：轻微级，定罪链待探针轮；主症已闭环。


#### Bug8 残留探针轮结果（2026-12-24 22:2x，双探针版）

- **排除项（实测）**：`SEA-ZINIT depthbits=24 depthfunc=203(LEQUAL) depthmask=1` ⇒ 深度位宽/函数面干净；`SEA-CMASK` 3000 样本全 `pending=0 act=0x0` ⇒ 云 quad 逐个直绘（GL_QUADS count=4 不入批），glColorMask 不 flush 的时序泄漏对该路径**不可达**；`SEA-ZPIX` 深度回读失败（GL_FLOAT 被拒，未复测）；
- **新头号定罪证据（SEA-FLUFF）〔★2026-12-25 已翻案，见下「终判收口」〕**：`m12≈511.33、m13≈511.40`，而理论 texmat 平移列应为 `0.25·d24≈10.7、0.25·d26≈10.7`（d24=(playerX+scroll)/12≈42.6，player≈(511,507)）——实测 = `d24×12、d26×12`，**MODELVIEW 的 glScalef(12,1,12)（RenderGlobal L653）串进了纹理矩阵**；且 m12 增量 ≈0.0002/帧（理论 0.003/帧）⇒ fluff 实际几乎不滚动——「移动时图案跳动」= clouds 层正常滚 + fluff 层错scale不滚 的相对位移拍频，非真 Z-fighting；
- **机制定位（静态）**：matrix.c 批处理路径——`gl4es_glMultMatrixf` L248-258 在 `list.active` 时把矩阵**累积进单一 `matrix_val`（STAGE_MATRIX），不区分 matrix_mode**；`gl4es_glMatrixMode` L119-125 切模式**不闭合当前 STAGE_MATRIX**；重放时混合矩阵按重放时刻 active TMU 落槽 ⇒ TEXTURE/MODELVIEW 操作跨模式污染。修复方向：矩阵 stage 按 matrix_mode 分段（模式切换即 NewStage），或 pending 期间矩阵操作直写 CPU 栈不走列表累积；
- 附注：`glDepthFunc` 有 `FLUSH_BEGINEND` 而 `glColorMask` 无 flush（潜在雷，本路径不可达，留档）。

#### Bug8 残留终判与结案（2026-12-25，探针轮 3~6）

- **轮2 定罪翻案**：「511=d24×12 污染签名」建立在「玩家在原点附近」的未验证假设上。轮 5 TEXW 探针直读游戏 translate 操作数：`op=(18.25, 2047.98) → res=(4.56, 511.99)`，res=0.25·op 精确——**511 是合法值**（该世界玩家 Z≈24550 远端出生，d26≈2046，游戏侧 wrap 域 [0,2048)）。FLUFF 20978 样本：m12 零跳变、m13 全程仅一处跳变=合法 2048 wrap（Δ=-512 整数纹理周期，设计无缝）⇒ **STAGE_MATRIX 记录/重放/归属链无罪**（轮3 glActiveTexture 批记录期即时推进 tmu 的修复语义正确，保留）；
- **真根因（轮 6 定罪）**：FPE **顶点着色器 mediump 局部变量量化**。shaderconv.c `wanthighp=!fpeShader` → FPE 着色器头注入 `precision mediump float;`；fpe_shader.c buildVertexShader 的 `vec4 tmp_tex;`/`vec4 tmp_tcoor;` 无限定落 fp16。云 texmat 平移列≈512 处 **fp16 ulp=0.5**：`tmp_tex = highp_texmat × tcoor` 运算 highp 但存 mediump 变量即量化 → fluff UV 半纹理级步进 → 移动错位、跨量化边界「反弹」。既有 varying 钉 highp（Bug9 修复）只覆盖插值段，量化发生在更早的顶点局部变量——解释 classic 雪阶梯已修而 0618 fancy 残留、近原点无症、fancy 专属三特征全自洽；
- **修复（★Seashore(Bug8)）**：fpe_shader.c `tmp_tcoor`/`tmp_tex` 钉 `highp`；post-fix 日志（latest_game_r6_postfix.log）复验状态链仍干净 + 用户肉眼复验 0618 fancy 移动云图案平滑，跳动消失 ⇒ **Bug8 残留结案**；
- 全部 ★Seashore-debug 探针（drawing.c SEA-BUILD/SEA-FLUFF+include、matrix.c SEA-TEXW×2）已清，终版 so+APK 装机 Success；取证链全卷：debug-bug8-fluff-bounce.md（结案后删）。

## 立案状态

- Bug6：结案+提交（7f6c5dc）——.16 发版改钉，真机 0630/0629/0618 三版本 .16 态回归全过（0629 首轮假警报=旧 .15 手工钉件，清装机态重走即绿）；
- Bug7：结案+提交（7f6c5dc）——空串 sha1 死循环，A（FileSink 归一+fail-open warning）+B（287/287 补钉 sha1/size，v2 交叉 0 不符），真机 a1.0.1_01 一次装成、进度超 total 根除；
- Bug8/9 不变；
- 原「Bug6/7：启动器侧主责，本仓排查」仍成立。
- Bug8/9：渲染器侧主责（gl4es），定罪链在本卷做（源码+取证），修复转交渲染侧（同 Bug3 流程）；
- 优先级建议：Bug7（装机可用性）> Bug6（版本面）> Bug8 > Bug9。

---

## 第二线盘查卷（2026-12-24，ZL2 渲染器真机矩阵 + Mesa/Zink/MobileGlues 仓库版图）

### 真机矩阵（用户实测，联发科/Mali-G610 平台）

| 渲染器 | 结果 | 判读 |
|---|---|---|
| MobileGlues 内置 | ⚠️ 短程能跑（GL4.0 对老版本可用），有性能损耗+**GPU 慢漏**；0618 特例=10-20s OOM（见 Bug10） | 内置件 SFPEW 默认开（`supportsSfpewByDefault=true`）= 老版本兼容来源；唯一「GL4.0+全系」现成件；**LGPL-2.1 开源可修**（早前「闭源」系误判已更正） |
| VirGL | ❌ 全系灰屏 | **预期内**：virtio-gpu 是 VM guest 驱动，真机无 host，不立案 |
| Freedreno | ⚠️ 能跑，进世界 JVM 级崩溃 | **预期内**：Adreno 专属驱动 × 联发科 Mali 平台错配（与「Adreno 需 Turnip」同族谱），不立案 |
| Panfrost | ⚠️ 能跑，损耗≈Zink | **关键对照**：同属 Mesa 栈，损耗同源 = Mesa GL-on-Vulkan 在 Mali 的架构层固有成本，非 Kopper shim 或 23.0.4 基线特有 |
| MobileGlues 外置 | ❌ 需开 SFPEW，性能低下+纹理泄露/偏移+垃圾色 | 格式转换层失配典型症状，此路线判死——**★判死成色存疑（2026-12-24 版本带复核）**：设备实装插件=**1.3.4**（versionCode 1340，2026-05-14 更件，2025-04-25 首装），落后三代（1.3.5/2.0.0/2.0.1.1）；而内置件=2.0.1 代——**外置行的烂症状测在旧代上，判死需在 2.0.1.1 插件复测后才能钉死** |

**SFPEW 口径修正**：早前 QCL 记录「MG 插件跑 0618 黑屏（GL1.x 固定管线不被转译）」系**未开 SFPEW** 态；开了即外置行现象（能跑但烂）。三态自洽：黑屏（无 SFPEW）→ 带伤能跑（外置 SFPEW）→ 相对最稳（内置全托管配置）。**注**：三态对照里「外置 vs 内置」混着 1.3.4 vs 2.0.1 的版本差（双变量），「内置相对最稳」暂不能全记在托管模式头上——待外置吃 2.0.1.1 复测拆变量。

### Bug10 立案：内置 MG × 0618 = GPU 对象泄漏 OOM（2026-12-24 实机三轮取证）

- **★2026-12-25 移出成独立卷**：全卷（立案取证/A-B-C 隔离/C++ 静态审计第一轮/内置件版本对账/纪律与缓解）见 `workorder-bug10-mg-gpu-leak.md`，后续过账以新卷为准。

### 仓库版图（第二线施工地图）

- **Zink/Kopper 本体 = Mesa 上游**（gitlab.freedesktop.org/mesa/mesa；`src/gallium/drivers/zink` + EGL kopper 后端已上游化，Haiku patchset 为旁证）；
- **Android 预制件线**：PojavLauncherTeam/osmesa-zink-builder（OSMesa+Zink 构建 CI 壳，产物形态与 components 注入面对齐）；FCL 走 `kopper-zink-release.aar` 打包件；我们/ZL2 的 `libglxshim.so+libEGL_mesa.so` 同谱系，设备实锤 **Mesa 23.0.4**；
- **姊妹项目 MobileGL（`MobileGL-Dev/MobileGL`，LGPL-3.0，「为何没人接入」案）**：同团队的重型全实现——桌面 **GL 4.6 Core** 完整状态机+双后端（Espryt=DirectGLES 默认 / **Magma=DirectVulkan**）+ MG_Pipe/MG_Remote 分进程渲染（甚至 TCP 远端出图、GBM/dma-buf、Windows/macOS 面）。**并非无人接入**：用户指南实证 ①存在内置 MobileGL 的 FCL 构建；②兼容 FCL 渲染器插件格式（`setup/android-plugin.md`），接入面与 MG 插件位同型。冷门真因：**零预编译件**（「ships no prebuilt binaries」，文档命令还钉在 `feat/disaggregated` 开发分支=移动靶）、定位是通用驱动研究项目而非 Minecraft 成品（无 MG 那套 config.json/ANGLE/FSR/multidraw 降级启动器接口面）、Minecraft 场景 MG 已够用。**对我方价值**：Magma 后端=Mali 上 GL-on-Vulkan 的**另一条实现**（与 Mesa zink 第二线同架构族，且出自熟 Mali 坑的团队）——第二线预探清单+1；Bug10 插桩件若审出 MG 固有病，MobileGL-Espryt 可作换引擎备胎候选。
- **MobileGlues 三路径**：官方 = MobileGL-Dev 引擎（源码仓 LGPL-2.1 开源、无 tag；二进制发行在 `MobileGlues-release` 仓，插件 APK=`com.fcl.plugin.mobileglues`，RendererPluginManager L144 探测）；内置 = 同 .so 收编进启动器组件链（版本钉死 + MG_DIR_PATH 全托管 config.json + customGLVersion 3.2~4.6/ANGLE 四态/multidraw 降级链/FSR1 全家桶）；外置 = 插件路线（判死——待 2.0.1.1 插件复测，原判死测在 1.3.4 旧代上）。**授权注记**：内置再分发依赖作者授权，对外分发前查声明。

### 开线判据与修正结论

1. **23.0.4 是血泪钉不是懒惰钉**：社区实证 mesa 24.0.8 modern zink 在 Mali 上 segfault（Termux/Pojav fork 同题帖）——「升基线白捡红利」作废；第二线真命题 = **把 modern zink 修到 Mali 可用+性能可接受**，研究本身即工作；
2. Panfrost≡Zink 损耗同源 ⇒ 开源 Mesa 线性能天花板在架构层，短期无解；
3. 岔路定型：**开源性能解（等/修 Mesa 上游）** vs **闭源现成件（MobileGlues 内置，GL4.0 全系但不可修）**；
4. 施工形态（若开线）：初始只 fork osmesa-zink-builder（Mesa 保持版本指针，升级=改一行）；遇上游没有的 patch 需求才建 seashore-mesa，按当时 tag 切基线；**开线第一查** = builder 的 mesa 源指针指向上游还是 Pojav 自有 fork；
5. 触发条件不变：gl4es 主路线遇到修不动的 GL3.3+ 需求才开线；23.0.4 老件保留当 Zink 预言机基线继续服务分诊。
