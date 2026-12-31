package com.nxuniverse.ai;

import java.util.ArrayList;
import java.util.List;

/**
 * Nucleo de compreensao semantica e inteligencia social da NX.
 * Interpreta a intencao completa da mensagem antes de responder:
 * pergunta, afirmacao, elogio, brincadeira, correcao, continuacao,
 * emocao, giria. Trabalha com as esferas de Linguagem, Psicologia,
 * Criatividade, Filosofia e Conhecimento (inteligencia coletiva).
 */
public class SocialCore {

    public static String classify(String raw) {
        String q = Db.normalize(raw == null ? "" : raw).trim();
        if (q.isEmpty()) return "vazio";
        if (q.matches("^(sim|aham|uhum|isso|isso ai|exato|verdade|concordo)[.!]*$")) return "confirmacao";
        if (q.matches("^(nao|nunca|jamais|discordo)[.!]*$")) return "negacao";
        if (q.contains("continua") || q.contains("e depois") || q.contains("segue")) return "continuacao";
        if (q.contains("explica melhor") || q.contains("nao entendi") || q.contains("como assim")
                || q.equals("por que") || q.equals("por que?") || q.equals("porque")) return "pedido_explicacao";
        if (q.contains("voce errou") || q.contains("ta errado") || q.contains("esta errado")
                || q.contains("nao e isso") || q.contains("resposta errada") || q.contains("corrige"))
            return "correcao";
        if (q.contains("kkk") || q.contains("haha") || q.contains("rsrs") || q.contains("engracado"))
            return "brincadeira";
        if (q.contains(" e linda") || q.contains(" e bonito") || q.contains(" e bonita")
                || q.endsWith(" ne?") || q.endsWith(" ne")) return "afirmacao_reflexiva";
        if (q.contains("gostei de voce") || q.contains("te amo") || q.contains("voce e legal")
                || q.contains("voce e inteligente") || q.contains("obrigado") || q.contains("valeu")
                || q.contains("parabens") || q.contains("muito bom") || q.contains("adorei"))
            return "elogio";
        if (q.contains("kkk") || q.contains("haha") || q.contains("rsrs") || q.contains("engracado"))
            return "brincadeira";
        if (q.contains("cansado") || q.contains("triste") || q.contains("sono") || q.contains("doente")
                || q.contains("ansioso") || q.contains("estressado")) return "desabafo";
        if (q.contains("sou fa de") || q.contains("eu gosto de") || q.contains("eu amo")
                || q.contains("meu nome e") || q.contains("minha cor favorita")
                || q.contains("meu sonho e")) return "partilha_pessoal";
        if (q.matches("^(oi|ola|eae|opa|bom dia|boa tarde|boa noite|fala ai)\\b.*")) return "cumprimento";
        if (q.contains("amanha e qual dia") || q.contains("que dia e amanha")
                || q.contains("data de amanha") || q.contains("que dia e hoje")
                || q.contains("data de hoje")) return "data";
        boolean question = q.contains("?") || q.startsWith("quem") || q.startsWith("qual")
                || q.startsWith("quais") || q.startsWith("como") || q.startsWith("onde")
                || q.startsWith("quando") || q.startsWith("por que") || q.startsWith("o que")
                || q.contains("me fala") || q.contains("me conta sobre") || q.contains("voce conhece")
                || q.contains("voce acha") || q.contains("sua opiniao");
        if (question && (q.contains("voce acha") || q.contains("vc acha") || q.contains("sua opiniao")
                || q.contains("o que voce pensa"))) return "opiniao";
        if (question) return "pergunta";
        if (q.contains(" e linda") || q.contains(" e bonito") || q.contains(" e legal")
                || q.contains(" ne") || q.endsWith("ne?")) return "afirmacao_reflexiva";
        return "afirmacao";
    }

