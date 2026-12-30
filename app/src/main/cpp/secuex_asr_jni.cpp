#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#include <jni.h>
#include <sched.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <android/log.h>
#include <string>
#include <vector>

#include "tinyasr.h"
#include "tinylid.h"

#define LOG_TAG "SecuexASR"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

int pin_to_big_cores() {
    int cap[CPU_SETSIZE];
    int n = 0;
    int max_cap = 0;
    int big = 0;
    for (; n < CPU_SETSIZE; n++) {
        char path[64];
        snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = fopen(path, "r");
        if (f == nullptr) break;
        if (fscanf(f, "%d", &cap[n]) != 1) cap[n] = 0;
        fclose(f);
        if (cap[n] > max_cap) max_cap = cap[n];
    }
    cpu_set_t set;
    CPU_ZERO(&set);
    for (int i = 0; i < n; i++) {
        if (max_cap > 0 && cap[i] * 10 >= max_cap * 9) {
            CPU_SET(i, &set);
            big++;
        }
    }
    if (big > 0) {
        sched_setaffinity(0, sizeof(set), &set);
    }
    return big;
}

std::string jstring_to_utf8(JNIEnv *env, jstring jstr) {
    if (jstr == nullptr) return {};
    const char *chars = env->GetStringUTFChars(jstr, nullptr);
    if (chars == nullptr) return {};
    std::string out(chars);
    env->ReleaseStringUTFChars(jstr, chars);
    return out;
}

void set_err_out(JNIEnv *env, jobjectArray err_out, const char *msg) {
    if (err_out == nullptr || env->GetArrayLength(err_out) < 1) return;
    jstring jmsg = env->NewStringUTF(msg != nullptr ? msg : "Unknown error");
    env->SetObjectArrayElement(err_out, 0, jmsg);
    env->DeleteLocalRef(jmsg);
}

bool read_file_bytes(const std::string &path, std::vector<uint8_t> &out) {
    FILE *f = fopen(path.c_str(), "rb");
    if (f == nullptr) return false;
    if (fseek(f, 0, SEEK_END) != 0) {
        fclose(f);
        return false;
    }
    long size = ftell(f);
    if (size <= 0) {
        fclose(f);
        return false;
    }
    if (fseek(f, 0, SEEK_SET) != 0) {
        fclose(f);
        return false;
    }
    out.resize(static_cast<size_t>(size));
    size_t read_n = fread(out.data(), 1, static_cast<size_t>(size), f);
    fclose(f);
    return read_n == static_cast<size_t>(size);
}

struct AsrContext {
    tinyasr_models *models = nullptr;
    int threads = 1;
};

struct LidContext {
    TinylidModel *model = nullptr;
    int threads = 1;
};

} // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeVersion(JNIEnv *, jclass) {
    return static_cast<jint>(tinyasr_version());
}

JNIEXPORT jlong JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeLoad(
    JNIEnv *env,
    jclass,
    jstring asr_path_j,
    jstring vad_path_j,
    jstring para_path_j,
    jobjectArray err_out
) {
    std::string asr_path = jstring_to_utf8(env, asr_path_j);
    std::string vad_path = jstring_to_utf8(env, vad_path_j);
    std::string para_path = jstring_to_utf8(env, para_path_j);

    char err[512] = {0};
    tinyasr_models *m = tinyasr_load_file(asr_path.c_str(), vad_path.c_str(), err, sizeof(err));
    if (m == nullptr) {
        LOGE("tinyasr_load_file failed: %s", err);
        set_err_out(env, err_out, err[0] ? err : "tinyasr_load_file failed");
        return 0;
    }

    if (!para_path.empty()) {
        char para_err[512] = {0};
        if (tinyasr_set_para_file(m, para_path.c_str(), para_err, sizeof(para_err)) != 1) {
            LOGE("tinyasr_set_para_file failed (continuing without paragraphs): %s", para_err);
        }
    }

    int big = pin_to_big_cores();
    int threads = big > 0 ? (big > 4 ? 4 : big) : 1;
    tinyasr_set_threads(m, static_cast<uint32_t>(threads));
    LOGI("Loaded TinyASR model (v%u), pinned threads=%d", tinyasr_version(), threads);

    auto *ctx = new AsrContext();
    ctx->models = m;
    ctx->threads = threads;
    return reinterpret_cast<jlong>(ctx);
}

