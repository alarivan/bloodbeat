// What Blood asks of Java (`app.bloodbeat.Phone`). Called on the thread that draws, which is Java's own.
#include <jni.h>
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

extern int32_t blood_thread_enter(void);
extern int32_t blood_last_trap_code(void);
extern uint64_t bloodbeat_talk_open(const uint8_t *, size_t);
extern uint64_t bloodbeat_talk_orders(const uint8_t *, size_t, const uint8_t *, size_t);
extern uint64_t bloodbeat_library_parts(const uint8_t *, size_t, int32_t);
extern uint64_t bloodbeat_backup(const uint8_t *, size_t, const uint8_t *, size_t);
extern uint64_t bloodbeat_m3u(const uint8_t *, size_t, uint64_t);
extern uint64_t bloodbeat_talk_says(uint64_t, uint8_t *, size_t);
extern void bloodbeat_talk_hear(uint64_t, uint32_t, const uint8_t *, size_t);
extern void bloodbeat_talk_close(uint64_t);

static JavaVM *java;
static jclass phone;
static jmethodID cover, start, add, drop, arrange, unshuffled, erase, spare, keep, restore, find, command, download;

static JNIEnv *here(void) {
    JNIEnv *env = NULL;
    return (*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) == JNI_OK ? env : NULL;
}

// Blood goes on to call again, so nothing may stay thrown.
static bool settle(JNIEnv *env) {
    if (!(*env)->ExceptionCheck(env)) return false;
    (*env)->ExceptionClear(env);
    return true;
}

// Blood's bytes as a Java array, or NULL.
static jbyteArray array(JNIEnv *env, const uint8_t *from, size_t count) {
    if (!env || count > INT32_MAX) return NULL;
    jbyteArray all = (*env)->NewByteArray(env, (jsize)count);
    if (all && count) (*env)->SetByteArrayRegion(env, all, 0, (jsize)count, (const jbyte *)from);
    if (!settle(env)) return all;
    if (all) (*env)->DeleteLocalRef(env, all);
    return NULL;
}

// Each calling thread enters Blood once and owns any handles it opens.
static bool enter(void) {
    static _Thread_local bool entered;
    if (!entered) entered = blood_thread_enter() == 0;
    return entered;
}

static jlong talk_orders(JNIEnv *env, jclass type, jbyteArray kept, jbyteArray songs) {
    (void)type;
    if (!enter()) return 0;
    jbyte *written = (*env)->GetByteArrayElements(env, kept, NULL);
    if (!written) return 0;
    jbyte *bytes = (*env)->GetByteArrayElements(env, songs, NULL);
    jlong handle = !bytes ? 0 : (jlong)bloodbeat_talk_orders((const uint8_t *)written, (size_t)(*env)->GetArrayLength(env, kept),
        (const uint8_t *)bytes, (size_t)(*env)->GetArrayLength(env, songs));
    if (bytes) (*env)->ReleaseByteArrayElements(env, songs, bytes, JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, kept, written, JNI_ABORT);
    return handle;
}

static jlong talk_open(JNIEnv *env, jclass type, jbyteArray question) {
    (void)type;
    if (!enter()) return 0;
    jbyte *bytes = (*env)->GetByteArrayElements(env, question, NULL);
    if (!bytes) return 0;
    jlong handle = (jlong)bloodbeat_talk_open((const uint8_t *)bytes, (size_t)(*env)->GetArrayLength(env, question));
    (*env)->ReleaseByteArrayElements(env, question, bytes, JNI_ABORT);
    return handle;
}

static jbyteArray talk_says(JNIEnv *env, jclass type, jlong handle) {
    (void)type;
    uint64_t count = bloodbeat_talk_says((uint64_t)handle, NULL, 0);
    if (!count || count > INT32_MAX) return NULL;
    jbyteArray out = (*env)->NewByteArray(env, (jsize)count);
    if (!out) return NULL;
    jbyte *bytes = (*env)->GetByteArrayElements(env, out, NULL);
    if (!bytes) return NULL;
    bool fit = bloodbeat_talk_says((uint64_t)handle, (uint8_t *)bytes, (size_t)count) == count;
    (*env)->ReleaseByteArrayElements(env, out, bytes, fit ? 0 : JNI_ABORT);
    return fit ? out : NULL;
}

