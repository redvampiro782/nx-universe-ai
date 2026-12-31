package com.nxuniverse.ai;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Internet + Pesquisa e descoberta: busca em fontes públicas, lê páginas
 * públicas e extrai o texto. Não contorna login, paywall nem bloqueios:
 * se a página exige acesso, o erro é mostrado e a fonte é pulada.
 */
public class Net {
    public static boolean online(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities cap = cm.getNetworkCapabilities(n);
            return cap != null && cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    && cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        } catch (Exception e) { return false; }
    }

    public static class Result {
        public String title, url, snippet;
        Result(String t, String u, String s) { title=t; url=u; snippet=s; }
    }
    public static class Page {
        public String title, url, text; public int bytes;
    }

    private static String get(String url, int maxBytes) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) NXUniverseAI/1.0");
        conn.setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.7");
        conn.setInstanceFollowRedirects(true);
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) throw new Exception("HTTP " + code + " em " + host(url));
        InputStream in = conn.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int read;
        while ((read = in.read(buf)) > 0) {
            out.write(buf, 0, read);
            if (out.size() >= maxBytes) break;
        }
        in.close();
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
    /** Confere de verdade se uma fonte existe e responde (HEAD, com GET de reserva). */
    public static int checkUrl(String url) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("HEAD");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) NXUniverseAI/1.0");
            conn.setInstanceFollowRedirects(true);
            int code = conn.getResponseCode();
            conn.disconnect();
            if (code == 405 || code == 403) {
                HttpURLConnection get = (HttpURLConnection) new URL(url).openConnection();
                get.setConnectTimeout(10000);
                get.setReadTimeout(15000);
                get.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) NXUniverseAI/1.0");
                get.setRequestProperty("Range", "bytes=0-1023");
                code = get.getResponseCode();
                get.disconnect();
            }
            return code;
        } catch (Exception e) { return -1; }
    }
    public static String host(String url) {
        try { return new URL(url).getHost(); } catch (Exception e) { return url; }
    }

    /** Pesquisa pública: Bing (RSS) e, se falhar, Wikipédia em português. */
    public static List<Result> search(String query, int limit) throws Exception {
        List<Result> out = new ArrayList<>();
        try {
            String xml = get("https://www.bing.com/search?format=rss&setlang=pt-BR&q="
                    + URLEncoder.encode(query, "UTF-8"), 400_000);
            Matcher items = Pattern.compile("<item>(.*?)</item>", Pattern.DOTALL).matcher(xml);
            while (items.find() && out.size() < limit) {
                String item = items.group(1);
                String title = tag(item, "title"), link = tag(item, "link"), desc = tag(item, "description");
                if (link != null && link.startsWith("http"))
                    out.add(new Result(clean(title), link.trim(), clean(desc)));
            }
        } catch (Exception ignored) { }
        if (out.isEmpty()) {
            String json = get("https://pt.wikipedia.org/w/api.php?action=query&list=search&format=json&srlimit="
                    + limit + "&srsearch=" + URLEncoder.encode(query, "UTF-8"), 200_000);
            JSONArray arr = new JSONObject(json).getJSONObject("query").getJSONArray("search");
            for (int i = 0; i < arr.length() && out.size() < limit; i++) {
                JSONObject o = arr.getJSONObject(i);
                String title = o.optString("title");
                out.add(new Result(title,
                        "https://pt.wikipedia.org/wiki/" + URLEncoder.encode(title.replace(' ', '_'), "UTF-8"),
                        clean(o.optString("snippet"))));
            }
        }
        if (out.isEmpty()) throw new Exception("Nenhuma fonte pública respondeu à pesquisa agora.");
        return out;
    }
    /** Pesquisa na Wikipedia de um idioma (universo clone daquele idioma). */
    public static List<Result> wikiSearch(String lang, String query, int limit) throws Exception {
        List<Result> out = new ArrayList<>();
        String json = get("https://" + lang + ".wikipedia.org/w/api.php?action=query&list=search&format=json&srlimit="
                + limit + "&srsearch=" + URLEncoder.encode(query, "UTF-8"), 200_000);
        JSONArray arr = new JSONObject(json).getJSONObject("query").getJSONArray("search");
        for (int i = 0; i < arr.length() && out.size() < limit; i++) {
            JSONObject o = arr.getJSONObject(i);
            String title = o.optString("title");
            out.add(new Result(title,
                    "https://" + lang + ".wikipedia.org/wiki/" + URLEncoder.encode(title.replace(' ', '_'), "UTF-8"),
                    clean(o.optString("snippet"))));
        }
        return out;
    }
    private static String tag(String xml, String name) {
        Matcher m = Pattern.compile("<" + name + ">(.*?)</" + name + ">", Pattern.DOTALL).matcher(xml);
        if (!m.find()) return null;
        String v = m.group(1).replace("<![CDATA[", "").replace("]]>", "");
        return v;
    }

    /** Lê uma página pública e extrai o texto principal. */
    public static Page fetchPage(String url) throws Exception {
        String html = get(url, 900_000);
        Page p = new Page();
        p.url = url; p.bytes = html.getBytes(StandardCharsets.UTF_8).length;
        Matcher t = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE).matcher(html);
        p.title = t.find() ? clean(t.group(1)) : host(url);
        String body = html
                .replaceAll("(?is)<script.*?</script>", " ")
                .replaceAll("(?is)<style.*?</style>", " ")
                .replaceAll("(?is)<noscript.*?</noscript>", " ")
                .replaceAll("(?is)<header.*?</header>", " ")
                .replaceAll("(?is)<footer.*?</footer>", " ")
                .replaceAll("(?is)<nav.*?</nav>", " ");
        // Prioriza parágrafos, que costumam ser o conteúdo de verdade.
        StringBuilder paras = new StringBuilder();
        Matcher pm = Pattern.compile("<p[^>]*>(.*?)</p>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE).matcher(body);
        while (pm.find()) {
            String txt = clean(pm.group(1));
            if (txt.length() > 60) paras.append(txt).append("\n\n");
            if (paras.length() > 12000) break;
        }
        p.text = paras.length() > 300 ? paras.toString().trim() : clean(body);
        if (p.text.length() > 12000) p.text = p.text.substring(0, 12000);
        if (p.text.length() < 120)
            throw new Exception("A página " + host(url) + " não entregou texto público suficiente (pode exigir login ou bloquear leitura).");
        return p;
    }

    public static String clean(String html) {
        if (html == null) return "";
        String s = html.replaceAll("(?is)<[^>]+>", " ");
        s = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
             .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
             .replace("&nbsp;", " ");
        Matcher num = Pattern.compile("&#(\\d+);").matcher(s);
        StringBuffer sb = new StringBuffer();
        while (num.find()) {
            int code = Integer.parseInt(num.group(1));
            num.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf((char) code)));
        }
        num.appendTail(sb);
        return sb.toString().replaceAll("\\s+", " ").trim();
    }
}
