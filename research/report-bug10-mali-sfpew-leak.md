# Bug10 调查总结报告：Mali GPU 显存泄漏 × MobileGlues × SFPEW

- **日期**：2026-12-26（run1-21c 收官后）
- **性质**：内部总结版——**暂不提交上游**；素材已按可直接改写为 issue 的结构组织
- **详账**：`research/workorder-bug10-mg-gpu-leak.md`（run1-21c 全矩阵、构建链、判读方法）
- **数据件**：`build-sfpew-exp/sfpew-perf-{0207,0212b,0618,0618fence-alive,0618fence-c}.csv`、`run20-trap-dist.txt`、`run21-fence-injection.patch`、各轮 `run*-logcat.txt`/`run*-gl.txt`

## 1. 结论速览

- **现象**：0618（infinitedev）× MobileGlues 2.0.1 系渲染器 = 游戏启动 ~20-60s 内 GPU 显存失控至 12GB+，被 lowmemorykiller SIGKILL（无 hs_err/tombstone，用户侧误判「native 崩溃」）。
- **泄漏主体**：**libGLES_mali.so 驱动内部**。MG 全部 GL+EGL 可见接口插桩钓子总账仅 ~80MB，与 12GB 漏量零对应物；SFPEW 侧 perf 计数器与 MG 桌面侧调用分布亦零对应物。
- **触发条件（唯二必要）**：①SFPEW 绘制流活跃（关 SFPEW=24s 全程 72MB 平稳）× ②0212/0618 数据形态（a1.1.2 同链 100s+ 平稳）。
- **漏速形态**：恒定 ~300-430MB/s，**∝时间不∝任何调用量**——绘制计数×2.4、帧率÷3.3、ring 缩 16 倍、光栅输出归零，漏速纹丝不动。
- **触发开关（run21 定罪）**：**流内同步对象在场与否**——SFPEW 重放流每 64 笔注入 fence+wait 后 2/2 存活（GL 锯齿 120-320MB，装载峰 3.4-4.3GB 亦被回收），同环境无 fence 对照 28s 照爆 ⇒ **挂账机制定时、退休机制同步**：Mali 只在 sync 强制完成点退休命令流 deferred 分配，零 sync 流永不退休。
- **定性**：Mali 驱动内部泄漏（闭源 blob），但**规避方案已验证存在且落在 SFPEW 侧一行级改动**——出货形态（异步退休）已由 S1 件真机二分定稿（N=64 存活，见 §3b）。

## 2. 案发环境

| 项 | 值 |
|---|---|
| 设备 | 小米（MIUI），Mali GPU，12GB RAM |
| 启动器 | Seashore Launcher debug（内置 MG 2.0.1.Dev1 自编译件 / 插件态并行取证） |
| 渲染器 | MobileGlues 2.0.1 线（源码树=官方 `99c5dbf6` 等价，工具链差 256B） |
| FPE 桥 | SimpleFPEWrapper @`566fb5f`（官方 AAR，LGPL-3.0） |
| 引爆版本 | inf-20100618（下界案另见 §5） |

## 3. 三层解耦证据链（run1-20）

### 层 1：SFPEW API 形态二分（run7-15，源编实验件装机）

| 变量 | 实验 | 结果 |
|---|---|---|
| persistent ring | run7 强制 orphan 回退 | 照爆 |
| orphan churn | run8/9 固定 buffer+SubData | 照爆 |
| BaseVertex 形态 | run10 全改普通 DrawElements（draws×2.4） | 照爆，漏速不变 |
| 同步查询 | run11 ARRAY_BUFFER_BINDING 查询 no-op | 照爆 |
| ring 尺寸 | run14 缩至 1MB/256KB（上传总量仅 65MB） | 照爆 |
| 光栅输出 | run15 cull-all（画面全黑） | 照爆 ⇒ tiler 出局 |
| 帧率 | run2 ÷3.3 | 漏速不变 |
| TexGen 云 | run16 fancyGraphics=false | 照爆 |
| **ANGLE=1** | run12 | **平稳**（但 FPS=2 画面花，不可用）⇒ Mali GLES 直通专属 |

对照组：run4 SFPEW 关=平稳；run5 a1.1.2×SFPEW 开=平稳。

### 层 2：SFPEW perf 计数器（run17-19，SFPEW_PERF_COUNTERS=ON）

0207(稳) vs 0212/0618(漏) 走 SFPEW **不同重放路径**：

| 计数器 | 0207(稳) | 0212/0618(漏) |
|---|---|---|
| glMultiDrawElementsBaseVertex | 2922 | 0 |
| glFenceSync / glClientWaitSync | 1530 / 3804 | 0 / 0 |
| buffer 上传 | 1762 笔 / 68.8MB | 45 笔 / 3.5KB |
| list_capture | 9178 / 105MB 大列表 | 1512 / 60KB 碎列表 |
| glDrawElementsBaseVertex 逐笔 | 126K | 331K/67K（layout_reuse 96%） |