static jboolean talk_hear(JNIEnv *env, jclass type, jlong handle, jint status, jbyteArray body) {
    (void)type;
    size_t count = (size_t)(*env)->GetArrayLength(env, body);
    jbyte *bytes = count ? (*env)->GetByteArrayElements(env, body, NULL) : NULL;
    if (count && !bytes) return JNI_FALSE;
    bloodbeat_talk_hear((uint64_t)handle, (uint32_t)status, (const uint8_t *)bytes, count);
    bool ok = blood_last_trap_code() == 0;
    if (bytes) (*env)->ReleaseByteArrayElements(env, body, bytes, JNI_ABORT);
    return ok ? JNI_TRUE : JNI_FALSE;
}

static void talk_close(JNIEnv *env, jclass type, jlong handle) {
    (void)env;
    (void)type;
    bloodbeat_talk_close((uint64_t)handle);
}

static jbyteArray snapshot(JNIEnv *env, jclass type, jbyteArray json, jboolean flag,
                           uint64_t (*convert)(const uint8_t *, size_t, int32_t)) {
    if (!enter()) return NULL;
    jbyte *bytes = (*env)->GetByteArrayElements(env, json, NULL);
    if (!bytes) return NULL;
    uint64_t handle = convert((const uint8_t *)bytes, (size_t)(*env)->GetArrayLength(env, json), flag);
    (*env)->ReleaseByteArrayElements(env, json, bytes, JNI_ABORT);
    if (!handle) return NULL;
    jbyteArray parts = talk_says(env, type, (jlong)handle);
    bloodbeat_talk_close(handle);
    return parts;
}

static jbyteArray library_parts(JNIEnv *env, jclass type, jbyteArray json, jboolean check_schema) {
    return snapshot(env, type, json, check_schema, bloodbeat_library_parts);
}

static jbyteArray backup(JNIEnv *env, jclass type, jbyteArray json, jbyteArray downloads) {
    if (!enter()) return NULL;
    jbyte *bytes = (*env)->GetByteArrayElements(env, json, NULL);
    if (!bytes) return NULL;
    jbyte *jobs = downloads ? (*env)->GetByteArrayElements(env, downloads, NULL) : NULL;
    uint64_t handle = downloads && !jobs ? 0 : bloodbeat_backup((const uint8_t *)bytes, (size_t)(*env)->GetArrayLength(env, json),
        (const uint8_t *)jobs, jobs ? (size_t)(*env)->GetArrayLength(env, downloads) : 0);
    if (jobs) (*env)->ReleaseByteArrayElements(env, downloads, jobs, JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, json, bytes, JNI_ABORT);
    if (!handle) return NULL;
    jbyteArray file = talk_says(env, type, (jlong)handle);
    bloodbeat_talk_close(handle);
    return file;
}

static jbyteArray m3u(JNIEnv *env, jclass type, jbyteArray saved, jlong id) {
    if (!enter()) return NULL;
    jbyte *bytes = (*env)->GetByteArrayElements(env, saved, NULL);
    if (!bytes) return NULL;
    uint64_t handle = bloodbeat_m3u((const uint8_t *)bytes, (size_t)(*env)->GetArrayLength(env, saved), (uint64_t)id);
    (*env)->ReleaseByteArrayElements(env, saved, bytes, JNI_ABORT);
    if (!handle) return NULL;
    jbyteArray file = talk_says(env, type, (jlong)handle);
    bloodbeat_talk_close(handle);
    return file;
}

static bool register_talks(JNIEnv *env) {
    jclass type = (*env)->FindClass(env, "app/bloodbeat/Talks");
    if (settle(env) || !type) return false;
    const JNINativeMethod methods[] = {
        {"open", "([B)J", (void *)talk_open},
        {"orders", "([B[B)J", (void *)talk_orders},
        {"libraryParts", "([BZ)[B", (void *)library_parts},
        {"backup", "([B[B)[B", (void *)backup},
        {"m3u", "([BJ)[B", (void *)m3u},
        {"says", "(J)[B", (void *)talk_says},
        {"hear", "(JI[B)Z", (void *)talk_hear},
        {"close", "(J)V", (void *)talk_close},
    };
    int result = (*env)->RegisterNatives(env, type, methods, sizeof(methods) / sizeof(methods[0]));
    (*env)->DeleteLocalRef(env, type);
    return !settle(env) && result == JNI_OK;
}

