#include <jni.h>
#include <dlfcn.h>
#include <android/native_activity.h>
#include <android/log.h>

static void (*android_main_minecraft)(struct android_app *) = nullptr;
static void (*ANativeActivity_onCreate_minecraft)(ANativeActivity *, void *, size_t) = nullptr;
static void *minecraft_handle = nullptr;

static void clearException(JNIEnv *env, const char *where) {
    if (env->ExceptionCheck()) {
        __android_log_print(ANDROID_LOG_ERROR, "RDL", "Java exception during %s", where);
        env->ExceptionDescribe();
        env->ExceptionClear();
    }
}

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *) {
    JNIEnv *env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return JNI_ERR;
    minecraft_handle = dlopen("libminecraftpe.so", RTLD_NOW | RTLD_GLOBAL);
    if (!minecraft_handle) {
        __android_log_print(ANDROID_LOG_ERROR, "RDL", "dlopen libminecraftpe.so failed: %s", dlerror());
        return JNI_VERSION_1_6;
    }
    android_main_minecraft = reinterpret_cast<void (*)(struct android_app *)>(dlsym(minecraft_handle, "android_main"));
    ANativeActivity_onCreate_minecraft = reinterpret_cast<void (*)(ANativeActivity *, void *, size_t)>(dlsym(minecraft_handle, "ANativeActivity_onCreate"));
    if (!ANativeActivity_onCreate_minecraft) {
        __android_log_print(ANDROID_LOG_ERROR, "RDL", "Minecraft ANativeActivity_onCreate symbol not found");
        return JNI_VERSION_1_6;
    }
    jclass bindings = env->FindClass("io/bambosan/mbloader/launcherUtils/LibBindings");
    clearException(env, "find LibBindings");
    if (bindings) {
        jmethodID bootstrap = env->GetStaticMethodID(bindings, "bootstrapPendingFiles", "()V");
        clearException(env, "find bootstrapPendingFiles");
        if (bootstrap) env->CallStaticVoidMethod(bindings, bootstrap);
        clearException(env, "bootstrap MBL2 custom files");
    }
    jclass mods = env->FindClass("io/bambosan/mbloader/launcherUtils/NativeMods");
    clearException(env, "find NativeMods");
    if (mods) {
        jmethodID install = env->GetStaticMethodID(mods, "installIfEnabled", "()Z");
        clearException(env, "find installIfEnabled");
        if (install) {
            jboolean ok = env->CallStaticBooleanMethod(mods, install);
            clearException(env, "install CustomBuffers hooks");
            __android_log_print(ANDROID_LOG_INFO, "RDL", "CustomBuffers install result: %s", ok ? "true" : "false");
        }
    }
    return JNI_VERSION_1_6;
}

extern "C" void android_main(struct android_app *app) {
    if (android_main_minecraft) android_main_minecraft(app);
}

extern "C" void ANativeActivity_onCreate(ANativeActivity *activity, void *savedState, size_t savedStateSize) {
    if (!ANativeActivity_onCreate_minecraft) {
        __android_log_print(ANDROID_LOG_ERROR, "RDL", "Minecraft entry point unavailable");
        return;
    }
    ANativeActivity_onCreate_minecraft(activity, savedState, savedStateSize);
}
