#!/bin/bash
# Read or change Carlinkit dongle settings over its Wi-Fi, on macOS (no installs).
#
#   bash tools/dongle.sh               # read only: save and print all settings
#   bash tools/dongle.sh KnobMode=1    # back up, set, read back
#
# Same protocol as dongle.py. Not yet tried on a CP2A.
# Values must be plain letters or numbers: they are sent without URL encoding.

URL=http://192.168.50.2/cgi-bin/server.cgi
KEY='HweL*@M@JEYUnvPw9G36MVB9X6u@2qxK'

call() { # parameters in alphabetical order, as the signature requires
    local text sign
    text=$(IFS='&'; echo "$*")
    sign=$(printf %s "$text$KEY" | md5)
    curl -sS --fail --max-time 10 -d "$text&sign=$sign" "$URL"
}

for a in "$@"; do
    [[ $a =~ ^[A-Za-z0-9_]+=[A-Za-z0-9_.-]+$ ]] || { echo "Bad setting: $a" >&2; exit 1; }
done

ts=$(date +%s)000
backup=dongle-backup-$ts.json
call cmd=infos "ts=$ts" > "$backup" && [ -s "$backup" ] || { rm -f "$backup"; echo "No reply. Are you on the dongle's Wi-Fi?" >&2; exit 1; }
echo "Saved current settings to $backup"

if [ $# -eq 0 ]; then cat "$backup"; echo; exit; fi

for a in "$@"; do
    echo "$a -> $(call cmd=set "item=${a%%=*}" "ts=$(date +%s)000" "val=${a#*=}")"
done
call cmd=infos "ts=$(date +%s)000"; echo
