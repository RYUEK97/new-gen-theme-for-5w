/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ /* word: what was said goes into the search box of the engine as a whole, is searched, and the keyboard stays while the car
 * listens. The engine's own way is used: an event is put into its queue (ExSLEventHandler::addEvent_external, which locks it, so
 * any thread may), and the engine takes it on its own thread. The three events are ones the engine's search page
 * (SceneSchPortal) knows and sends or takes itself:
 * - notify 19 with a text: the keyboard takes the text as the whole of what was typed, the box shows it and the list beside it is
 *   asked for anew (dispatchNotifyEvent); the engine then writes the word the box has to its log, which Listen compares;
 * - method 1076, Search_EnterPlaceKeyword, with the word: what the page sends when the finger presses the search key (OnKeypadPushed);
 * - notify 308: the keyboard comes back if it is away.
 * The numbers are the engine's own and might be others in another engine: they are looked for at the places where these two
 * functions use them (read only), and if one is not there, or a name is missing, nothing is done (Listen then types as before).
 * No code of the engine is changed. The text pieces a word leaves (some tens of bytes) are not given back: the engine shows no name for that. */
#include <jni.h>
#include <dlfcn.h>
#include <elf.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <android/log.h>

#define SCREEN 1                                                 /* the big screen */
#define PUT 19
#define SHOW 308
#define ENTER 1076
#define ENTER_K7 1075                                             /* Kia K7, 2026-12-31: the same event in the K7's engine (V039) */
typedef char *text;                                              /* std::string: a pointer to its letters */
typedef uint16_t *wide;                                          /* std::u16string */
static void *(*queue)(void);                                     /* ExSLEventHandler::getInstance() */
static void (*add)(void *, int, void *, text *);                 /* ExSLEventHandler::addEvent_external(ecScreenId, ExSLEventBase *, std::string) */
static void *(*room)(unsigned);                                  /* the engine's operator new */
static void (*notify)(void *, int, int, int, int);               /* ExSLNotifyEvent(ecNotifyType, int, int, ecSceneId) */
static void (*method)(void *, int, text *, text *, int, int);    /* ExSLNaviMethodEvent(ecMethodId, std::string, std::string, int, int) */
static void *(*note)(int, text *, int, void *, unsigned, int);   /* ExSLNewTemplate: the engine's book of what was made */
static void *(*note_method)(int, text *, int, void *, unsigned, int);
static void (*make)(wide *, const uint16_t *, const void *);     /* std::u16string(const char16_t *) */
static void (*drop)(wide *);
static void *(*assign)(wide *, const uint16_t *, unsigned);
static void (*narrow)(text *, const wide *);                     /* std::string utf16StringToUtf8String(const std::u16string &) */
static int ready, enter; static text ours, none;

/* A name of the engine's, from the table it has in memory: this Android's dlsym says nothing of "weak" names, which half of these are. */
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

