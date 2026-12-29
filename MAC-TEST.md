# Test on a Mac: read the dongle's settings

This reads the settings and changes nothing. It has not yet been run on a Mac or against the dongle.

1. Join the dongle's Wi-Fi. You will probably lose internet while connected.
2. Open Terminal and paste:

   ```sh
   t=$(date +%s)000
   s=$(printf %s "cmd=infos&ts=$t"'HweL*@M@JEYUnvPw9G36MVB9X6u@2qxK' | md5)
   curl -sS --max-time 10 -d "cmd=infos&ts=$t&sign=$s" http://192.168.50.2/cgi-bin/server.cgi | tee ~/dongle-backup-$t.json; echo
   ```

3. Reconnect to your normal Wi-Fi.
4. Send back the output with Wi-Fi names and passwords removed. A copy is saved in your home folder. If you get an error or nothing comes back, send that instead.

If you have this repo on the Mac, `bash tools/dongle.sh` does the same and saves the copy in the current folder.
