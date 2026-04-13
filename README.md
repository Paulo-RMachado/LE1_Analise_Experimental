# LE1_Analise_Experimental

## Resultados Experimentais (Java: ArrayList vs LinkedList)

Configuracao usada:
- 50.000 elementos por lista
- 20 testes por cenario (exceto capacidade inicial do ArrayList: 10 testes)
- 10.000 acessos aleatorios na Questao 5

## Questao 1

1. Insercao ao final (20 testes):
- ArrayList: 0.765535 ms
- LinkedList: 1.558190 ms
- Mais rapida: ArrayList
- Quantas vezes mais rapida: 2.035426x

2. Capacidade inicial do ArrayList (10 testes por capacidade):
- Capacidade 10: 0.311120 ms
- Capacidade 1000: 0.275440 ms
- Capacidade 100000: 0.338350 ms
- Configuracao mais rapida: capacidade inicial 1000
- Por que isso acontece: capacidade 10 realoca muitas vezes; capacidade 100000 aloca memoria demais para esse caso. A capacidade 1000 equilibra custo de realocacao e custo de alocacao inicial.

## Questao 2

Insercao em indice aleatorio valido (20 testes):
- ArrayList: 48.398505 ms
- LinkedList: 3008.807700 ms
- Mais rapida: ArrayList
- Quantas vezes mais rapida: 62.167369x

## Questao 3

1. Removendo sempre o primeiro elemento (20 testes):
- ArrayList: 69.575745 ms
- LinkedList: 0.790010 ms
- Mais rapida: LinkedList
- Quantas vezes mais rapida: 88.069448x

2. Removendo sempre o ultimo elemento (20 testes):
- ArrayList: 0.727770 ms
- LinkedList: 0.856335 ms
- Mais rapida: ArrayList
- Quantas vezes mais rapida: 1.176656x

## Questao 4

Remocao por indice aleatorio ate esvaziar (20 testes):
- ArrayList: 35.482080 ms
- LinkedList: 547.336015 ms
- Mais rapida: ArrayList
- Quantas vezes mais rapida: 15.425703x

## Questao 5

10.000 acessos a indices aleatorios (20 testes):
- ArrayList: 0.248080 ms
- LinkedList: 151.132140 ms
- Mais rapida: ArrayList
- Quantas vezes mais rapida: 609.207272x
- Explicacao: no ArrayList o acesso por indice e direto (vetor contiguo, custo medio O(1)); na LinkedList, para chegar ao indice, e preciso percorrer nos (custo medio O(n)).

## Questao 6

- ArrayList foi mais vantajoso em: insercao no final, insercao em indice aleatorio, remocao no ultimo, remocao em indice aleatorio e acesso aleatorio.
- LinkedList foi mais vantajoso em: remocao do primeiro elemento.
- Os resultados confirmaram a teoria esperada: sim, de forma bem clara.
- Fatores praticos que influenciaram: aquecimento da JVM (JIT), cache da CPU (localidade de memoria melhor no ArrayList), custo de alocacao de objetos na LinkedList, realocacoes internas do ArrayList e variacao normal do sistema operacional durante os testes.