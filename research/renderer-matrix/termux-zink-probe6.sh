#!/data/data/com.termux/files/usr/bin/bash
{
echo "== probe6 $(date)"
echo "-- loader debug --"
VK_LOADER_DEBUG=all vulkaninfo 2>&1 | grep -iE "mali|icd|dlopen|skip|error|fail|FATAL" | head -40
echo "-- dlopen test (python-free): tiny C? fallback readelf --"
readelf -d /vendor/lib64/hw/vulkan.mali.so 2>/dev/null | grep -E "NEEDED|SONAME" | head -15
ls -la /vendor/lib64/mt6886/ 2>/dev/null | grep -iE "vulkan|mali|gles" | head
echo "-- exports check --"
readelf --dyn-syms /vendor/lib64/hw/vulkan.mali.so 2>/dev/null | grep -cE "vkEnumerateInstanceExtensionProperties|vkCreateInstance"
echo "== done $(date)"
} > /sdcard/termux-probe6.txt 2>&1
echo EXIT=$?
