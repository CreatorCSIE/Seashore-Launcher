# 上游 issue 素材稿（MobileGL-Dev/SimpleFPEWrapper）——待用户过目后提交

> 措辞策略（报告 §8 定调）：不报「Mali 泄漏 bug」，报「SFPEW 零 sync 重放流在 Mali 惰性回收路径上的退休缺失 + 已验证规避补丁」。设备只报 SoC/GPU 型号不报序列号。附件：`research/evidence/s1-retirement-heartbeat.patch`。

---

## Issue title

Replay path never creates GPU syncs → unbounded memory growth on Mali (workaround verified: periodic async retirement fences)

## Body (English draft)

**Environment**

- SFPEW 2.0.1 (commit `566fb5f`), MobileGlues 2.0.1.1 (plugin), MediaTek MT6886 / Mali-G610, Android 15
- Game: Minecraft classic-indev 20100618 via a launcher using SFPEW's replay path, `enableANGLE=0`

**Symptom**

While the replay path is actively drawing, the process RSS grows at a constant ~300-430 MB/s until the kernel low-memory-killer terminates it (~20-40 s after the world starts rendering). `dumpsys meminfo` attributes all of it to **GL mtrack**; native/Java heaps and EGL mtrack stay flat. The leak rate is fully decoupled from draw count, frame rate, ring-buffer size and upload style (persistent map / orphan / SubData all leak identically; verified across 11 instrumented builds). MG's own GL-object accounting (Gen/Delete balance, allocation hooks) shows **no API-side counterpart** to the growth — it happens inside `libGLES_mali.so`.

**Root cause (behavioural, on this driver)**

Mali's GLES driver appears to defer retirement of command-stream scratch allocations until GPU sync objects complete. SFPEW's small-list `glDrawElementsBaseVertex` replay path never creates any sync between frames, so nothing is ever retired. This is consistent with the indev-20100207 path (which natively fences per segment) not reproducing, while 20100212+ data shapes do.

**Decisive experiment**

Injecting `glFenceSync` + wait every 64 backend draws: 2/2 runs survive indefinitely (GL mtrack sawtooth 120-320 MB, load peaks of 3-4 GB are reclaimed); the same environment without fences dies in 28 s.

**Verified workaround (async retirement, shipping-grade)**

A fence every N backend BV draws, completed fences reaped by non-blocking poll in submission order, blocking on the oldest only when a 256-deep window is full (backpressure). On-device bisection:

| N | fence rate | result |
|---|---|---|
| 64 | ~1300/s | **survives**, bounded sawtooth |
| 256 | ~400/s | still OOM-killed (~40 s) |
| 1024 | ~60/s | still OOM-killed (~18 s) |

So the retirement cue must arrive faster than the driver's allocation rate; N=64 is our shipping value. Patch attached (single hook in `init.cpp`, ~70 lines). Note the same pattern already exists in SFPEW's own `drawing1x` segmented-fence path (indev ≤0207) — this backfills it onto the fast replay path.

**Not the point of this issue**

Whether the driver's lazy-retirement policy is a bug is deliberately out of scope; the ask is that the replay path give the driver its retirement cue, which is legitimate usage on any deferred-recycling driver.

**Secondary observation (separate small case)**

`MG_MOBILEGLUES_VERSION probe returned -1; glMultiDrawArrays avoided` on every backend state we tried (ANGLE on/off, official plugin builds) — the version macro does not reach SFPEW's probe shader, so SFPEW permanently falls back to per-draw unroll. Fixing the probe would independently reduce call volume on the replay path.

**Repro**

0618-class data shape + MG plugin 2.0.1.1 + SFPEW enabled + `enableANGLE=0`, watch `dumpsys meminfo` GL mtrack for ~30 s after world load.

---

## 提交前待办

- [ ] 用户过目措辞与设备面披露粒度（SoC 型号保留建议=报告 §8）
- [ ] 附件导出：本补丁 + run21 定罪补丁 + 关键 CSV 节选
- [ ] 报告 B 附案（probe -1）已并入上文末段，亦可拆独立 issue
- [ ] 若上游无回应：我方 fork 兜底=定稿 N=64 件重编 built-in AAR（出货通道裁定见工单）
