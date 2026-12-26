#!/system/bin/sh
# 设备端 v3: 立即对游戏进程高频抓线程表 75 轮(1s/轮)，由调用方控制点击时机
LOG=/data/media/0/Android/data/com.seashore.launcher.debug/files/.minecraft/versions/b1.7.3/SeashoreLauncher/latest_game.log
OUT=/data/local/tmp/quitdump
rm -rf $OUT; mkdir -p $OUT
PID=$(ps -A | grep ':game' | awk '{print $2}' | head -1)
echo "pid=$PID start=$(date +%T)" > $OUT/status.txt
if [ -z "$PID" ]; then echo NOGAME >> $OUT/status.txt; exit 1; fi
r=1
while [ $r -le 75 ]; do
  ST=$(awk '/^State/{print $2}' /proc/$PID/status 2>/dev/null)
  if [ -z "$ST" ]; then echo "round $r: process gone at $(date +%T)" >> $OUT/status.txt; break; fi
  {
    echo "#round $r $(date +%T.%N) mainstate=$ST"
    for t in /proc/$PID/task/*; do
      n=$(cat $t/comm 2>/dev/null)
      s=$(awk '/^State/{print $2}' $t/status 2>/dev/null)
      w=$(cat $t/wchan 2>/dev/null)
      echo "$n|$s|$w"
    done
  } > $OUT/threads_r$r.txt 2>/dev/null
  r=$((r+1))
  sleep 1
done
echo "end=$(date +%T)" >> $OUT/status.txt
grep -c "Stopping" $LOG >> $OUT/status.txt 2>/dev/null
echo ALLDONE >> $OUT/status.txt
