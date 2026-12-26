# modloader-sim 分仓设计方案（2026-12-26）

> 上游账本：`research/zl2-rebase-delta.md` §12「仿真路线风险核算·分发×设计层」条（分仓裁决/形态校准/通道与版本化形态/炸点行号钉死/ModloaderFix 对比五段全部为本案前提）。
> 状态：**原则定稿，建仓未启动**——建仓时机=取证工单数据在手+用户开工令（原「license 前置门」已于同日降级为尽调科目，见 §1，非阻塞）。

## 0. 定位（一句话纪律）

仿真层价值 = 给 b1.7.3→1.5.2 段提供**可组合 mod 接口**（多 mod 共存/单独禁用/可卸载/零写 jar）；**不背修崩溃义务**（我方弃 launchwrapper 链天然即「忘却的旋律正常档」，URI 族/强转族整体免疫）；**不做生态承诺**（可弃实验面，README Q4 措辞同构）。优先级：Ornithe 线后。

## 1. 仓库边界与辖区

| 项 | 裁决 |
|---|---|
| 形态 | 姊妹仓（LegacyMCLocalization 同模：独立 agent jar、独立 premain、独立发版） |
| 仓名/GAV | **`Seashore-Risugami-Modloader`**（用户定名 2026-12-26，§12 Risugami 消歧条同款：仓名直指被仿真 API 本体，署名即出处）/ GAV **`com.seashore:risugami-modloader`**（同轮拍板：坐标对齐仓名；**单坐标无 era 后缀**，era 进 jar 内。本文档标题/文件名 `modloader-sim` 保留为线名代号） |
| 辖区切分 | 实现细节（钩点矩阵、库变体、注入引擎）全进姊妹仓；主仓只持挂载开关（是否钩=数据）——AgentMount 纪律 |
| takedown 面 | 前置门失败/实验放弃 = 删仓或转私；主仓删一行坐标即全退。**分仓≠免责**（自任上游风险仍在，变的是可逆性） |
| 法务 | README 独立免责声明（MobileGlues 同款句式）+ 非商业声明 + 原帖出处礼节性致谢；主仓 THIRD_PARTY_NOTICES 加条目 |
| **许可证（建议 Apache-2.0，待终裁 2026-12-26）** | GPL 不适的结构性原因：上游=无 license 停更作品，GPL 强传染声明反把「疑似衍作的授权正当性」质疑面递出；permissive=「独立著作」干净叙事。Apache-2.0 四对位：NOTICE 永久化（Risugami 致谢+锚表案卷出处+工具链致谢）、§6 商标不授予（仓名 nominative 指称防冒用误读）、明示专利授权（字节码变换防御）、→GPL-3.0 单向兼容（主仓聚合分发无纠缠）+与 agent 工具链层生态惯例（LW fork/MIT、Mixin/MIT、ASM/BSD）对齐。备选 MIT（失三件套）；MPL-2.0 否（文件级 copyleft 违背撤 GPL 初衷）。与汉化姊妹仓（GPL-3.0）不一致合理：平台层延续面 vs 独立兼容工件。**加强论据（同轮用户确认）**：原作者从未声明许可证（默认 all-rights-reserved）且 ModLoader 本体=基于 MCP 反编译产物，其 zip 直含 MC 类重编覆盖件=**直接再分发 Mojang 字节码**——被仿真物自身踩的线（重分发+无授权声明）我方一格未碰（工件零 Mojang 内容：指纹表=notch 实名事实性元数据、注入作用于用户自有 jar、库面独立著作）；许可叙事=「比原物更干净的地面」非「灰色地带租户」。MCP 谱系=2010 年代 modding 共同前提（EULA「可改不可发」默许区，社区默契十五年）。~~尽调+=Ornithe tiny（Feather）license 状态~~ **即查即关（同轮）**：`reference/Feather`（HEAD `249d8c4` 2026-12-23 活跃）=**CC0**（README 明示 unencumbered），零法律负担，NOTICE 仅礼节致谢；唯其存储形态=**tinydiff 对链**（`mappings/<A>#<B>.tinydiff`），目标代全量 tiny 需 anchor-compiler 走链物化（见 §3 数据面） |
| 版权（**尽调非门**，2026-12-26 用户点破后降级） | **无实际 DMCA 风险**：作者停更=enforcement 主体缺位+「feel free to decompile」明示+ModLoaderZ 十余年零 takedown 先例；**工件对 Mojang 零版权面**（指纹表=事实性元数据，注入作用于用户自有 jar，产物无 MC 字节码；库面=重实现非转载）。取证工单保留「原帖条款核+先例接受度」两科目作尽调留痕，不阻塞任何 Phase |

## 2. 工件形态（三件一 jar）

单 jar **变体容器**，premain 自门控（汉化同款：版本门控在 agent 自身，烘焙表不加 era 字段）：

