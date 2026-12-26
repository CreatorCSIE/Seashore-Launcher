#!/data/data/com.termux/files/usr/bin/bash
{
echo "== probe5 $(date)"
mkdir -p $PREFIX/share/vulkan/icd.d
for P in /vendor/lib64/hw/vulkan.mali.so /vendor/lib64/mt6886/vulkan.mali.so; do
  [ -f $P ] && cat > $PREFIX/share/vulkan/icd.d/mali.json <<JSON
{
  "file_format_version": "1.0.1",
  "ICD": { "library_path": "$P", "api_version": "1.3.0" }
}
JSON
  [ -f $PREFIX/share/vulkan/icd.d/mali.json ] && echo "ICD json -> $P" && break
done
echo "-- vulkaninfo --summary --"
vulkaninfo --summary 2>&1 | grep -A6 "GPU" | head -40
echo "-- glxinfo zink --"
MESA_LOADER_DRIVER_OVERRIDE=zink LIBGL_DEBUG=verbose glxinfo 2>&1 | grep -iE "renderer|vendor|version: 4|opengl version" | head -8
echo "-- glxinfo default --"
glxinfo 2>&1 | grep -iE "renderer string|opengl version" | head -4
echo "== done $(date)"
} > /sdcard/termux-probe5.txt 2>&1
echo EXIT=$?
