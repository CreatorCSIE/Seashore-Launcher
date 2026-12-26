# 工单：lwjglx 桥 LWJGL2 兼容缺口——ARBOcclusionQuery.glGetQueryObjectuARB 签名缺失 → inf-20100618 @ Zink 启动后崩溃（Bug4 定罪+修复）

- 日期：2026-12-23
- 归属：启动器侧（`LWJGL/<ver>/src` 覆写层）
- 严重度：高（infdev 20100618「性能更新」版在 Zink 路线进世界即崩，遮挡剔除=该版本核心路径）
- 触发面：所有「如实上报 GL_ARB_occlusion_query」的渲染底座（Zink/Mesa、真 GL）；gl4es 不上报该扩展 → 游戏走不到调用点 → 不炸

## 一、结论

inf-20100618 的 `RenderGlobal` 在遮挡查询回读时调 **LWJGL2 旧名** `ARBOcclusionQuery.glGetQueryObjectuARB(int,int,IntBuffer)`；运行时类解析到的是**官方 LWJGL3 `lwjgl-opengl.jar` 的同名类**（LWJGL3 已把该方法改名 `glGetQueryObjectuivARB`，多个 `i`）→ `NoSuchMethodError`。上游 LWJGL3 核心未动过（lwjgl.jar SHA-1 与 libs 原件逐字节一致），缺口在 **lwjglx 兼容层没提供 LWJGL2 签名的 ARBOcclusionQuery**（上游 lwjglx 只带 ARBBufferObject/EXTAbgr/EXTTextureRectangle 三个扩展类）。

**不是 Zink 的 bug**——Zink/Mesa 按规范上报能力，暴露了兼容层既有缺口；与 Bug1（create 硬检查）同族。

## 二、证据链

### 崩溃现场（真机 O7QCBIZLBMQOUSLB，Kopper Zink，inf-20100618）

`research/evidence/zink-inf20100618-game.log` L252：

```
java.lang.NoSuchMethodError: org.lwjgl.opengl.ARBOcclusionQuery.glGetQueryObjectuARB(IILjava/nio/IntBuffer;)V
	at net.minecraft.client.a.b.a(Unknown Source)
```

- Zink 环境本体健康：`zink (Mali-G610 MC4)` / Mesa 23.0.4 / GL 4.6 Compatibility Profile，正常进游戏、OpenAL 初始化、gl4esquad Applied；
- 游戏侧门控：`RenderGlobal` L88 `occlusionEnabled = GLContext.getCapabilities().GL_ARB_occlusion_query`——gl4es 报 false 走不到，Zink 报 true 撞上。

### 签名差分（javap 官方类 + 游戏调用点全枚举）

游戏 5 个调用点（infdev-20100618 `RenderGlobal` L95/427/429/455/459）：

| LWJGL2 签名 | LWJGL3 官方类 | 判定 |
|---|---|---|
| `glGenQueriesARB(IntBuffer)` | 有 | ✓ |
| `glBeginQueryARB(int,int)` / `glEndQueryARB(int)` | 有 | ✓ |
| `glGetQueryObjectuARB(int,int,IntBuffer)` ×2 | **无**（更名 `glGetQueryObjectuivARB`） | ✗ 崩溃点 |

### 类加载遮蔽关系（为何修在覆写层而非 lwjglx jar）

classpath：`lwjgl.jar : lwjgl-<ver>-merged-modules.jar : … : lwjgl-lwjglx.jar`——官方类在 merged jar（排前），往 lwjglx jar 加同名类会被遮蔽。而 `LWJGL/<ver>/src/main/java` 覆写层经 merged 任务编译注入、**优先于官方 jar 类**（实证：merged jar 内 GLCapabilities 258323B=本仓编译版≠官方 257735B；GLFW 51138B=覆写版≠官方 60021B）。

## 三、修复（已实施，2026-12-23）

新增覆写类（双树同构）：

- `LWJGL/3.3.3/src/main/java/org/lwjgl/opengl/ARBOcclusionQuery.java`
- `LWJGL/3.4.1/src/main/java/org/lwjgl/opengl/ARBOcclusionQuery.java`

要点：保留 LWJGL3 原版全部公开 API 签名（**纯 Java 转发官方 GL15**，不声明 `ngl*` native、零 JNI 绑定风险），补 LWJGL2 兼容别名 `glGetQueryObjectuARB(int,int,IntBuffer)`（+`int[]` 变体）→ 转发 `GL15.glGetQueryObjectuiv`。

## 四、验证

- 静态：重打双 merged jar，javap 确认 `ARBOcclusionQuery.class` 已是覆写版（3121B，含 `glGetQueryObjectuARB(IILjava/nio/IntBuffer;)V`）；
- 实机：Zink @ inf-20100618 复跑——`NoSuchMethodError` 消失，成功进世界，ESC 链路（Bug5 修复后）反复开/关菜单通过（2026-12-23 用户复测，**Bug4 销案**）；
- 待验：遮挡剔除效果（转视角远处被挡区块裁剪）、游玩帧率对比。

## 五、影响面与风险

- 新增类只在游戏实际调用遮挡查询时加载；gl4es 路线（不上报扩展）行为零变化；
- 转发版丢弃原类的 native 直绑路径（原版 `ngl*` 由 lwjgl-opengl 自带 JNI 提供）——改为经 GL15 公共方法转发，语义等价（ARB 查询=核心 1.5 查询），GLES 后端（gl4es）不受影响（走不到）；
- 普查提示：其他 LWJGL2 更名/签名漂移的 ARB 类（如 glGetQueryObjectiARB 变体、ARB 时代其他旧名）后续按同法「Zink 预言机」分诊补录。