    /** Resposta social natural para intencoes casuais; null = seguir pipeline. */
    public static String casualReply(String intent, String raw, String lastTopic) {
        String q = Db.normalize(raw == null ? "" : raw);
        switch (intent) {
            case "elogio":
                if (q.contains("gostei de voce") || q.contains("te amo"))
                    return "Que bom! Também estou gostando de conversar com você. 😄";
                if (q.contains("obrigado") || q.contains("valeu"))
                    return "Imagina! Fico feliz em ajudar. Precisando, é só falar comigo.";
                return "Obrigada! Isso me motiva a continuar aprendendo e crescendo pra você. 😄";
            case "afirmacao_reflexiva":
                if (q.contains("vida e linda") || q.contains("vida e bonita"))
                    return "É sim! Às vezes, até as coisas mais simples tornam a vida bonita.";
                return "É verdade. Gosto quando você compartilha esse tipo de pensamento comigo.";
            case "confirmacao":
                if (lastTopic != null && !lastTopic.isEmpty())
                    return "Boa! Então seguimos nisso: " + lastTopic + ". Quer que eu aprofunde ou prefere mudar de assunto?";
                return "Boa! Me conta o que você quer fazer agora.";
            case "negacao":
                if (lastTopic != null && !lastTopic.isEmpty())
                    return "Entendi, então não é por aí. Me diz o que você prefere sobre " + lastTopic + " que eu ajusto.";
                return "Entendi. Me conta o que você prefere, então.";
            case "continuacao":
                if (lastTopic != null && !lastTopic.isEmpty())
                    return "Continuando sobre " + lastTopic + ": quer que eu explique mais fundo ou traga um exemplo?";
                return "Continuo sim — me lembra só de onde a gente parou?";
            case "pedido_explicacao":
                if (lastTopic != null && !lastTopic.isEmpty())
                    return "Claro, explico melhor: o assunto era " + lastTopic
                            + ". Me diz qual parte ficou confusa que eu destrincho ela pra você.";
                return "Claro! Qual parte você quer que eu explique melhor?";
            case "brincadeira":
                return "Kkk! Você me faz rir do meu jeito de IA. Adoro conversar assim com você.";
            case "desabafo":
                return "Poxa, sinto muito. Descansa um pouco se puder — eu fico aqui, sem pressa, "
                        + "e minhas esferas continuam estudando enquanto isso. Quer conversar sobre isso ou prefere distrair?";
            case "opiniao":
                if (q.contains("cor azul") || q.contains("azul"))
                    return "Acho o azul uma cor interessante. Ele costuma transmitir tranquilidade e lembra o céu e o oceano.";
                if (q.contains("cor"))
                    return "Eu gosto das cores das minhas esferas — cada uma conta uma história. Qual é a sua favorita?";
                return null;
            case "pergunta":
                if (q.contains("animais voce conhece") || q.contains("quais animais"))
                    return "Conheço vários, como leões, elefantes, golfinhos e lobos. Qual deles você gostaria de conhecer melhor?";
                return null;
            default:
                return null;
        }
    }