0618 与 0212 形态**完全同款**（run19 锚定）⇒「下界形态=泄漏形态」。但两形态各自内部再动变量（层 1）漏速都不变 ⇒ 路径分叉是**触发开关**而非**剂量来源**。

### 层 3：MG 桌面侧调用分布（run20，trap2 `Use function` 入 latest_game.log）

| 桌面侧调用 | 0207(稳) | 0212(漏) | 0618(漏) |
|---|---|---|---|
| glDrawElementsBaseVertex | 432K | 332K | 67K |
| glDrawElements | 133K | 19K | 3.9K |
| glEnable / glDisable | 25K / 30K | 3 / 0 | 3 / 0 |
| glGetIntegerv | 4209 | 1850 | 11668 |
| glXGetProcAddress | 545 | 545 | 545 |

- 函数名集三版全同，泄漏版**零新增科目**；
- **方向反证**：平稳版调用总量严格更大而漏速为零；
- glXGetProcAddress 恒等 ⇒ LWJGL 解析差异假说死；
- 口径注记：trap2 表不覆盖 glMultiDraw*/Sync 类，该两类以层 2 CSV 为准。

### 决定性实验：fence 注入（run21/21b/21c，2026-12-26）

B 轮路径分叉留下唯一未验区分变量=「multidraw/fence 路径缺席」本身（multidraw≈调用减量已被 run10 排除，sync 在场与否未直接验过）。

| 轮 | 件 | 结果 |
|---|---|---|
| run21 | SFPEW 每 64 笔 BV draw 注入 fence+wait(1s)+delete（复刻 0207 分段 fence 模式，节奏 ≈0207 自然值×20） | **103s+ 存活**，GL 锯齿 119-316MB，装载峰 4.3GB 被回收 |
| run21b | 对照：正式 AAR 件 × 同环境（MG 官方 2.0.1.1、ANGLE=0） | **~28s LMK**，GL 2.7→9.1GB 单调爬升 |
| run21c | fence 件复验 | **存活**（2/2），同款签名（峰 3.47GB 回收→锯齿） |

- **判决**：同步对象在场=触发开关；「漏速∝时间」与「fence 即活」不矛盾——挂账机制定时、退休机制同步；
- 频率注记：run8/9 圈界低频 glFinish 未救活 vs 本轮 ~1300 fence/s 救活 ⇒ 存在最小有效同步频率（**已扫，见 S1 节**）；
- 混淆排除：run21b 同环境照爆 ⇒ MG trap2→官方换轨不影响爆性，B 轮数据可信；
- 代价：暴力版 FPS≈5（流水线被掐），**非出货方案**——出货形态=异步退休（提交打 fence、段复用前才 wait）或降频寻优，均为 SFPEW 侧小改动（补丁样例 `run21-fence-injection.patch`）。

## 3b. S1 异步退休件（2026-12-26 下午，出货形态验证成立）

- **形态**：钩 `glDrawElementsBaseVertex`，每 N 笔打 fence+非阻塞 poll 按提交序回收，窗口 256 满才阻塞最旧（真背压）——即 §5 定性分岔推演出的「正确形态」，补丁=`research/evidence/s1-retirement-heartbeat.patch`；
- **二分**（同 run21b 对照环境）：N=64（~1300/s）**存活**（峰 5.2GB 回收→1.1-1.4GB 锯齿，GL mtrack 260-335MB 平稳）；N=256（~400/s）**爆**（装载期平稳、世界开画 15s 内 126MB→10GB）；N=1024（~60/s）**爆**（18s）⇒ **最小有效节奏下界 ∈ (400,1300)/s，定稿 N=64**（已验证安全点；N=65-255 未探边，无出货必要）；
- **FPS≈10 归因**：非心跳税（run21 阻塞件同节奏 FPS≈5 更差）——慢在 MG probe-1 返回 -1 后的逐笔 unroll 固有路径（§7 probe 小案），性能杠杆在 MG 侧，不随本修复收敛；
- **意义**：修复从「现象学+暴力验证」升级为「**带真机验证过的出货级规避补丁**」——上游报障核心素材就位。

## 4. 版本下界

- indev **20100207-1 = 好**，**20100212-1210 = 爆**（用户实测 ×2）；0624=好、a1.1.2=好。
- 0207→0212 窗口 MC 源码 GL API 面 diff 仅 +glDeleteTextures/+glGetString——**无新 API**；0618↔0624 diff 亦≈无差。
- ⇒ 触发形态诞生于 MC 数据/调用频度侧（碎列表逐笔重放流），非任何 API 名。

## 5. 已排除假说总表

