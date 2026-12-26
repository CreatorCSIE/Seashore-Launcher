#!/data/data/com.termux/files/usr/bin/bash
# 第三轮：开 x11-repo 装 mesa，验版本轴与 zink 驱动面。执行: bash /sdcard/termux-zink-probe3.sh
O=/sdcard/termux-probe3.txt
{
echo "== date: $(date)"
echo "-- pkg update --"
pkg update -y 2>&1 | tail -3
echo "-- install x11-repo --"
pkg install -y x11-repo 2>&1 | tail -3
echo "-- install mesa (+vulkan-tools) --"
apt-get install -y mesa 2>&1 | tail -4
apt-get install -y vulkan-tools 2>&1 | tail -2
echo "-- installed --"
dpkg -l | grep -iE "mesa|vulkan"
echo "-- dri/gallium dirs --"
ls -la $PREFIX/lib/dri 2>/dev/null; ls -la $PREFIX/lib/gallium_driver 2>/dev/null
echo "-- libGL version string --"
strings $PREFIX/lib/libGL.so 2>/dev/null | grep -E "Mesa [0-9]" | head -2
echo "-- zink in libGL/dri --"
for f in $PREFIX/lib/dri/* $PREFIX/lib/gallium_driver/*; do [ -e "$f" ] && echo "$f" && strings "$f" | grep -m1 -E "Mesa [0-9]|zink"; done 2>/dev/null
echo "-- vulkaninfo quick (system HAL) --"
vulkaninfo --summary 2>&1 | head -15
} > $O 2>&1
echo "done -> /sdcard/termux-probe3.txt"
