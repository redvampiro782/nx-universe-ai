#!/usr/bin/env python3
"""Fabrica de treino do NX no GitHub Actions.
Treina um pacote de cerebro (corpus + estatisticas) a partir do corpus
proprio e publica cerebro-nx.txt, que o app baixa e incorpora.
Honesto: GitHub Actions nao tem GPU nem servidor permanente, entao nao
treina nem hospeda LLM gigante; treina o NOSSO modelo cada vez maior."""
import collections, re, pathlib
corpus = pathlib.Path("treino/corpus.txt").read_text(encoding="utf-8")
sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+|\n+", corpus) if len(s.strip()) >= 25]
words = re.findall(r"[a-zà-ÿ0-9]+", corpus.lower())
freq = collections.Counter(words)
out = ["# Cerebro NX treinado no GitHub", f"# frases={len(sentences)} palavras={len(words)} vocab={len(freq)}"]
out += sentences
pathlib.Path("cerebro-nx.txt").write_text("\n".join(out), encoding="utf-8")
print(out[1])
