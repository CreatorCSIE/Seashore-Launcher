#!/data/data/com.termux/files/usr/bin/bash
# 第二轮：装 mesa-zink 并验版本轴/驱动面。执行: bash /sdcard/termux-zink-probe2.sh
O=/sdcard/termux-probe2.txt
{
echo "== date: $(date)"
echo "-- installing mesa-zink (may take a bit) --"
pkg install -y mesa-zink 2>&1 | tail -5
echo "-- installed version --"
dpkg -l | grep -i mesa
echo "-- gallium drivers shipped --"
ls -la $PREFIX/lib/gallium_driver 2>/dev/null || ls -la $PREFIX/lib/dri 2>/dev/null || echo "(no gallium_driver dir)"
echo "-- libGL Mesa version string --"
strings $PREFIX/lib/libGL.so 2>/dev/null | grep -E "Mesa [0-9]" | head -3
echo "-- zink .so version --"
for f in $PREFIX/lib/gallium_driver/* $PREFIX/lib/dri/*; do [ -e "$f" ] && echo "$f:" && strings "$f" | grep -m1 -E "Mesa [0-9]"; done 2>/dev/null
echo "-- vulkan loader on termux side --"
ls $PREFIX/lib/libvulkan.so 2>/dev/null || echo "(no termux-side libvulkan yet)"
echo "-- libGL dependencies (NEEDED) --"
readelf -d $PREFIX/lib/libGL.so 2>/dev/null | grep NEEDED | head -8
} > $O 2>&1
echo "done -> /sdcard/termux-probe2.txt"
