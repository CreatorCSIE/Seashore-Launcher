# Seashore Launcher 第三方组件与开源合规说明（ZL2 rebase 线）

## 本项目自身的许可

Seashore Launcher 是基于 **Zalith Launcher 2**（GPL-3.0）rebase 的衍生作品。
本项目以 **GNU GPL-3.0** 授权（继承基座），完整协议全文见工程根目录的 `LICENSE`。

### 发布者的义务（GPL-3.0）

1. **分发（发布 APK / 任何形式分发）时必须同时提供完整对应的源码**（可放到公开仓库并在下载页给出链接）。
2. 保留所有版权声明与许可声明（本文件与 `LICENSE` 必须随源码一起提供）。
3. 若修改了上游代码，需以 GPL-3.0 兼容许可开放修改后的源码。

### 基座继承声明

本仓主分支的工程主体 = **Zalith Launcher 2 2.8.2**（作者 **Movtery**，仓库 <https://github.com/ZalithLauncher/ZalithLauncher2>，GPL-3.0）种子迁入（commit `edfbb30`）。`LICENSE` 中上游署名区为权利声明，**必须保留**；品牌（名称/图标/包名）按 GPL 规则不随代码继承，Seashore 面自建。

### 历史线声明（QCL / HMCL-PE）

2026-10 ~ 2026-12 曾以 **Quanta-Craft-Launcher（QCL）** 为基座施工（QCL 自身为 **HMCL-PE** 衍生，作者 Tungs）；转线 rebase 后**主分支已不含任何 QCL/HMCL 代码**，该时代工程全史与其对应的第三方声明归档于 `qcl-base` 分支的同名文件。主分支仍存留的 QCL 时代产物均为 **Seashore 自有工作成果**（`libss_gl4es.so` fork、`tools/indev_saveload_fix/` 三件、调研案卷），无第三方义务残留。

## 第三方组件清单

### 基座随带的执行栈与二进制（`ZalithLauncher/libs/`、`src/main/assets/`）

