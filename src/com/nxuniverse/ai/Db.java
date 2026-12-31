package com.nxuniverse.ai;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.text.Normalizer;

/** Memória evolutiva permanente: esferas, conhecimentos, flashes, hipóteses, fontes, conversa. */
public class Db extends SQLiteOpenHelper {
    public Db(Context c) { super(c, "nx_universe.db", null, 3); }

    public static class Sphere {
        public long id; public String name, desc; public int color, count;
        public long updated;
    }
    public static class Knowledge {
        public long id, sphereId; public String title, body, source, sphereName;
        public double reliability; public long created, updated; public int score;
        public String classification, evidenceFor, evidenceAgainst; public long verifiedAt;
    }
    public static class Flash {
        public long id, a, b; public String concept, aName, bName; public double strength; public long created;
    }
    public static class Hypothesis {
        public long id, sphereId; public String title, body, status, sphereName, classification, justification; public long created;
    }
    public static class Provider {
        public long id; public String name, baseUrl, model, keyEnc; public boolean active;
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE spheres(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT UNIQUE,desc TEXT,color INTEGER,created INTEGER,updated INTEGER)");
        db.execSQL("CREATE TABLE knowledge(id INTEGER PRIMARY KEY AUTOINCREMENT,sphere_id INTEGER,title TEXT,body TEXT,source TEXT,reliability REAL,created INTEGER,updated INTEGER,classification TEXT,evidence_for TEXT,evidence_against TEXT,verified_at INTEGER)");
        db.execSQL("CREATE TABLE flashes(id INTEGER PRIMARY KEY AUTOINCREMENT,a INTEGER,b INTEGER,concept TEXT,strength REAL,created INTEGER,UNIQUE(a,b,concept))");
        db.execSQL("CREATE TABLE hypotheses(id INTEGER PRIMARY KEY AUTOINCREMENT,sphere_id INTEGER,title TEXT,body TEXT,status TEXT,created INTEGER,classification TEXT,justification TEXT)");
        db.execSQL("CREATE TABLE chat(id INTEGER PRIMARY KEY AUTOINCREMENT,role TEXT,body TEXT,created INTEGER,kind TEXT DEFAULT 'pesquisa')");
        db.execSQL("CREATE TABLE sources(id INTEGER PRIMARY KEY AUTOINCREMENT,url TEXT UNIQUE,title TEXT,created INTEGER)");
        db.execSQL("CREATE TABLE web_history(id INTEGER PRIMARY KEY AUTOINCREMENT,url TEXT,title TEXT,created INTEGER)");
        db.execSQL("CREATE TABLE providers(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT,base_url TEXT,model TEXT,key_enc TEXT,active INTEGER)");
        db.execSQL("CREATE TABLE settings(k TEXT PRIMARY KEY,v TEXT)");
        db.execSQL("CREATE TABLE diary(id INTEGER PRIMARY KEY AUTOINCREMENT,kind TEXT,title TEXT,body TEXT,created INTEGER)");
        seed(db);
    }
    @Override public void onUpgrade(SQLiteDatabase db, int o, int n) {
        if (o < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS diary(id INTEGER PRIMARY KEY AUTOINCREMENT,kind TEXT,title TEXT,body TEXT,created INTEGER)");
            try { db.execSQL("ALTER TABLE hypotheses ADD COLUMN classification TEXT"); } catch (Exception ignored) { }
            try { db.execSQL("ALTER TABLE hypotheses ADD COLUMN justification TEXT"); } catch (Exception ignored) { }
            try { db.execSQL("ALTER TABLE knowledge ADD COLUMN classification TEXT"); } catch (Exception ignored) { }
            try { db.execSQL("ALTER TABLE knowledge ADD COLUMN evidence_for TEXT"); } catch (Exception ignored) { }
            try { db.execSQL("ALTER TABLE knowledge ADD COLUMN evidence_against TEXT"); } catch (Exception ignored) { }
            try { db.execSQL("ALTER TABLE knowledge ADD COLUMN verified_at INTEGER"); } catch (Exception ignored) { }
        }
        if (o < 3) {
            try { db.execSQL("ALTER TABLE chat ADD COLUMN kind TEXT DEFAULT 'pesquisa'"); } catch (Exception ignored) { }
        }
    }

