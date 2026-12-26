// What Blood asks of Java (`app.bloodbeat.Phone`). Called on the thread that draws, which is Java's own.
#include <jni.h>
#include <stddef.h>
#include <stdint.h>

static JavaVM *java;
static jclass phone;
static jmethodID cover, start, command;

static JNIEnv *here(void) {
    JNIEnv *env = NULL;
    return (*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) == JNI_OK ? env : NULL;
}

int32_t bloodbeat_load(uint64_t vm) {
    java = (JavaVM *)(uintptr_t)vm;
    JNIEnv *env = here();
    if (!env) return JNI_ERR;
    jclass found = (*env)->FindClass(env, "app/bloodbeat/Phone");
    if (!found) return JNI_ERR;
    phone = (*env)->NewGlobalRef(env, found);
    cover = (*env)->GetStaticMethodID(env, found, "cover", "(J)V");
    start = (*env)->GetStaticMethodID(env, found, "start", "([JI)V");
    command = (*env)->GetStaticMethodID(env, found, "command", "(IJ)V");
    return phone && cover && start && command ? JNI_VERSION_1_6 : JNI_ERR;
}

void bloodbeat_cover(uint64_t album) {
    JNIEnv *env = here();
    if (env) (*env)->CallStaticVoidMethod(env, phone, cover, (jlong)album);
}

void bloodbeat_start(const uint64_t *ids, size_t count, uint64_t at) {
    JNIEnv *env = here();
    jlongArray all = env ? (*env)->NewLongArray(env, (jsize)count) : NULL;
    if (!all) return;
    (*env)->SetLongArrayRegion(env, all, 0, (jsize)count, (const jlong *)ids);
    (*env)->CallStaticVoidMethod(env, phone, start, all, (jint)at);
    (*env)->DeleteLocalRef(env, all);
}

void bloodbeat_command(int32_t what, uint64_t value) {
    JNIEnv *env = here();
    if (env) (*env)->CallStaticVoidMethod(env, phone, command, (jint)what, (jlong)value);
}