| 组件 | 作者 / 来源 | 许可 | 用途 |
|---|---|---|---|
| **Zalith Launcher 2** | MovTery / ZalithLauncher | GPL-3.0 | 本项目基座（工程主体） |
| PojavLauncher 谱系 | PojavLauncherTeam（已归档，后继 Amethyst-Android） | LGPL-3.0 | 执行栈血统（JVM 启动、lwjglx、移植件） |
| Caciocavallo（`cacio-shared` / `cacio-androidnw` 1.10-SNAPSHOT） | OpenJDK 项目 / Pojav 谱系 fork | GPL-2.0 with Classpath Exception | headless AWT 实现（游戏侧 Swing/AWT 面） |
| ResConfHack.jar | ZL2 自有件 | GPL-3.0（随基座） | DNS 注入器 |
| LWJGL 2/3（`LWJGL/` 模块 + natives aar 3.3.3/3.4.1） | LWJGL 团队 | BSD-3-Clause | OpenGL / 输入 / 音频绑定 |
| lwjglx 源码级覆写（`Display.java`+`GLFW.java` stub，`LWJGL/<ver>/src/main/java/org/lwjgl/`） | ZalithLauncher/lwjgl3 fork 链（ZL2←FCL←Amethyst←Pojav 谱系），钉 `wip/rebase_3.3.3 @ 5a85b23b` 与 `wip/rebase_3.4.1` 分支切源 | BSD-3-Clause（LWJGL 基底） | ★竞态修复A/B：GLFW stub 注册即重放 + `glfwPollEvents` 电平对账；★修复C：windowSizeCallback 权威尺寸直写 + setCallbacks 换序；★修复D/D2：create() 初值按 `glfwstub.windowWidth/Height` 播种 + Applet 形态 parent.setSize 补全（b1.7.3 首帧全屏）。编译后注入重打的 lwjgl-lwjglx.jar（构建任务 `lwjglxPatched`） |
| NG-GL4ES（`NG-GL4ES-release.aar`） | NG-GL4ES 项目（gl4es fork） | MIT（内嵌 glslang 为 Apache-2.0） | GL→GLES 转译层之一 |
| gl4es | ptitSeb 等 | MIT | 转译层上游（Seashore-Renderer fork 的根） |
| **Seashore-Renderer（`libss_gl4es.so`）** | CreatorCSIE（fork NG-GL4ES/Krypton，独立仓） | GPL-3.0（MIT→GPL 方向衍生） | 本项目默认推荐渲染器 |
| Seashore-Renderer 自有补丁面（★注记，独立仓源码内） | 本项目（Seashore 自有工作） | GPL-3.0（随 fork） | ★Bug2：GL_SELECT 仿真 w=1 补丁+近平面裁剪族（render.c，classic 拾取偏移）；★Bug3：边界纹理模糊修复；★Bug8/9：云错位族——STAGE_MATRIX 归属打标（matrix.c/list.h/listdraw.c）、批记录期 glActiveTexture tmu 即时推进（texture_params.c）、FPE texcoord varying 与顶点 tmp_tex/tmp_tcoor 钉 highp（fpe_shader.c，0618 fancy 云错位反弹根治） |
| MobileGlues（`MobileGlues-release.aar`） | MobileGlues 项目 | LGPL-2.1（aar 内置许可全文实证） | 另一转译后端选项 |
| Kopper / Zink（`kopper-zink-release.aar`） | Kopper 项目（Mesa 移植） | MIT 为主（aar 内置 mesa-licenses 实证） | GL 1.x 软件/转译路径 |
| SDL2-compat / SDL3（`SDL-release.aar`） | Sam Lantinga / libsdl.org | zlib（aar 内置许可全文实证） | 输入/窗口后端 |
| SPIRV-Cross（`spirv-cross-natives.aar`） | KhronosGroup | Apache-2.0 | 着色器跨后端转换 |
| SimpleFPEWrapper（`SimpleFPEWrapper-release.aar`） | SimpleFPE 项目 | 见其仓库声明 | 固定管线软件光栅 |
| OpenAL Soft（`openal-soft-release.aar`） | kcat 等 | LGPL-2.0 | 音频 |
| OpenNBT（`opennbt-1.6.jar`） | MovTery（ZL2 自建，manifest 实证） | GPL-3.0（随基座） | NBT 读写 |
| 捆绑 JRE（`assets/runtimes/jre-8/17/21/25`） | OpenJDK 及移动端移植构建 | GPL-2.0 with Classpath Exception | 游戏 Java 运行时 |
| JNA（`assets/runtimes/jna`） | java-native-access | Apache-2.0 / LGPL-2.1 双许可 | native 桥 |
| authlib-injector / nide8auth（`assets/components/auth_libs/`） | yushijinhun / 见其仓库声明 | MIT / 见其仓库声明 | 第三方认证注入 |
| launcher 组件（forge_installer、HMCLTransformerDiscoveryService、MioLaunchWrapper、MioLibPatcher） | Forge / HMCL / Mio 谱系 | 见各自仓库声明 | 现代版安装链随带件（Seashore 特化面外，保留随基座） |
| Terracotta（`Terracotta/` 模块） | BurningTNT | **AGPL-3.0** | 多人联机（NAT 穿透 / 组网） |
| EasyTier（Terracotta 内嵌底层） | EasyTier 项目 | LGPL-3.0 | 组网底层 |

### Gradle 依赖库（`gradle/libs.versions.toml` 钉版）

AndroidX（Compose / Material3 / Room / Media3 / WebKit / lifecycle 等）、Google Material Components、Hilt/Dagger、Kotlin 标准库与 kotlinx-coroutines/serialization、Coil、Ktor、zip4j、materialKolor、compose-richtext 等——均为 **Apache-2.0**（AndroidX 系）或各自仓库声明的宽松许可，义务以各上游 LICENSE 全文为准（APK 内随 ZL2 开源许可页分发）。

### 数据端点与服务（非代码分发）

| 来源 | 性质 |
|---|---|
| Betacraft 档案（`version_list.txt` / jar 档案 / 资产索引） | 老版本通道数据源，构件版权归 Mojang，端点使用见其站点条款 |
| Mojang / Piston 官方与镜像元数据 | 版本 manifest / 资产下载源 |
| legacyfix-attic / LegacyMCLocalization（姊妹仓，CreatorCSIE） | 本项目自有 agent 构件，GPL-3.0，安装期经 libraries 通道拉取 |

## 署名位置

基座关于页/开源许可页随品牌剥离批（plan.md 批 B）一并改为 Seashore 口径，**上游致谢（ZL2/MovTery 及其清单）不得移除**；本文件与 `LICENSE` 随源码分发。

## 多人联机的使用限制（合规与免责）

多人联机功能（Terracotta，AGPL-3.0）继承基座限制口径：仅限 **中国大陆地区** 使用；境外使用风险由使用者自行评估承担。Terracotta 的 AGPL-3.0 义务（网络服务条款亦适用）以 `Terracotta/` 模块内上游声明为准。

## Minecraft 资产免责

Minecraft 游戏本体、资产、贴图、商标与品牌版权归 **Mojang Studios / Microsoft** 所有（含 Betacraft 分发的历史构件），遵循 Minecraft EULA；本仓库零入库、零分发，启动器仅按用户指令代为下载。
