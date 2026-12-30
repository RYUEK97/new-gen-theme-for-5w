/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.util.Log;
import java.io.File;

/** The engine's own way in for a whole word (native/word.c). Each says whether it was handed to the engine; false: this engine is not the one we know. */
final class Word {
 private static boolean loaded;
 private static native boolean put(String word);
 private static native boolean enter(String word);
 private static native boolean keyboard();
 private Word() {}
 static void load(File dir) { try { System.load(new File(dir, "libword.so").getPath()); loaded = true; } catch (Throwable t) { Log.w(Entry.TAG, "word: no library", t); } }
 /** The box has this word, as if it had been typed. */
 static boolean give(String word) { try { return loaded && put(word); } catch (Throwable t) { return off(t); } }
 /** This word is searched, as the search key does it. */
 static boolean search(String word) { try { return loaded && enter(word); } catch (Throwable t) { return off(t); } }
 /** The search page's keyboard comes back if it is away. */
 static boolean keys() { try { return loaded && keyboard(); } catch (Throwable t) { return off(t); } }
 private static boolean off(Throwable t) { loaded = false; Log.w(Entry.TAG, "word", t); return false; }
}