    private long sphere(SQLiteDatabase db, String name, String desc, int color) {
        ContentValues v = new ContentValues();
        v.put("name", name); v.put("desc", desc); v.put("color", color);
        long now = System.currentTimeMillis(); v.put("created", now); v.put("updated", now);
        return db.insert("spheres", null, v);
    }
    private void know(SQLiteDatabase db, long sid, String title, String body) {
        ContentValues v = new ContentValues();
        v.put("sphere_id", sid); v.put("title", title); v.put("body", body);
        v.put("source", "Núcleo inicial curado do NX Universe AI");
        v.put("reliability", 0.9);
        v.put("classification", "Provável");
        long now = System.currentTimeMillis(); v.put("created", now); v.put("updated", now);
        db.insert("knowledge", null, v);
    }
    private void flash(SQLiteDatabase db, long a, long b, String concept, double s) {
        ContentValues v = new ContentValues();
        v.put("a", Math.min(a, b)); v.put("b", Math.max(a, b)); v.put("concept", concept);
        v.put("strength", s); v.put("created", System.currentTimeMillis());
        db.insertWithOnConflict("flashes", null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void seed(SQLiteDatabase db) {
        long mat = sphere(db, "Matemática", "Números, álgebra, geometria, cálculo e lógica formal.", 0xFF4FC3F7);
        long fis = sphere(db, "Física", "Matéria, energia, movimento, campos e leis do universo.", 0xFF29B6F6);
        long prog = sphere(db, "Programação", "Algoritmos, linguagens, software e computação.", 0xFF26C6DA);
        long ast = sphere(db, "Astronomia", "Estrelas, planetas, galáxias e cosmologia.", 0xFF5C6BC0);
        long his = sphere(db, "História", "Civilizações, eventos e memória da humanidade.", 0xFFFFB74D);
        long idi = sphere(db, "Idiomas", "Línguas, gramática, vocabulário e comunicação.", 0xFF81C784);
        long fil = sphere(db, "Filosofia", "Ética, lógica, existência e conhecimento.", 0xFFBA68C8);
        long cie = sphere(db, "Ciências", "Biologia, química, Terra e método científico.", 0xFF4DB6AC);
        long cri = sphere(db, "Criatividade", "Arte, design, música, histórias e invenção.", 0xFFF06292);
        long ger = sphere(db, "Conhecimentos gerais", "Cultura, geografia, sociedade e vida prática.", 0xFF90A4AE);

        know(db, mat, "Teorema de Pitágoras", "Em um triângulo retângulo, o quadrado da hipotenusa é igual à soma dos quadrados dos catetos: a² = b² + c².");
        know(db, mat, "Números primos", "Número primo é um inteiro maior que 1 cujos únicos divisores são 1 e ele mesmo. Existem infinitos primos, como provou Euclides.");
        know(db, fis, "Gravidade", "Na relatividade geral de Einstein, a gravidade é a curvatura do espaço-tempo causada por massa e energia; objetos seguem essa curvatura.");
        know(db, fis, "Velocidade da luz", "A luz no vácuo viaja a aproximadamente 299.792 km/s, o limite de velocidade do universo segundo a relatividade especial.");
        know(db, prog, "Algoritmo", "Algoritmo é uma sequência finita de passos bem definidos para resolver um problema. A eficiência é medida pelo tempo e pela memória usados conforme a entrada cresce.");
        know(db, prog, "Recursão", "Recursão é quando uma função chama a si mesma com um problema menor, até atingir um caso base que encerra as chamadas.");
        know(db, ast, "Buraco negro", "Buraco negro é uma região onde a gravidade é tão intensa que nada escapa, nem a luz, depois de cruzar o horizonte de eventos.");
        know(db, ast, "Expansão do universo", "Observações mostram que o universo está se expandindo e que essa expansão está acelerando, efeito atribuído à energia escura.");
        know(db, his, "Imprensa de Gutenberg", "Por volta de 1440, Johannes Gutenberg desenvolveu a prensa de tipos móveis na Europa, barateando livros e espalhando conhecimento.");
        know(db, his, "Chegada à Lua", "Em 20 de julho de 1969, a missão Apollo 11 pousou na Lua; Neil Armstrong e Buzz Aldrin caminharam na superfície lunar.");
        know(db, idi, "Português brasileiro", "O português é língua oficial do Brasil e de outros oito países. No Brasil, desenvolveu vocabulário e pronúncia próprios, com influência indígena e africana.");
        know(db, idi, "Inglês global", "O inglês é a língua mais usada em ciência, tecnologia e comércio internacional, com mais de um bilhão de falantes somando nativos e não nativos.");
        know(db, fil, "Método socrático", "Sócrates ensinava fazendo perguntas que expunham contradições nas certezas do interlocutor, buscando definições mais verdadeiras.");
        know(db, fil, "Fato e hipótese", "Fato é o que foi observado e confirmado; hipótese é uma explicação proposta que ainda precisa ser testada. Confundir os dois gera conclusões falsas.");
        know(db, cie, "Método científico", "O método científico observa, formula hipótese, testa com experimentos controlados, analisa resultados e só então conclui — sempre aberto a revisão.");
        know(db, cie, "DNA", "O DNA guarda as instruções genéticas dos seres vivos em uma dupla hélice formada por quatro bases: adenina, timina, citosina e guanina.");
        know(db, cri, "Combinação criativa", "Grande parte da criatividade nasce de combinar ideias de áreas diferentes de um jeito novo, e não de criar do nada absoluto.");
        know(db, cri, "Restrição gera invenção", "Limites de tempo, material ou formato frequentemente forçam soluções mais originais do que a liberdade total.");
        know(db, ger, "Brasil", "O Brasil é o maior país da América do Sul, com capital Brasília, e o Rio Grande do Norte, cuja capital é Natal, fica na região Nordeste.");
        know(db, ger, "Internet", "A internet é uma rede mundial de redes que trocam dados por protocolos comuns como TCP/IP; a Web é um serviço sobre ela, criado por Tim Berners-Lee em 1989.");

        flash(db, mat, fis, "equações descrevem leis físicas", 0.95);
        flash(db, fis, ast, "gravidade e relatividade", 0.95);
        flash(db, ast, mat, "órbitas e geometria", 0.8);
        flash(db, prog, mat, "lógica e algoritmos", 0.9);
        flash(db, cie, fis, "energia e matéria", 0.85);
        flash(db, fil, cie, "método e verdade", 0.8);
        flash(db, his, idi, "línguas ao longo do tempo", 0.7);
        flash(db, cri, prog, "criar software e jogos", 0.75);
        flash(db, ger, his, "cultura e memória", 0.7);
        flash(db, ast, fil, "origem do universo", 0.75);
    }

    // ---------- esferas ----------
    public List<Sphere> spheres() {
        List<Sphere> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT s.id,s.name,s.desc,s.color,s.updated,(SELECT COUNT(*) FROM knowledge k WHERE k.sphere_id=s.id) FROM spheres s ORDER BY s.id", null);
        while (c.moveToNext()) {
            Sphere s = new Sphere();
            s.id = c.getLong(0); s.name = c.getString(1); s.desc = c.getString(2);
            s.color = c.getInt(3); s.updated = c.getLong(4); s.count = c.getInt(5);
            out.add(s);
        }
        c.close(); return out;
    }
    static final int[] PALETTE = {0xFF64B5F6,0xFFBA68C8,0xFF4DB6AC,0xFFFFB74D,0xFFE57373,
        0xFF81C784,0xFF9575CD,0xFF4FC3F7,0xFFF06292,0xFFAED581,0xFFFFD54F,0xFF7986CB,
        0xFF4DD0E1,0xFFFF8A65,0xFFDCE775,0xFF90A4AE,0xFFCE93D8,0xFF80CBC4,0xFFFFCC80,0xFFEF9A9A};
    public long addSphere(String name, String desc) {
        // esfera nova nasce igual as velhas: cor propria, conhecimento inicial
        // e flashes ligando ela as outras esferas do universo.
        List<Sphere> existing = spheres();
        int color = PALETTE[existing.size() % PALETTE.length];
        long id = sphere(getWritableDatabase(), name, desc, color);
        if (id > 0) {
            know(getWritableDatabase(), id, "O que é " + name,
                    (desc == null || desc.isEmpty()
                        ? "A esfera de " + name + " guarda o conhecimento do universo sobre " + name + "."
                        : desc)
                    + " Como todas as esferas, ela estuda sozinha, cresce com o que aprende e pode dar à luz novas esferas.");
            int linked = 0;
            for (Sphere other : existing) {
                if (linked >= 3) break;
                flash(getWritableDatabase(), id, other.id, name + " se conecta com " + other.name, 0.6);
                linked++;
            }
        }
        return id;
    }
    public void setSphereColor(long id, int color) {
        ContentValues v = new ContentValues(); v.put("color", color);
        getWritableDatabase().update("spheres", v, "id=?", new String[]{String.valueOf(id)});
    }
    public void renameSphere(long id, String name) {
        ContentValues v = new ContentValues(); v.put("name", name);
        getWritableDatabase().update("spheres", v, "id=?", new String[]{String.valueOf(id)});
    }
    public Sphere sphereByName(String name) {
        for (Sphere s : spheres()) if (s.name.equalsIgnoreCase(name.trim())) return s;
        return null;
    }

    // ---------- conhecimentos ----------
    public List<Knowledge> knowledgeOf(long sphereId) {
        List<Knowledge> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT k.id,k.sphere_id,k.title,k.body,k.source,k.reliability,k.created,k.updated,s.name,k.classification,k.evidence_for,k.evidence_against,k.verified_at FROM knowledge k JOIN spheres s ON s.id=k.sphere_id WHERE k.sphere_id=? ORDER BY k.updated DESC",
            new String[]{String.valueOf(sphereId)});
        while (c.moveToNext()) out.add(readK(c));
        c.close(); return out;
    }
    private Knowledge readK(Cursor c) {
        Knowledge k = new Knowledge();
        k.id = c.getLong(0); k.sphereId = c.getLong(1); k.title = c.getString(2);
        k.body = c.getString(3); k.source = c.getString(4); k.reliability = c.getDouble(5);
        k.created = c.getLong(6); k.updated = c.getLong(7); k.sphereName = c.getString(8);
        k.classification = c.getString(9); k.evidenceFor = c.getString(10);
        k.evidenceAgainst = c.getString(11); k.verifiedAt = c.getLong(12);
        return k;
    }
    /** Insere sem duplicar (mesmo título+fonte). Retorna id ou -1 se já existia. */
    public long addKnowledge(long sphereId, String title, String body, String source, double reliability) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT id FROM knowledge WHERE lower(title)=lower(?) AND source=?",
                new String[]{title.trim(), source});
        boolean exists = c.moveToFirst(); c.close();
        if (exists) return -1;
        // Curadoria: quase-duplicado na mesma esfera não entra de novo.
        // Jaccard sobre radicais; cópia para outra esfera continua permitida,
        // porque conhecimento viajando pelas cordas é regra do universo.
        java.util.Set<String> incoming = new java.util.HashSet<>(matchWords(title + " " + body));
        if (incoming.size() >= 8) {
            Cursor dup = db.rawQuery("SELECT title,body FROM knowledge WHERE sphere_id=?",
                    new String[]{String.valueOf(sphereId)});
            while (dup.moveToNext()) {
                java.util.Set<String> old = new java.util.HashSet<>(
                        matchWords(dup.getString(0) + " " + dup.getString(1)));
                if (old.size() < 8) continue;
                java.util.Set<String> inter = new java.util.HashSet<>(incoming);
                inter.retainAll(old);
                java.util.Set<String> union = new java.util.HashSet<>(incoming);
                union.addAll(old);
                double jaccard = union.isEmpty() ? 0 : (double) inter.size() / union.size();
                if (jaccard >= 0.88) { dup.close(); return -1; }
            }
            dup.close();
        }
        reliability = sourceAdjustedReliability(source, reliability);
        ContentValues v = new ContentValues();
        v.put("sphere_id", sphereId); v.put("title", title.trim()); v.put("body", body.trim());
        v.put("source", source); v.put("reliability", reliability);
        long now = System.currentTimeMillis(); v.put("created", now); v.put("updated", now);
        long id = db.insert("knowledge", null, v);
        ContentValues sv = new ContentValues(); sv.put("updated", now);
        db.update("spheres", sv, "id=?", new String[]{String.valueOf(sphereId)});
        if (source != null && source.startsWith("http")) addSource(source, title.trim());
        return id;
    }
    /**
     * Leitura lateral simplificada: a origem pesa na confiabilidade interna.
     * Não vira porcentagem mostrada nem fato sozinho; só ordena a memória.
     */
    static double sourceAdjustedReliability(String source, double base) {
        if (source == null) return base;
        String s = source.toLowerCase();
        double adj = base;
        if (s.contains(".gov") || s.contains(".edu") || s.contains("wikipedia.org")
                || s.contains("nature.com") || s.contains("science.org")
                || s.contains("arxiv.org") || s.contains("who.int")
                || s.contains("nasa.gov") || s.contains("ibge.gov")) adj += 0.08;
        else if (s.contains("facebook.com") || s.contains("instagram.com")
                || s.contains("tiktok.com") || s.contains("x.com")
                || s.contains("twitter.com")) adj -= 0.18;
        else if (s.startsWith("http")) adj -= 0.02;
        if (s.contains("criador")) adj = Math.max(adj, 0.95);
        if (s.contains("reflexão automática") || s.contains("reflexao automatica"))
            adj = Math.min(adj, 0.55);
        return Math.max(0.05, Math.min(0.98, adj));
    }
    public long addKnowledge(long sphereId, String title, String body, String source, double reliability, String classification) {
        long id = addKnowledge(sphereId, title, body, source, reliability);
        if (id > 0) {
            ContentValues v = new ContentValues();
            v.put("classification", classification);
            getWritableDatabase().update("knowledge", v, "id=?", new String[]{String.valueOf(id)});
        }
        return id;
    }
    /** Registra verificação: classificação qualitativa, evidências e data real da consulta. */
    public void recordVerification(long knowledgeId, String classification, String evidenceFor, String evidenceAgainst) {
        ContentValues v = new ContentValues();
        v.put("classification", classification);
        v.put("evidence_for", evidenceFor);
        v.put("evidence_against", evidenceAgainst);
        v.put("verified_at", System.currentTimeMillis());
        v.put("updated", System.currentTimeMillis());
        getWritableDatabase().update("knowledge", v, "id=?", new String[]{String.valueOf(knowledgeId)});
    }
    public void deleteKnowledge(long id) {
        getWritableDatabase().delete("knowledge", "id=?", new String[]{String.valueOf(id)});
    }
    public int knowledgeTotal() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM knowledge", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0; c.close(); return n;
    }
    /** Normaliza para comparar: minúsculas e sem acentos (grafia de celular casa com a correta). */
    public static String normalize(String text) {
        if (text == null) return "";
        String n = Normalizer.normalize(text.toLowerCase(), Normalizer.Form.NFD);
        return n.replaceAll("\\p{Mn}+", "").replaceAll("[^a-z0-9 ]", " ");
    }
    /** Radical leve próprio inspirado no RSLP: aproxima flexões sem mutilar a palavra. */
    public static String stem(String w) {
        if (w == null || w.length() <= 4) return w == null ? "" : w;
        String[] suffixes = {"amentos","amento","idades","idade","acoes","acao","mente",
            "adores","adora","ador","ando","endo","indo","aram","eram","iram","aria","eria",
            "asse","esse","isse","ados","adas","ado","ada","idos","idas","ido","ida",
            "oes","ao","ou","eu","iu","es","os","as","o","a","e","s"};
        for (String suf : suffixes) {
            int minStem = (suf.equals("es") || suf.equals("os") || suf.equals("as")) ? 3 : 4;
            if (w.endsWith(suf) && w.length() - suf.length() >= minStem)
                return w.substring(0, w.length() - suf.length());
        }
        return w;
    }
    /** Palavras de comparação: normalizadas, sem stopwords e com radical leve. */
    public static List<String> matchWords(String text) {
        List<String> out = new ArrayList<>();
        String stop = " o a os as um uma uns umas de do da dos das em no na nos nas por pelo pela para com sem que e ou se ao aos e sao foi ser ter como mais mas ja nao sim seu sua seus suas meu minha isso esse essa este esta aquele aquela quando onde quem qual quais quanto quanta sobre entre ate apos antes tambem muito pouco pode podem deve devem fazer faz feito dia vez coisa coisas voce vc pra pro ta ne ai entao ";
        for (String w : normalize(text).split("\\s+")) {
            if (w.length() >= 3 && !stop.contains(" " + w + " ")) {
                String st = stem(w);
                if (!out.contains(st)) out.add(st);
            }
        }
        return out;
    }
    /**
     * Busca híbrida lexical (BM25 simplificado) na memória evolutiva.
     * Título pesa mais; termo raro pesa mais; texto longo não ganha só por ser longo.
     * A fusão com semelhança/recência/importância acontece em MainActivity (RRF).
     */
    public List<Knowledge> searchKnowledge(String query, int limit) {
        List<String> words = matchWords(query);
        List<Knowledge> docs = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT k.id,k.sphere_id,k.title,k.body,k.source,k.reliability,k.created,k.updated,s.name,k.classification,k.evidence_for,k.evidence_against,k.verified_at FROM knowledge k JOIN spheres s ON s.id=k.sphere_id", null);
        while (c.moveToNext()) docs.add(readK(c));
        c.close();
        if (words.isEmpty() || docs.isEmpty()) return new ArrayList<>();
        Map<String,Integer> df = new HashMap<>();
        List<List<String>> docTokens = new ArrayList<>();
        double totalLen = 0;
        for (Knowledge k : docs) {
            List<String> toks = new ArrayList<>();
            List<String> titleToks = matchWords(k.title);
            toks.addAll(titleToks); toks.addAll(titleToks); toks.addAll(titleToks);
            toks.addAll(matchWords(k.body));
            toks.addAll(matchWords(k.sphereName));
            docTokens.add(toks); totalLen += Math.max(1, toks.size());
            for (String w : words) if (toks.contains(w)) df.put(w, df.containsKey(w) ? df.get(w)+1 : 1);
        }
        double avgLen = totalLen / docs.size();
        List<Knowledge> all = new ArrayList<>();
        for (int i = 0; i < docs.size(); i++) {
            Knowledge k = docs.get(i);
            List<String> toks = docTokens.get(i);
            double score = 0;
            for (String w : words) {
                int tf = 0;
                for (String t : toks) if (t.equals(w)) tf++;
                if (tf == 0) continue;
                int d = df.containsKey(w) ? df.get(w) : 0;
                double idf = Math.log(1.0 + (docs.size() - d + 0.5) / (d + 0.5));
                double denom = tf + 1.5 * (0.25 + 0.75 * Math.max(1,toks.size()) / Math.max(1,avgLen));
                score += idf * (tf * 2.5) / denom;
            }
            k.score = (int) Math.round(score * 100);
            if (score > 0) all.add(k);
        }
        java.util.Collections.sort(all, (x, y) -> y.score - x.score);
        return all.size() > limit ? new ArrayList<>(all.subList(0, limit)) : all;
    }
    public static List<String> keywords(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        String stop = " o a os as um uma uns umas de do da dos das em no na nos nas por pelo pela para com sem que e ou se ao aos é são foi ser ter como mais mas já não sim seu sua seus suas meu minha isso esse essa este esta aquele aquela quando onde quem qual quais quanto quanta sobre entre até após antes também muito pouco pode podem deve devem fazer faz feito dia vez coisa coisas ";
        for (String w : text.toLowerCase().replaceAll("[^a-zà-ÿ0-9 ]", " ").split("\\s+")) {
            if (w.length() >= 4 && !stop.contains(" " + w + " ") && !out.contains(w)) out.add(w);
        }
        return out;
    }

    // ---------- flashes e hipóteses ----------
    public List<Flash> flashes() {
        List<Flash> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT f.id,f.a,f.b,f.concept,f.strength,f.created,sa.name,sb.name FROM flashes f JOIN spheres sa ON sa.id=f.a JOIN spheres sb ON sb.id=f.b ORDER BY f.strength DESC", null);
        while (c.moveToNext()) {
            Flash f = new Flash();
            f.id = c.getLong(0); f.a = c.getLong(1); f.b = c.getLong(2); f.concept = c.getString(3);
            f.strength = c.getDouble(4); f.created = c.getLong(5); f.aName = c.getString(6); f.bName = c.getString(7);
            out.add(f);
        }
        c.close(); return out;
    }
    public boolean addFlash(long a, long b, String concept, double strength) {
        if (a == b) return false;
        ContentValues v = new ContentValues();
        v.put("a", Math.min(a, b)); v.put("b", Math.max(a, b)); v.put("concept", concept);
        v.put("strength", strength); v.put("created", System.currentTimeMillis());
        return getWritableDatabase().insertWithOnConflict("flashes", null, v, SQLiteDatabase.CONFLICT_IGNORE) > 0;
    }
    public long addHypothesis(long sphereId, String title, String body) {
        ContentValues v = new ContentValues();
        v.put("sphere_id", sphereId); v.put("title", title); v.put("body", body);
        v.put("status", "experimental"); v.put("created", System.currentTimeMillis());
        return getWritableDatabase().insert("hypotheses", null, v);
    }
    public List<Hypothesis> hypotheses() {
        List<Hypothesis> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT h.id,h.sphere_id,h.title,h.body,h.status,h.created,s.name,h.classification,h.justification FROM hypotheses h LEFT JOIN spheres s ON s.id=h.sphere_id ORDER BY h.created DESC", null);
        while (c.moveToNext()) {
            Hypothesis h = new Hypothesis();
            h.id = c.getLong(0); h.sphereId = c.getLong(1); h.title = c.getString(2);
            h.body = c.getString(3); h.status = c.getString(4); h.created = c.getLong(5); h.sphereName = c.getString(6);
            h.classification = c.getString(7); h.justification = c.getString(8);
            out.add(h);
        }
        c.close(); return out;
    }
    public void setHypothesisStatus(long id, String status) {
        ContentValues v = new ContentValues(); v.put("status", status);
        getWritableDatabase().update("hypotheses", v, "id=?", new String[]{String.valueOf(id)});
    }
    public void deleteHypothesis(long id) {
        getWritableDatabase().delete("hypotheses", "id=?", new String[]{String.valueOf(id)});
    }

    // ---------- conversa, fontes, histórico ----------
    public void addChat(String kind, String role, String body) {
        ContentValues v = new ContentValues();
        v.put("kind", kind);
        v.put("role", role); v.put("body", body); v.put("created", System.currentTimeMillis());
        getWritableDatabase().insert("chat", null, v);
    }
    public List<String[]> recentChat(String kind, int limit) {
        List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT role,body FROM chat WHERE kind=? ORDER BY id DESC LIMIT ?",
                new String[]{kind, String.valueOf(limit)});
        while (c.moveToNext()) out.add(0, new String[]{c.getString(0), c.getString(1)});
        c.close(); return out;
    }
    public void clearChat(String kind) {
        getWritableDatabase().delete("chat", "kind=?", new String[]{kind});
    }
    public void addSource(String url, String title) {
        ContentValues v = new ContentValues();
        v.put("url", url); v.put("title", title); v.put("created", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("sources", null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }
    public List<String[]> sources(int limit) {
        List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT url,title FROM sources ORDER BY created DESC LIMIT ?",
                new String[]{String.valueOf(limit)});
        while (c.moveToNext()) out.add(new String[]{c.getString(0), c.getString(1)});
        c.close(); return out;
    }
    public void addHistory(String url, String title) {
        ContentValues v = new ContentValues();
        v.put("url", url); v.put("title", title); v.put("created", System.currentTimeMillis());
        getWritableDatabase().insert("web_history", null, v);
    }
    public List<String[]> history(int limit) {
        List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT url,title FROM web_history ORDER BY created DESC LIMIT ?",
                new String[]{String.valueOf(limit)});
        while (c.moveToNext()) out.add(new String[]{c.getString(0), c.getString(1)});
        c.close(); return out;
    }

    public void classifyHypothesis(long id, String classification, String justification, String status) {
        ContentValues v = new ContentValues();
        v.put("classification", classification); v.put("justification", justification); v.put("status", status);
        getWritableDatabase().update("hypotheses", v, "id=?", new String[]{String.valueOf(id)});
    }
    // ---------- diário de evolução ----------
    public void addDiary(String kind, String title, String body) {
        ContentValues v = new ContentValues();
        v.put("kind", kind); v.put("title", title); v.put("body", body);
        v.put("created", System.currentTimeMillis());
        getWritableDatabase().insert("diary", null, v);
    }
    public List<String[]> diary(int limit) {
        List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT kind,title,body,created FROM diary ORDER BY created DESC LIMIT ?",
            new String[]{String.valueOf(limit)});
        while (c.moveToNext()) out.add(new String[]{c.getString(0), c.getString(1), c.getString(2), String.valueOf(c.getLong(3))});
        c.close(); return out;
    }

    // ---------- provedores e ajustes ----------
    public List<Provider> providers() {
        List<Provider> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id,name,base_url,model,key_enc,active FROM providers ORDER BY id", null);
        while (c.moveToNext()) {
            Provider p = new Provider();
            p.id = c.getLong(0); p.name = c.getString(1); p.baseUrl = c.getString(2);
            p.model = c.getString(3); p.keyEnc = c.getString(4); p.active = c.getInt(5) == 1;
            out.add(p);
        }
        c.close(); return out;
    }
    public Provider activeProvider() {
        for (Provider p : providers()) if (p.active) return p;
        List<Provider> all = providers();
        return all.isEmpty() ? null : all.get(0);
    }
    public long saveProvider(long id, String name, String baseUrl, String model, String keyEnc, boolean active) {
        SQLiteDatabase db = getWritableDatabase();
        if (active) { ContentValues off = new ContentValues(); off.put("active", 0); db.update("providers", off, null, null); }
        ContentValues v = new ContentValues();
        v.put("name", name); v.put("base_url", baseUrl); v.put("model", model);
        v.put("key_enc", keyEnc); v.put("active", active ? 1 : 0);
        if (id > 0) { db.update("providers", v, "id=?", new String[]{String.valueOf(id)}); return id; }
        return db.insert("providers", null, v);
    }
    public void deleteProvider(long id) {
        getWritableDatabase().delete("providers", "id=?", new String[]{String.valueOf(id)});
    }
    public String setting(String k, String def) {
        Cursor c = getReadableDatabase().rawQuery("SELECT v FROM settings WHERE k=?", new String[]{k});
        String v = c.moveToFirst() ? c.getString(0) : def; c.close(); return v;
    }
    public void setSetting(String k, String v) {
        ContentValues cv = new ContentValues(); cv.put("k", k); cv.put("v", v);
        getWritableDatabase().insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
