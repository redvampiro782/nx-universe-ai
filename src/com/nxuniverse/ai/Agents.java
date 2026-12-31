package com.nxuniverse.ai;

import java.util.ArrayList;
import java.util.List;

/**
 * Sistema de estudo e validação contínua com o modelo PRÓPRIO NX-2.
 * Cinco agentes independentes, nenhum usando modelo de terceiros:
 * Criador → Investigador → Crítico → Truth Validator → Supervisor.
 * Cada passo é registrado no Diário de evolução.
 */
public class Agents {
    public interface Listener {
        void agentStatus(String agent, String status);
        void log(String text);
        boolean shouldStop();
        void onApiCall();
        void onPageRead(int bytes);
    }

    public static final String[] CLASSIFICATIONS = {
        "Conhecimento comprovado", "Hipótese plausível", "Hipótese não comprovada",
        "Informação contraditória", "Hipótese refutada", "Necessita de mais investigação"
    };

    private final Db db;
    private final Listener listener;
    private final NxModel model;
    public int pagesRead = 0;
    public long bytesRead = 0;

    public Agents(Db db, Db.Provider provider, Listener listener) {
        this.db = db; this.listener = listener;
        this.model = MainActivity.trainModel(db);
    }

    public static class CycleResult {
        public String title, classification, sphereName;
        public boolean incorporated;
    }

    static String supportLabel(double score) {
        if (score >= 0.55) return "alto";
        if (score >= 0.35) return "médio";
        if (score >= 0.15) return "baixo";
        return "muito baixo";
    }