JNIEXPORT jint JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeSetParaFile(
    JNIEnv *env,
    jclass,
    jlong handle,
    jstring para_path_j,
    jobjectArray err_out
) {
    if (handle == 0) return 0;
    auto *ctx = reinterpret_cast<AsrContext *>(handle);
    if (ctx->models == nullptr) return 0;
    std::string para_path = jstring_to_utf8(env, para_path_j);
    char err[512] = {0};
    int ok = tinyasr_set_para_file(
        ctx->models,
        para_path.empty() ? nullptr : para_path.c_str(),
        err,
        sizeof(err)
    );
    if (ok != 1) {
        set_err_out(env, err_out, err[0] ? err : "tinyasr_set_para_file failed");
    }
    return ok;
}

JNIEXPORT void JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeFree(JNIEnv *, jclass, jlong handle) {
    if (handle == 0) return;
    auto *ctx = reinterpret_cast<AsrContext *>(handle);
    if (ctx->models != nullptr) {
        tinyasr_free(ctx->models);
        ctx->models = nullptr;
    }
    delete ctx;
}

JNIEXPORT jobjectArray JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeGetLanguages(JNIEnv *env, jclass, jlong handle) {
    jclass string_cls = env->FindClass("java/lang/String");
    if (handle == 0) {
        return env->NewObjectArray(0, string_cls, nullptr);
    }
    auto *ctx = reinterpret_cast<AsrContext *>(handle);
    uint32_t count = tinyasr_lang_count(ctx->models);
    jobjectArray arr = env->NewObjectArray(static_cast<jsize>(count), string_cls, nullptr);
    for (uint32_t i = 0; i < count; i++) {
        const char *code = tinyasr_lang(ctx->models, i);
        jstring jcode = env->NewStringUTF(code != nullptr ? code : "");
        env->SetObjectArrayElement(arr, static_cast<jsize>(i), jcode);
        env->DeleteLocalRef(jcode);
    }
    return arr;
}

JNIEXPORT jobjectArray JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeTranscribeFile(
    JNIEnv *env,
    jclass,
    jlong handle,
    jstring lang_j,
    jfloatArray pcm_j,
    jint beam,
    jstring context_title_j,
    jobject callback,
    jobjectArray err_out
) {
    if (handle == 0 || pcm_j == nullptr) {
        set_err_out(env, err_out, "Invalid native handle or audio buffer");
        return nullptr;
    }
    auto *ctx = reinterpret_cast<AsrContext *>(handle);
    std::string lang = jstring_to_utf8(env, lang_j);
    std::string title = jstring_to_utf8(env, context_title_j);

    // Ensure the worker thread calling tinyasr is pinned to big cores.
    pin_to_big_cores();

    char err[512] = {0};
    tinyasr_file *f = tinyasr_file_new(
        ctx->models,
        lang.c_str(),
        static_cast<uint32_t>(beam > 0 ? beam : 4),
        err,
        sizeof(err)
    );
    if (f == nullptr) {
        LOGE("tinyasr_file_new failed: %s", err);
        set_err_out(env, err_out, err[0] ? err : "tinyasr_file_new failed");
        return nullptr;
    }

    if (!title.empty()) {
        tinyasr_file_set_context(f, title.c_str(), nullptr, nullptr, 0.0f);
    }

    jmethodID on_progress = nullptr;
    if (callback != nullptr) {
        jclass cb_cls = env->GetObjectClass(callback);
        on_progress = env->GetMethodID(cb_cls, "onProgress", "(F)Z");
        env->DeleteLocalRef(cb_cls);
    }

    jsize total_samples = env->GetArrayLength(pcm_j);
    jfloat *pcm = env->GetFloatArrayElements(pcm_j, nullptr);
    if (pcm == nullptr) {
        tinyasr_file_free(f);
        set_err_out(env, err_out, "Failed to access PCM array");
        return nullptr;
    }

    std::vector<std::string> chunks;
    constexpr jsize CHUNK_SAMPLES = 16000 * 4; // 4 s chunks for responsive progress updates
    bool cancelled = false;

    for (jsize offset = 0; offset < total_samples; offset += CHUNK_SAMPLES) {
        jsize count = total_samples - offset;
        if (count > CHUNK_SAMPLES) count = CHUNK_SAMPLES;
        tinyasr_file_push(f, pcm + offset, static_cast<size_t>(count));

        const char *seg;
        while ((seg = tinyasr_file_next(f)) != nullptr) {
            chunks.emplace_back(seg);
        }

        if (on_progress != nullptr) {
            float progress = total_samples > 0
                ? static_cast<float>(offset + count) / static_cast<float>(total_samples)
                : 0.0f;
            float lib_prog = tinyasr_file_progress(f);
            if (lib_prog >= 0.0f) {
                progress = lib_prog;
            }
            jboolean keep_going = env->CallBooleanMethod(callback, on_progress, progress);
            if (!keep_going) {
                cancelled = true;
                break;
            }
        }
    }

    env->ReleaseFloatArrayElements(pcm_j, pcm, JNI_ABORT);

    if (!cancelled) {
        tinyasr_file_finish(f);
        const char *seg;
        while ((seg = tinyasr_file_next(f)) != nullptr) {
            chunks.emplace_back(seg);
        }
    }

    tinyasr_file_free(f);

    if (cancelled) {
        set_err_out(env, err_out, "CANCELLED");
        return nullptr;
    }

    jclass string_cls = env->FindClass("java/lang/String");
    jobjectArray result = env->NewObjectArray(static_cast<jsize>(chunks.size()), string_cls, nullptr);
    for (size_t i = 0; i < chunks.size(); i++) {
        jstring jchunk = env->NewStringUTF(chunks[i].c_str());
        env->SetObjectArrayElement(result, static_cast<jsize>(i), jchunk);
        env->DeleteLocalRef(jchunk);
    }
    return result;
}

