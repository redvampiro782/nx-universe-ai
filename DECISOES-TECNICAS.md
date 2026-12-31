# NX Universe AI — decisões técnicas atuais

Atualizado em 31/12/2026 após sessão longa de estudo/criatividade. Estudos e
fontes em `ESTUDOS.md`.

## Regras do dono
- Modelo PRÓPRIO NX-2 como padrão; provedor externo só opcional desligado.
- Tudo automático e infinito; esferas aprendem, crescem, nascem por decisão da
  própria IA e dão à luz. Toda esfera nova funciona igual às velhas: nasce com
  conhecimento/cor/flashes, manda E recebe pelas cordas, cresce e reproduz.
- Dois chats separados: Conversa (voz viva, sem pesquisar) e Pesquisa (cria/
  acorda esfera do assunto e pesquisa dentro dela). Novo chat a cada clique.
- Multiverso invisível por idioma (7.170 línguas vivas, Ethnologue 2026) e
  esferas do tempo Passado/Presente/Futuro/Tempo inteiro.
- Protocolo de Verdade: hipótese/reflexão/sonho não viram fato; concordância de
  agentes não é prova; admitir desconhecimento; sem porcentagem inventada.
- Sem dados pessoais pré-preenchidos. APK por link direto + Drive, por cima.

## Cérebro NX-2
- Embeddings próprios 192d por co-ocorrência, normalização PT sem acento e
  radical leve inspirado em RSLP; geração Markov ordem 3 com recuo,
  anti-repetição e várias tentativas; corpus próprio em `Corpus.java`.
- Memória híbrida: BM25 simplificado + semelhança semântica + recência +
  importância, fundidos por RRF. Contexto de diálogo por âncora de assunto.
- Curadoria: quase-duplicado por Jaccard na mesma esfera; confiabilidade
  interna ajustada pela origem; reflexão/sonho limitados como Provável.

## Vida automática
- Universo automático: agentes pesquisadores, Explosão incorporando sozinha,
  nascimento por curiosidade da IA, multiverso, tempo, empurrão nos dois
  sentidos, reflexão, previsão de cordas, sonho de consolidação, currículo
  diário próprio e estado interno por appraisal.
- Debate interno/autoconsistência escolhem formulação consistente; Supervisor
  classifica pelas fontes reais e domínios independentes.

## Limites honestos
- NX-2 é modelo pequeno próprio, não LLM gigante. Pesquisa alimenta evolução;
  conversa usa memória e voz própria.
- App fechado à força não estuda sem servidor; serviço em primeiro plano só
  mantém enquanto o Android permite.
- Clones de idiomas sem fonte web não são fingidos; texto estrangeiro entra
  rotulado, sem tradução inventada.
