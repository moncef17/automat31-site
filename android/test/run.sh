set -x
P=dz.automat31.caisse; D=/data/data/$P; mkdir -p out
shot(){ sleep ${2:-2}; adb exec-out screencap -p > out/$1.png; }
adb root; sleep 4; adb wait-for-device
adb shell settings put global hide_error_dialogs 1; adb shell settings put secure show_first_crash_dialog 0; adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS; sleep 25
cat > tap.py <<'PY'
import subprocess,sys,re,time
for _ in range(6):
    subprocess.run('adb shell uiautomator dump /sdcard/u.xml',shell=True,capture_output=True)
    x=subprocess.run('adb shell cat /sdcard/u.xml',shell=True,capture_output=True,text=True).stdout
    m=[n for n in re.findall(r'<node [^>]*>',x) if re.search(r'(text|content-desc)="(%s)"'%sys.argv[1],n)]
    if m:
        a,b,c,d=map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',m[-1]).groups()); print('tap',sys.argv[1],(a+c)//2,(b+d)//2)
        subprocess.run(f'adb shell input tap {(a+c)//2} {(b+d)//2}',shell=True); sys.exit()
    time.sleep(1)
print('ABSENT',sys.argv[1], re.findall(r'(?:text|content-desc)="([^"]+)"',x)[:40])
PY
adb install old.apk; adb shell am start -W -n $P/.MainActivity; sleep 6
adb shell am force-stop $P
U=$(adb shell stat -c %U $D | tr -d '\r')
adb push android/test/caisse.json $D/files/caisse.json; adb shell chown $U:$U $D/files/caisse.json; adb shell restorecon $D/files/caisse.json
adb shell am start -W -n $P/.MainActivity; shot 0-ancienne 6
adb shell am force-stop $P
adb install -r new.apk || exit 1
adb logcat -c; adb logcat -G 8M; alive(){ echo "VIVANT $1 pid=$(adb shell pidof $P) $(adb shell dumpsys activity activities | grep -m1 topResumedActivity | grep -o 'u0 [^ ]*')"; }
adb shell am start -W -n $P/.MainActivity; shot 1-accueil 12
W=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | cut -dx -f1); H=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | cut -dx -f2 | tr -d '\r')
NB=$(adb shell dumpsys window | grep -oE 'navigationBars.*frame=\[0,[0-9]+\]' | grep -oE '[0-9]+\]$' | tr -d ']' | head -1); NB=${NB:-$((H-63))}
Y=$((NB-100)); echo "W=$W H=$H NB=$NB"
adb shell input tap $((W*3/10)) $Y; shot 2-voitures
adb shell input tap $((W/2)) $Y; shot 3-saisie
adb shell input keyevent 4; shot 4-retour; alive retour
for i in 1 2 3 4 5 6; do adb shell input tap $((W/2)) $Y; sleep 2; adb shell input keyevent 4; sleep 1; alive boucle$i; done
adb shell input tap $((W/2)) $Y; sleep 3; alive plus; shot 41-plus 1; python3 tap.py 2; python3 tap.py ,; python3 tap.py 5; shot 5-tape
python3 tap.py Enregistrer; shot 6-enregistre 1
python3 tap.py Accueil; sleep 2
python3 tap.py 'Réglages'; shot 61-reglages; python3 tap.py 'Exporter'; shot 62-export 4; python3 tap.py 'SAVE|Save'; shot 63-exporte 4
python3 tap.py 'Importer'; shot 64-import 4; python3 tap.py 'caisse-am31.*'; shot 65-importe 4
adb shell ls -l /sdcard/Download /sdcard/Documents
adb pull $D/files/caisse.json out/apres.json; adb pull $D/files/caisse-v1.json out/v1.json
adb shell am force-stop $P; adb shell cmd uimode night yes; adb shell am start -W -n $P/.MainActivity; shot 7-sombre 8
adb logcat -d | grep -iE 'chromium|caisse|FATAL|lowmemory|has died|lmkd' | grep -v uiautomator | cut -c1-300 > out/log.txt; adb logcat -b crash -d | tail -60 > out/crash.txt
python3 - <<'PY'
import json
a=json.load(open('android/test/caisse.json'));b=json.load(open('out/apres.json'));v=json.load(open('out/v1.json'))
print('copie v1 identique',v==a)
for k in a: print(k,len(a[k]),len(b[k]),'anciens intacts',all(b[k].get(i)==x for i,x in a[k].items()))
print('nouveau',[x for i,x in b['moves'].items() if i not in a['moves']])
PY
