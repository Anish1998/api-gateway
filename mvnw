#!/bin/sh
# Maven Wrapper Script
# Licensed to the Apache Software Foundation (ASF)

if [ -z "$JAVA_HOME" ]; then
  JAVACMD=`which java`
else
  JAVACMD="$JAVA_HOME/bin/java"
fi

MAVEN_WRAPPER_JAR=".mvn/wrapper/maven-wrapper.jar"
MAVEN_OPTS_EXTRA=""

exec "$JAVACMD" \
  $MAVEN_OPTS \
  $MAVEN_OPTS_EXTRA \
  -classpath "$MAVEN_WRAPPER_JAR" \
  org.apache.maven.wrapper.MavenWrapperMain "$@"
