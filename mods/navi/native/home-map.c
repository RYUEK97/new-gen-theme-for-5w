/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ /* home-map: asks the navigation's engine, from inside the navigation, to draw the map of the home screen (map session 6 on
 * the 5W) as a ccNC home card has it: wider and seen from straight above. Only functions the engine has and exports are
 * called (getMapEngine and MapEngine's own getters and setters, CMapService::valueSet as its setting handlers call it).
 * Nothing of the engine is changed and nothing is stored: the engine keeps neither a scale nor a pitch for session 6. */
#include <jni.h>
#include <dlfcn.h>
#include <stdio.h>
#include <string.h>
#include <android/log.h>

static void *(*service)(int);                                   /* findServicePtr(Navi::ecServiceType) */
static int (*value_set)(void *, unsigned, int, unsigned short); /* CMapService::valueSet(unsigned, Navi::eConfigID, unsigned short) */
static void *(*engine)(unsigned, int);                          /* getMapEngine(unsigned, bool) */
static int (*view_mode)(void *);                                /* MapEngine::getViewMode() */
static int (*level_scale)(void *, unsigned *, unsigned *);      /* MapEngine::getMapLevelScale(unsigned&, unsigned&) */
static float (*get_pitch)(void *);                              /* MapEngine::getMapPitch() */
static int (*set_pitch)(void *, float);                         /* MapEngine::setMapPitch(float) */
static float (*get_angle)(void *);                              /* MapEngine::getMapAngle() */
static int (*show_car)(void *, int, int);                       /* MapEngine::showCarSymbol(bool, bool) */
static int (*car_shown)(void *);                                /* MapEngine::getIsCarSymbolVisible() */
static int ready;

static int find(void) {
 char l[512], *p = NULL; FILE *f; void *h;
 if (ready) return ready > 0;
 if (!(f = fopen("/proc/self/maps", "r"))) return 0;
 while (fgets(l, sizeof l, f)) if ((p = strstr(l, "/libExSLNavi.so"))) { char *e = strchr(p, '\n'); if (e) *e = 0; p = strchr(l, '/'); break; }
 fclose(f);
 if (!p) return 0;                                              /* the engine is not there yet: never load it ourselves */
 if (!(h = dlopen(p, RTLD_NOW))) { __android_log_print(5, "NaviCcnc", "home map: %s: %s", p, dlerror()); ready = -1; return 0; }
 service = dlsym(h, "_Z14findServicePtrN4Navi13ecServiceTypeE");
 value_set = dlsym(h, "_ZN11CMapService8valueSetEjN4Navi9eConfigIDEt");
 engine = dlsym(h, "_Z12getMapEnginejb");
 view_mode = dlsym(h, "_ZN9MapEngine11getViewModeEv");
 level_scale = dlsym(h, "_ZN9MapEngine16getMapLevelScaleERjS0_");
 get_pitch = dlsym(h, "_ZN9MapEngine11getMapPitchEv");
 set_pitch = dlsym(h, "_ZN9MapEngine11setMapPitchEf");
 get_angle = dlsym(h, "_ZN9MapEngine11getMapAngleEv");
 show_car = dlsym(h, "_ZN9MapEngine13showCarSymbolEbb");
 car_shown = dlsym(h, "_ZN9MapEngine21getIsCarSymbolVisibleEv");
 ready = service && value_set && engine && view_mode && level_scale && get_pitch && set_pitch && get_angle && show_car && car_shown ? 1 : -1;
 __android_log_print(ready > 0 ? 4 : 5, "NaviCcnc", "home map: engine %s: %p %p %p %p %p %p %p %p %p %p%s", p, service, value_set, engine, view_mode, level_scale, get_pitch, set_pitch, get_angle, show_car, car_shown, ready > 0 ? "" : " - not the engine we know, the home map stays as the stock has it");
 return ready > 0;
}

/* what the engine has for the map of this session: view mode, level, scale, pitch x100, angle x100, the car's mark shown. -3 no engine (or another
 * one), -1 the engine has no such map now, 0 read */
JNIEXPORT jint JNICALL Java_neevc5g_navi_HomeMap_look(JNIEnv *e, jclass c, jint session, jintArray to) {
 void *m; unsigned l = 0, s = 0; jint v[6];
 if (!find()) return -3; if (!(m = engine(session, 1))) return -1;
 v[0] = view_mode(m); level_scale(m, &l, &s); v[1] = l; v[2] = s; v[3] = (jint) (get_pitch(m) * 100); v[4] = (jint) (get_angle(m) * 100);
 v[5] = car_shown(m) != 0;
 (*e)->SetIntArrayRegion(e, to, 0, 6, v); return 0;
}
JNIEXPORT jint JNICALL Java_neevc5g_navi_HomeMap_set(JNIEnv *e, jclass c, jint session, jint id, jint value) {
 void *m; if (!find()) return -3; if (!(m = service(2))) return -2; if (!engine(session, 1)) return -1; value_set(m, session, id, (unsigned short) value); return 0;
}
JNIEXPORT jint JNICALL Java_neevc5g_navi_HomeMap_pitch(JNIEnv *e, jclass c, jint session, jfloat pitch) {
 void *m; if (!find()) return -3; if (!(m = engine(session, 1))) return -1; return set_pitch(m, pitch);
}
/* the engine's own mark of the car, for this session only */
JNIEXPORT jint JNICALL Java_neevc5g_navi_HomeMap_car(JNIEnv *e, jclass c, jint session, jboolean shown) {
 void *m; if (!find()) return -3; if (!(m = engine(session, 1))) return -1; return show_car(m, shown != 0, 0);
}
