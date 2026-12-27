# 工单：Bug11 运行时 dlopen 依赖序 bug（l10n 哑火，已修）+ 僵尸动画 epoch-nanoTime 量化（另案待决）（2026-12-27 立案）

- **状态**：**拆两案**——
  - **Bug11a dlopen 依赖序**：**已修复（真机验证通过）**。`Launcher.kt dlopenJavaRuntime` 的 `locateLibs` 按字母序 dlopen，`libinstrument.so`/`libnpt.so` 排在 `libtinyiconv.so` 前致 DT_NEEDED 失败；预加载 libtinyiconv 后三库全 success，**l10n 汉化 agent 复活**（`premain mode=zh entries=963 transformers=1`）+ locale 修补上线。独立战果，保留。
  - **Bug11b 僵尸动画冻结**：**根因改判，未修**。★修正：早前「libnpt=nanoTime 修补、dlopen 成功即修动画」系**误判**——ELF 取证实锤 libnpt 是**字符集/locale 修补库**（导入表全 `iconv_open/iconv/setlocale/__ctype_get_mb_cur_max/strcmp/strdup`，**零 clock_gettime、零 JNI RegisterNatives、零 dlsym/mprotect**，无 hook `System.nanoTime` 的能力）。动画冻结真因=本 Android OpenJDK-8 构建（`1.8.0_482-internal`）的 `System.nanoTime()` 返回 **epoch 基数**（1.798e18 ns），非桌面开机基数。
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

## Bug11b 修复面（待拍板，未开工）

epoch-nanoTime 是本 JVM 构建的时钟源选择，无运行时 flag 可改。候选：
- **甲·换 runtime**：验其余内置运行时是否 boot 基数 nanoTime（若是，切 runtime 即修，零游戏改动）——**最优先，成本最低**；
- **乙·游戏侧 class patch**：受影响面=pc-132011~0.0.23a_01 的 `Zombie`（绝对 nanoTime 入 float），install 期改写为差分式（`nanoTime - 启动基线`）；面窄但需进 LegacyInstall 注入链；
- **丙·接受 quirk**：桌面长 uptime 同样会撞 float 步进（数天级），属原教旨行为——但本 JVM 是**开机即冻**，非「长跑才退化」，体验损失大，不建议默认接受。
- 量化残留（即便换 boot 基数，uptime 数天后 ulp 仍涨到 0.125+ 呈跳动）=桌面同款，不修。

## 回收

- 设备 pc-161148 jar/json 待还原原始供榫（sha1 `6323bd14…`/60480）——Bug11b 定案前保留插桩件便于复验；
- 上游对照：Pojav 系 NativeHelper 显式按依赖序预加载（tinyiconv 先于 npt/instrument），本仓此前漏这层——运行时库池扩充时考虑改拓扑序。
