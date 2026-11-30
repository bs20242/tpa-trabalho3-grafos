# Trabalho 3 - Grafos

TPA - IFES Campus Serra. Professor: Victorio Albani de Carvalho.

Tema: calcular uma rota de entregas que saia de uma loja, visite todos os locais cadastrados e volte à loja, ou encontrar o menor caminho entre dois locais (entrega expressa), com a menor distância total.

## Relatório final

O relatório completo (seções 1 a 5) está em [relatorio/Relatorio_Final.pdf](relatorio/Relatorio_Final.pdf), gerado a partir de [relatorio/Relatorio_Final.md](relatorio/Relatorio_Final.md). Os arquivos `Secoes_1_e_2.md` e `Secoes_3_e_4.md` são as versões parciais de cada etapa, mantidas como histórico.

Para gerar o PDF de novo depois de editar o `.md` (requer Python 3 com `pip install markdown` e Microsoft Edge ou Google Chrome instalado):

```bat
python relatorio\gerar_pdf.py
```

## O que o projeto contém

- Grafo genérico, não direcionado e com pesos, usando listas de adjacência.
- Inclusão de vértices sem repetição e ligações entre locais já cadastrados.
- Caminhamento em largura a partir de um local.
- Busca exata da menor rota por enumeração das ordens de visita com poda (*branch and bound*), com até 10 locais contando a loja.
- Cálculo do menor caminho entre dois locais pelo algoritmo de Dijkstra (entrega expressa), sem limite de 10 locais.
- Leitor e validador de arquivos CSV (`src/leitura`) e aplicativo interativo de linha de comando (`src/app`), que permite acrescentar locais e ligações depois da leitura.
- Testes da lista reaproveitada, do grafo, da rota completa, do Dijkstra, do leitor de CSV, do aplicativo no menu e testes de integração com os arquivos de `dados/`.
- Arquivos de exemplo com resultados esperados conferidos de forma independente.

Os algoritmos da rota e do menor caminho estão integrados ao aplicativo com menu no CMD e leitura de arquivo. O limite de 10 locais na rota completa é uma escolha desta versão, não uma exigência do professor.

## Bibliotecas reaproveitadas

