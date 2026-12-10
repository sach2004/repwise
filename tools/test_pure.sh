#!/bin/bash
# Compiles domain/content/animation-model + JVM unit tests with Gradle's bundled Kotlin and runs them with JUnit 4.
ROOT=/home/claude/repwise
L=/opt/gradle/lib
$ROOT/tools/build_pure.sh $(find $ROOT/app/src/test -name '*.kt' -not -path '*/screenshots/*') || exit 1
CLASSES=$(cd /tmp/repwise-pure && find . -name '*Test.class' | sed 's|^\./||; s|\.class$||; s|/|.|g' | grep -v '\$' | tr '\n' ' ')
java -cp /tmp/repwise-pure:$L/kotlin-stdlib-2.0.21.jar:$L/kotlinx-serialization-core-jvm-1.6.2.jar:$L/junit-4.13.2.jar:$L/hamcrest-core-1.3.jar org.junit.runner.JUnitCore $CLASSES 2>&1 | grep -v "Picked up" | grep -v "^\s*at " 
