#!/bin/bash
CP=$(gradle -q printCp | grep ^CP= | cut -c4-)
echo "$CP" | tr : '\n' | grep -iE 'minecraft|rendering|key-binding' 
for c in $(cat probe.txt); do echo "=== $c"; javap -cp "$CP" -p "$c" 2>&1; done
