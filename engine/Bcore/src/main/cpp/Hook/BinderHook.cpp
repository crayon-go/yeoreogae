#include "BinderHook.h"
#include <IO.h>
#include <BoxCore.h>
#include "UnixFileSystemHook.h"
#import "JniHook/JniHook.h"

// [여러개 수정] Binder.getCallingUid 는 @CriticalNative 라서 이 함수 안에서는 JNIEnv 도 없고 스레드가 Runnable 상태 그대로다.
// 여기서 Java(NativeCore.getCallingUid)를 부르면 그 사이 GC·스택 훑기가 깨진 스택을 만나 앱이 SIGABRT/SIGSEGV 로 죽는다
// (카카오톡 공간, 2026-12-08·09 실기기: "existing_entry_point != nullptr", Binder.execTransactInternal null 참조).
// 그래서 판단에 쓰는 값은 프로세스 초기화 때 Java 가 미리 넣어 두고, 여기서는 정수 비교만 한다.
static jint (*orig_getCallingUid)() = nullptr;
static volatile jint g_host_uid = -1;
static volatile jint g_mapped_uid = -1;

static jint new_getCallingUid() {
    jint orig = orig_getCallingUid();
    jint mapped = g_mapped_uid;
    if (mapped > 0 && orig == g_host_uid) return mapped;
    return orig;
}

void BinderHook::setCallingUidMapping(jint host_uid, jint mapped_uid) {
    g_host_uid = host_uid;
    g_mapped_uid = mapped_uid;
}

void BinderHook::init(JNIEnv *env) {
    const char *clazz = "android/os/Binder";
    JniHook::HookJniFun(env, clazz, "getCallingUid", "()I", (void *) new_getCallingUid,
                        (void **) (&orig_getCallingUid), true);
}
