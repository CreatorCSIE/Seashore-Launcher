#!/data/data/com.termux/files/usr/bin/bash
{
echo "== probe8 $(date)"
vulkaninfo --summary > /sdcard/vkraw.txt 2>&1
echo "vulkaninfo exit=$?"
head -40 /sdcard/vkraw.txt
echo "== done $(date)"
} > /sdcard/termux-probe8.txt 2>&1
echo EXIT=$?
