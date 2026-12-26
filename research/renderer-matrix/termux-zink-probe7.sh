#!/data/data/com.termux/files/usr/bin/bash
{
echo "== probe7 $(date)"
cat > $PREFIX/share/vulkan/icd.d/mali.json <<'JSON'
{
  "file_format_version": "1.0.1",
  "ICD": { "library_path": "/system/lib64/libvulkan.so", "api_version": "1.3.0" }
}
JSON
echo "-- vulkaninfo via system loader passthrough --"
vulkaninfo --summary 2>&1 | sed -n '/Devices:/,$p' | head -30
echo "-- zink smoke (needs DISPLAY; skip if none) --"
if [ -n "$DISPLAY" ]; then
  MESA_LOADER_DRIVER_OVERRIDE=zink timeout 30 glxinfo 2>&1 | grep -iE "renderer string|opengl version|vendor string" | head -6
else echo "no DISPLAY - skip"; fi
echo "== done $(date)"
} > /sdcard/termux-probe7.txt 2>&1
echo EXIT=$?
