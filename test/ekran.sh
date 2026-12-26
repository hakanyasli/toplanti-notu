#!/bin/bash
# Emülatörde her adımın ekran görüntüsünü alır.
set -x
P=com.hakan.toplantinotu; O=cikti; mkdir -p $O
shot(){ adb exec-out screencap -p > $O/$1.png; }
adb root; sleep 4; timeout 60 adb wait-for-device
adb shell wm size 1080x2400; adb shell wm density 420
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell 'echo "chrome --disable-fre --no-default-browser-check --no-first-run" > /data/local/tmp/chrome-command-line'
adb shell am set-debug-app --persistent com.android.chrome
adb logcat -c
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1; sleep 5; shot 00_acilis
adb shell am force-stop $P
adb shell "mkdir -p /data/data/$P/shared_prefs; echo '<?xml version=\"1.0\"?><map><string name=\"yapayzeka\">CHATGPT</string></map>' > /data/data/$P/shared_prefs/ayarlar.xml; chown -R \$(stat -c %u:%g /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P"
for i in $(seq 0 11); do adb shell am start -W -n $P/.WizardActivity --ei adim $i; sleep 1; shot $(printf 'adim%02d' $i); done
olc(){ adb exec-out screencap -p > o.png; read W H < <(python3 -c "import struct;d=open('o.png','rb').read(24);print(*struct.unpack('>II',d[16:24]))"); echo "OLCU $W $H"; }
sleep 1
tap(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > u.xml
 python3 - "$1" <<'P' | xargs -r adb shell input tap
import re,sys
x=open('u.xml',encoding='utf8').read()
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0)
    if 'widget.Button' in n and re.search(r'text="[^"]*'+sys.argv[1],n):
        a,b,c,d=map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups()); print((a+c)//2,(b+d)//2); break
P
}
# yapıştırma: boş pano
adb shell am start -W -n $P/.WizardActivity --ei adim 9; sleep 1; tap "YAPIŞTIR"; sleep 2; shot yapistir_bos
# site + rehber çubuğu
adb shell am start -W -n $P/.WizardActivity --ei adim 3; sleep 3; tap "SİTEYİ AÇ"; sleep 25; shot site1
bar(){ olc; adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > u.xml
 xy=$(python3 -c "
import re
x=open('u.xml',encoding='utf8').read()
m=re.search(r'<node [^>]*rehber_dugme[^>]*>',x)
if m:
    a,b,c,d=map(int,re.search(r'bounds=.\[(\d+),(\d+)\]\[(\d+),(\d+)\]',m.group(0)).groups()); print((a+c)//2,(b+d)//2)
"); echo "BAR $xy"; [ -n "$xy" ] && LAST="$xy"; [ -n "$LAST" ] || LAST="$((W*855/1000)) $((H*955/1000))"; adb shell input tap $LAST; }
bar; sleep 3; shot site2
for k in 1 2 3 4; do bar; sleep 2; done; shot site3
bar; sleep 4; shot site4
# mikrofon
adb shell am start -W -n $P/.WizardActivity --ei adim 10; sleep 1; tap "İZİN VER"; sleep 3; shot izin1
adb shell pm grant $P android.permission.RECORD_AUDIO; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell am force-stop $P; adb shell am start -W -n $P/.WizardActivity --ei adim 11; sleep 2; tap "BAŞLAYALIM"; sleep 2; shot bitince_anahtarsiz
# ana ekran: uydurma anahtarla kayıt
adb shell am force-stop $P
adb shell "echo '<?xml version=\"1.0\"?><map><string name=\"yapayzeka\">CHATGPT</string><string name=\"deepgram\">0000000000000000000000000000000000000000</string><boolean name=\"bitti\" value=\"true\"/></map>' > /data/data/$P/shared_prefs/ayarlar.xml"
adb shell am start -W -n $P/.MainActivity; sleep 2; olc; shot ana1; adb shell input tap $((W/2)) $((H*36/100)); sleep 14; shot ana2; adb shell input tap $((W/2)) $((H*36/100)); sleep 10; shot ana3
tap "Ayarlar"; sleep 2; shot ana4
adb shell input keyevent 4; adb shell am start -W -n $P/.WizardActivity --ei adim 9; sleep 1; adb shell settings put system font_scale 1.3; sleep 3; shot buyuk_yazi
adb logcat -d | grep -E "AndroidRuntime|FATAL|toplantinotu" | tail -60 > $O/log.txt
adb shell pm list packages | grep -iE "chrome|bard|quicksearch" >> $O/log.txt
exit 0
