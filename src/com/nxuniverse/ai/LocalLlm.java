package com.nxuniverse.ai;

import android.content.Context;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

/** Modelo real dentro do aparelho: Qwen2.5-1.5B-Instruct (Apache 2.0),
 *  baixado uma vez, roda offline com llama.cpp, sem token e ilimitado. */
public class LocalLlm {
    public static final String MODEL_URL =
        "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf";
    public static final String MODEL_NAME = "qwen2.5-1.5b-instruct-q4_k_m.gguf";

    private static boolean libLoaded = false;
    private static boolean modelLoaded = false;

    public static File modelFile(Context c) {
        return new File(c.getFilesDir(), MODEL_NAME);
    }
    public static boolean downloaded(Context c) {
        File f = modelFile(c);
        return f.exists() && f.length() > 500_000_000L;
    }
    public interface Progress { void on(long done, long total); }
    public static void download(Context c, Progress p) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(MODEL_URL).openConnection();
        conn.setInstanceFollowRedirects(true);
        conn.connect();
        long total = conn.getContentLengthLong();
        File tmp = new File(c.getFilesDir(), MODEL_NAME + ".part");
        try (InputStream in = conn.getInputStream();
             OutputStream out = new FileOutputStream(tmp)) {
            byte[] buf = new byte[1 << 16];
            long done = 0; int r;
            while ((r = in.read(buf)) > 0) {
                out.write(buf, 0, r); done += r;
                if (p != null) p.on(done, total);
            }
        }
        if (!tmp.renameTo(modelFile(c))) throw new IOException("Não consegui guardar o modelo.");
    }
    public static synchronized boolean load(Context c) {
        if (modelLoaded) return true;
        if (!downloaded(c)) return false;
        if (!libLoaded) { System.loadLibrary("nxllm"); libLoaded = true; }
        modelLoaded = new LocalLlm().nativeLoad(modelFile(c).getAbsolutePath());
        return modelLoaded;
    }
    public static String generate(String system, String user) {
        String prompt = "<|im_start|>system\n" + system + "<|im_end|>\n"
            + "<|im_start|>user\n" + user + "<|im_end|>\n<|im_start|>assistant\n";
        return new LocalLlm().nativeGenerate(prompt, 512).trim();
    }
    private native boolean nativeLoad(String path);
    private native String nativeGenerate(String prompt, int maxTokens);
}
