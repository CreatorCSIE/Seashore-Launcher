/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

/*
 * librt.so 转发 shim（Bug11b，详见 research/workorder-bug11-nanotime-epoch.md）
 *
 * JDK8 os::Linux::clock_init() 只经 dlopen("librt.so") + dlsym 探测
 * clock_getres/clock_gettime；Android 的 /system/lib64/librt.so 是空壳
 * stub（dlopen 成功但无符号），导致 supports_monotonic_clock() 永假，
 * System.nanoTime() 回退 gettimeofday（epoch 基数），绝对值入 float 的
 * 游戏动画（pre-classic Zombie 一族）开机即冻。
 *
 * 本 shim 打包进 jniLibs（app 进程 LD_LIBRARY_PATH 优先于 /system），
 * 导出与 bionic libc 同签名的 clock_* 符号并转发真身，使 JDK8 探测成功。
 *
 * 编译（NDK r27，arm64）：
 *   clang --target=aarch64-linux-android21 -shared -fPIC -O2 \
 *       -o ../ZalithLauncher/src/main/jniLibs/arm64-v8a/librt.so librt_shim.c -ldl
 */

#define _GNU_SOURCE
#include <dlfcn.h>
#include <time.h>
#include <errno.h>

static int (*real_clock_gettime)(clockid_t, struct timespec *);
static int (*real_clock_getres)(clockid_t, struct timespec *);
static int (*real_clock_nanosleep)(clockid_t, int, const struct timespec *, struct timespec *);

__attribute__((constructor))
static void librt_shim_init(void) {
    real_clock_gettime = (int (*)(clockid_t, struct timespec *))dlsym(RTLD_NEXT, "clock_gettime");
    real_clock_getres = (int (*)(clockid_t, struct timespec *))dlsym(RTLD_NEXT, "clock_getres");
    real_clock_nanosleep = (int (*)(clockid_t, int, const struct timespec *, struct timespec *))dlsym(RTLD_NEXT, "clock_nanosleep");
}

int clock_gettime(clockid_t clk, struct timespec *ts) {
    if (real_clock_gettime == NULL) {
        errno = ENOSYS;
        return -1;
    }
    return real_clock_gettime(clk, ts);
}

int clock_getres(clockid_t clk, struct timespec *res) {
    if (real_clock_getres == NULL) {
        errno = ENOSYS;
        return -1;
    }
    return real_clock_getres(clk, res);
}

int clock_nanosleep(clockid_t clk, int flags, const struct timespec *req, struct timespec *rem) {
    if (real_clock_nanosleep == NULL) {
        errno = ENOSYS;
        return -1;
    }
    return real_clock_nanosleep(clk, flags, req, rem);
}