JNIEXPORT jlong JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeLidLoad(
    JNIEnv *env,
    jclass,
    jstring lid_path_j,
    jstring vad_path_j,
    jobjectArray err_out
) {
    std::string lid_path = jstring_to_utf8(env, lid_path_j);
    std::string vad_path = jstring_to_utf8(env, vad_path_j);

    std::vector<uint8_t> lid_bytes;
    if (!read_file_bytes(lid_path, lid_bytes)) {
        set_err_out(env, err_out, "Could not read tinylid.bin");
        return 0;
    }

    TinylidModel *m = tinylid_load(lid_bytes.data(), lid_bytes.size());
    if (m == nullptr) {
        set_err_out(env, err_out, "tinylid_load failed (invalid model)");
        return 0;
    }

    if (!vad_path.empty()) {
        std::vector<uint8_t> vad_bytes;
        if (read_file_bytes(vad_path, vad_bytes)) {
            if (tinylid_set_vad(m, vad_bytes.data(), vad_bytes.size()) != 0) {
                LOGE("tinylid_set_vad failed (continuing without VAD filter)");
            }
        }
    }

    int big = pin_to_big_cores();
    int threads = big > 0 ? (big > 4 ? 4 : big) : 1;
    tinylid_set_threads(m, static_cast<uint32_t>(threads));

    auto *ctx = new LidContext();
    ctx->model = m;
    ctx->threads = threads;
    return reinterpret_cast<jlong>(ctx);
}

JNIEXPORT jstring JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeLidDetect(
    JNIEnv *env,
    jclass,
    jlong handle,
    jfloatArray pcm_j,
    jstring candidates_j,
    jfloatArray prob_out_j
) {
    if (handle == 0 || pcm_j == nullptr) return nullptr;
    auto *ctx = reinterpret_cast<LidContext *>(handle);
    std::string candidates = jstring_to_utf8(env, candidates_j);
    pin_to_big_cores();

    jsize n = env->GetArrayLength(pcm_j);
    // tinylid only uses the first 30 s of speech; passing up to 60 s keeps memory small.
    size_t max_samples = static_cast<size_t>(n > 16000 * 60 ? 16000 * 60 : n);
    jfloat *pcm = env->GetFloatArrayElements(pcm_j, nullptr);
    if (pcm == nullptr) return nullptr;

    char lang_out[64] = {0};
    float prob = 0.0f;
    int32_t rc = tinylid_detect(
        ctx->model,
        pcm,
        max_samples,
        candidates.empty() ? nullptr : candidates.c_str(),
        lang_out,
        sizeof(lang_out),
        &prob
    );

    env->ReleaseFloatArrayElements(pcm_j, pcm, JNI_ABORT);

    if (prob_out_j != nullptr && env->GetArrayLength(prob_out_j) >= 1) {
        env->SetFloatArrayRegion(prob_out_j, 0, 1, &prob);
    }

    if (rc != 1 || lang_out[0] == '\0') {
        return nullptr;
    }
    return env->NewStringUTF(lang_out);
}

JNIEXPORT void JNICALL
Java_com_semyqofu_secuex_asr_TinyAsrNative_nativeLidFree(JNIEnv *, jclass, jlong handle) {
    if (handle == 0) return;
    auto *ctx = reinterpret_cast<LidContext *>(handle);
    if (ctx->model != nullptr) {
        tinylid_free(ctx->model);
        ctx->model = nullptr;
    }
    delete ctx;
}

} // extern "C"
