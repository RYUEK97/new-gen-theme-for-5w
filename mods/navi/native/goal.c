/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ /* goal: what the engine knows of the way for the middle cell of the bottom row, for Goal.java, which draws it: the distance, the
 * time of arrival, the time that is left and the battery at the goal of the part of the way the engine's own cell is about, and the
 * text beside the mark (the place, the goal, a road). Only the engine's own functions that fill its screen files are called, on the
 * engine's drawing thread (Glass), where the engine calls them itself; nothing of the engine is changed or written.
 * ExSLNaviData, whose functions they are, takes the number of the screen out of itself (+4) and little else: it gets one of our
 * own, empty but for that number and for the last text it compares with. A part of the way is a record of the engine's
 * (RouteSectionInfo; made and given back by its own functions) of which four places are read; the places are looked for in the
 * engine's code before the first use, and if one is not there nothing is read at all. */
#include <jni.h>
#include <dlfcn.h>
#include <elf.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <android/log.h>

#define SCREEN 1                                                 /* the big screen */
#define NAME 38960                                               /* rgBottomIntoText keeps the last text there */
#define PART 3144                                                /* sizeof(RouteSectionInfo) */
#define SOC 512
#define TIME 3104                                                /* a text, minutes (+16), the zone (+20) */
typedef uint16_t *wide;                                          /* std::u16string: a pointer to its letters, their number 12 bytes before */
typedef void (*text)(wide *, void *);                            /* std::u16string ExSLNaviData::...() */
static text beside, distance;
static int (*state)(void *), (*anew)(void *);                    /* rgGuidanceRouteVisible, rgRouteperiodicRoutingState */
static int (*chosen)(void *, unsigned);                          /* RouteInfo::getSelectedWaypointById(unsigned) */
static int (*sessions)(void *);                                  /* RouteInfo::getSessionInfoCount() */
static int (*part)(unsigned, int, int, void *);                  /* Route::getWaypointList(unsigned, ecRouteDataType, eRouteSectionType, RouteSectionInfo &) */
static void (*part_new)(void *), (*part_end)(void *);
static void (*convert)(wide *, void *, const unsigned *, int, int, wide *, int, int);
static void (*make)(wide *, const uint16_t *, const void *), (*copy)(wide *, const wide *), (*drop)(wide *);
static char *info; static int ready;
/* Kia K7, 2026-12-31: the K7's engine (V039, 260902, SHA-256 9ac94499...) has the same code at other places: LEFT, where the three reads of the time
 * left stand; STATE, where the address of the NavigationInfo is taken; FAR, where its distance is kept. Row 0 is the author's. */
static const struct { int left[3], state[3], add, far; unsigned first; } places[] = {
 {{0x92, 0xa2, 0xb4}, {0x26, 0x2a, 0x2e}, 0x2a, 0x64, 0x4b0f4668}, {{0x94, 0xa4, 0xb6}, {0x2a, 0x2e, 0x32}, 0x2e, 0x68, 0x4b0f4628}};
static int here;
static union { char b[40960]; double d; } self;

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


