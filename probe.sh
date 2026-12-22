#!/bin/bash
CP=$(gradle -q printCp | grep ^CP= | cut -c4-)
: > /tmp/all.txt
for j in $(echo "$CP" | tr : '\n' | grep -E 'minecraft|fabric-' ); do unzip -Z1 "$j" 2>/dev/null | grep '\.class$' >> /tmp/all.txt; done
P=""
for n in $(cat probe.txt); do
  c=$(grep -E "(^|/)$n\.class$" /tmp/all.txt | head -1 | sed 's/\.class$//;s#/#.#g')
  if [ -z "$c" ]; then echo "=== MISSING $n"; grep -i "${n//\$/.}" /tmp/all.txt | head -5; else P="$P $c"; fi
done
javap -cp "$CP" -protected $P | grep -vE '^Compiled from|lambda\$'
