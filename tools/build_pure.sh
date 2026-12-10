#!/bin/bash
# Compiles the Android-free packages (domain, content, animation/model) plus JVM tools/tests
# with the Kotlin compiler bundled in Gradle, so engine logic can be verified without the Android SDK.
L=/opt/gradle/lib
CP=$(ls $L/*.jar | tr '\n' ':')
ROOT=/home/claude/repwise
SRC=$ROOT/app/src/main/java/com/repwise/app
OUT=/tmp/repwise-pure
rm -rf $OUT && mkdir -p $OUT
LIBS="$L/kotlin-stdlib-2.0.21.jar:$L/kotlinx-serialization-core-jvm-1.6.2.jar:$L/junit-4.13.2.jar:$L/hamcrest-core-1.3.jar"
FILES=$(find $SRC/domain $SRC/content $SRC/animation/model -name '*.kt' 2>/dev/null)
EXTRA="$@"
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 17 -cp "$LIBS" -d $OUT $FILES $EXTRA 2>&1 | grep -v "Picked up" | grep -v "^warning" 
echo "compiled -> $OUT"
