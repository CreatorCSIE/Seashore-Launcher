# 批 D · Indev_saveload_fix 补丁 jar 构建脚本
# 用法: powershell -File tools/indev_saveload_fix/build.ps1
# 产物: ZalithLauncher/src/main/assets/components/caciocavallo/seashore-saveload-fix.jar
#       （随 caciocavallo 组件解包到设备 CACIO_8 目录，搭 -Xbootclasspath/p 通道，
#         Launcher.kt 已保证本 jar 排在 cacio-shared 之前）

$ErrorActionPreference = "Stop"
$here   = $PSScriptRoot
$repo   = Split-Path -Parent (Split-Path -Parent $here)
$assets = Join-Path $repo "ZalithLauncher\src\main\assets\components\caciocavallo"
$jdk8   = "C:\Program Files\Java\jdk1.8.0_202\bin"
$build  = Join-Path $here "build"

Remove-Item -Recurse -Force $build -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path (Join-Path $build "classes") | Out-Null

& (Join-Path $jdk8 "javac.exe") -encoding UTF-8 `
    -cp (Join-Path $assets "cacio-shared-1.10-SNAPSHOT.jar") `
    -d (Join-Path $build "classes") `
    (Join-Path $here "src\CacioFileDialogPeer.java") `
    (Join-Path $here "src\javax\swing\JFileChooser.java")
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

$target = Join-Path $assets "seashore-saveload-fix.jar"
& (Join-Path $jdk8 "jar.exe") cf $target -C (Join-Path $build "classes") .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }

Write-Host "OK: $target"
