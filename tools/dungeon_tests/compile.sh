bash /c/Users/garra/work/sync.sh; cd /c/Users/garra/work/rift; python tools/make_rift_world.py | tail -1
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"; ./gradlew.bat --priority low --max-workers=4 compileJava -q 2>&1 | grep -E "error:|FAILED" -A2 | head -50
