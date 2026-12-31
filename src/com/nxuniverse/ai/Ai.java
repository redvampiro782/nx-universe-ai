package com.nxuniverse.ai;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Núcleo neural conectado: fala com APIs reais de IA no padrão OpenAI
 * (chat/completions), que é o formato usado por OpenAI, Groq, OpenRouter,
 * Gemini, Pollinations e servidores próprios compatíveis.
 * Sem internet ou sem provedor, nada é simulado: o erro é mostrado.
 */
public class Ai {
    public interface StreamListener {
        void onToken(String piece);
        void onDone(String full);
        void onError(String message);
    }

    public static class Preset {
        public String name, baseUrl, model, hint; public boolean needsKey;
        Preset(String n, String b, String m, boolean k, String h) { name=n; baseUrl=b; model=m; needsKey=k; hint=h; }
    }
    public static final Preset[] PRESETS = {
        new Preset("Nosso modelo próprio NX-2 (no aparelho, ilimitado)", "nx://local", "nx-1", false,
                "Modelo próprio do NX Universe AI: aprende das esferas e da pesquisa, sem usar modelo de ninguém."),
        new Preset("Modelo Real no Celular (Qwen2.5-1.5B + esferas)", "nxllm://local", "qwen2.5-1.5b", false,
                "Modelo real baixado e rodando DENTRO do seu celular, offline, sem token e ilimitado, com acesso a todas as esferas. Baixe o modelo no botão da aba Núcleo (~1 GB, uma vez só)."),
        new Preset("Cérebro Gigante SEM TOKEN (nuvem + todas as esferas)", "https://flm.stonech.at/v1", "auto", false,
                "Modelo inteligente de outras pessoas, sem token e sem cadastro, com acesso a todas as esferas dela em cada resposta. Limite alto do serviço: 20.000 respostas/dia por IP. Testado ao vivo em 31/12/2026."),
        new Preset("Cérebro Gigante SEM TOKEN 2 (reserva)", "https://vireonix.ai/v1", "auto", false,
                "Reserva sem token e sem cadastro, com todas as esferas. Testado ao vivo em 31/12/2026."),
        new Preset("Cérebro Gigante Grátis (nuvem + esferas)", "https://openrouter.ai/api/v1", "openrouter/free", true,
                "Modelos abertos super inteligentes grátis pela nuvem, com as esferas alimentando cada resposta. Precisa da sua chave grátis do OpenRouter (openrouter.ai/keys). Limite grátis: 50 respostas/dia; quando acaba, ela volta sozinha pro NX-2 ilimitado no aparelho."),
        new Preset("DeepSeek V4.1 Flash (nuvem + esferas)", "https://openrouter.ai/api/v1", "deepseek/deepseek-v4.1-flash-1214", true,
                "Um dos modelos abertos mais inteligentes que existem, licença MIT, quase de graça pela nuvem. Precisa da chave do OpenRouter com créditos."),
        new Preset("Personalizado (opcional, desligado)", "", "", true,
                "Só se você quiser ligar um provedor externo por conta própria. O padrão é o nosso NX-1."),
    };

    private static String endpoint(Db.Provider p) {
        String base = p.baseUrl.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        if (base.endsWith("/chat/completions")) return base;
        if (base.contains("pollinations")) return base + "/openai";
        return base + "/chat/completions";
    }

    /** Chamada com streaming (SSE). Roda na thread atual — chame fora da UI. */
    public static void chat(Db.Provider p, List<String[]> messages, StreamListener listener) {
        StringBuilder full = new StringBuilder();
        try {
            JSONObject body = new JSONObject();
            body.put("model", p.model);
            body.put("stream", true);
            body.put("temperature", 0.7);
            JSONArray arr = new JSONArray();
            for (String[] m : messages) {
                JSONObject o = new JSONObject();
                o.put("role", m[0]); o.put("content", m[1]);
                arr.put(o);
            }
            body.put("messages", arr);

            HttpURLConnection conn = (HttpURLConnection) new URL(endpoint(p)).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(120000);
            conn.setRequestProperty("Content-Type", "application/json");
            String key = Vault.decrypt(p.keyEnc);
            if (!key.isEmpty()) conn.setRequestProperty("Authorization", "Bearer " + key);
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            int code = conn.getResponseCode();
            InputStream in = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            if (in == null) { listener.onError("O provedor respondeu HTTP " + code + " sem detalhes."); return; }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line; StringBuilder raw = new StringBuilder();
            boolean sawSse = false;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data:")) {
                    sawSse = true;
                    String data = line.substring(5).trim();
                    if (data.equals("[DONE]")) break;
                    try {
                        JSONObject o = new JSONObject(data);
                        JSONArray choices = o.optJSONArray("choices");
                        if (choices != null && choices.length() > 0) {
                            JSONObject delta = choices.getJSONObject(0).optJSONObject("delta");
                            if (delta != null) {
                                String piece = delta.optString("content", "");
                                if (!piece.isEmpty()) { full.append(piece); listener.onToken(piece); }
                            }
                        }
                    } catch (Exception ignored) { }
                } else if (!line.trim().isEmpty()) {
                    raw.append(line);
                }
            }
            reader.close();
            if (code < 200 || code >= 300) {
                listener.onError("Provedor " + p.name + " respondeu HTTP " + code + ": " + friendlyError(raw.toString()));
                return;
            }
            if (!sawSse && full.length() == 0 && raw.length() > 0) {
                // Provedor respondeu JSON inteiro em vez de streaming.
                try {
                    JSONObject o = new JSONObject(raw.toString());
                    JSONArray choices = o.optJSONArray("choices");
                    if (choices != null && choices.length() > 0) {
                        String content = choices.getJSONObject(0).getJSONObject("message").optString("content", "");
                        full.append(content);
                        listener.onToken(content);
                    }
                } catch (Exception e) {
                    listener.onError("Resposta inesperada do provedor: " + trim(raw.toString(), 300));
                    return;
                }
            }
            if (full.length() == 0) { listener.onError("O provedor respondeu vazio. Tente de novo ou troque o modelo."); return; }
            listener.onDone(full.toString());
        } catch (Exception e) {
            listener.onError("Falha ao falar com o núcleo neural (" + p.name + "): " + e.getMessage());
        }
    }

    /** Chamada simples sem streaming, retorna o texto ou lança exceção com a causa. */
    public static String ask(Db.Provider p, String system, String user) throws Exception {
        final String[] result = {null}; final String[] error = {null};
        java.util.List<String[]> msgs = new java.util.ArrayList<>();
        if (system != null && !system.isEmpty()) msgs.add(new String[]{"system", system});
        msgs.add(new String[]{"user", user});
        chat(p, msgs, new StreamListener() {
            public void onToken(String piece) { }
            public void onDone(String full) { result[0] = full; }
            public void onError(String message) { error[0] = message; }
        });
        if (error[0] != null) throw new Exception(error[0]);
        return result[0] == null ? "" : result[0];
    }

    private static String friendlyError(String raw) {
        try {
            JSONObject o = new JSONObject(raw);
            JSONObject err = o.optJSONObject("error");
            if (err != null) return trim(err.optString("message", raw), 300);
        } catch (Exception ignored) { }
        return trim(raw, 300);
    }
    private static String trim(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}
