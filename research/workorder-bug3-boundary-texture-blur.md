# 工单：gl4es 显示列表重放纹理上传不拷贝像素数据 → c0.0.13a_03 边界贴图模糊/异常（Bug3 定罪）

- 日期：2026-12-22
- 归属仓库：Seashore-Renderer（`src/gl/`，上游 gl4es 原生短板）
- 严重度：中（视觉缺陷，边界墙糊/随机错纹；不影响交互）
- 影响版本面：所有「在 glNewList(GL_COMPILE) 内首次加载纹理」的 classic 版本（c0.0.11a–c0.0.20a 边界/水面列表；后续版本同型代码需普查）

## 一、结论（定罪闭环：静态实锤 + 现场截图 + Mesa/Zink 交叉验证不复现，见 §六）

**gl4es 显示列表对 glTexImage2D 等带像素指针的命令只记录原始指针、不拷贝数据**（违反 GL 规范——真 GL 在列表编译时就复制像素数据）。游戏 c0.0.13a_03 的边界纹理（rock.png/water.png）**首次加载恰好发生在 `glNewList(GL_COMPILE)` 内部**，导致：

1. `Textures.loadTexture` 返回后，其局部 Java direct ByteBuffer 变垃圾 → GC 释放 native 内存 → 边界列表**每帧重放 glTexImage2D 读悬垂指针** → 纹理内容随机（「纹理直接异常」）；
2. 释放的内存块被后续分配复用（如 water.png 的上传缓冲、`MipMap` 的 bufferA/bufferB）→ 边界 level0 读到的是**别的图/降采样后的 mip 数据**（gluScaleImage 平均产物天然糊）→ 「贴图变模糊」；
3. 即使没有 GC，`MipMap.gluBuild2DMipmaps` 的 bufferA/bufferB 跨 mip 级复用（level3 覆写 level1 缓冲）在「记录指针、重放再读」模型下也会让低 mip 级内容错位（真 GL 因记录时拷贝而无此害）。

terrain.png 之所以清晰：它首次加载在 `render()` 里（列表外，立即上传、当场拷贝），块列表内只有 bind。

## 二、证据链（静态，已实锤部分）

### 游戏侧（src-minecraft-0.0.13a_03）

- [LevelRenderer L86-152](../../../E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-0.0.13a_03/com/mojang/minecraft/level/LevelRenderer.java)：`glNewList(surroundLists, GL_COMPILE)` 内 L89 直接内联 `this.textures.loadTexture("/rock.png", ...)`；第二张列表（surroundLists+1，水面）L157 同型；
- [Textures.loadTexture L27-51](../../../E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-0.0.13a_03/com/mojang/minecraft/renderer/Textures.java)：bind → `glTexParameteri(MIN/MAG, GL_NEAREST)` → `gluBuild2DMipmaps`（glTexImage2D×5 级）——全部发生在列表编译态；
- [LevelRenderer L201-203](../../../E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-0.0.13a_03/com/mojang/minecraft/level/LevelRenderer.java)：terrain.png 首载在 render()（列表外）→ 对照组；
- 素材实测（.betacraft/versions/c0.0.13a_03.jar 解包）：rock.png **16×16**、water.png 16×16、terrain.png 256×256——全 POT，排除 NPOT 缩放路径；
- 0.0.20a_01 同型（LevelRenderer L68-136），非 0.0.13a 特有 → 「变模糊」更可能是 Bug2 修好后玩家首次能正常逛世界才注意到。

### 渲染器侧（Seashore-Renderer src/gl）

- [texture_params.c L189-192](../../../E:/4k/github-projects/Seashore-Renderer/src/gl/texture_params.c)：编译态 glBindTexture 只记 `STAGE_BINDTEX` 阶段，不更新 `glstate->texture.bound`；
- [texture_params.c L314-324](../../../E:/4k/github-projects/Seashore-Renderer/src/gl/texture_params.c)：编译态 glTexParameterfv `PUSH_IF_COMPILING` 记录后直接 return（参数不在编译态落地，靠重放）；
- [texture.c L1416-1420](../../../E:/4k/github-projects/Seashore-Renderer/src/gl/texture.c)：编译态 glTexImage2D `PUSH_IF_COMPILING` → 只记录；
- [wrap/gles.h L6844-6859](../../../E:/4k/github-projects/Seashore-Renderer/src/gl/wrap/gles.h)：`push_glTexImage2D` 打包 `a9 = (GLvoid*)data` **裸指针，零拷贝**；
- [listdraw.c L404-407](../../../E:/4k/github-projects/Seashore-Renderer/src/gl/listdraw.c)：`glCallList` 重放时 `glPackedCall(cl->calls[i])` 每帧用记录的原指针重跑 glTexImage2D；
- [gl4es.c L948-957](../../../E:/4k/github-projects/Seashore-Renderer/src/gl/gl4es.c)：glCallList → draw_renderlist 确认重放链；
- [lwjglx MipMap.java L112-155](../../../E:/4k/github-projects/Seashore-Launcher/reference/lwjgl3/modules/lwjgl/lwjglx/src/main/java/org/lwjgl/util/glu/MipMap.java)：bufferA/bufferB 交替复用，level3+ 覆写 level1/2 缓冲（真 GL 无害，gl4es 记录指针模型有害）。

