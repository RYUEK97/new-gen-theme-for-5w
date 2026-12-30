/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

/** What stands beside the clock: a call, the phone being charged without a cable .. The engine tells its own signs of it in lines of its
 * log that Scene reads anyway, "indicator_StateChange BtStatus(3)(5)": the number of the sign and what it was told, which is 0 when it is
 * over. A number above 100 is nobody's sign: all of that kind are over. No Android in here, tests/BesideTest.java tries it on the Mac. */
final class Beside {
 static final int CALL = 0, CHARGE = 3, WARN = 4, MUTE = 6, QUIET = 7, LIST = 8, MEMO = 12, TALK = 15;     // places in signs-day.png, 40 wide each
 private static final String SAID = "indicator_StateChange ";
 private static final String[] KIND = {"BtStatus(", "PhoneCharging(", "VoiceMemo(", "DriverTalkMode(", "QuiteMode("};      // in the order from the clock to the left
 private final int[] now = new int[KIND.length];

 static boolean about(String line) { return line.contains(SAID); }
 /** Whether another sign is to be shown now. */
 boolean line(String line) {
  int i = line.indexOf(SAID); if (i < 0) return false;
  i += SAID.length();
  for (int k = 0; k < KIND.length; k++) {
   if (!line.startsWith(KIND[k], i)) continue;      // "PhoneCharging return(": nothing new
   int a = i + KIND[k].length(), b = line.indexOf(")(", a), c = b < 0 ? -1 : line.indexOf(')', b + 2); if (c < 0) return false;
   int sign, state; try { sign = Integer.parseInt(line.substring(a, b)); state = Integer.parseInt(line.substring(b + 2, c)); } catch (NumberFormatException e) { return false; }
   if (sign > 100) state = 0; else if (state == 0 && now[k] != sign && now[k] != 0) return false;       // the list has come over while a call goes on
   int n = state == 0 ? 0 : sign; if (now[k] == n) return false;
   now[k] = n; return true;
  }
  return false;
 }
 /** The car's own word about charging without a cable: 2 charges, 3 full, 5 fails, else nothing. */
 void wireless(int status) { now[1] = status == 2 ? 7 : status == 3 ? 8 : status == 5 ? 9 : 0; }
 /** The number of the nth sign from the clock to the left, two at the most; 0: none. */
 int at(int n) { if (n < 2) for (int s : now) if (s != 0 && n-- == 0) return s; return 0; }
 int count() { return at(0) == 0 ? 0 : at(1) == 0 ? 1 : 2; }


 static int picture(int sign, long t) {
  switch (sign) {
   case 2: case 3: return CALL + Math.min(2, step(t, 200, 200, 1200));
   case 4: return LIST + (int) (t / 200 % 4);
   case 5: case 6: return MUTE;
   case 7: case 8: return CHARGE;
   case 9: return WARN + (int) (t / 500 % 2);
   case 14: case 15: return MEMO + (int) (t / 200 % 3);
   case 16: return TALK + step(t, 200, 200, 200, 1000);
   case 17: return QUIET;
   default: return -1;
  }
 }
 private static int step(long t, int... ms) { int all = 0; for (int m : ms) all += m; t %= all; int i = 0; while (t >= ms[i]) t -= ms[i++]; return i; }
 static boolean moves(int sign) { return sign >= 2 && sign <= 4 || sign == 9 || sign >= 14 && sign <= 16; }
}
