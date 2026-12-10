#!/bin/bash
# Usage: render.sh <sheetname> [idfilter]
L=/opt/gradle/lib
rm -rf /tmp/pose-out
java -Djava.awt.headless=true -cp /tmp/repwise-pure:$L/kotlin-stdlib-2.0.21.jar:$L/kotlinx-serialization-core-jvm-1.6.2.jar PoseDebugKt /tmp/pose-out $2 2>&1 | grep -v "Picked up"
python3 - "$1" <<'PY'
import sys,glob
from PIL import Image
fs=sorted(glob.glob('/tmp/pose-out/*.png'))
ims=[Image.open(f) for f in fs]
w,h=ims[0].size; cols=2; rows=(len(ims)+cols-1)//cols
sh=Image.new('RGB',(w*cols,h*rows),'white')
for i,im in enumerate(ims): sh.paste(im,((i%cols)*w,(i//cols)*h))
sh.save('/tmp/sheet_%s.png'%sys.argv[1])
PY
