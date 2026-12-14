#!/bin/sh
cd "$(dirname "$0")"
exec java -jar "target/eventful-1.0.0.jar"
