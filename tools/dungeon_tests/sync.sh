# copies the project from the Desktop to the working copy
S=~/Desktop/Rift-Navigator-create; W=~/work/rift
rm -rf $W/src $W/tools; cp -r $S/src $S/tools $W/; cp $S/CLAUDE.md $W/
