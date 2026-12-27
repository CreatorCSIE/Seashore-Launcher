# 工单：Bug11 运行时 dlopen 依赖序 bug（l10n 哑火，已修）+ 僵尸动画 epoch-nanoTime 量化（甲案换 runtime 结案）（2026-12-27）

- **状态**：**拆两案**——
  - **Bug11a dlopen 依赖序**：**已修复（真机验证通过）**。`Launcher.kt dlopenJavaRuntime` 的 `locateLibs` 按字母序 dlopen，`libinstrument.so`/`libnpt.so` 排在 `libtinyiconv.so` 前致 DT_NEEDED 失败；预加载 libtinyiconv 后三库全 success，**l10n 汉化 agent 复活**（`premain mode=zh entries=963 transformers=1`）+ locale 修补上线。独立战果，保留。
  - **Bug11b 僵尸动画冻结**：**已结案（甲案：换 runtime）**。根因改判过程保留——早前「libnpt=nanoTime 修补、dlopen 成功即修动画」系**误判**——ELF 取证实锤 libnpt 是**字符集/locale 修补库**（导入表全 `iconv_open/iconv/setlocale/__ctype_get_mb_cur_max/strcmp/strdup`，**零 clock_gettime、零 JNI RegisterNatives、零 dlsym/mprotect**，无 hook `System.nanoTime` 的能力）。动画冻结真因=**Internal-8 构建（`1.8.0_482-internal`）的 `System.nanoTime()` 返回 epoch 基数**。**结案证据（2026-12-27 用户切 Internal-17 复跑，`latest_game5.log`）**：`jvm=17.0.21.1-internal`、`nanoRaw=2.0966e13`（boot 基数 ✓）、`fStep=0.0625`、`fTime` 逐采样推进、`arm0.xRot` 摆动、游戏正常启动、l10n 照挂——**Internal-17 时钟源正常，零改动结案**（0.0625 步进=原教旨量化微跳，桌面同款）。设备插桩 jar/json 已还原原始供榫。
- **来源**：批 I 手感轮副产——pc-161148 真机首跑发现「僵尸模型动画卡住」（案卷 §10 新案条目）
- **取证件**：`research/evidence/latest_game3.log`+`latest_game4.log`（[ZDBG] 插桩日志）、`research/evidence/libnpt.so`（ELF 取证）、`research/evidence/pc-161148-dbg.jar`（插桩件，major 52）、`research/evidence/pc-161148-device.jar`（原始备份）

## 表象与鉴别（用户真机五测，2026-12-27）

1. 僵尸正常滑步走（位置 tick 活），仅四肢/起伏僵；2. 破坏粒子正常；3. **Zink 同卡**（排除 gl4es 专属）；4. 0.0.23a_01 卡、0.24 起（动画改 tick 驱动）不卡；5. 重启手机（uptime 5.3h）无效——排除「boot 基数+长 uptime 量化」。
→ 嫌疑收敛：nanoTime 驱动的 `time` 进 float 后恒定；tick 驱动量（yaw/位置）全活。

## 插桩定罪（Zombie.class 重编译，每 180 帧打点）

```
nanoRaw = 1.798366629604541E18   ← epoch 纳秒（2026-12-27 当下时间），非 boot 基数！
dTime   = 1.7983840E10（double 在推进）
fTime   = 1.79838403E10（float 2092 次采样一值不变）
fStep   = ulp(1.798e10) = 2048.0（float 步进 ≫ 帧间增量 ~0.167）→ 全冻
arm0.xRot=1.9405665 leg0.xRot=-1.3583968（恒定）；yawDeg 467→483→…（对照活）
```

**机制**：游戏 `time = (double)System.nanoTime()/1e9*10 + timeOffs`，绝对 nanoTime 进 float。桌面 boot 基数（uptime 2h→time≈7.2e4，ulp=0.0078）逐帧变=动画正常；本 JVM epoch 基数（time≈1.8e10，ulp=2048）帧间增量 0.167 远小于步进→float 冻结→四肢僵。0.24+ 用 tick 驱动 anim 免疫。

## Bug11a 根因与修复（本仓代码，2026-12-27）

[Launcher.kt](../ZalithLauncher/src/main/java/com/seashore/launcher/game/launch/Launcher.kt) `dlopenJavaRuntime()` 尾段 `locateLibs(runtimeHome).forEach { dlopen }` 按**字母序**加载——依赖方先于 `libtinyiconv.so`，dlopen 时 DT_NEEDED 未进 namespace 即失败；`android_update_LD_LIBRARY_PATH` 更新的是默认 namespace，`clns-10`（classloader namespace）不继承。修复=循环前显式预加载 `$javaLibDir/libtinyiconv.so`。编译绿、两台装机、真机复跑日志三库 success + l10n 挂上。**连带**：`libinstrument.so` 同因复活 → `-javaagent` l10n 汉化注入此前全程哑火，本案隐性解锁 LMC 汉化线。

## Bug11b 修复面（已择甲案结案，余一决策）

