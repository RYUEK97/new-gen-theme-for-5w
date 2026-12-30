/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

/** The microphone button of the search screen, and when it may be pressed for the NAV key (Voice). No Android in it. */
final class Mic {
 /** The middle of SchPortalNew_KR::TitleBar_TextInput::BtnVoice in our screen file: 16,0 118 x 90 on the page, and the page begins 90 below the top of what the engine
  * draws (also when the page is shown from the top of the glass: the engine's points stay). The real ccNC has its voice sign there, middle 74,47. */
 static final int X = 75, Y = 137;
 static final int FRESH = 3000;


 static final int TRIES = 5, WAIT = 700;
 static final String TAKEN = "Request Method(Search_VoiceRecognition)";   // the button's own work began (during a call the engine then refuses by itself)
 static final String SEARCH = "Search_Places";
 private Mic() {}

 /** Why the button is not pressed; null: it is. top: the engine's name of the screen in front. window: one of its windows is open
  * on it. front: our screen is the one Android shows. focus: it has the keys (not so under the camera of the reverse gear or a
  * warning). age: milliseconds since the theme asked. */
 static String no(String top, boolean window, boolean front, boolean focus, long age) {
  if (age < 0 || age > FRESH) return "asked " + age + " ms ago";
  if (!SEARCH.equals(top)) return "the screen is " + (top == null || top.length() == 0 ? "not known" : top);
  if (window) return "a window of the navigation is open";
  if (!front) return "the navigation is not in front";
  if (!focus) return "another window has the keys";
  return null;
 }
 /** Whether the press is given once more: the engine has not taken any of those given so far. */
 static boolean again(int given, boolean taken) { return !taken && given < TRIES; }
}
