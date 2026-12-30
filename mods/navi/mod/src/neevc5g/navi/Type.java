/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

/** What was said is put into the search box by the keys of the engine's own keyboard, if the engine does not take it as a whole (Word):
 * the places of the keys our screen file gives them, in the engine's points (the page begins 90 below the top of what it draws).
 * Hangul is taken apart into the keys of the two-set keyboard, which the engine puts together again as it does for a finger.
 * No Android in it. */
final class Type {

 static final int X0 = 101, DX = 120, Y0 = 258, DY = 96;

 static final int CLEAR_X = 1050, CLEAR_Y = 135, HOLD = 50, STEP = 130;
 static final int LONGEST = 40;   // letters: a sentence longer than this was not a place and is not searched
 private static final String[] ROWS = {"1234567890", "ㅂㅈㄷㄱㅅㅛㅕㅑㅐㅔ", "ㅁㄴㅇㄹㅎㅗㅓㅏㅣ", "ㅋㅌㅊㅍㅠㅜㅡ"};
 private static final String UPPER = "ㅃㅉㄸㄲㅆㅒㅖ", LOWER = "ㅂㅈㄷㄱㅅㅐㅔ";
 private static final String[] FIRST = {"ㄱ", "ㄲ", "ㄴ", "ㄷ", "ㄸ", "ㄹ", "ㅁ", "ㅂ", "ㅃ", "ㅅ", "ㅆ", "ㅇ", "ㅈ", "ㅉ", "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ"},
  MIDDLE = {"ㅏ", "ㅐ", "ㅑ", "ㅒ", "ㅓ", "ㅔ", "ㅕ", "ㅖ", "ㅗ", "ㅗㅏ", "ㅗㅐ", "ㅗㅣ", "ㅛ", "ㅜ", "ㅜㅓ", "ㅜㅔ", "ㅜㅣ", "ㅠ", "ㅡ", "ㅡㅣ", "ㅣ"},
  LAST = {"", "ㄱ", "ㄲ", "ㄱㅅ", "ㄴ", "ㄴㅈ", "ㄴㅎ", "ㄷ", "ㄹ", "ㄹㄱ", "ㄹㅁ", "ㄹㅂ", "ㄹㅅ", "ㄹㅌ", "ㄹㅍ", "ㄹㅎ", "ㅁ", "ㅂ", "ㅂㅅ", "ㅅ", "ㅆ", "ㅇ", "ㅈ", "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ"},
  PAIRS = {"ㄳ", "ㄱㅅ", "ㄵ", "ㄴㅈ", "ㄶ", "ㄴㅎ", "ㄺ", "ㄹㄱ", "ㄻ", "ㄹㅁ", "ㄼ", "ㄹㅂ", "ㄽ", "ㄹㅅ", "ㄾ", "ㄹㅌ", "ㄿ", "ㄹㅍ", "ㅀ", "ㄹㅎ", "ㅄ", "ㅂㅅ", "ㅘ", "ㅗㅏ", "ㅙ", "ㅗㅐ", "ㅚ", "ㅗㅣ", "ㅝ", "ㅜㅓ", "ㅞ", "ㅜㅔ", "ㅟ", "ㅜㅣ", "ㅢ", "ㅡㅣ"};
 static final int SHIFT = key(0, 4), SPACE = key(4, 4), DASH = key(2, 4), ENTER = (X0 + DX * 17 / 2) << 16 | (Y0 + DY * 4);   // ENTER: two keys wide
 private Type() {}

 static int key(int column, int row) { return (X0 + DX * column) << 16 | (Y0 + DY * row); }
 static int x(int key) { return key >>> 16; }
 static int y(int key) { return key & 0xffff; }

 /** What is typed: the ends cut, blanks in a row as one, the signs a recogniser puts at a sentence's end left out. */
 static String clean(String said) {
  if (said == null) return "";
  StringBuilder b = new StringBuilder();
  for (int i = 0; i < said.length(); i++) {
   char c = said.charAt(i);
   if (c == '"' || c == '\'') continue;
   if ((c == '.' || c == ',' || c == '?' || c == '!') && !(i > 0 && i + 1 < said.length() && Character.isDigit(said.charAt(i - 1)) && Character.isDigit(said.charAt(i + 1)))) continue;   // 4.19 keeps its point
   if (Character.isWhitespace(c)) { if (b.length() > 0 && b.charAt(b.length() - 1) != ' ') b.append(' '); } else b.append(c);
  }
  return b.toString().trim();
 }
 /** The letters of a text as the keyboard's own: a syllable as its two or three (up to five) keys. */
 static String apart(String text) {
  StringBuilder b = new StringBuilder();
  for (int i = 0; i < text.length(); i++) {
   char c = text.charAt(i);
   if (c >= 0xAC00 && c <= 0xD7A3) { int n = c - 0xAC00; b.append(FIRST[n / 588]).append(MIDDLE[n % 588 / 28]).append(LAST[n % 28]); continue; }
   String two = null;
   for (int k = 0; k < PAIRS.length; k += 2) if (PAIRS[k].charAt(0) == c) two = PAIRS[k + 1];
   if (two != null) b.append(two); else b.append(c);
  }
  return b.toString();
 }
 /** The keys for a text, in their order (key: x, y). What the Hangul keyboard has no key for (Latin letters, other signs) is left out. */
 static int[] keys(String said) {
  String t = apart(clean(said)); int[] k = new int[2 * t.length()]; int n = 0;
  for (int i = 0; i < t.length(); i++) {
   char c = t.charAt(i); int up = UPPER.indexOf(c);
   if (up >= 0) { k[n++] = SHIFT; c = LOWER.charAt(up); }
   if (c == ' ') { if (n > 0 && k[n - 1] != SPACE) k[n++] = SPACE; continue; }
   if (c == '-') { k[n++] = DASH; continue; }
   for (int r = 0; r < ROWS.length; r++) { int at = ROWS[r].indexOf(c); if (at >= 0) { k[n++] = key(at, r); break; } }
  }
  while (n > 0 && k[n - 1] == SPACE) n--;
  return java.util.Arrays.copyOf(k, n);
 }
}
