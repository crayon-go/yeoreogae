#include <jni.h>
JNIEXPORT jstring JNICALL Java_kr_test_split_MainActivity_hello(JNIEnv* e, jobject o){ return (*e)->NewStringUTF(e, "NATIVE_OK"); }
