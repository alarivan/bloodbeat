// What Blood asks of Java (`app.bloodbeat.Covers`). Called on the thread that draws, which is Java's own.
#include <jni.h>
#include <stdint.h>

static JavaVM *java;
static jclass covers;
static jmethodID want;

int32_t bloodbeat_load(uint64_t vm) {
    java = (JavaVM *)(uintptr_t)vm;
    JNIEnv *env = NULL;
    if ((*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) != JNI_OK) return JNI_ERR;
    jclass found = (*env)->FindClass(env, "app/bloodbeat/Covers");
    if (!found) return JNI_ERR;
    covers = (*env)->NewGlobalRef(env, found);
    want = (*env)->GetStaticMethodID(env, found, "want", "(J)V");
    return covers && want ? JNI_VERSION_1_6 : JNI_ERR;
}

void bloodbeat_cover(uint64_t album) {
    JNIEnv *env = NULL;
    if ((*java)->GetEnv(java, (void **)&env, JNI_VERSION_1_6) != JNI_OK) return;
    (*env)->CallStaticVoidMethod(env, covers, want, (jlong)album);
}