## 三、修复方向（渲染器侧，向真 GL 语义收敛）

**编译态拷贝像素数据**：`gl4es_glTexImage2D`（及 glTexSubImage2D/glTexImage1D/3D）在 `PUSH_IF_COMPILING` 前，把 `data` 按 width×height×bpp 拷入 packed 命令附带的堆缓冲；列表销毁（free_renderlist 的 calls 释放路径）时 free。要点：

1. 需要给 `push_glTexImage2D` 增加「带数据」变体（现有宏只存标量）；size 计算用 format/type 推 bpp（texture.c 已有现成换算）；
2. 重放路径零改动（glPackedCall 照旧调用，只是 data 指向列表自有的拷贝）；
3. 非列表路径零影响（只有编译态分支加拷贝）；
4. 顺带普查：同型宏 push_glTexImage3D / push_glTexSubImage2D / push_glBitmap 等一并处理或至少处理 2D（classic 只用 2D）。

## 四、验收判据

1. 实机 c0.0.13a_03：边界四面墙 rock.png 清晰（NEAREST 硬边像素感），长时间游玩/触发 GC 后不变化、不错纹；水面列表同理；
2. 冒烟：terrain/块列表、字体纹理、a1.0.5/b1.7.3 主渲染无回归；
3. （可选探针）编译时与首帧重放时对 level0 数据做哈希对比，修复前必不同（悬垂/覆写证据），修复后恒同。

## 五、风险面

- 改动只在「列表编译态记录」分支，非列表游戏零接触；
- 内存代价：列表内嵌纹理数据副本（16×16×4×5 级 ≈ 1.4KB/张，256×256 若同型使用 ≈ 340KB/张），可忽略；
- 上游 gl4es 同源缺陷（gl4es 已知「display lists + textures 支持不全」），本修复作为 fork 本地补丁。

## 六、现场截图判读 + 责任面定论（2026-12-23，真机 O7QCBIZLBMQOUSLB，c0.0.13a_03）

`research/evidence/bug3-boundary-rock-live.png`：

- 边界面 rock 纹理呈**大团糊斑**，斑块尺度远大于 1 texel/世界单位——非 NEAREST 缩放的锐利噪点形态，符合「level0 读到缩小 mip 数据/被复用缓冲」的悬垂/覆写预言；
- 前景 terrain.png 方块**锐利**（对照组：terrain 首载在列表外当场拷贝）；
- HUD/整体分辨率正常（360 FPS）——排除全局低分辨率上采样，坏的只有列表内加载的纹理。

**责任面定论**：gl4es 上游缺陷（违反 GL 规范：列表编译态应复制像素数据，实际只存裸指针每帧重放）。原版游戏与 lwjglx（MipMap 缓冲复用）在真 GL 语义下均合法，桌面数十年无事；修复只落 Seashore-Renderer，游戏 jar / lwjglx 不动。**本工单转交渲染器侧实施，启动器侧不动。**

### 交叉验证（2026-12-23，同机同 jar 同 lwjglx，仅换渲染底座为 Mesa/Zink）

- **Bug3（边界 rock 模糊/异常）：不复现**——Mesa display list 编译态复制像素数据（规范行为），列表内 loadTexture 安然无恙；
- **Bug2（十字准星拾取偏移，见 workorder-bug2-gl-select-pick）：同样不复现**——Mesa 的 GL_SELECT 软件仿真按规范实现；
- **最早的色块问题 + 阴影三角：全无**（归因更正：此两案已在 QCL 时代案卷 [qcl-android-shell.md] 闭环，非新案——色块=gl4es `GL_C3F_V3F: vert=4` 步长 typo（§32/§33，修复 vert=4→3 已直移 fork）；阴影三角=Java 预三角化零法线重复顶点为真凶、gl4es FPE `normalize(0)` 放大（§35，C 侧无罪，修复落点=壳侧 `-Dlf.gl4esquad`）。Zink 下全无与两案根因自洽：Mesa 的 interleaved arrays 步长/固定管线零法线行为与桌面一致）；
- 多案同底座同时消失 → **gl4es 独有缺陷定罪闭环**，游戏代码/lwjglx/启动器侧无罪确认；后续历史视觉 bug 可优先按「gl4es 仿真偏差」定性排查，Zink 环境可当**语义预言机**用于分诊（Mesa 下不复现 ⇒ 渲染器锅，直接开补丁工单）；
- 附带数据：该 Zink 组合在 c0.0.13a_03 可运行但仅 ~40 FPS（gl4es 360 FPS）——classic 主路线维持 gl4es+补丁，Mesa 系（Zink/virgl）定位为未来扩版本（GL 3.3+）的语义底座候选。