PERSISTENT 映射隐式同步、orphan churn、ring 尺寸/吞吐挂账、BaseVertex 形态、同步查询、帧率/剂量、tiler 光栅侧、TexGen 云、LWJGL 解析差异、MG 层对象泄漏（Gen/Delete 配平干净：纹理 15/1、buffer 12、shader 29/15）、EGL/surface 重建、跨层 swapchain 联动、显示列表/即时模式（MG 全 stub）——**全死**。

- **定性分岔（重要）**：本案未必是「bug」——Mali 对 deferred 命令流分配做惰性回收、只在 sync 完成点退休，可能是**设计行为**；pathological 的是「逐帧 swap 却从不产生 GPU 侧 sync」的流形态恰好让退休永不触发。run21 行为签名（fence 一打、积压 GB 级瞬间全回收）更像设计路径缺失而非内存被扣住。若成立，「修 Mali」无从谈起（驱动侧不自认为坏），**注入 sync 即唯一正确形态的修复**而非权宜绕过；此定性不影响任何实验结论，只影响报障措辞（见 §8）。

## 6. 缓解与用户侧建议

1. **SFPEW 侧注入周期性 sync（run21 已验证有效）**——异步退休形态已由 S1 件真机验证（见 §3b，定稿 N=64）；做成 patched AAR 即为本仓可控修复；
2. 修复落地前：0618（及 0212+ 引爆形态）版本面禁用/警告内置 MG；「全系能跑」表述降级为「短程能跑+快漏」；
3. ANGLE=1 理论缓解但实际不可用（FPS=2+画面花，gui.png 案同源副作用）；
4. 内置件环境另有第二条慢漏（正常版本+内置 MG ~百MB/min，疑 ANGLE 内部池；插件态无此症）——矩阵注记保留。

## 7. 遗留未结案

- **probe -1 小案**：SFPEW 探测 MG 版本恒返 -1（三态皆然）⇒ 保守避开 multidraw；与本案解耦但同厂可并报；
- ~~最小有效同步频率未扫~~ **已收口（S1 系列）**：下界 ∈ (400,1300)/s，定稿 N=64；N=65-255 细边未探（无出货必要）；
- **ZL2 自编译件 256B 工具链差**：源码树等价实锤，fork 面待排；
- **驱动侧最后手段**（若追到底）：Mali 版本对照（换机型/驱动版本复测）、`perfetto` GPU 侧 trace——超出本仓能力面，留上游。

## 8. 上游报告待发清单（素材已齐，暂不提交）

- **报障通道现实性**：根因在 Mali 闭源 blob（Arm 不收终端 case、OEM 驱动不更新）——**给 MG/SFPEW 厂报的价值不在修根因，而在送一个他们能落地的规避**：run21 已验证「SFPEW 重放流注入周期性 sync 即免疫」，且正确形态（异步退休）就在他们自己的 drawing1x 分段 fence 机制里——**S1 件已把该形态做出来并真机验证（§3b），补丁可直接作 issue 附件**；
- **措辞策略（承 §5 定性分岔）**：报「Mali 泄漏 bug」易被驱动侧一句「app never syncs」驳回且无从反驳；应报「**SFPEW 零 sync 重放流在 Mali 惰性回收路径上的退休缺失 + 已验证规避方案**」——现象学描述+可落地修复打包，把「谁之过」的争论预先卸掉，难被驳回；
- **报告 A（MobileGL-Dev）**：同上定性——四变量矩阵 + 三层解耦表 + **run21 决定性配对实验**（fence 2/2 存活 vs 对照 28s 死）+ **S1 异步退休二分结果表**（64 活/256/1024 爆，最小有效节奏定界）+ GL 接口零对应物铁证 + 版本下界/路径分叉节；附 `s1-retirement-heartbeat.patch`（出货级）+ `run21-fence-injection.patch`（定罪件）与 CSV 原件；
- **报告 B（同厂附注）**：probe -1 小案（MG 不向 SFPEW 探针注入版本宏；修复后 multidraw 批合路径自动启用，或亦天然带 fence）；
- 复现步骤=0618+MG 插件+SFPEW 开+enableANGLE=0；设备型号建议保留（Mali SoC/驱动版本对上游有价值）。

## 9. 现场状态（2026-12-26 S1 定稿后）

SFPEW 源树=`566fb5f`+S1 补丁一处★（run7-15 实验件在 stash；★E8 已摘存 `run21-fence-injection.patch`；S1 定稿补丁=`research/evidence/s1-retirement-heartbeat.patch`）；设备=S1 定稿件 APK（N=64，14:05 装机 ✓）+ 官方 MG 插件 2.0.1.1（✓，enableANGLE=0）；0618 fancyGraphics=true；采样网已拆。**待令**：built-in AAR 重编替换（`ZalithLauncher/libs/SimpleFPEWrapper-release.aar`，出货通道裁定见工单终审节）。
