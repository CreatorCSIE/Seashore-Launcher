# 工单：lwjglx dummy Mouse.setNativeCursor 缺 null 门 → inf-20100618 @ Zink 按 ESC NPE（Bug5 定罪+修复）

- 日期：2026-12-23
- 归属：启动器侧（`LWJGL/<ver>/src` 覆写层，Pojav 血脉 lwjglx dummy 实现既有缺陷）
- 严重度：高（infdev @ Zink 进世界后按 ESC 必崩，游戏菜单不可达）
- 触发面：时序敏感——`setIngameFocus` 时窗口焦点标志未置上的场合（Zink 初始化慢更易命中）；gl4es 路线同雷潜伏，实测时序恰好躲过

## 一、结论

崩溃本体是**纯 Java 缺陷**，Zink 未执行任何相关代码：lwjglx 覆写树 `Mouse.setNativeCursor(Cursor)` 的 dummy 实现 L196 `cursor == null && currentCursor.isEmpty()` **无 null 门**，而 `currentCursor` 初值为 null、且 LWJGL2 语义规定 `setNativeCursor(null)` 合法（=恢复默认光标）。

触发链：

1. 游戏 `setIngameFocus()`（infdev Minecraft L399-403）的 `grabMouseCursor()`（唯一把 `currentCursor` 置非空的途径）被 `Display.isActive()` 门控；
2. `Display.isActive() = displayFocused`（GLFW 焦点回调标志，两路线同一份代码）——Zink 路线时序下 `setIngameFocus` 调用时焦点标志未置位 → `grabMouseCursor` 被跳过 → `currentCursor` 保持 null；
   - 日志佐证：崩溃前 `Grab: true/false` 均来自启动器/legacyfix 的 `setGrabbed` 直调路径（若走过 `setNativeCursor(光标)` 路径则 currentCursor 已非空、不会炸）；
3. ESC → `Minecraft` L420 `Mouse.setNativeCursor(null)`（仅 catch LWJGLException）→ L196 对 null 调 `.isEmpty()` → NPE → 游戏线程终止。

**归因一句话**：缺陷本体=lwjglx dummy `setNativeCursor` 违反 LWJGL2「传 null 合法」语义（既有雷）；Zink 只是改变时序把雷踩响（与 Bug4 同模式：底座如实工作 → 暴露兼容层缺口）。gl4es 路线「不炸」纯属时序侥幸。

## 二、证据

- 崩溃日志：`research/evidence/zink-inf20100618-esc-crash.log` 末段：

```
Grab: false
java.lang.NullPointerException
	at org.lwjgl.input.Mouse.setNativeCursor(Mouse.java:196)
	at net.minecraft.client.d.k(Unknown Source)
```

- 缺陷代码：`LWJGL/3.3.3/src/main/java/org/lwjgl/input/Mouse.java` L108（`private static Cursor currentCursor;` 初值 null）+ L196（无判空）；
- 游戏调用点：infdev-20100618 `Minecraft.java` L420（ESC 路径）、`MouseHelper.java` L48（grab 路径，被 `Display.isActive()` 门控）。

## 三、修复（已实施，2026-12-23）

双树 `Mouse.java` L196 补 null 门（渲染器无关，顺带把 gl4es 路线的同款时序雷一并排掉）：

```java
if(cursor == null && currentCursor != null && currentCursor.isEmpty()) {
```

语义：`currentCursor == null`（从未设过自定义光标）时 `setNativeCursor(null)` 为无害 no-op——ungrab 由启动器/游戏自身的 `setGrabbed(false)` 完成（日志中 `Grab: false` 先于 NPE 打印即此路径）。

## 四、验证

- 静态：装机 jar 字节码核验 `ifnull` 门在位（javap offset 7）；
- 实机（**2026-12-23 用户复测通过，销案**）：Zink @ inf-20100618——ESC 开菜单/回世界反复操作，光标抓取与恢复正常、无 NPE；
- 建议加测：gl4es 路线 infdev ESC 回归（同修复覆盖，应无变化）。

## 五、影响面与风险

- 改动仅放宽一条判空，不改变任何既有非空路径行为；
- 双 LWJGL 树（3.3.3/3.4.1）同步，随 lwjglxPatched 注入重打；
- 关联：本修复与 Bug4 同包（merged jar + lwjglx jar 重打链）出机。
