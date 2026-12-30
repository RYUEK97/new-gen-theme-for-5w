/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */













#include <jni.h>
#include <dlfcn.h>
#include <stdio.h>
#include <string.h>
#include <android/log.h>

static void *(*engine)(unsigned, int);        /* getMapEngine(unsigned, bool) */
static int (*value)(void *);                  /* MapEngine::getMoveHorizontalValue() */
static int (*move)(void *, int, int, int);    /* MapEngine::moveHorizontalBasePoint(int, bool again, bool smooth) */
struct size { int w, h; };
static void *(*product)(void);                /* CProductVariant::GetInstance() */
static struct size (*split)(void *, int);     /* CProductVariant::getSplitSessionWindowSize(bool) */
static int (*picture)(void *);                /* CProductVariant::getDetailGuidanceWidth() */
static int (*shifts)(void *);                 /* MapEngine::isEnableAutoTurnShift() */
static int (*shift)(void *, int);             /* MapEngine::enableAutoTurnShift(bool) */
static void *(*shared)(void);                 /* CServiceShareData::getInstance() */
static int (*word)(void *);                   /* CServiceShareData::getGoogleUrlRequestStatus() */
static void (*tell)(void *, const unsigned short *, const void *);   /* CServiceShareData::setGoogleUrlRequestStatus(const status &, const text &) */
static int ready, stock, drawn;
#define RAISED 7                              /* no state of the engine's own: it has 0..4 */
#define PICTURE 0x314                         /* where getDetailGuidanceWidth reads its number */
#define WIDTH 0x20                            /* where that function reads the width; looked at before every writing */

static int find(void) {
 char l[512], *p = NULL; FILE *f; void *h;
 if (ready) return ready > 0;
 if (!(f = fopen("/proc/self/maps", "r"))) return 0;
 while (fgets(l, sizeof l, f)) if ((p = strstr(l, "/libExSLNavi.so"))) { char *e = strchr(p, '\n'); if (e) *e = 0; p = strchr(l, '/'); break; }
 fclose(f);
 if (!p) return 0;                            /* the engine is not there yet: never load it ourselves */
 if (!(h = dlopen(p, RTLD_NOW))) { __android_log_print(5, "NaviCcnc", "centre: %s: %s", p, dlerror()); ready = -1; return 0; }
 engine = dlsym(h, "_Z12getMapEnginejb");
 value = dlsym(h, "_ZN9MapEngine22getMoveHorizontalValueEv");
 move = dlsym(h, "_ZN9MapEngine23moveHorizontalBasePointEibb");
 product = dlsym(h, "_ZN15CProductVariant11GetInstanceEv");
 split = dlsym(h, "_ZN15CProductVariant25getSplitSessionWindowSizeEb");
 picture = dlsym(h, "_ZN15CProductVariant22getDetailGuidanceWidthEv");       /* without these three only the picture's part is not done */
 shifts = dlsym(h, "_ZN9MapEngine21isEnableAutoTurnShiftEv");
 shift = dlsym(h, "_ZN9MapEngine19enableAutoTurnShiftEb");
 shared = dlsym(h, "_ZN17CServiceShareData11getInstanceEv");            /* without these three only the windows over a raised page stay high */
 word = dlsym(h, "_ZN17CServiceShareData25getGoogleUrlRequestStatusEv");
 tell = dlsym(h, "_ZN17CServiceShareData25setGoogleUrlRequestStatusERKN4Navi23eGoogleUrlRequestStatusERKSbIDsSt11char_traitsIDsESaIDsEE");
 ready = engine && value && move && product && split ? 1 : -1;
 __android_log_print(ready > 0 ? 4 : 5, "NaviCcnc", "centre: engine %s: %p %p %p %p %p, picture %p %p %p", p, engine, value, move, product, split, picture, shifts, shift);
 return ready > 0;
}

#define NONE (-0x7fffffff - 1)
/* the engine's value for the map of this session; NONE: no engine (or another one), or no such map now */
JNIEXPORT jint JNICALL Java_neevc5g_navi_Centre_look(JNIEnv *e, jclass c, jint session) {
 void *m; if (!find() || !(m = engine(session, 1))) return NONE; return value(m);
}
JNIEXPORT jint JNICALL Java_neevc5g_navi_Centre_move(JNIEnv *e, jclass c, jint session, jint dx, jboolean smooth) {
 void *m; if (!find() || !(m = engine(session, 1))) return NONE; return move(m, dx, 0, smooth ? 1 : 0);
}
/* The width the engine counts a split screen with becomes w (0: the stock's again). What it was; NONE: not done, because the
 * engine is not there, or its table is not as we know it (the number is not where the function reads it, or is no width). */
JNIEXPORT jint JNICALL Java_neevc5g_navi_Centre_split(JNIEnv *e, jclass c, jint w) {
 void *v; int *at, was; struct size s;
 if (!find() || !(v = product())) return NONE;
 at = (int *) ((char *) v + WIDTH); s = split(v, 1); was = s.w;
 if (at[0] != s.w || at[1] != s.h || s.h != 720 || s.w < 300 || s.w > 700) return NONE;
 if (!stock) { if (s.w != 640) return NONE; stock = s.w; }
 if (w <= 0) w = stock;
 if (w < 300 || w > 700) return NONE;
 if (w != was) { at[0] = w; s = split(v, 1); if (s.w != w) { at[0] = was; return NONE; } }
 return was;
}

JNIEXPORT jint JNICALL Java_neevc5g_navi_Centre_picture(JNIEnv *e, jclass c, jint w) {
 void *v; int *at, was;
 if (!find() || !picture || !(v = product())) return NONE;
 at = (int *) ((char *) v + PICTURE); was = picture(v);
 if (*at != was || was < 0 || was > 700) return NONE;
 if (!drawn) { if (was != 580) return NONE; drawn = was; }
 if (w < 0) w = drawn;
 if (w > 700) return NONE;
 if (w != was) { *at = w; if (picture(v) != w) { *at = was; return NONE; } }
 return was;
}
/* The map no longer pushes the car away from the next turn. 1: it did until now. */
JNIEXPORT jint JNICALL Java_neevc5g_navi_Centre_still(JNIEnv *e, jclass c, jint session) {
 void *m; if (!find() || !shifts || !shift || !(m = engine(session, 1)) || !shifts(m)) return 0; shift(m, 0); return 1;
}





JNIEXPORT jint JNICALL Java_neevc5g_navi_Centre_raise(JNIEnv *e, jclass c, jboolean yes) {
 void *d; int was; unsigned short n = yes ? RAISED : 0; static const unsigned char no[16];
 static const void *text = no;
 if (!find() || !shared || !word || !tell || !(d = shared())) return NONE;
 was = word(d) & 0xffff; if (was == n || (was != 0 && was != RAISED)) return 0;
 tell(d, &n, &text); return (word(d) & 0xffff) == n ? 1 : NONE;
}
