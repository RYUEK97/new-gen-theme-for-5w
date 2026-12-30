/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ /* seek: the engine's message over the bottom row while a way is searched, and what else it says there (its popup ScenePopupRoutePlan,
 * screen 4c565461), for Seek.java, which draws it: its number and its words. Everything here runs on the engine's drawing thread
 * (Glass): the same thread on which the engine makes and drops its popups (NimoExSLRender: first ExSLApplication::onUpdate, then the drawing),
 * so what is on top here cannot go away meanwhile.
 * No code of the engine is changed. While our panel is there the group of the engine's own panel is made invisible, with the engine's own
 * function (nimo::Control::SetVisible, on that one popup, which the engine throws away afterwards), and visible again when we cannot draw.
 * The three places read inside the popup are looked for in the engine's code before the first use, and the popup is known by its class;
 * if something is not there nothing is read, and the engine's own message is seen as before. */
#include <jni.h>
#include <dlfcn.h>
#include <elf.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <android/log.h>

#define SCREEN 1                                                 /* the big screen */
#define POPUPS 0x1c                                              /* ExSLScreen: its ExSLPopupController */
#define ID 4                                                     /* popup: its number (ecSceneId) */
#define WORDS 0x60                                               /* popup: std::u16string, a pointer to its letters, their number 12 bytes before */
#define PANEL 0x9d8                                              /* popup: the group 4adfce72, the whole panel; 0 until it is made */
#define SHOWN 0x2b                                               /* nimo::Control: visible or not */
#define MOST 200
#define HIDDEN 0x10000                                           /* the panel was visible until now: this frame has it, and is not for the eye */
#define TOLD 0x20000                                             /* other words than the last time: they are in the array */
static void *(*screen)(int);                                     /* ExSLApplication::getScreen(ecScreenId) */
static void *(*top)(void *);                                     /* ExSLPopupController::top() */
static void (*visible)(void *, int, int);                        /* nimo::Control::SetVisible(bool, bool) */
static const char *kind; static int ready;
static const char *off; static uint16_t last[MOST]; static int count = -1;   /* off: the popup whose panel is out of sight */

/* A name of the engine's, from the table it has in memory: this Android's dlsym says nothing of "weak" names (as in goal.c, word.c). */
static const char *base, *strings; static const Elf32_Sym *syms; static const Elf32_Word *hash;
static int table(const char *b) {
 const Elf32_Ehdr *e = (const void *) b; const Elf32_Phdr *p; const Elf32_Dyn *d = NULL; int i; if (memcmp(b, ELFMAG, SELFMAG)) return 0;
 for (p = (const void *) (b + e->e_phoff), i = 0; i < e->e_phnum; i++) if (p[i].p_type == PT_DYNAMIC) d = (const void *) (b + p[i].p_vaddr);
 if (!d) return 0;
 for (; d->d_tag != DT_NULL; d++) if (d->d_tag == DT_HASH) hash = (const void *) (b + d->d_un.d_ptr); else if (d->d_tag == DT_SYMTAB) syms = (const void *) (b + d->d_un.d_ptr); else if (d->d_tag == DT_STRTAB) strings = b + d->d_un.d_ptr;
 base = b; return hash && syms && strings && hash[0];
}
static void *name(const char *s) {
 unsigned h = 0, g, i; const unsigned char *c;
 for (c = (const void *) s; *c; c++) { h = (h << 4) + *c; g = h & 0xf0000000; h ^= g; h ^= g >> 24; }
 for (i = hash[2 + h % hash[0]]; i; i = hash[2 + hash[0] + i]) if (syms[i].st_shndx != SHN_UNDEF && !strcmp(strings + syms[i].st_name, s)) return (void *) (base + syms[i].st_value);
 return NULL;
}
static unsigned code(const void *f, int at) { uint16_t v[2]; memcpy(v, (const char *) ((uintptr_t) f & ~1u) + at, 4); return (unsigned) v[0] << 16 | v[1]; }

