#!/usr/bin/env python3
"""Read or change Carlinkit dongle settings over its Wi-Fi.

    python tools/dongle.py                     # read only: save and print all settings
    python tools/dongle.py KnobMode=1 ...      # back up, set, read back

Protocol as documented for the related CPC200-CCPA in
lvalen91/CPC200-CCPA_resources (web_interface.md). Not yet tried on a CP2A.
"""

import hashlib
import json
import sys
import time
import urllib.parse
import urllib.request

URL = "http://192.168.50.2/cgi-bin/server.cgi"
# Fixed key built into the dongle's web UI, published in the docs above.
KEY = "HweL*@M@JEYUnvPw9G36MVB9X6u@2qxK"


def body(params):
    text = "&".join(f"{k}={params[k]}" for k in sorted(params))
    sign = hashlib.md5((text + KEY).encode()).hexdigest()
    return urllib.parse.urlencode({**params, "sign": sign}).encode()


def call(**params):
    params["ts"] = int(time.time() * 1000)
    with urllib.request.urlopen(URL, body(params), timeout=10) as reply:
        return json.load(reply)


def main(args):
    changes = [a.split("=", 1) for a in args]
    if any(len(c) != 2 for c in changes):
        sys.exit(__doc__)
    before = call(cmd="infos")
    backup = f"dongle-backup-{int(time.time())}.json"
    with open(backup, "w", encoding="utf-8") as f:
        json.dump(before, f, indent=2)
    print(f"Saved current settings to {backup}")
    if not changes:
        print(json.dumps(before, indent=2))
        return
    for item, value in changes:
        print(item, "=", value, "->", call(cmd="set", item=item, val=value))
    print(json.dumps(call(cmd="infos"), indent=2))


if __name__ == "__main__":
    main(sys.argv[1:])