## 七、一轮修复后复测翻案与二次定罪（v2 轮，2026-12-23 00:1x-00:2x）

渲染器侧先落了「编译态拷贝像素」（texture.c/texture_3d.c，push_glTexImage*_copy 单块分配）——装机复测**仍糊**。复测现场（`research/evidence/bug3-mip-far-broken.png`）给出决定性信息：

- **远处出现蓝黑棋盘爆纹 = mipmap 正在被采样**——而游戏 MIN_FILTER=GL_NEAREST 根本不采样 mip → **参数没落地**的铁证；
- 近处仍糊（MAG=LINEAR 默认值生效形态）。

### 二次定罪：glTexParameteri 记录的是栈地址

- [texture_params.c L382-384]：标量入口 `gl4es_glTexParameteri` 把 param 放进**栈上局部变量** `fparam` 再转调 `gl4es_glTexParameterfv(&fparam)`；
- [wrap/gles.h L6893-6902]：`push_glTexParameterfv` 记录 `a3 = (GLfloat*)params` **裸指针**——编译态记的就是那个栈地址，出函数即悬垂；
- 每帧重放读到垃圾值（非法 enum 被吞）→ 游戏设的 MIN/MAG=NEAREST 永远不生效 → 纹理停留在 gl4es 默认 mipmap 滤镜 → 近糊（LINEAR MAG）+ 远炸（采样到坏 mip）。
- 附带确认：一轮修复的门条件 `unpack_align != 4 → 拒绝` 把 `MipMap.gluBuild2DMipmaps` level≥1（align=1）全拒 → mip 数据仍走裸指针悬垂（bufferA/B 复用），与默认 mipmap 滤镜叠加成爆纹。

### 二轮修复（本侧落码，探针同包验证）

1. **texture_params.c**：`gl4es_glTexParameterfv` 编译态改为单块拷贝参数值（BORDER_COLOR=4 float，其余 1 float），重放读自有副本；
2. **texture.c**：`gl4es_texdata_copy_bpp` 门放宽——align==1 行天然紧凑允许拷贝，align∈{2,4} 需行宽满足对齐，align>4 保守拒绝 → mip level≥1 数据也进拷贝路径。

### 终判（真机 O7QCBIZLBMQOUSLB，c0.0.13a_03）

- `research/evidence/bug3-final-check.png`：边界面 rock 恢复 NEAREST 硬边锐利噪点、到地平线粒度均匀，无糊斑无爆纹；水面/terrain/天空正常，370 FPS；
- 用户确认「彻底修复」。

**Bug3 根因一句话**：gl4es 显示列表对「带指针参数的命令」一律记裸指针延迟重放（GL 规范要求编译时拷贝）——`glTexImage2D` 记数据指针（GC/缓冲复用后悬垂 → 纹理内容坏）、`glTexParameteri` 记**栈上参数地址**（出函数即死 → NEAREST 滤镜永不落地，纹理停留默认 mipmap 滤镜）。三症状（近糊/远炸/随机错纹）= 两缺陷叠加。修复=编译态对两类命令做单块拷贝，重放路径零改动。

## 八、待办

- [x] 现场截图核对症状形态（糊斑+锐利 terrain 对照，定罪成立）
- [x] 一轮像素拷贝修复复测翻案 → 二次定罪（参数栈指针）→ 二轮修复装机终验通过
- [x] 移除 ★Seashore-debug 探针（texture.c SEA-TX COPY/RAW/UPLOAD16；texture_params.c PARAM），终版 so+APK 已重打装机（Success，待无探针版冒烟确认）
- [ ] 普查其他版本树「glNewList 内 loadTexture」同型面（受益面：classic 边界/水面；其他 pointer 命令如 glPolygonStipple 使用面）
- [ ] 过账 plan.md / THIRD_PARTY_NOTICES（§8.14 一并）
- [ ] 两仓 commit（明示才提交；渲染器侧一轮修复+本侧二轮修复+探针移除后一起）
