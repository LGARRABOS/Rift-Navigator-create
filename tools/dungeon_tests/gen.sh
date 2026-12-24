cd /c/Users/garra/work/rift; P=/c/Users/garra/work/rift-standalone-outils/rcon.py
python $P 25575 "execute in therift:rift positioned $1 100 $2 run rift dungeon" "execute in therift:rift positioned $1 100 $2 run rift dungeon generate"
n=$(grep -c "Donjon genere en" run-server/dg.log); for i in $(seq 1 90); do sleep 1; [ $(grep -c "Donjon genere en" run-server/dg.log) -gt $n ] && break; done
grep "Donjon genere en" run-server/dg.log | tail -1; python $P 25575 "save-all flush" | tail -1
cd ../rift-donjons; python -I extrait.py ../rift/run-server/$3 $1 $2 $4 && node verif.js