```
ModLoaderSim.jar
├── premain 入口 + era 调度器（jarSha1 → 时代匹配，不匹配=UNSUPPORTED 整件跳过，游戏零损伤）
├── 注入面：ASM 织入引擎 + 五元指纹锚表（resources/anchors/<era>.json）
├── 库面：各时代 ModLoader.class/BaseMod.class 变体（resources/lib/<era>/*.class 资源字节）
└── 目录/扫描面：mods/ 发现 = agent 参数 gameDir/mods（URI 族+强转族双免疫点）
```

**mod 挂载分工（同轮定）**：参数只传根（`-javaagent:…=<gameDir>`，legacyfix 同款形），**mod 列表不进参数**——挂载真相=目录约定 `<gameDir>/mods/`（版本隔离默认开，目录随版本条目）。启动器侧接线全部落文件系统：Modrinth 老池下载落目录、启停/卸载=文件语义（对齐 ZL2 现有 mod 管理机制，**待验点**：`.disabled` 后缀 or 移目录，不发明新约定）、agent 运行期扫目录。理由：①运行期状态不烤进安装期 json（否则启停=重写版本 json，接进 rebase 热区）②「目录即真相」=Fabric/Forge 生态同语义+readFromModFolder 的 2010 版心智零迁移③列表参数顶命令行长度且不可审计。**边界**：原件 `readFromClassPath`（classpath jar 内嵌 mods/）明确不接=rezip 残留形态。

- **库面注入机制**：premain 选定时代后 `appendToBootstrapClassLoaderSearch`（memjar，Java 8 原生）注入该代变体字节——bootstrap 先于 app classpath 解析，同 FQCN 各代互不串。**施工待验点**（Phase 0 冒烟即验）；失败回落=多坐标分仓件（烘焙表加 era 字段，通道其余不变）。
- 交付同批纪律：库面+注入面+目录面**一个工件**，不拆批（无注入的库=死寂；无库的注入=插桩指向不存在类）。
- 覆盖边界写死：只救 `extends ModLoader` 型 mod；纯 class 覆盖型仍归 rezip 通道。
- **版本射程（2026-12-26 用户定案）**：**`a1.1.2_01 → 1.5.2`**（=版图行带内有效段完全重合；alpha 扩段问题消解——段内即在册，extends 占比数据降级为排期权重；首批三点 b1.7.3/1.4.7/1.5.2 维持为排期序非范围界）。**补洞**：段内作者未覆盖构建可补（仿真层相对原版净增量；数据源=`mcarchive.net/mods/modloader` 覆盖矩阵，进取证工单物料）。**保证级分档**：正式版=支持矩阵在册承诺；**快照不保证**（命中即赚，未在册≠错误——快照无原件锚源，天然进不了案卷，系「无锚字段不得入表」纪律的必然推论）。

## 3. 数据面（锚表纪律，MCWorldAgent 重指纹档）

- **五元指纹**：类名+方法名+描述符+access+期望命中数；严格两遍式（先验指纹再注入）；miss=记 UNSUPPORTED 硬错**不静默**（零静默错钩）。
- 注入全为对称压弹，不新增控制流。
- 禁硬编码混淆名；每字段必须可对回案卷节号或树/jar 行锚，**无锚字段不得入表**（anchor-strategy.md 同款）。
- 语义溯源红线：「每一处语义可溯源，禁自创」——真源 = MCArchive 原件字节码 + 首帖 Javadoc 契约 + ModloaderFix src（b1.7.3 代唯一可读参照）。
- **案卷先行**：姊妹仓 `docs/` 下建「ModLoader 案卷」（逐代钩点 diff = 锚表母本）；取证工单即案卷首批，产出六件：**作者原件 zip 全列矩阵**（`mcarchive.net/mods/modloader` 射程内 a1.1.2_01→1.5.2 全量+1.6.x 尾部对照，替代早前「各一」抽样口径）、钩点枚举、extends 型占比、license 条款尽调、init:884/809 反编译确认（降级为确认性）、MCArchive/OmniArchive 物料清单。
- **时代双刻度（同轮用户点破：API 相关类随版本只增不减）**：**锚表按 build 出**（notch 逐版漂移，在册正式版~60 行）×**库面变体按 API 世代出**（1.2.5 代双类起步→1.3+ TabManager 系→1.4/1.5 续长，世代数<<build 数，估 5~8 代，同世代 build 共享库字节）——变体容器=「世代变体×build 锚表」两维数据。案卷方法：每 zip 拆两堆（ModLoader 相关类=精读进契约；mc 覆盖类=只登记清单不分析），相邻 zip API 面 diff（类集+方法签名集）定世代切点；**早期世代契约从 zip 反抽签名**（首帖 Javadoc 仅覆盖作者晚期版本），此即「语义可溯源」的物料基础。
- **指纹识别流水线（同轮定，映射直取后的兑现）**：①案卷以 named 语义名钉钩点（人工唯一环节，一次全代共享）②maven 拉目标版全量 tiny ③named→notch 反查=五元前 3 项自动出 ④ASM/javap 扫 jar 定 access+期望命中数（后 2 项，兼表底先验）⑤产 `anchors/<era>.json`，人工仅行锚复核——「无锚不入表」由流水线结构性保证。红利：**扩段边际成本塌缩**（加一 build=一拉一扫，「版本锁死成本人月→数据行」的具体兑现）+**UNSUPPORTED 语义前移**（坏锚生成期拦截，运行期跳过只剩环境异常一义）。