static unsigned code(const void *f, int at) { uint16_t v[2]; memcpy(v, (const char *) ((uintptr_t) f & ~1u) + at, 4); return (unsigned) v[0] << 16 | v[1]; }
static int find(void) {
 static const uint16_t no[] = {0};
 char l[512], *p = NULL, dummy = 0; FILE *f; void *h, *left; unsigned long at = 0;
 if (ready) return ready > 0;
 if (!(f = fopen("/proc/self/maps", "r"))) return 0;
 while (fgets(l, sizeof l, f)) if ((p = strstr(l, "/libExSLNavi.so"))) { char *e = strchr(p, '\n'); if (e) *e = 0; p = strchr(l, '/'); sscanf(l, "%lx", &at); break; }
 fclose(f);
 if (!p) return 0;                                               /* the engine is not there yet: never load it ourselves */
 if (!(h = dlopen(p, RTLD_NOW)) || !table((const char *) at) || !dlsym(h, "_ZN16ExSLEventHandler11getInstanceEv") || dlsym(h, "_ZN16ExSLEventHandler11getInstanceEv") != name("_ZN16ExSLEventHandler11getInstanceEv")) {
  __android_log_print(5, "NaviCcnc", "goal: %s: its names cannot be read", p); ready = -1; return 0;
 }
 beside = name("_ZN12ExSLNaviData16rgBottomIntoTextEv");
 distance = name("_ZN12ExSLNaviData28rgGuidanceRouteSeltdDistanceEv");
 state = name("_ZN12ExSLNaviData22rgGuidanceRouteVisibleEv");
 anew = name("_ZN12ExSLNaviData27rgRouteperiodicRoutingStateEv");
 left = name("_ZN12ExSLNaviData30rgGuidanceRouteSeltdRemainTimeEv");
 chosen = name("_ZN4Navi9RouteInfo23getSelectedWaypointByIdEj");
 sessions = name("_ZN4Navi9RouteInfo19getSessionInfoCountEv");
 part = name("_ZN4Navi5Route15getWaypointListEjNS_15ecRouteDataTypeENS_17eRouteSectionTypeERNS_16RouteSectionInfoE");
 part_new = name("_ZN4Navi16RouteSectionInfoC1Ev"); part_end = name("_ZN4Navi16RouteSectionInfoD1Ev");
 convert = name("_ZN12ExSLNaviData17convertRemainTimeERKjN4Navi18ecRemainTimeFormatENS2_16ecRouteTimeValueESbIDsSt11char_traitsIDsESaIDsEEbi");
 make = name("_ZNSbIDsSt11char_traitsIDsESaIDsEEC1EPKDsRKS1_");
 copy = name("_ZNSbIDsSt11char_traitsIDsESaIDsEEC1ERKS2_");
 drop = name("_ZNSbIDsSt11char_traitsIDsESaIDsEED1Ev");
 ready = beside && distance && state && anew && left && chosen && sessions && part && part_new && part_end && convert && make && copy && drop
  ? 1 : -1;
 if (ready > 0) {
  for (here = 0; here < 2; here++) if (code(left, places[here].left[0]) == 0xf8d43c30 && code(left, places[here].left[1]) == 0xf5036142 && code(left, places[here].left[2]) == 0xf8d42c34     /* it reads r4 + 3120, 3104, 3124 */
   && code(state, places[here].state[0]) == places[here].first && code(state, places[here].state[1]) == 0x447b681b && code(state, places[here].state[2]) == 0xf8b36070) break;   /* ldr r3, [pc, #60]; add r3, pc; ldr r3, [r3]; ldrh r6, [r3, #112] */
  if (here == 2) ready = -1;
 }
 if (ready > 0) {
  const char *c = (const char *) ((uintptr_t) state & ~1u); int32_t far; memcpy(&far, c + places[here].far, 4);
  info = *(char **) (c + places[here].add + 4 + far);                        /* the engine's NavigationInfo; its RouteInfo is 16 in */
  *(int *) (self.b + 4) = SCREEN; make((wide *) (self.b + NAME), no, &dummy);
  if (!info) ready = -1;
 }
 __android_log_print(ready > 0 ? 4 : 5, "NaviCcnc", "goal: engine %s%s", p, ready > 0 ? "" : " - not the engine we know, the cell stays empty");
 return ready > 0;
}
static void put(JNIEnv *e, jobjectArray to, int i, wide *s) {
 int n = *s ? ((const int *) *s)[-3] : 0; jstring j = (*e)->NewString(e, *s, n < 0 ? 0 : n > 200 ? 200 : n);
 drop(s); if (!j) return; (*e)->SetObjectArrayElement(e, to, i, j); (*e)->DeleteLocalRef(e, j);
}

/* to: distance, time of arrival, time left, the text beside the mark (nulls: none). The battery at the goal in percent, 0..100, or 0xffff when the
 * engine has none (16 bits; above them the number of stops on the way); -2 no way; -3 no engine, or another one. */
JNIEXPORT jint JNICALL Java_neevc5g_navi_Goal_read(JNIEnv *e, jclass c, jobjectArray to) {
 static union { char b[PART + 1024]; double d; } way; wide s, z; int soc = -2, i; unsigned minutes;
 if (!find()) return -3;
 for (i = 0; i < 4; i++) (*e)->SetObjectArrayElement(e, to, i, NULL);
 if (state(self.b) & 255) {
  part_new(way.b); soc = 0xffff;
  if (sessions(info + 16) && part(SCREEN, 2, chosen(info + 16, SCREEN), way.b)) {
   distance(&s, self.b); put(e, to, 0, &s);
   for (i = 0; i < 2; i++) {
    minutes = *(unsigned *) (way.b + TIME + 16); copy(&z, (wide *) (way.b + TIME));
    convert(&s, self.b, &minutes, 0, i, &z, 0, *(int *) (way.b + TIME + 20)); drop(&z); put(e, to, 1 + i, &s);
   }
   soc = *(int *) (way.b + SOC); { static int was = -99; if (soc != was) { was = soc; __android_log_print(3, "NaviCcnc", "goal: battery word %d", soc); } }
   if (soc < 0 || soc > 100) soc = -1;
   soc &= 0xffff;
   { static int stops, round;                                    /* seldom: a stop is not added often */
    if (round++ % 4 == 0) for (stops = 0, i = 1; i < 3; i++) if (part(SCREEN, 2, i, way.b)) stops++;
    soc |= stops << 16; }
  }
  part_end(way.b);
 }
 beside(&s, self.b); put(e, to, 3, &s);
 return soc;
}

/* The text beside the mark alone. */
JNIEXPORT jstring JNICALL Java_neevc5g_navi_Goal_name(JNIEnv *e, jclass c) {
 wide s; int n; jstring j;
 if (!find()) return NULL;
 beside(&s, self.b); n = s ? ((const int *) s)[-3] : 0; j = (*e)->NewString(e, s, n < 0 ? 0 : n > 200 ? 200 : n); drop(&s);
 return j;
}
