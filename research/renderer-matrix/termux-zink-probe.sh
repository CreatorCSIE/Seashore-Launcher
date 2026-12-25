#!/data/data/com.termux/files/usr/bin/bash
# Termux zink-on-Mali 预探脚本（只读盘查，不装件）——在 Termux 里执行: bash /sdcard/termux-zink-probe.sh
O=/sdcard/termux-probe.txt
{
echo "== date: $(date)"
echo "== termux prefix: $PREFIX"
echo "-- dpkg mesa/vulkan/x11 --"
dpkg -l 2>/dev/null | grep -iE "mesa|vulkan|x11|glx" || echo "(none installed)"
echo "-- zink driver .so --"
find $PREFIX/lib -iname "*zink*" -o -iname "swrast*" -o -iname "libGL*" 2>/dev/null | head -10
echo "-- libvulkan present --"
ls $PREFIX/lib/libvulkan.so /system/lib64/libvulkan.so 2>/dev/null
echo "-- gallium drivers shipped --"
ls $PREFIX/lib/gallium_driver 2>/dev/null || ls $PREFIX/lib/dri 2>/dev/null
echo "-- glxinfo/vulkaninfo bins --"
which glxinfo vulkaninfo es2_info 2>/dev/null
} > $O 2>&1
echo "done -> /sdcard/termux-probe.txt"