int32_t bloodbeat_load(uint64_t vm) {
    java = (JavaVM *)(uintptr_t)vm;
    JNIEnv *env = here();
    if (!env) return JNI_ERR;
    jclass found = (*env)->FindClass(env, "app/bloodbeat/Phone");
    if (settle(env) || !found) return JNI_ERR;
    phone = (*env)->NewGlobalRef(env, found);
    if (settle(env) || !phone) return JNI_ERR;
#define METHOD(name, sig) \
    name = (*env)->GetStaticMethodID(env, found, #name, sig); \
    if (settle(env) || !name) return JNI_ERR
    METHOD(cover, "([B)V");
    METHOD(start, "([BI[B)V");
    METHOD(add, "([BI)V");
    METHOD(drop, "(II)V");
    METHOD(arrange, "([BI)V");
    METHOD(unshuffled, "([B)V");
    METHOD(erase, "([B)V");
    METHOD(spare, "([B)V");
    METHOD(keep, "([B)V");
    METHOD(restore, "([B)Z");
    METHOD(find, "(J[BZ)V");
    METHOD(command, "(IJ)V");
    METHOD(download, "([B)V");
#undef METHOD
    (*env)->DeleteLocalRef(env, found);
    return register_talks(env) ? JNI_VERSION_1_6 : JNI_ERR;
}

static void hand(jmethodID to, const uint8_t *from, size_t count) {
    JNIEnv *env = here();
    jbyteArray all = array(env, from, count);
    if (!all) return;
    (*env)->CallStaticVoidMethod(env, phone, to, all);
    settle(env);
    (*env)->DeleteLocalRef(env, all);
}

static void hand_at(jmethodID to, const uint8_t *from, size_t count, uint64_t at) {
    JNIEnv *env = here();
    jbyteArray all = array(env, from, count);
    if (!all) return;
    (*env)->CallStaticVoidMethod(env, phone, to, all, (jint)at);
    settle(env);
    (*env)->DeleteLocalRef(env, all);
}

void bloodbeat_cover(const uint8_t *key, size_t count) { hand(cover, key, count); }

void bloodbeat_keep(const uint8_t *json, size_t count) { hand(keep, json, count); }

bool bloodbeat_restore(const uint8_t *json, size_t count) {
    JNIEnv *env = here();
    jbyteArray all = array(env, json, count);
    if (!all) return false;
    jboolean saved = (*env)->CallStaticBooleanMethod(env, phone, restore, all);
    bool failed = settle(env);
    (*env)->DeleteLocalRef(env, all);
    return !failed && saved == JNI_TRUE;
}

void bloodbeat_download(const uint8_t *json, size_t count) { hand(download, json, count); }

void bloodbeat_unshuffled(const uint8_t *ids, size_t count) { hand(unshuffled, ids, count); }

void bloodbeat_erase(const uint8_t *id, size_t count) { hand(erase, id, count); }

void bloodbeat_spare(const uint8_t *id, size_t count) { hand(spare, id, count); }

void bloodbeat_find(uint64_t n, const uint8_t *question, size_t count, bool lyrics) {
    JNIEnv *env = here();
    jbyteArray all = array(env, question, count);
    if (!all) return;
    (*env)->CallStaticVoidMethod(env, phone, find, (jlong)n, all, (jboolean)lyrics);
    settle(env);
    (*env)->DeleteLocalRef(env, all);
}

void bloodbeat_start(const uint8_t *ids, size_t count, uint64_t at, const uint8_t *order, size_t order_count) {
    JNIEnv *env = here();
    jbyteArray songs = array(env, ids, count);
    if (!songs) return;
    jbyteArray original = array(env, order, order_count);
    if (original) {
        (*env)->CallStaticVoidMethod(env, phone, start, songs, (jint)at, original);
        settle(env);
        (*env)->DeleteLocalRef(env, original);
    }
    (*env)->DeleteLocalRef(env, songs);
}

void bloodbeat_add(const uint8_t *ids, size_t count, uint64_t at) { hand_at(add, ids, count, at); }

void bloodbeat_arrange(const uint8_t *ids, size_t count, uint64_t at) { hand_at(arrange, ids, count, at); }

void bloodbeat_drop(uint64_t at, uint64_t count) {
    JNIEnv *env = here();
    if (!env) return;
    (*env)->CallStaticVoidMethod(env, phone, drop, (jint)at, (jint)count);
    settle(env);
}

void bloodbeat_command(int32_t what, uint64_t value) {
    JNIEnv *env = here();
    if (!env) return;
    (*env)->CallStaticVoidMethod(env, phone, command, (jint)what, (jlong)value);
    settle(env);
}
