# 工单：Krypton(gl4es) GL_SELECT 仿真拾取假命中 → c0.0.13a 十字准星拾取偏移（Bug2 定罪）

> **溯源注记**：`select_point_in_viewscreen` 等 select 仿真代码经 git 考古（`git log -S`）确认来自 **上游 gl4es 原生代码**（Seashore-Renderer 初始导入 `1aadeb7`，后 `5c34be0` 按上游最新分支重构），**非 Krypton 自研引入的回归**。即这是 gl4es 上游的已知短板（select 仿真只做 x/y 窗口测试、无近平面/深度带裁剪），所有 gl4es 系渲染器共同继承；上游 gl4es 已近停滞，修复应作为 Krypton fork 本地补丁落在 `src/gl/render.c`。

- 日期：2026-12-22
- 归属仓库：Seashore-Renderer（`src/gl/render.c`）
- 严重度：高（classic 版本核心交互：挖/放/攻击全部错位）
- 影响版本面：所有走 gl4es select 仿真的 classic/beta 拾取

## 一、结论（钉罪）

Bug2 根因在 **gl4es 的 GL_SELECT CPU 仿真层**（Seashore-Renderer `src/gl/render.c`），不在启动器、不在 lwjglx Java 层、不在 legacyfix 尺寸链。仿真层把**不在准星射线上的方块（含相机背后、经 x/w 翻号后混入的）记为命中**，游戏按「距玩家最近」择优 → 高亮套到偏离准星的近块上。LWJGL-C 表现正常是因为桌面走真 GL 硬件选择（六面体裁剪天然正确）。

## 二、证据链（全部真机 O7QCBIZLBMQOUSLB，c0.0.13a_03）

### 1. Java 层无罪（LWJGLX-Pick 探针，lwjglx Project.java）

```
pick#N center=(1356.0,610.0) region=5.0x5.0 vp=[0,0,2712,1220] err=(0.0,0.0)
beforePersp proj=[542.4,244.0,1.0] trans=[0.0,0.0]   ← 拾取通道，pick 矩阵存活
beforePersp proj=[1.0,1.0,1.0] trans=[0.0,0.0]        ← 主通道 LoadIdentity 后，符合预期
```

- 游戏给的拾取中心 = 视口精确中心（err=0）；a/b=2712×1220 与真实 framebuffer 一致（ViewportSeedPatch+classic-resize 正常，此前「尺寸冻结」假设作废）。
- `gluPickMatrix` 的 translate+scale 结果（sx=2712/5=542.4, sy=1220/5=244, tx=ty=0）完整传到 `gluPerspective` 前一刻——LWJGL-C README L98 修过的「透视抹掉 pick 矩阵」同型 bug 在我方 Java 层不存在。

### 2. 仿真层假命中（SEA-PICK 探针，render.c glRenderMode 收口）

偏移稳态（用户保持不动 30s，15 帧采样全一致）：

```
SEA-PICK pass=26880..28200 hits=4 mvp=[-257.7,242.5,56990.7,-16633.0]
 rec: (97,32,135,2)->ndc(19.01,-21.13) (97,32,135,5)->ndc(19.01,-21.13)
      (97,33,135,2)->ndc(22.73,40.84)  (97,33,135,5)->ndc(22.73,40.84)
```

- 命中块用收口时的 MVP 投影回 NDC 为 **(19,-21)/(22,41)**——离屏 19 倍半屏，绝不可能穿过 ±5px 拾取窗，却全部进了 hit 记录。
- 命中面只有 f=2(−z)/f=5(+x) 背面 → 符合「相机背后块经 `x/w, y/w` 负 w 翻号后落进窗口」的假命中模式（ndc=+19 可由 clip≈(-0.57,0.63), w≈-0.03 得到，即背后块沿准星射线反向延长线）。
- 收口 mvp 数值本身含 pick 缩放（pass=1 时 m00=348.5=cot35°/aspect×542.4 精确吻合）→ 矩阵跟踪链 Java→gl4es 通。