`src/colecao` vem do [Trabalho 2 do grupo](https://github.com/bs20242/tpa-trabalho2-arvores/tree/4299391560e470d88a94b6851ee63462eebf3297/src/colecao), que já reutilizava a lista do Trabalho 1. O contador de elementos foi mantido. Foi acrescentado o percurso com `Iterable` e `Iterator` para usar `for` nas listas de vértices e arestas, sem expor os nós.

A interface `IColecao` conserva os comentários e a autoria do material do professor. `No` também é reutilizado na fila do caminhamento em largura. As árvores não são necessárias nesta implementação. Nenhuma lista ou árvore da biblioteca padrão do Java é usada.

## Compilar e testar no Windows

Use um JDK 11 ou superior para compilar. O script gera classes compatíveis com Java 8 ou superior. Caso `javac` não esteja no PATH, configure `JAVA_HOME` com a pasta do seu JDK.

No CMD, dentro da pasta do projeto, execute cada comando em uma linha:

```bat
powershell -NoProfile -ExecutionPolicy Bypass -File .\compilar.ps1
java -cp bin app.Aplicativo
java -ea -cp bin testes.TesteLista
java -ea -cp bin testes.TesteGrafo
java -ea -cp bin testes.TesteCaixeiroViajante
java -ea -cp bin testes.TesteDijkstra
java -ea -cp bin testes.TesteLeitorGrafo
java -ea -cp bin testes.TesteAplicativo
java -ea -cp bin testes.TesteIntegracao
```

Também é possível iniciar o menu já carregando um arquivo CSV:

```bat
java -cp bin app.Aplicativo dados/exemplo_entregas.csv
java -cp bin app.Aplicativo dados/entregas_serra.csv
```

No PowerShell, a compilação também pode ser chamada com `./compilar.ps1`.

## Como usar a biblioteca no aplicativo

```java
Grafo<String> grafo = new Grafo<>(String.CASE_INSENSITIVE_ORDER);
grafo.adicionarVertice("Loja");
grafo.adicionarVertice("Cliente A");
grafo.adicionarVertice("Cliente B");
grafo.adicionarAresta("Loja", "Cliente A", 2.0f);
grafo.adicionarAresta("Cliente A", "Cliente B", 3.0f);
grafo.adicionarAresta("Cliente B", "Loja", 4.0f);

System.out.println(grafo.caminharEmLargura("Loja"));
Rota<String> rota = CaixeiroViajante.calcular(grafo, "Loja");
if (rota == null) {
    System.out.println("Nao existe uma rota que visite todos e volte a loja.");
} else {
    System.out.println(rota);
    System.out.println("Distancia total: " + rota.getDistanciaTotal());
}

Rota<String> expressa = Dijkstra.calcular(grafo, "Loja", "Cliente B");
if (expressa != null) {
    System.out.println("Entrega expressa: " + expressa + " (" + expressa.getDistanciaTotal() + ")");
}
```

Importe `grafos.Grafo`, `grafos.CaixeiroViajante`, `grafos.Dijkstra` e `grafos.Rota`. No exemplo, qualquer uma das duas ordens do ciclo completo tem distância total 9, e a entrega expressa entre `Loja` e `Cliente B` retorna `[Loja, Cliente B]` com distância 4.

| Método | Comportamento |
|---|---|
| `adicionarVertice(valor)` | Retorna `false` para nulo ou valor repetido conforme o comparador. |
| `adicionarAresta(origem, destino, peso)` | Cria a ligação nos dois sentidos. Retorna `false` se faltar um extremo, se houver repetição ou se origem e destino forem o mesmo vértice. |
| `pesoEntre(origem, destino)` | Consulta uma ligação direta. Retorna infinito positivo se ela não existir. |
| `caminharEmLargura(origem)` | Retorna a sequência dos vértices alcançáveis; `[]` se a origem não existir. |
| `obterVertices()` | Retorna uma cópia da lista de valores. Os objetos armazenados continuam sendo os mesmos. |
| `CaixeiroViajante.calcular(grafo, origem)` | Retorna a menor `Rota` passando por todos os vértices e voltando à origem, ou `null` quando não há percurso válido. |
| `Dijkstra.calcular(grafo, origem, destino)` | Retorna a menor `Rota` entre `origem` e `destino` (entrega expressa), ou `null` quando não há caminho entre eles. |

Pesos negativos, infinitos e `NaN` causam `IllegalArgumentException`. Peso zero é permitido. `CaixeiroViajante.calcular` lança essa exceção para origem ausente, grafo nulo ou mais de 10 locais; `Dijkstra.calcular` lança para grafo nulo, origem ausente ou destino ausente (sem limite de 10 locais); o menu deve mostrar o motivo ao usuário.

Os valores usados como chave não devem ser alterados enquanto estiverem no grafo. O comparador precisa representar a identificação dos locais. O caminhamento em largura não é a rota de entregas e não minimiza distâncias.

## Arquivos de entrada

[dados/exemplo_entregas.csv](dados/exemplo_entregas.csv) é o arquivo de referência do aplicativo. Cada linha `VERTICE;nome` cadastra um local. Cada linha `ARESTA;origem;destino;peso` cadastra uma ligação nos dois sentidos. Os vértices vêm antes das arestas. Use UTF-8, ponto decimal e nomes sem ponto e vírgula. A loja de partida pode ser escolhida no menu.

O arquivo contém quatro locais e seis ligações. A menor distância saindo de `Loja` é 80: `Loja -> A -> C -> B -> Loja`, ou o caminho inverso. Esse resultado é conferido em `TesteCaixeiroViajante`, `TesteLeitorGrafo` e `TesteAplicativo`.

Os demais arquivos são conferidos em `TesteIntegracao`. Os nomes dos arquivos da Serra são bairros reais, mas as distâncias são ilustrativas:

| Arquivo | Locais / ligações | Resultado esperado |
|---|---|---|
| [entregas_serra.csv](dados/entregas_serra.csv) | 10 / 17 | Rota completa a partir de `Loja`: 52 km. Expressa `Serra Sede` -> `Manguinhos`: 22.1 km. |
| [entregas_serra_ampliado.csv](dados/entregas_serra_ampliado.csv) | 16 / 28 | Rota completa recusada (limite de 10). Expressa `Serra Sede` -> `Bicanga`: 20.3 km. |
| [entregas_sem_rota_completa.csv](dados/entregas_sem_rota_completa.csv) | 6 / 4 | Sem rota completa e sem caminho até `Sitio Isolado`. Após incluir `Vila Nova` e 4 ligações pelo menu: 29.5 km (seção 4.7.3 do relatório). |
| [exemplo_invalido.csv](dados/exemplo_invalido.csv) | - | Erro na linha 5 (vírgula decimal) e mapa anterior preservado. |

## Divisão do trabalho

- Bernardo: biblioteca (`src/colecao`, `src/grafos`), Caixeiro Viajante, Dijkstra, testes da biblioteca e seções 1 e 2.
- Matheus: leitor/validador de CSV (`src/leitura`), menu no CMD (`src/app`) com rota completa, entrega expressa, caminhamento em largura e inclusão posterior de locais e ligações, testes do leitor/menu e seções 3 e 4.
- Levi: arquivos de exemplo com rotas e distâncias esperadas, testes de integração pelo menu (`TesteIntegracao`), revisão dos comentários do código, seção 5 e relatório final consolidado.

Os slides disponíveis de árvore geradora mínima, Dijkstra e Ford-Fulkerson foram consultados. A classe `Dijkstra` segue a abordagem dos slides da Semana 10 (conjunto de nós rotulados, vetor de distâncias e predecessores). Os slides não contêm uma classe Java pronta para o grafo básico nem a busca exata do Caixeiro Viajante, que foram implementados no projeto.