static int find(void) {
 char l[512], *p = NULL; FILE *f; void *h, *made, *number, *table_; unsigned long at = 0;
 if (ready) return ready > 0;
 if (!(f = fopen("/proc/self/maps", "r"))) return 0;
 while (fgets(l, sizeof l, f)) if ((p = strstr(l, "/libExSLNavi.so"))) { char *e = strchr(p, '\n'); if (e) *e = 0; p = strchr(l, '/'); sscanf(l, "%lx", &at); break; }
 fclose(f);
 if (!p) return 0;                                               /* the engine is not there yet: never load it ourselves */
 if (!(h = dlopen(p, RTLD_NOW)) || !table((const char *) at) || !dlsym(h, "_ZN16ExSLEventHandler11getInstanceEv") || dlsym(h, "_ZN16ExSLEventHandler11getInstanceEv") != name("_ZN16ExSLEventHandler11getInstanceEv")) {
  __android_log_print(5, "NaviCcnc", "seek: %s: its names cannot be read", p); ready = -1; return 0;
 }
 screen = name("_ZN15ExSLApplication9getScreenE10ecScreenId");
 top = name("_ZN19ExSLPopupController3topEv");
 visible = name("_ZN4nimo7Control10SetVisibleEbb");
 number = name("_ZN10ExSLScreen13getTopPopupIdEv");
 made = name("_ZN19ScenePopupRoutePlan12onInitializeEv");
 table_ = name("_ZTV19ScenePopupRoutePlan");
 ready = screen && top && visible && number && made && table_
  && code(number, 0) >> 16 == 0x69c0                             /* ldr r0, [r0, #0x1c] */
  && code(number, 0x14) >> 16 == 0x6840                          /* ldr r0, [r0, #4] */
  && code(made, 0x64) == 0xf8c509d8                              /* str.w r0, [r5, #0x9d8] */
  && code(made, 0x284) == 0xf1050a60                             /* add.w r10, r5, #0x60 */
  && code(visible, 2) == 0xf890402b ? 1 : -1;                    /* ldrb.w r4, [r0, #0x2b] */
 if (ready > 0) kind = (const char *) table_ + 8;
 __android_log_print(ready > 0 ? 4 : 5, "NaviCcnc", "seek: engine %s%s", p, ready > 0 ? "" : " - not the engine we know, its own message stays");
 return ready > 0;
}

/* After a frame was drawn, before it is shown. ours: our panel can be drawn now. 0: no such message (or not made yet, or without words); else its
 * number, with HIDDEN and TOLD. -3: no engine yet; -4: another engine. */
JNIEXPORT jint JNICALL Java_neevc5g_navi_Seek_read(JNIEnv *e, jclass c, jboolean ours, jobjectArray to) {
 char *s, *p, *panel; const uint16_t *w; void *all; int n, r; jstring j;
 if (!find()) return ready < 0 ? -4 : -3;
 if (!(s = screen(SCREEN)) || !(all = *(void **) (s + POPUPS)) || !(p = top(all)) || *(const char **) p != kind || !(panel = *(char **) (p + PANEL))) { off = NULL; count = -1; return 0; }
 if (!ours) { if (off == p) visible(panel, 1, 1); off = NULL; count = -1; return 0; }
 w = *(const uint16_t **) (p + WORDS); n = w ? ((const int *) w)[-3] : 0; if (n > MOST) n = MOST;
 if (n <= 0) { if (off == p) visible(panel, 1, 1); off = NULL; count = -1; return 0; }
 r = *(int *) (p + ID) & 0xffff;
 if (n != count || off != p || memcmp(w, last, n * 2)) {
  if (!(j = (*e)->NewString(e, w, n))) { (*e)->ExceptionClear(e); if (off == p) visible(panel, 1, 1); off = NULL; count = -1; return 0; }
  (*e)->SetObjectArrayElement(e, to, 0, j); (*e)->DeleteLocalRef(e, j); memcpy(last, w, n * 2); count = n; r |= TOLD;
 }
 if (panel[SHOWN]) { visible(panel, 0, 1); r |= HIDDEN; }
 off = p; return r;
}