### 3. 症状吻合

- 截图 `research/evidence/bug2-offset-lowerleft.png`、`bug2-offset-upward.png`：高亮套在近处非准星块上，方向随视角变化。
- 用户观察「**特定角度不偏**」：背后/侧后假命中块与真命中块谁「距玩家最近」随朝向翻转 → 角度依赖，完全吻合假命中+min-dist 择优模型。

## 三、问题代码（Seashore-Renderer `src/gl/render.c`）

| 位置 | 缺陷 |
|---|---|
| [select_transform L197-206](file:///e:/4k/github-projects/Seashore-Renderer/src/gl/render.c#L197-L206) | 除以 `a[3]` 得 NDC，**不检查 w>0**；w 符号丢失后仅靠 x/y 无法区分前后景 |
| [select_point_in_viewscreen L208-217](file:///e:/4k/github-projects/Seashore-Renderer/src/gl/render.c#L208-217) | 只测 `x,y∈(-1,1)`，**不测 `z∈(-1,1)`**（近平面/远平面/深度带全缺） |
| select_segment / select_triangle（L219-285） | 继承同一缺陷：端点/线段测试无 w 门、无 z 裁剪 |
| push_hit（L41-73） | 次要：`glLoadName` 出 hit（L183）与真 GL「pop 才出记录」边界语义有差，face 归因可能错位一格；主罪修完后若仍有 face 偏差再处理 |

## 四、修复方向（建议）

1. 顶点变换改为保留齐次分量：`select_transform` 输出 `(x,y,z,w)` 原样；
2. 在 `select_point/segment/triangle` 入口加 **`w <= 0` 直接拒绝**（真 GL 的近平面裁剪语义）；
3. NDC 判定补 **`z∈(-1,1)`** 范围检查；线段/三角形跨近平面场景可先用「两端点 w 必须同为正」的保守门（classic 拾取 quad 尺寸远小于到近平面距离，误差可忽略）；
4. 若需精确：对跨 w=0 的段先做近平面 clip 再测（可后置）。

## 五、验收判据

1. 贴脸瞄块稳态：`SEA-PICK` 的 `rec->ndc` 全部收敛到 |x|<0.01、|y|<0.02（±5px 拾取窗），且**不含**背后块；
2. 任意朝向（含低头、贴墙角、瞄远处）高亮块=准星块，挖/放/攻击落点一致，无「特定角度才准」现象；
3. 渲染主路径无回归（select 为独立分支，理论零影响，跑 a1.0.5/b1.7.3 冒烟即可）。

## 六、风险面评估（不影响其他版本的论证）

### 1. 消费方实测（GL_SELECT 使用面普查，90 个反混淆源码树）

对 `E:\4k\github-projects\minecraft-verification-analysis\src-minecraft` 全树 grep `GL_SELECT|glRenderMode|glSelectBuffer`：

- **命中（有 GL 拾取）**：**pre-classic pc-132011、pc-132128、pc-152252、pc-161148** + **classic c0.0.11a、c0.0.12a_03、c0.0.13a_03、c0.0.14a_08、c0.0.15a、c0.0.16a_02、c0.0.17a、c0.0.18a_02、c0.0.19a_04、c0.0.20a_01**（+ **c0.0.20a_02**，实测确认；分析仓库缺该树故 grep 未覆盖）；
- **机制换代（diff 定罪）**：c0.0.21a 起 GL 选择拾取整体删除，改为纯 CPU DDA 射线（Minecraft.java L787-801 由 yaw/pitch 三角函数构造 5.0F 射线 → `Level.clip` 体素行进，L700-758 返回 HitResult+face）。**0.0.21a+ 的拾取与 GL 矩阵/视口/select 仿真零耦合，对本修复结构性免疫**；
- **零命中**：c0.21a 起全部 classic/indev/infdev、全部 alpha（a1.0.x–a1.2.6）、全部 beta（b1.1–b1.9-pre5）——这些版本**从不进入 SELECT 模式**。

即：修复的受益面=受同一 bug 影响的版本集合；其余版本对本改动**代码级不可达**。

### 2. 代码隔离性

- `select_transform / select_point / select_segment / select_triangle` 仅被 `select_glDrawArrays` 调用，后者仅在 `glstate->render_mode == GL_SELECT` 的 listdraw 分支触发；`glRenderMode(GL_SELECT)` 从未被调用的游戏，这些函数一次都不执行；
- 改动不触碰主渲染路径（shader/FBO/y-flip/drawArrays 硬件通道零改动）；`push_hit`/LoadName 边界语义本轮不动。

### 3. 语义方向：向真 GL 收敛，非行为发明

- `w<=0` 拒绝 = 真 GL 近平面裁剪；`z∈(-1,1)` = 真 GL 深度带裁剪。桌面 LWJGL2 上这 9 个版本一直是这个语义且工作正常——修复是让仿真回到游戏原生假设，不存在「某版本依赖假命中」的可能（原版 jar + legacyfix 补丁均不含偏移补偿逻辑）；
- 保守门（跨近平面 quad 整块拒绝）的边界场景：仅当眼点到面距离 <0.1 才触发（orientCamera 近平面 0.1、拾取半径 2.5），实际不可达；最坏情况是卡墙视角漏一次拾取，严格优于现状的错误拾取。

### 4. 回归矩阵（装机验收）

| 版本 | 验证点 |
|---|---|
| c0.0.13a_03 | 本工单主体验收（§五） |
| pc-161148 | select 族最早成员（pre-classic）挖/放一致性 |
| c0.0.20a_02 | select 族最末版本（实测上界），挖/放/攻击一致性 |
| c0.0.21a | 换代首版：确认 DDA 射线拾取零感知 |
| c0.30 | 无 select 路径：主渲染冒烟 + 射线拾取不受影响 |
| a1.0.5、b1.7.3 | 主渲染/交互回归确认零感知 |

## 六-B、修复后复测翻案与二次定罪（v3→v6 探针轮，2026-12-22 晚）

### 1. 「复测无效」翻案
用户首轮复测（22:03–22:10 会话）跑的是 **v3 构建（22:39）之前的旧 so**——数据逐字节相同是必然，不证修复无效。v3 装机核验：设备 `/data/app/.../lib/arm64/libss_gl4es.so` 含 `SEA-BUILD` 串、游戏进程 maps 加载该文件。

### 2. v3/v4/v5 实机判读（c0.0.20a_02，修复代码生效后）
- `SEA-BUILD v3/v5` 出现 → 新代码在跑；native printf 经启动器 pipe 落 game.log（带 fflush）。
- **hits 全 0**（60901/9001 pass，nonzero=0）→ 修复版把一切拒光（过度拒绝，同样不可用）。
- v4 取证：`elem=3万+ / arr=0`（select 走 glDrawElements，beginend 临时索引路径）；`m[11]≈-0.87` 属正常（MVP w 行含旋转）。
- v5 取证（关键）：`tri=82062 = nlt3(79328, 98% 全顶点在近平面后) + zgate(2728, 全在前但超远平面) + miss(6)`；`vtxF=5462 / vtxB=158662`；`minposW=0.22`。
- **P 矩阵现场**：`P=[348.468,348.468,-1.041,-0.41]` → 反解 near=0.2, far=10 —— 与 0.0.20a_01 源码 `Minecraft.clip` L783 `gluPerspective(70, w/h, 0.2F, 10.0F)` **逐位吻合**（拾取通道原生短 far，非异常）。fov=70、pick 区 5×5、m00=542.4×cot35°/aspect 全对上。

### 3. 新头号嫌疑：select 绘制时刻 MVP 缺玩家平移
pick 循环只渲染玩家 bb±2.5 的块（`Minecraft.clip` L795-836），w 应 ∈(0,10)；实测 SEA-NEAR 顶点 w=53/117、clip 坐标量级=世界绝对坐标（如 z≈117=块 z）→ **仿真层测试用的 MV 疑似不含 orientCamera 的 glTranslatef(-f2,-f3,-f4)**。若坐实：主渲染矩阵链正常、唯 select 时刻 MV 脱节 → 老代码负 w 翻号把「绝对坐标下位于相机背后的近块」镜像进窗口 = 原偏移根因；新代码 w 门全拒 = 现症状。两症状同根。
待 v6 判据：`SEA-NEAR/SEA-MISS` 的 `mvT=[mv[12],mv[13],mv[14]]` —— ≈0 → gl4es CPU 侧 modelview 跟踪在 select 时刻丢平移（查 beginend/list.active 路径吞矩阵操作 / dirty 链）；≈(-px,-py,-pz) → 平移在，几何另有来源（转查 Java 侧 select 通道调用面）。
Java 侧 v6 同步加打印：`LWJGLX-Pick beforePersp args=[fovy,aspect,n,f]`（双 LWJGL 树 3.4.1/3.3.3）。

### 4. 离线单测（新增，全绿）
`research/tests/select_sim_test.c`：复刻三验收函数 + 真实 pick×persp×MV 场景（准星下块命中/侧向拒/身后拒/超远拒/大墙命中）。证明验收逻辑本身正确，真机全拒必为矩阵/数据面问题。

### 5. v7 判读：判据设计缺陷致「缓存陈旧」未证未伪；顶点反解锁定变换时刻等效矩阵=MV 平移缺失
- v7 装机实跑确认（`SEA-BUILD v7`）。
- **判据失效**：`dirtyB4/mvpT` 读在变换循环之后，而循环内 `getMVPMat()` 已按 dirty 重算并清脏 → `mvpT==freshT` 恒真，不能证明变换时刻缓存新鲜。v6 的「缓存陈旧」嫌疑既未钉死也未洗清。
- **顶点反解（真价值）**：SEA-NEAR #1-4 四顶点精确满足 `clip = P·v`（v≈(-138.25,46.48,-34.85)=准星附近块的世界坐标；x/y/z/w 四分量全对上，误差<0.5）→ **select 变换时刻的等效矩阵 = 纯 P（pick 投影），MV 的旋转+平移完全缺席**；而同一调用内 dump 的 `mvT=[137.9,-46.0,30.4]` 栈顶平移完好。
- 同调用内「变换用 P·I」与「dump 缓存=P·MV」互斥 → 只剩两种解释：(a) 变换时缓存陈旧=P·I 且 dump 前被重算（机制未明）；(b) 缓存正确但**原始顶点数据**≈MV⁻¹·v_world（≈2×玩家坐标，不自然）。
- Java 侧调用面核实（0.0.20a_01 `Minecraft.clip` L772-840）：pick 几何经 `Tesselator.end()` 的 `glInterleavedArrays(GL_V3F)+glDrawArrays(GL_QUADS)` 提交 → 应走 drawing.c 纯数组分支（arr 计数），**实测 arr=0、elem≈1.9/pass** → 实际走的是 batching→listdraw.c 重放分支（`select_glDrawElements`，vtx.pointer=list->vert）。
- v8 探针（已装机）：取证移到**变换循环前**，直读 `glstate->mvp_matrix`（不触发重算）+ 变换前原始顶点 `r0` + dirty 标志，一次钉死 (a)/(b)。

### 6. v8 定罪（根因实锤）：select 顶点 w 分量被 copy_gl_array 补 0 → 平移列整项清零
- `SEA-RAW E #1-12`：`r0=[144,32,125,0.00]`——**原始顶点 w=0**（块整数世界坐标 ✓ 几何来源正确）；`dirty=1` 时缓存待重算、`dirty=0` 时 `cachedT==P·mvT` 逐位吻合 → **矩阵链/缓存/dirty 全部无罪**，v6/v7 的「平移缺席」是下游症状。
- 机制链：Tesselator `glInterleavedArrays(GL_V3F)`（size=3）→ `glDrawArrays(GL_QUADS,4)` → drawing.c `glDrawElementsCommon` 把 QUADS 展开成 6 索引 → `select_glDrawElements` → [copy_gl_array L38-47](file:///e:/4k/github-projects/Seashore-Renderer/src/gl/array.c#L38-L47) 对 width 之外分量 **补 0**（texcoord 版对 `j==3` 补 1，通用版没有）→ `vector_matrix` 的 `a3·m[12..14]=0` → 变换退化为 `P·R·v`。
- 两症状同根闭环：老代码（无 w 门）→ 缺平移下远处块负 w 翻号镜像进窗 = 原偏移假命中；新代码（w 门）→ 同批顶点全拒 = 「修复版全拒」。arr=0 之谜同解：QUADS 恒被展开成索引，走 elem 分支。
- **修复**（render.c，select_glDrawArrays/Elements 两处）：`copy_gl_array` 后 `if (vtx->size<4) vert[i*4+3]=1.0f`（位置向量 GL 语义 size<4 ⇒ w=1；不动通用 copy_gl_array 以免波及他用的 0 填充语义）。v9 已装机（修复+探针共存），复验判据：`SEA-RAW r0[3]=1.00`、`SEA-FOUND` 出现、`SEA-PICK rec->ndc` 收敛 |x|<1、用户实测拾取跟准星。

### 7. v9 终判 + 用户实测通过 + 探针移除（终版，2026-12-22 23:4x）
- v9 日志终判全绿：`r0[3]=1.00`（补丁生效）、`nonzero=8101/pass`（每轮有命中）、`vtxF=128088 vs vtxB=16`（旧全拒翻案）、`minposW=0.80`（正常块距）、命中块 (131,32,86) 与玩家位 mvT≈(133.5,34.6,83.8)±3 吻合。
- 用户实测确认拾取跟准星；截图 `research/evidence/bug2-v9-final-check.png`（准星正贴石砖块）。
- **Bug2 根因一句话**：gl4es select 仿真用 `copy_gl_array` 把 size=3 位置展开成 4 分量时 **w 补 0**（texcoord 版补 1，通用版漏），致 `vector_matrix` 平移列 `a3·m[12..14]` 整项清零，变换退化为 `P·R·v`——远处块经负 w 翻号镜像进拾取窗 → 高亮套到偏离准星的近块。上游 gl4es 原生缺陷，所有 gl4es 系共同继承。
- 探针已全部移除（render.c SEA-*；lwjglx Project/Display/Mouse/GLFWInputImplementation/CallbackBridge；input_bridge_v3.c；gl_bridge.c；build.gradle.kts 注释改写），正式修复（w 门/近平面裁剪/三维 Liang-Barsky/SH 近裁剪/盒角修正/窗口深度/w=1 补丁）核验保留。终版 so+双版本 jar+APK 已重打装机（Success）。**★收口（2026-12-25）**：无探针终版冒烟全绿（c0.0.13a 拾取/拖拽、c0.30 键盘、a1.0.5/b1.7.3 主渲染，用户实测）；两仓已 commit（渲染仓 `60016fe`，启动器仓 `d9804b0`）。

## 七、修好后本侧待办（Seashore-Launcher）〔★2026-12-25 全部销账：探针已清、终版重打装机、§8.14/plan.md/THIRD_PARTY_NOTICES 已过账、两仓已 commit〕
- 移除全部 ★Seashore-debug 探针：render.c `SEA-PICK*`；lwjglx `Project.gluPickMatrix/gluPerspective`；`Display.create/grabMouse/cb#`、`Mouse poll/scpos`、`CallbackBridge sendCursorDelta`、`gl_bridge.c make_current`、`input_bridge_v3.c native#/pump#`；
- 重打双版本 jar + so + APK 终验；
- 过账 §8.14、plan.md、THIRD_PARTY_NOTICES；本轮全部改动未 commit（明示才提交）。
