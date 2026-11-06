#include <jni.h>
#include <llama.h>
#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstdint>
#include <memory>
#include <mutex>
#include <stdexcept>
#include <string>
#include <thread>
#include <vector>

namespace {
std::once_flag initialized;
std::mutex generation_mutex;
std::atomic<int64_t> cancelled_through{0};
using Clock = std::chrono::steady_clock;
struct Limit { int64_t request; Clock::time_point deadline; };

bool stopped(void * state) {
    const auto & limit = *static_cast<Limit *>(state);
    return cancelled_through.load() >= limit.request || Clock::now() >= limit.deadline;
}
std::string utf8(JNIEnv * env, jstring text) {
    jclass type = env->FindClass("java/lang/String");
    jmethodID method = env->GetMethodID(type, "getBytes", "(Ljava/lang/String;)[B");
    jstring charset = env->NewStringUTF("UTF-8");
    auto bytes = static_cast<jbyteArray>(env->CallObjectMethod(text, method, charset));
    env->DeleteLocalRef(charset);
    if (env->ExceptionCheck() || bytes == nullptr) throw std::runtime_error("Text could not be encoded.");
    const jsize size = env->GetArrayLength(bytes);
    std::string result(static_cast<size_t>(size), '\0');
    env->GetByteArrayRegion(bytes, 0, size, reinterpret_cast<jbyte *>(result.data()));
    env->DeleteLocalRef(bytes);env->DeleteLocalRef(type);
    return result;
}
void fail(JNIEnv * env, const char * message) {
    if (!env->ExceptionCheck()) env->ThrowNew(env->FindClass("java/lang/IllegalStateException"), message);
}
}

extern "C" JNIEXPORT void JNICALL
Java_com_lumakeys_android_AiNative_cancel(JNIEnv *, jclass, jlong request) {
    int64_t previous = cancelled_through.load();
    while (previous < request && !cancelled_through.compare_exchange_weak(previous, request)) {}
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_lumakeys_android_AiNative_generate(JNIEnv * env, jclass, jstring file, jstring prompt, jlong request) {
    try {
        std::lock_guard<std::mutex> lock(generation_mutex);
        Limit limit{request, Clock::now() + std::chrono::seconds(90)};
        if (stopped(&limit)) throw std::runtime_error("Writing cancelled.");
        std::call_once(initialized, [] {
            // No prompt, generated text or model metadata is written to logcat.
            llama_log_set([](ggml_log_level, const char *, void *) {}, nullptr);
            llama_backend_init();
            ggml_backend_load_all();
        });
        const std::string path = utf8(env, file), input = utf8(env, prompt);
        if (input.empty() || input.size() > 12000) throw std::runtime_error("Use a shorter writing request.");
        auto model_params = llama_model_default_params();
        model_params.n_gpu_layers = 0;
        model_params.load_mode = LLAMA_LOAD_MODE_MMAP;
        model_params.progress_callback = [](float, void * state) { return !stopped(state); };
        model_params.progress_callback_user_data = &limit;
        std::unique_ptr<llama_model, decltype(&llama_model_free)> model(
            llama_model_load_from_file(path.c_str(), model_params), llama_model_free);
        if (!model) throw std::runtime_error("Writing model could not be loaded. Clear its cache and retry.");
        if (stopped(&limit)) throw std::runtime_error("Writing cancelled.");
        auto params = llama_context_default_params();
        params.n_ctx = 768;params.n_batch = 128;params.n_ubatch = 128;
        params.n_threads = std::max(1u, std::min(4u, std::thread::hardware_concurrency()));
        params.n_threads_batch = params.n_threads;
        params.no_perf = true;params.offload_kqv = false;params.op_offload = false;
        params.abort_callback = stopped;params.abort_callback_data = &limit;
        std::unique_ptr<llama_context, decltype(&llama_free)> context(
            llama_init_from_model(model.get(), params), llama_free);
        if (!context) throw std::runtime_error("Not enough memory for writing. Close other apps and retry.");
        const llama_vocab * vocab = llama_model_get_vocab(model.get());
        std::vector<llama_token> tokens(768);
        const int count = llama_tokenize(vocab, input.data(), static_cast<int>(input.size()), tokens.data(), tokens.size(), true, true);
        if (count <= 0 || count > 520) throw std::runtime_error("Use a shorter writing request.");
        for (int start = 0; start < count; start += 128) {
            const int length = std::min(128, count - start);
            auto batch = llama_batch_get_one(tokens.data() + start, length);
            if (llama_decode(context.get(), batch) != 0) throw std::runtime_error(stopped(&limit) ? "Writing cancelled or timed out." : "Writing could not finish. Please retry.");
        }
        std::unique_ptr<llama_sampler, decltype(&llama_sampler_free)> sampler(
            llama_sampler_chain_init(llama_sampler_chain_default_params()), llama_sampler_free);
        llama_sampler_chain_add(sampler.get(), llama_sampler_init_greedy());
        std::string result;
        for (int index = 0; index < 192; ++index) {
            if (stopped(&limit)) throw std::runtime_error("Writing cancelled or timed out.");
            llama_token token = llama_sampler_sample(sampler.get(), context.get(), -1);
            if (llama_vocab_is_eog(vocab, token)) break;
            char piece[512];
            const int length = llama_token_to_piece(vocab, token, piece, sizeof(piece), 0, false);
            if (length < 0 || length > static_cast<int>(sizeof(piece))) throw std::runtime_error("Writing returned an invalid token.");
            result.append(piece, static_cast<size_t>(length));
            if (result.size() > 12000) throw std::runtime_error("Writing exceeded the result limit.");
            auto batch = llama_batch_get_one(&token, 1);
            if (llama_decode(context.get(), batch) != 0) throw std::runtime_error(stopped(&limit) ? "Writing cancelled or timed out." : "Writing could not finish. Please retry.");
        }
        if (stopped(&limit)) throw std::runtime_error("Writing cancelled or timed out.");
        if (result.empty()) throw std::runtime_error("No draft was generated. Try different wording.");
        jbyteArray output = env->NewByteArray(static_cast<jsize>(result.size()));
        if (output) env->SetByteArrayRegion(output, 0, result.size(), reinterpret_cast<const jbyte *>(result.data()));
        return output;
    } catch (const std::bad_alloc &) {
        fail(env, "Not enough memory for writing. Close other apps and retry.");
    } catch (const std::exception & error) {
        fail(env, error.what());
    } catch (...) {
        fail(env, "Writing could not finish. Please retry.");
    }
    return nullptr;
}