static int half(const void *f, int at, unsigned a, unsigned b) { uint16_t v[2]; memcpy(v, (const char *) ((uintptr_t) f & ~1u) + at, 4); return v[0] == a && (!b || v[1] == b); }
static text letters(const uint16_t *w) { wide s; text t = NULL; char dummy = 0; make(&s, w, &dummy); narrow(&t, &s); drop(&s); return t; }
static int find(void) {
 static const uint16_t us[] = {'N', 'a', 'v', 'i', 'C', 'c', 'n', 'c', 0}, no[] = {0};
 char l[512], *p = NULL; FILE *f; void *h, *pushed, *told; unsigned long at = 0;
 if (ready) return ready > 0;
 if (!(f = fopen("/proc/self/maps", "r"))) return 0;
 while (fgets(l, sizeof l, f)) if ((p = strstr(l, "/libExSLNavi.so"))) { char *e = strchr(p, '\n'); if (e) *e = 0; p = strchr(l, '/'); sscanf(l, "%lx", &at); break; }
 fclose(f);
 if (!p) return 0;                                               /* the engine is not there yet: never load it ourselves */
 if (!(h = dlopen(p, RTLD_NOW)) || !table((const char *) at) || !dlsym(h, "_ZN16ExSLEventHandler11getInstanceEv") || dlsym(h, "_ZN16ExSLEventHandler11getInstanceEv") != name("_ZN16ExSLEventHandler11getInstanceEv")) {
  __android_log_print(5, "NaviCcnc", "word: %s: its names cannot be read", p); ready = -1; return 0;
 }
 queue = name("_ZN16ExSLEventHandler11getInstanceEv");
 add = name("_ZN16ExSLEventHandler17addEvent_externalE10ecScreenIdP13ExSLEventBaseSs");
 room = name("_Znwj");
 notify = name("_ZN15ExSLNotifyEventC1ENS_12ecNotifyTypeEii9ecSceneId");
 method = name("_ZN19ExSLNaviMethodEventC1E10ecMethodIdSsSsii");
 note = name("_Z15ExSLNewTemplateI15ExSLNotifyEventEPT_tSstS2_jb");
 note_method = name("_Z15ExSLNewTemplateI19ExSLNaviMethodEventEPT_tSstS2_jb");
 make = name("_ZNSbIDsSt11char_traitsIDsESaIDsEEC1EPKDsRKS1_");
 drop = name("_ZNSbIDsSt11char_traitsIDsESaIDsEED1Ev");
 assign = name("_ZNSbIDsSt11char_traitsIDsESaIDsEE6assignEPKDsj");
 narrow = name("_Z23utf16StringToUtf8StringRKSbIDsSt11char_traitsIDsESaIDsEE");
 pushed = name("_ZN14SceneSchPortal14OnKeypadPushedEN4nimo8eSubType1TEj");
 told = name("_ZN14SceneSchPortal19dispatchNotifyEventEPK15ExSLNotifyEvent");
 ready = queue && add && room && notify && method && note && note_method && make && drop && assign && narrow && pushed && told
  && (enter = half(pushed, 0x432, 0xf240, 0x4134) ? ENTER : half(pushed, 0x432, 0xf240, 0x4133) ? ENTER_K7 : 0)   /* movw r1, #1076; #1075 */
  && half(told, 0x44, 0x2b13, 0)                                 /* cmp r3, #19 */
  && half(told, 0x76, 0xf5b3, 0x7f9a) ? 1 : -1;                  /* cmp.w r3, #308 */
 if (ready > 0) { ours = letters(us); none = letters(no); if (!ours || !none || strcmp(ours, "NaviCcnc") || *none) ready = -1; }
 __android_log_print(ready > 0 ? 4 : 5, "NaviCcnc", "word: engine %s%s", p, ready > 0 ? "" : " - not the engine we know, a word is typed key by key");
 return ready > 0;
}
static int say(int what, const uint16_t *w, int n) {
 void *q = queue(), *e; if (!q || !(e = room(256))) return 0;
 notify(e, what, 0, 0, 0); if (n > 0) assign((wide *) ((char *) e + 28), w, n);   /* where dispatchNotifyEvent reads the text */
 note(0x2000, &ours, 1, e, 1, 0); add(q, SCREEN, e, &ours); return 1;
}
/* the word of s in w (room for 64 and the end); its length, 0: none, or too long */
static int word(JNIEnv *e, jstring s, uint16_t *w) {
 int n = s ? (*e)->GetStringLength(e, s) : 0; if (n <= 0 || n > 64) return 0;
 (*e)->GetStringRegion(e, s, 0, n, w); w[n] = 0; return n;
}
JNIEXPORT jboolean JNICALL Java_neevc5g_navi_Word_put(JNIEnv *e, jclass c, jstring s) {
 uint16_t w[65]; int n = word(e, s, w); return n && find() && say(PUT, w, n);
}
JNIEXPORT jboolean JNICALL Java_neevc5g_navi_Word_keyboard(JNIEnv *e, jclass c) { return find() && say(SHOW, NULL, 0); }
JNIEXPORT jboolean JNICALL Java_neevc5g_navi_Word_enter(JNIEnv *e, jclass c, jstring s) {
 uint16_t w[65]; void *q, *m; text t; if (!word(e, s, w) || !find() || !(q = queue()) || !(t = letters(w)) || !(m = room(256))) return 0;
 method(m, enter, &none, &t, -1, -1);
 note_method(0x2000, &ours, 2, m, 1, 0); add(q, SCREEN, m, &ours); return 1;
}