epoch-nanoTime 是 Internal-8 构建的时钟源选择，无运行时 flag 可改。三候选裁决：
- **甲·换 runtime ✅ 已采**：Internal-17 实测 boot 基数+游戏正常启动+l10n 兼容，结案；
- **乙·游戏侧 class patch**：受影响面=pc-132011~0.0.23a_01 的 `Zombie` 一族——**作废**（甲案零改动即好）；
- **丙·接受 quirk**：**作废**（Internal-8 是开机即冻，非桌面「长跑才退化」）。
- **★遗留决策（待拍板）**：legacy 安装的**默认运行时**是否从 Internal-8 改指 17+（版本 json `javaVersion.majorVersion=8` 的过滤面要不要放宽）。改则全体 legacy 用户免坑；不改则本案以「设置页手动换 runtime」为解，需在使用文档/FAQ 记一笔。

## Bug11b 上游根因终钉（2026-12-27 深夜，运行时源码考古线）

**运行时谱系**：Internal-8 = `openjdk/jdk8u` @ tag **`jdk8u482-ga`**（release 文件 `SOURCE=".:git:cea3cd4c1d7a+"` 与 tag commit `cea3cd4c1d7aa70e…` 逐字对榫，Andrew Hughes 签名）→ 经 `AngelAuraMC/angelauramc-openjdk-build`（Pojav android-openjdk-build-multiarch 的现役 fork，默认分支 buildjre8；aarch64 线因上游 `ffdc8d89` 破坏构建而钉 482 GA）NDK 交叉编译。17/21/25 同源分支线。

**根因**（jdk8u482 `os_linux.cpp` L1383-1420 `clock_init()` + 构建仓 `patches/jdk8u_android.diff` L2242-2264）：
1. JDK8 探测 monotonic 唯一路径= dlopen `librt.so.1`/`librt.so` → dlsym `clock_getres/clock_gettime` → CLOCK_MONOTONIC 试调用；
2. Android 的 `librt.so` 是**空壳 stub**：dlopen **成功**但 dlsym 拿不到符号；
3. 上游补丁的 `RTLD_DEFAULT` 兜底**只挂在 `handle==NULL` 分支**——假 stub 恰好绕过兜底直落 warning；
4. `supports_monotonic_clock()` 永假 → `os::javaTimeNanos()` 走 `gettimeofday`（**epoch 基数**）→ 绝对值入 float 的动画（Zombie 一族）开机即冻。

**铁证**：Internal-8 历次启动日志均有 `OpenJDK 64-Bit Server VM warning: No monotonic clock was available`（latest_game/2/3.log L232）。

**上游修法**（一分支补丁，可提 PR）：`jdk8u_android.diff` 把兜底条件从 `handle==NULL` 扩为「dlsym 失败亦回落 RTLD_DEFAULT（bionic libc 原生有 clock_getres/clock_gettime）」，注意配套 `dlclose` 守卫已有 `#ifndef __ANDROID__`。修好后 8 与 17 时钟源一致，Internal-8 恢复考古价值。

## Bug11b 甲案 shim 落地（2026-12-27 18:56 实测结案）

- **实现**：`native/librt_shim.c`（NDK r27 编 aarch64，6.5KB）导出 `clock_gettime/clock_getres/clock_nanosleep`，constructor 期 `dlsym(RTLD_NEXT)` 转发 bionic 真身，失败回 ENOSYS；产物入 `jniLibs/arm64-v8a/librt.so` 随 APK 打包。
- **生效原理**：游戏同进程 dlopen libjvm，app 进程 `LD_LIBRARY_PATH` 指向自带 native lib 目录，`dlopen("librt.so")` 先命中 shim（优先于 /system 空壳 stub）→ JDK8 `clock_init()` dlsym 拿得到符号 → monotonic 恢复。
- **实测（真机 Internal-8 切回复跑）**：僵尸动画正常（用户肉眼）+ `latest_game6.log` `No monotonic clock` 警告 **0 次**（此前 latest_game/2/3.log L232 每次必打）+ `jvm=1.8.0_482-internal` + l10n 照挂——**四重闭环结案**。
- **遗留决策更新**：Internal-8 已被治活，「默认运行时改指 17+」从免坑刚需降级为可选优化（考古档 8 现在与桌面 Java 8 行为一致=boot 基数），是否仍改待拍板。
- **上游 PR 仍值得提**：shim 只救本启动器进程（LD_LIBRARY_PATH 域内）；`jdk8u_android.diff` 的漏分支修复合入后所有消费该构建的场合受益。
- 量化残留（boot 基数下 uptime 数天后 ulp 涨到 0.125+ 呈跳动）=桌面同款，不修。

## 回收

- 设备 pc-161148 jar/json **已还原原始供榫**（sha1 `6323bd14…`/60480）✓；
- 上游对照：Pojav 系 NativeHelper 显式按依赖序预加载（tinyiconv 先于 npt/instrument），本仓此前漏这层——运行时库池扩充时考虑改拓扑序。