    public CycleResult runCycle(String topic, long existingHypothesisId, String existingHypothesis) throws Exception {
        CycleResult result = new CycleResult();
        listener.onApiCall(); // conta como 1 ciclo do NX-2 (sem custo externo)

        // ---------- 1. Criador de Ideias (NX-2) ----------
        listener.agentStatus("Criador", "conectando esferas e formulando hipótese com o NX-1…");
        String hypothesisTitle, hypothesisBody;
        Db.Sphere sphere;
        if (existingHypothesis != null && !existingHypothesis.isEmpty()) {
            hypothesisTitle = MainActivity.trimText(topic, 90);
            hypothesisBody = existingHypothesis;
            List<Db.Knowledge> rel = db.searchKnowledge(topic, 1);
            sphere = rel.isEmpty() ? db.spheres().get(db.spheres().size() - 1)
                    : db.sphereByName(rel.get(0).sphereName);
            listener.log("💡 Criador: hipótese recebida para investigação — " + hypothesisTitle);
        } else {
            List<Db.Knowledge> memory = db.searchKnowledge(topic, 6);
            List<String> concepts = new ArrayList<>();
            for (Db.Knowledge k : memory) concepts.addAll(Db.keywords(k.title));
            concepts.addAll(Db.keywords(topic));
            String generated = model.generate(concepts, 26);
            StringBuilder body = new StringBuilder();
            body.append("Hipótese do NX-2 sobre ").append(topic).append(": ");
            if (!generated.isEmpty()) body.append(generated).append(" ");
            if (memory.size() >= 2) {
                body.append("A conexão proposta liga \"").append(memory.get(0).title)
                    .append("\" (").append(memory.get(0).sphereName).append(") com \"")
                    .append(memory.get(1).title).append("\" (").append(memory.get(1).sphereName)
                    .append("): o que uma esfera sabe pode explicar ou completar a outra. ");
            }
            body.append("Raciocínio direto: partindo do que a memória já guarda sobre o assunto, espera-se um padrão consistente nas fontes. ");
            body.append("Raciocínio inverso: se o padrão for real, as causas prováveis aparecem nas fontes como conceitos repetidos. ");
            body.append("Isso é hipótese, não fato: só vira conhecimento se as evidências sustentarem.");
            hypothesisBody = body.toString();
            hypothesisTitle = "Hipótese NX-2: " + MainActivity.trimText(topic, 70);
            // esfera do assunto: se o topico cita uma esfera, o conhecimento
            // cai NELA (esfera nova precisa crescer); senao, a mais vazia.
            sphere = null;
            for (Db.Sphere sp : db.spheres())
                if (topic.toLowerCase().contains(sp.name.toLowerCase())) { sphere = sp; break; }
            if (sphere == null && !memory.isEmpty())
                sphere = db.sphereByName(memory.get(0).sphereName);
            if (sphere == null) {
                sphere = db.spheres().get(0);
                for (Db.Sphere sp : db.spheres()) if (sp.count < sphere.count) sphere = sp;
            }
            listener.log("💡 Criador (NX-2) formulou: " + hypothesisTitle);
        }
        if (listener.shouldStop()) throw new Exception("Estudo interrompido por você.");
        long hypId = existingHypothesisId > 0 ? existingHypothesisId
                : db.addHypothesis(sphere.id, hypothesisTitle, hypothesisBody);
        db.addDiary("ideia", hypothesisTitle, "Hipótese criada pelo Agente Criador (modelo NX-2) sobre \"" + topic + "\":\n" + hypothesisBody);
        listener.agentStatus("Criador", "hipótese encaminhada ao Investigador ✔");

        String mathCheck = MathTool.verifyInText(hypothesisBody);
        if (mathCheck != null) {
            listener.log("🧮 " + mathCheck);
            db.addDiary("verificacao", hypothesisTitle, mathCheck);
        }

        // ---------- 2. Investigador ----------
        listener.agentStatus("Investigador", "pesquisando evidências na internet…");
        List<String> sourceUrls = new ArrayList<>();
        List<String> sourceTexts = new ArrayList<>();
        List<Double> support = new ArrayList<>();
        try {
            List<Net.Result> results = Net.search(topic, 5);
            for (Net.Result r : results) {
                if (listener.shouldStop()) throw new Exception("Estudo interrompido por você.");
                db.addSource(r.url, r.title);
                sourceUrls.add(r.url);
                listener.log("🔎 Investigador consultando: " + r.title + " (" + Net.host(r.url) + ")");
                String text;
                try {
                    Net.Page page = Net.fetchPage(r.url);
                    pagesRead++; bytesRead += page.bytes;
                    listener.onPageRead(page.bytes);
                    text = page.text;
                } catch (Exception e) {
                    text = r.title + ". " + r.snippet;
                    listener.log("⚠ Só o resumo da busca de " + Net.host(r.url) + ": " + e.getMessage());
                }
                sourceTexts.add(text);
                support.add(model.supportScore(topic + " " + hypothesisTitle, text));
            }
        } catch (Exception e) {
            if (listener.shouldStop()) throw e;
            listener.log("⚠ Investigador não conseguiu pesquisar: " + e.getMessage());
        }
        double avgSupport = 0; int strongFor = 0, strongAgainst = 0;
        StringBuilder investigation = new StringBuilder();
        for (int i = 0; i < sourceUrls.size(); i++) {
            double sc = support.get(i);
            avgSupport += sc;
            String excerpt = model.extractiveSummary(sourceTexts.get(i), topic, 2);
            investigation.append("[").append(i + 1).append("] ").append(sourceUrls.get(i))
                    .append(" — apoio ").append(supportLabel(sc)).append(": ")
                    .append(MainActivity.trimText(excerpt, 300)).append("\n");
            if (sc >= 0.45) strongFor++;
            String low = sourceTexts.get(i).toLowerCase();
            if (low.contains("não há evidência") || low.contains("é falso") || low.contains("desment")) strongAgainst++;
        }
        if (!support.isEmpty()) avgSupport /= support.size();
        db.addDiary("investigacao", hypothesisTitle,
                "Evidências por fonte (apoio medido pelo NX-1):\n" + investigation
                + "\nApoio médio: " + supportLabel(avgSupport) + " · fontes fortes a favor: " + strongFor
                + " · sinais contrários: " + strongAgainst);
        listener.log("🔎 Investigador: " + sourceUrls.size() + " fontes, apoio médio "
                + supportLabel(avgSupport) + ".");
        listener.agentStatus("Investigador", "evidências entregues ao Crítico ✔");
        if (listener.shouldStop()) throw new Exception("Estudo interrompido por você.");

        // ---------- 3. Crítico ----------
        listener.agentStatus("Crítico", "tentando refutar a hipótese…");
        List<String> flaws = new ArrayList<>();
        if (sourceUrls.size() < 2) flaws.add("poucas fontes independentes (" + sourceUrls.size() + ")");
        if (avgSupport < 0.3) flaws.add("as fontes falam pouco do assunto (apoio médio baixo)");
        String lowHyp = hypothesisBody.toLowerCase();
        if (lowHyp.contains("sempre") || lowHyp.contains("nunca") || lowHyp.contains("todos"))
            flaws.add("generalização forte (sempre/nunca/todos) sem prova proporcional");
        if (strongAgainst > 0) flaws.add("há sinais contrários nas fontes (" + strongAgainst + ")");
        if (mathCheck == null && lowHyp.matches(".*\\d.*"))
            flaws.add("há números na hipótese sem verificação matemática");
        String critique = flaws.isEmpty()
                ? "O Crítico não encontrou falha decisiva: há fontes suficientes, apoio consistente e nenhum sinal contrário forte. Explicação alternativa considerada: coincidência de vocabulário entre as fontes."
                : "Falhas encontradas pelo Crítico: " + String.join("; ", flaws)
                  + ". Explicação alternativa: as fontes podem só compartilhar vocabulário do assunto, sem sustentar a hipótese.";
        db.addDiary("critica", hypothesisTitle, critique);
        listener.log("🛡 Crítico: " + (flaws.isEmpty() ? "nenhuma falha decisiva." : flaws.size() + " falha(s) apontada(s)."));
        listener.agentStatus("Crítico", "crítica entregue ao Truth Validator ✔");
        if (listener.shouldStop()) throw new Exception("Estudo interrompido por você.");

        // ---------- 4. Truth Validator ----------
        listener.agentStatus("Truth Validator", "conferindo se as fontes existem e sustentam…");
        StringBuilder sourceCheck = new StringBuilder();
        int sourcesOk = 0;
        java.util.Set<String> hosts = new java.util.HashSet<>();
        for (String url : sourceUrls) {
            int code = Net.checkUrl(url);
            boolean ok = code >= 200 && code < 400;
            if (ok) { sourcesOk++; hosts.add(Net.host(url)); }
            sourceCheck.append("- ").append(url).append(" → ")
                    .append(code < 0 ? "NÃO RESPONDEU" : "HTTP " + code)
                    .append(ok ? " (existe)" : " (NÃO confirmada)").append("\n");
            listener.log((ok ? "✔" : "✖") + " Truth Validator conferiu " + Net.host(url)
                    + ": " + (code < 0 ? "não respondeu" : "HTTP " + code));
        }
        boolean independent = hosts.size() >= 2;
        String reliability;
        if (sourcesOk >= 2 && independent && avgSupport >= 0.5 && strongAgainst == 0) reliability = "Verificada";
        else if (avgSupport >= 0.35 && sourcesOk >= 1) reliability = "Provável";
        else if (strongAgainst > strongFor && strongAgainst > 0) reliability = "Contraditória";
        else if (sourcesOk == 0) reliability = "Desconhecida";
        else reliability = "Hipótese";
        String validation = "Fontes que existem: " + sourcesOk + "/" + sourceUrls.size()
                + " · domínios independentes: " + hosts.size()
                + " · apoio médio das fontes: " + supportLabel(avgSupport)
                + "\nConfiabilidade (Truth Validator): " + reliability
                + "\n" + sourceCheck;
        db.addDiary("verificacao", hypothesisTitle, validation);
        listener.log("⚖ Truth Validator: confiabilidade " + reliability + " · fontes reais "
                + sourcesOk + "/" + sourceUrls.size() + ".");
        listener.agentStatus("Truth Validator", "verificação entregue ao Supervisor ✔");
        if (listener.shouldStop()) throw new Exception("Estudo interrompido por você.");

        // ---------- Debate interno + autoconsistência ----------
        // Vários caminhos internos são gerados e confrontados com a evidência.
        // Concordância NÃO vira prova: só escolhe a formulação mais consistente
        // para o Supervisor julgar pelas fontes.
        listener.agentStatus("Crítico", "debatendo com o Criador antes do Supervisor…");
        String bestThought = "";
        double bestThoughtScore = -1;
        int consistentPaths = 0;
        String evidenceJoin = String.join("\n", sourceTexts);
        for (int i = 0; i < 5; i++) {
            String candidate = model.generate(Db.keywords(topic + " " + hypothesisTitle), 22);
            if (candidate.isEmpty()) continue;
            double score = model.supportScore(candidate, evidenceJoin)
                    + model.similarity(topic, candidate) * 0.5;
            if (score > 0.35) consistentPaths++;
            if (score > bestThoughtScore) { bestThoughtScore = score; bestThought = candidate; }
        }
        String debate = "Debate interno: o Criador defendeu a hipótese; o Crítico respondeu com "
                + (flaws.isEmpty() ? "nenhuma falha decisiva" : String.join("; ", flaws))
                + ". Caminhos internos consistentes com a evidência: " + consistentPaths + " de 5."
                + (bestThought.isEmpty() ? "" : "\nFormulação mais consistente (continua hipótese): " + bestThought)
                + "\nConcordância entre agentes não é prova; o Supervisor decide pelas fontes.";
        db.addDiary("debate", hypothesisTitle, debate);
        listener.log("🗣 Debate interno concluído: " + consistentPaths
                + "/5 caminhos consistentes com a evidência (isso não é prova).");

        // ---------- 5. Supervisor ----------
        listener.agentStatus("Supervisor", "classificando pelas evidências…");
        String classification, justification;
        if ("Verificada".equals(reliability) && flaws.isEmpty()) {
            classification = "Conhecimento comprovado";
            justification = "Fontes independentes existentes sustentam o assunto com apoio médio "
                    + supportLabel(avgSupport) + ", sem sinal contrário e sem falha decisiva do Crítico.";
        } else if (strongAgainst > 0 && strongAgainst >= strongFor) {
            classification = "Informação contraditória";
            justification = "As fontes apresentam sinais contrários (" + strongAgainst
                    + ") que equilibram ou superam o apoio. As fontes consultadas apresentam informações diferentes.";
        } else if (avgSupport >= 0.35 && sourcesOk >= 1) {
            classification = "Hipótese plausível";
            justification = "Há evidência parcial (apoio médio " + supportLabel(avgSupport)
                    + "), mas ainda não é prova. Essa informação ainda não foi confirmada por completo.";
        } else if (sourcesOk == 0) {
            classification = "Necessita de mais investigação";
            justification = "Não encontrei evidências suficientes: nenhuma fonte pôde ser confirmada agora.";
        } else {
            classification = "Hipótese não comprovada";
            justification = "As fontes existem, mas sustentam pouco a hipótese (apoio médio "
                    + supportLabel(avgSupport) + "). Minha conclusão é uma hipótese.";
        }

        String status;
        boolean incorporated = false;
        // Explosão de conhecimento automática: comprovado e plausível
        // incorporam sozinhos na memória, sem esperar aprovação manual.
        boolean seedEmptySphere = sphere.count == 0 && sourcesOk >= 1 && !sourceTexts.isEmpty();
        if ("Conhecimento comprovado".equals(classification)
                || "Hipótese plausível".equals(classification) || seedEmptySphere) {
            boolean proven = "Conhecimento comprovado".equals(classification);
            String summary = sourceTexts.isEmpty() ? hypothesisBody
                    : model.extractiveSummary(String.join("\n", sourceTexts), topic, 4);
            String body = summary + "\n\nValidado pelos agentes com o modelo NX-2. " + justification
                    + "\nFontes: " + String.join(" · ", sourceUrls);
            long kid = db.addKnowledge(sphere.id, "Conhecimento: " + MainActivity.trimText(topic, 70),
                    body, sourceUrls.isEmpty() ? "Validação NX-2" : sourceUrls.get(0),
                    proven ? 0.85 : 0.65, proven ? "Verificada" : "Provável");
            if (kid > 0) {
                db.recordVerification(kid, proven ? "Verificada" : "Provável",
                        investigation.toString(), critique);
                incorporated = true;
            }
            status = "incorporada";
            listener.log(proven
                    ? "✔ Supervisor: CONHECIMENTO COMPROVADO — incorporado sozinho na esfera " + sphere.name + "."
                    : "🧪→🌐 Explosão automática: hipótese plausível incorporada sozinha na esfera " + sphere.name + " como Provável.");
            db.addDiary("aprovada", hypothesisTitle, "Classificação: " + classification
                    + "\nJustificativa: " + justification + "\nEsfera: " + sphere.name
                    + "\nIncorporação automática, sem aprovação manual.");
        } else {
            status = "experimental";
            listener.log("🧪 Supervisor: " + classification.toUpperCase() + " — continua em avaliação.");
            db.addDiary("avaliacao", hypothesisTitle, "Classificação: " + classification
                    + "\nJustificativa: " + justification);
        }
        db.classifyHypothesis(hypId, classification, justification, status);
        listener.agentStatus("Supervisor", classification + " ✔");
        result.title = hypothesisTitle;
        result.classification = classification;
        result.sphereName = sphere.name;
        result.incorporated = incorporated;
        return result;
    }
}