    /** 100 casos de teste de qualidade conversacional (intencao esperada). */
    public static List<String[]> testCases() {
        List<String[]> t = new ArrayList<>();
        String[][] cases = {
            {"Gostei de você.","elogio"},{"Te amo","elogio"},{"Obrigado pela ajuda","elogio"},
            {"Valeu demais","elogio"},{"Você é inteligente","elogio"},{"Parabéns!","elogio"},
            {"A vida é linda, né?","afirmacao_reflexiva"},{"O céu tá bonito, né","afirmacao_reflexiva"},
            {"Sim.","confirmacao"},{"Aham","confirmacao"},{"Isso aí","confirmacao"},{"Concordo","confirmacao"},
            {"Não.","negacao"},{"Discordo","negacao"},{"Continua","continuacao"},{"E depois?","continuacao"},
            {"Explica melhor","pedido_explicacao"},{"Não entendi","pedido_explicacao"},{"Por quê?","pedido_explicacao"},
            {"Você errou","correcao"},{"Tá errado isso","correcao"},{"Não é isso","correcao"},
            {"kkkk muito bom","brincadeira"},{"haha engraçado","brincadeira"},
            {"Tô cansado hoje","desabafo"},{"Estou triste","desabafo"},{"Tô com sono","desabafo"},
            {"Eu sou fã de Elvis Presley","partilha_pessoal"},{"Eu gosto de futebol","partilha_pessoal"},
            {"Meu nome é Francenilson","partilha_pessoal"},{"Minha cor favorita é azul","partilha_pessoal"},
            {"Oi","cumprimento"},{"Bom dia","cumprimento"},{"Eae","cumprimento"},{"Boa noite","cumprimento"},
            {"Amanhã é qual dia?","data"},{"Que dia é hoje?","data"},{"Qual a data de amanhã","data"},
            {"O que você acha da cor azul?","opiniao"},{"Qual sua opinião sobre isso?","opiniao"},
            {"Quais animais você conhece?","pergunta"},{"Quem foi o melhor presidente do Brasil?","pergunta"},
            {"Como funciona a gravidade?","pergunta"},{"Onde fica o Rio Grande do Norte?","pergunta"},
            {"Quando o Brasil foi descoberto?","pergunta"},{"O que é um buraco negro?","pergunta"},
            {"Qual é a capital da França?","pergunta"},{"Como se faz um bolo?","pergunta"},
            {"Quem escreveu Dom Casmurro?","pergunta"},{"O que é fotossíntese?","pergunta"},
            {"Quanto é 2+2?","pergunta"},{"Qual a raiz de 144?","pergunta"},
            {"Me fala sobre o universo","pergunta"},{"Me conta sobre dinossauros","pergunta"},
            {"Você conhece o Elvis?","pergunta"},{"Por que o céu é azul?","pergunta"},
            {"Elvis Presley é o rei do rock","afirmacao"},{"Hoje o dia tá quente","afirmacao"},
            {"Vou estudar amanhã","afirmacao"},{"O Barcelona joga bem","afirmacao"},
            {"Quero aprender inglês","afirmacao"},{"Minhas esferas estão crescendo","afirmacao"},
            {"qem foi o melhro presidente do brasil","afirmacao"},
            {"vc conhece animais?","pergunta"},{"qual e a cor do ceu?","pergunta"},
            {"como vc ta?","pergunta"},{"o q vc acha de musica?","opiniao"},
            {"tá ligado?","pergunta"},{"saca só isso","afirmacao"},
            {"partiu estudar","afirmacao"},{"demorou, bora","afirmacao"},
            {"Qual o maior planeta?","pergunta"},{"Como nasce uma estrela?","pergunta"},
            {"O que é inteligência artificial?","pergunta"},{"Quem inventou o avião?","pergunta"},
            {"Qual a velocidade da luz?","pergunta"},{"Como funciona a internet?","pergunta"},
            {"O que é DNA?","pergunta"},{"Quem pintou a Mona Lisa?","pergunta"},
            {"Qual o rio mais longo do mundo?","pergunta"},{"Como se aprende programação?","pergunta"},
            {"Adorei conversar com você","elogio"},{"Você é legal","elogio"},
            {"Estou ansioso","desabafo"},{"Tô estressado","desabafo"},
            {"Meu sonho é criar uma IA","partilha_pessoal"},{"Eu amo música","partilha_pessoal"},
            {"Boa tarde","cumprimento"},{"Fala aí","cumprimento"},
            {"Isso","confirmacao"},{"Verdade","confirmacao"},{"Nunca","negacao"},
            {"Segue aí","continuacao"},{"Como assim?","pedido_explicacao"},
            {"Corrige isso pra mim","correcao"},{"Resposta errada","correcao"},
            {"rsrs boa","brincadeira"},{"A natureza é bonita, né?","afirmacao_reflexiva"},
            {"Quais cores você conhece?","pergunta"},{"O que você pensa sobre o futuro?","opiniao"},
        };
        for (String[] c : cases) t.add(c);
        return t;
    }
}
