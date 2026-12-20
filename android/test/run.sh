set -x
P=dz.automat31.caisse; D=/data/data/$P; mkdir -p out
shot(){ sleep ${2:-2}; adb exec-out screencap -p > out/$1.png; }
adb root; sleep 4; adb wait-for-device
adb install old.apk; adb shell am start -W -n $P/.MainActivity; sleep 6
adb shell am force-stop $P
U=$(adb shell stat -c %U $D | tr -d '\r')
adb push android/test/caisse.json $D/files/caisse.json; adb shell chown $U:$U $D/files/caisse.json; adb shell restorecon $D/files/caisse.json
adb shell am start -W -n $P/.MainActivity; shot 0-ancienne 6
adb shell am force-stop $P
adb install -r new.apk || exit 1
adb logcat -c
adb shell am start -W -n $P/.MainActivity; shot 1-accueil 12
W=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | cut -dx -f1); H=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | cut -dx -f2 | tr -d '\r')
NB=$(adb shell dumpsys window | grep -oE 'navigationBars.*frame=\[0,[0-9]+\]' | grep -oE '[0-9]+\]$' | tr -d ']' | head -1); NB=${NB:-$((H-63))}
Y=$((NB-100)); echo "W=$W H=$H NB=$NB"
adb shell input tap $((W*3/10)) $Y; shot 2-voitures
adb shell input tap $((W/2)) $Y; shot 3-saisie
adb shell input keyevent 4; shot 4-retour
adb shell input tap $((W/2)) $Y; sleep 2; adb shell input keyboard text 2,5; shot 5-tape
adb shell input tap $((W/2)) $Y; shot 6-enregistre 3
adb pull $D/files/caisse.json out/apres.json; adb pull $D/files/caisse-v1.json out/v1.json
adb shell am force-stop $P; adb shell cmd uimode night yes; adb shell am start -W -n $P/.MainActivity; shot 7-sombre 8
adb logcat -d | grep -iE 'chromium|AndroidRuntime' | tail -40 > out/log.txt
python3 - <<'PY'
import json
a=json.load(open('android/test/caisse.json'));b=json.load(open('out/apres.json'));v=json.load(open('out/v1.json'))
print('copie v1 identique',v==a)
for k in a: print(k,len(a[k]),len(b[k]),'anciens intacts',all(b[k].get(i)==x for i,x in a[k].items()))
print('nouveau',[x for i,x in b['moves'].items() if i not in a['moves']])
PY