## 4. 主仓挂载面（launcher 侧，建仓后才有代码）

| 面 | 形状 |
|---|---|
| 烘焙表 | GAV+url(GitHub Releases)+sha1+size；无 era 字段 |
| 合成 json | `libraries` 加 sim 条目 → 安装期回填共享池；`arguments.jvm` 加 `-javaagent:${library_directory}/…` |
| javaagent 顺序 | **硬规则仅一条**：legacyfix 首位（观测/仿真建在修复最终产物之上，MCWorldAgent 纪律）。sim × 汉化相对位=**延后裁决**——两 agent 仅在同方法体重叠插桩时顺序才有语义（疑点=GuiIngame.renderGameOverlay：sim 钩点 × 汉化绘制面），可交换情形无需判；改判成本≈0（合成 json 数组序一字段）；撞了归 AgentMount 冲突科目，与施工面④共存取证轮同批定 |
| UI 开关 | 版本配置页挂载开关（渲染器选择同位），**不进** LoaderInfo 坐标探测表（sim 非 loader 坐标，是 agent 件） |
| 冲突门控 | 同版本条目 sim × Babric/Ornithe 互斥（两套 mod 体系不同时挂）——AgentMount 冲突科目进数据表 |
| 存储 | 老版本侧默认开版本隔离（既有纪律）：mods/ 物化随版本 gameDir |

## 5. 构建与 CI

- 构建链：JDK8 javac + ASM 9.7 + 无 Maven（MCWorldAgent/CreativeRedo 同模，ASM 自动抓取+SHA1 校验）。
- anchor-compiler 复用（corpus_scan.py 同族工具），锚表由脚本从案卷生成、人工行锚复核。**named 侧供给（同轮修正，撤「走链」过度工程）**：Feather 仓内=tinydiff 对链存储，但**物化是其 CI 既有职责**——`named-mappings-builds.json` 逐版产物索引（老段全覆盖含 a0.2.5_01/in-20100201/b1.x 变体）+gradle publish→maven 全量 tiny；anchor-compiler **按版直取全量件即可，无自研走链**。跨代钩点对齐的 named join key 只在案卷期用，运行期零映射依赖（锚表=notch 实名）。tinydiff 对我方净价值=**重建权**（上游停发时 CC0+diff 链可自重建）——fallback 非依赖。
- CI 三科目：①按时代锚批全跑（首批三点 b1.7.3/1.4.7/1.5.2，防单 jar 全时代爆炸半径）②行为等价验收清单（MCArchive top-N mod 实跑，非仅契约过目）③UNSUPPORTED 路径注入测试（假 jarSha1 → 游戏零损伤）。
- 发版：GitHub Releases → sha1 回写主仓烘焙表（独立 PR，与汉化通道同流程）。

## 6. Phase 路线

| Phase | 内容 | 出口判据 |
|---|---|---|
| -1 | 取证工单全批（钩点枚举/extends 占比/条款尽调留痕/init 反编译确认） | 钩点全集+占比在手（尽调不阻塞） |
| 0 | 建仓骨架 + 构建链 + premain 冒烟 + **bootstrap 注入待验点** | 真机（O7QCBIZLBMQOUSLB）b1.7.3 空跑零损伤 |
| 1 | b1.7.3 单代全链（锚表+库面+目录面+首个 Top-N mod 实跑） | 行为等价清单过 |
| 2 | 1.4.7/1.5.2 扩点（数据表驱动，代码零增量） | 锚批全跑 |
| 3 | 段内全量铺开+补洞（射程已定 a1.1.2_01→1.5.2，按占比数据排期） | 锚表全批+UNSUPPORTED 面收敛 |
| 退出 | 任意 Phase 可弃：仓转私 + 主仓删坐标 | — |

## 7. 风险登记（引用不重复论证）

分发×设计两层风险、同批交付半成品陷阱、单 jar 爆炸半径、fork 回引纪律（若需 LW 只用 mcphackers 形）——全部见 §12 对应段；本案仅承接其裁决，不重开论证。

## 8. 待拍板项（下轮用户信号）

1. ~~仓名终裁~~ ✅ 已拍板（2026-12-26）：`Seashore-Risugami-Modloader`；
2. ~~javaagent 顺序中 sim 与汉化的相对位~~ → **改延后裁决**（2026-12-26 用户点破：汉化未接线，现判无数据；触发条件=共存取证轮实测重叠插桩，见 §4 顺序行）；
3. Top-N 行为等价清单的 N 与选样口径（MCArchive 下载序 or 经典包白名单）。
