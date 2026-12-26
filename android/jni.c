// What Blood asks of Java (`app.bloodbeat.Phone`). Called on the thread that draws, which is Java's own.
#include <jni.h>
#include <stddef.h>
#include <stdint.h>

static JavaVM *java;
static jclass phone;
static jmethodID cover, start, add, drop, keep, command;

static JNIEnv *here(void) {
    JNIEnv *env = NULL;
    return (*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) == JNI_OK ? env : NULL;
}

// Blood goes on to call again, so nothing may stay thrown.
static void settle(JNIEnv *env) {
    if (!(*env)->ExceptionCheck(env)) return;
    (*env)->ExceptionDescribe(env);
    (*env)->ExceptionClear(env);
}

// Blood's bytes as a Java array, or NULL.
static jbyteArray array(JNIEnv *env, const uint8_t *from, size_t count) {
    jbyteArray all = env ? (*env)->NewByteArray(env, (jsize)count) : NULL;
    if (all) (*env)->SetByteArrayRegion(env, all, 0, (jsize)count, (const jbyte *)from);
    else if (env) settle(env);
    return all;
}

int32_t bloodbeat_load(uint64_t vm) {
    java = (JavaVM *)(uintptr_t)vm;
    JNIEnv *env = here();
    if (!env) return JNI_ERR;
    jclass found = (*env)->FindClass(env, "app/bloodbeat/Phone");
    if (!found) return JNI_ERR;
    phone = (*env)->NewGlobalRef(env, found);
    cover = (*env)->GetStaticMethodID(env, found, "cover", "([B)V");
    start = (*env)->GetStaticMethodID(env, found, "start", "([BI)V");
    add = (*env)->GetStaticMethodID(env, found, "add", "([BI)V");
    drop = (*env)->GetStaticMethodID(env, found, "drop", "(II)V");
    keep = (*env)->GetStaticMethodID(env, found, "keep", "([B)V");
    command = (*env)->GetStaticMethodID(env, found, "command", "(IJ)V");
    return phone && cover && start && add && drop && keep && command ? JNI_VERSION_1_6 : JNI_ERR;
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

void bloodbeat_start(const uint8_t *ids, size_t count, uint64_t at) { hand_at(start, ids, count, at); }

void bloodbeat_add(const uint8_t *ids, size_t count, uint64_t at) { hand_at(add, ids, count, at); }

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
