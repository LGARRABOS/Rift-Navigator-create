# lance.sh <world>: compiles and starts the test server
bash ~/work/sync.sh; cd ~/work/rift; python tools/make_rift_world.py | tail -1
mkdir -p src/main/java/team/useless/therift/dev; cp ~/work/rift-donjons/java/DungeonBot.java src/main/java/team/useless/therift/dev/
sed -i "s/^level-name=.*/level-name=$1/" run-server/server.properties
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"; (nohup ./gradlew.bat --priority low --max-workers=4 runServer > run-server/dg.log 2>&1 &)
for i in $(seq 1 200); do sleep 1; grep -qE "RCON running|BUILD FAILED|Crash report" run-server/dg.log && break; done
grep -nE "error:|BUILD FAILED|therift.*(WARN|ERROR)|Couldn't|Crash" -A2 run-server/dg.log | head -30; grep -c "RCON running" run-server/dg.log
