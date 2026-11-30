# Trabalho 3 - Grafos: rotas de entrega

**IFES Campus Serra - Técnicas de Programação Avançada**

**Professor:** Victorio Albani de Carvalho

**Integrantes:** Bernardo Simão Rosa, Matheus Abreu e Levi Monteiro

**Repositório:** <https://github.com/bs20242/tpa-trabalho3-grafos>

**Entrega:** 30/11/2026

---

**Sumário**

1. Especificação do problema
2. Biblioteca de grafos
3. Arquitetura do aplicativo
4. Manual de uso do sistema
5. Desenvolvimento do trabalho pela equipe

---

## 1. Especificação do problema

### 1.1. Situação escolhida

Uma loja precisa organizar suas entregas de duas formas complementares sobre o mesmo mapa de ruas:

1. **Rota completa do dia**: o entregador sai da loja, visita cada local cadastrado uma vez e retorna à loja com a menor distância total (Caixeiro Viajante).
2. **Entrega expressa**: encontrar o menor caminho direto ou indireto entre quaisquer dois locais do grafo, sem precisar visitar todos os demais clientes (algoritmo de Dijkstra).

No primeiro caso, para três ou mais locais, buscamos um ciclo hamiltoniano de menor custo: um percurso que visita todos os vértices uma vez e termina no vértice de partida, com a loja no começo e no fim da sequência.

Cada vértice representa a loja ou um local de entrega. Cada aresta representa um deslocamento disponível entre dois locais, com sua distância em quilômetros. Nesta versão, a distância é a mesma nos dois sentidos. O grafo é não direcionado, sem laços e sem arestas repetidas. Os pesos são finitos e não negativos.

As distâncias são informadas nos dados de entrada. Não há consulta a mapas, cálculo de coordenadas ou consideração de trânsito. Quando não há uma aresta entre dois locais, esse deslocamento direto não está disponível. Caso nenhuma ordem permita visitar todos e retornar, ou não exista ligação entre origem e destino, o algoritmo selecionado retorna ausência de rota (`null`) para os dados fornecidos.

### 1.2. Algoritmos

O caminhamento em largura permite conferir quais locais são alcançáveis a partir de uma origem. Ele visita os vizinhos com ajuda de uma fila. Esse percurso não considera os pesos para escolher a ordem e não calcula rotas de distância mínima.

Para a **rota completa**, foi implementada uma busca exata por *backtracking* com poda (*branch and bound*). A loja fica fixa como origem. A cada chamada recursiva, o algoritmo escolhe um local ainda não visitado e ligado ao local atual. Se a distância parcial acumulada já for maior ou igual à menor distância encontrada até o momento, o ramo é podado sem descer na recursão, pois não existem pesos negativos que possam reduzir o total. Caso contrário, avança na recursão e, ao retornar, desfaz a marcação para testar outra ordem.

Quando todos os locais foram visitados, o algoritmo verifica a ligação de volta à loja. Se ela existir, soma seu peso e atualiza a melhor rota encontrada. O número de possibilidades cresce rapidamente; por isso, a busca exata aceita até 10 locais, contando a loja. Esse limite é uma escolha do projeto para garantir resposta imediata em conjuntos pequenos, não uma exigência do enunciado.

Com apenas a loja, a distância é zero. Com a loja e um cliente, a rota vai até o cliente e volta pela mesma ligação, somando duas vezes seu peso. Esses casos são tratados como percursos de entrega; o caso de dois vértices não é um ciclo simples no sentido usual de grafos não direcionados.

Para a **entrega expressa** entre dois locais quaisquer (origem e destino), foi implementado o **algoritmo de Dijkstra**, seguindo o material das aulas (Semana 10). Ele mantém os conjuntos de vértices já rotulados e não rotulados, escolhendo a cada iteração o vértice não rotulado com menor distância estimada desde a origem, fixando sua distância e atualizando as estimativas dos seus vizinhos. Como não enumera permutações, o Dijkstra não possui limite de 10 vértices e responde mesmo quando não há ligação direta entre origem e destino, desde que exista um caminho intermediário.

### 1.3. Representação do grafo

A representação principal usa listas de adjacência. O grafo guarda uma lista de vértices, e cada vértice guarda uma lista de arestas com o destino e o peso. Uma ligação não direcionada é armazenada nas duas listas dos seus extremos.

Foi reaproveitada a `ListaEncadeada` dos trabalhos anteriores. A inclusão no início da lista não ordenada é constante, e o contador de nós permite consultar seu tamanho sem percorrê-la. Foi acrescentado um iterador para percorrer a lista com `for`, mantendo os nós internos protegidos.

Antes de executar o Caixeiro Viajante, o método auxiliar `matrizPesos()` percorre cada vértice e sua lista de vizinhos uma única vez para montar uma matriz de pesos `float[V][V]` em tempo O(V²). Assim, cada etapa da busca consulta a distância entre dois locais quaisquer em tempo constante, sem procurar a mesma ligação repetidamente nas listas. Como essa busca é limitada a 10 locais, a matriz é pequena. Ela é criada apenas durante o cálculo; o grafo permanece armazenado por listas de adjacência.

O Dijkstra não usa a matriz. O método auxiliar `preencherAdjacencia()` copia as listas de adjacência para vetores indexados pelo índice interno de cada vértice, em tempo e memória O(V + E). O relaxamento percorre apenas os vizinhos reais de cada vértice, e a memória auxiliar acompanha o tamanho do grafo, em vez de crescer com V² em mapas grandes com poucas ligações por local.

## 2. Biblioteca de grafos

### 2.1. Classes e métodos

A classe `Grafo<T>` armazena valores genéricos. Ela recebe um `Comparator<T>` para identificar vértices iguais. Por exemplo, o aplicativo pode comparar os nomes dos locais sem diferenciar letras maiúsculas e minúsculas.

O vértice e a aresta são classes internas. O vértice contém o valor, um índice e a lista de vizinhos. A aresta contém o vértice de destino e o peso `float`.

```java
private final Comparator<T> comparador;
private final ListaEncadeada<Vertice<T>> vertices;
private int totalArestas;   // cada ligacao nao direcionada conta uma unica vez
```

A inclusão de vértices (método i do enunciado) verifica a existência do valor antes de acrescentá-lo:

```java
public boolean adicionarVertice(T valor) {
    if (valor == null || localizarVertice(valor) != null) return false;
    // O indice do novo vertice e a quantidade atual (0, 1, 2, ...), pois vertices nao sao removidos.
    vertices.adicionar(new Vertice<>(valor, vertices.quantidadeNos(), comparador));
    return true;
}
```

A inclusão de arestas (método ii) recebe os dois valores `T` e o peso `float`, localiza os dois vértices, confere o peso e rejeita laços ou ligações já existentes. Após essas verificações, acrescenta os dois sentidos:

```java
// A mesma ligacao aparece nas duas listas, mas conta como uma unica aresta.
inicio.vizinhos.adicionar(new Aresta<>(fim, peso));
fim.vizinhos.adicionar(new Aresta<>(inicio, peso));
totalArestas++;
```

`pesoEntre` consulta uma ligação direta e retorna infinito positivo se ela não existir. `obterVertices` devolve uma cópia da lista, sem permitir mudanças nos nós do grafo. Os próprios objetos `T` são compartilhados; seus valores de identificação não devem ser modificados durante o uso. No mesmo pacote `grafos`, os métodos auxiliares `indiceDe`, `matrizPesos`, `preencherAdjacencia` e `montarSequencia` permitem que `CaixeiroViajante` monte a matriz de distâncias em O(V²), que `Dijkstra` copie as listas de adjacência para vetores em O(V + E) e que ambos construam instâncias de `Rota<T>` sem expor vértices internos fora do pacote.

### 2.2. Caminhamento em largura

`caminharEmLargura` (método iii) localiza a origem, coloca esse vértice na fila e marca seu índice como visitado. Em seguida, retira o primeiro elemento da fila e acrescenta ao final os vizinhos ainda não visitados. A fila usa a classe `No` da biblioteca anterior, com referências para o início e o fim.

```java
for (Aresta<T> aresta : atual.vizinhos) {
    Vertice<T> vizinho = aresta.destino;
    if (!visitados[vizinho.indice]) {
        // Marca ao entrar na fila para nao repetir vertices em ciclos.
        visitados[vizinho.indice] = true;
        No<Vertice<T>> novo = new No<>(vizinho);
        if (ultimo == null) primeiro = novo;
        else ultimo.setProximo(novo);
        ultimo = novo;
    }
}
```

O vértice é marcado ao entrar na fila. Assim, um ciclo ou dois caminhos até o mesmo vértice não provocam visitas repetidas. As marcações são criadas novamente a cada execução.

O resultado contém somente o componente alcançável a partir da origem. Um local isolado aparece sozinho. Se a origem não existir, o método retorna `[]`. A ordem dos vizinhos segue a lista de adjacência, que insere os elementos no início.

### 2.3. Busca das rotas: Caixeiro Viajante e Dijkstra

`CaixeiroViajante.calcular` recebe o grafo e o valor da origem. Ele obtém a matriz de pesos diretamente por `grafo.matrizPesos()` e inicia a busca recursiva. O vetor `visitados` evita repetir locais, enquanto `caminho` guarda os índices escolhidos. Antes de cada descida recursiva, a distância parcial `novaDistancia` é comparada com `menorDistancia` para podar ramos que já não podem superar a melhor rota encontrada:

```java
for (int proximo = 0; proximo < pesos.length; proximo++) {
    if (!visitados[proximo] && Float.isFinite(pesos[atual][proximo])) {
        double novaDistancia = distancia + pesos[atual][proximo];
        // Como os pesos sao nao negativos, um caminho parcial ja maior ou igual nao melhora a resposta.
        if (novaDistancia >= menorDistancia) continue;
        visitados[proximo] = true;
        caminho[quantidade] = proximo;
        visitar(proximo, quantidade + 1, novaDistancia);
        // Desfaz a escolha para tentar outra ordem de visita.
        visitados[proximo] = false;
    }
}
```

A volta à origem também entra na comparação. Uma rota sem essa ligação não é aceita. O resultado `Rota<T>` guarda a sequência, com a origem repetida no final, e a distância total. A soma usa `double`, embora cada aresta receba um `float`. Se não houver solução, o método retorna `null`.

Para o menor caminho entre dois locais, `Dijkstra.calcular` recebe o grafo, a origem e o destino. A implementação usa três vetores indexados pelo índice interno dos vértices (`distancias`, `predecessores` e `rotulados`), iniciando a origem com distância `0` e os demais vértices com infinito positivo e predecessor `-1`. Os pesos vêm das listas de adjacência, copiadas por `preencherAdjacencia` para dois vetores: `vizinhos[i]` guarda os índices dos vizinhos de `i` e `pesos[i]` os pesos na mesma posição.

```java
int n = grafo.quantidadeVertices();
int[][] vizinhos = new int[n][];
float[][] pesos = new float[n][];
grafo.preencherAdjacencia(vizinhos, pesos);
// ... inicializacao de distancias, predecessores e rotulados ...

for (int passo = 0; passo < n; passo++) {
    // Escolhe o vertice nao rotulado mais proximo da origem.
    int atual = proximoMaisProximo(distancias, rotulados);
    if (atual == -1) break;
    rotulados[atual] = true;
    // A distancia do destino ja e definitiva; nao e preciso continuar.
    if (atual == indiceDestino) break;

    // Relaxamento: verifica se passar por "atual" encurta o caminho ate cada vizinho.
    // Percorre apenas os vizinhos reais de "atual" (grau do vertice, e nao V posicoes).
    for (int k = 0; k < vizinhos[atual].length; k++) {
        int vizinho = vizinhos[atual][k];
        if (!rotulados[vizinho]) {
            double estimativa = distancias[atual] + pesos[atual][k];
            if (estimativa < distancias[vizinho]) {
                distancias[vizinho] = estimativa;
                predecessores[vizinho] = atual;
            }
        }
    }
}
```

A escolha do próximo vértice (`proximoMaisProximo`) percorre o vetor de distâncias em ordem de índice e só troca o escolhido diante de uma distância estritamente menor; o relaxamento também só atualiza com estimativa estritamente menor. Por isso, em caso de empate, o caminho escolhido não depende da ordem em que os vizinhos aparecem na lista de adjacência.

Assim que o destino é rotulado, o laço é encerrado. O percurso mínimo é reconstruído seguindo os predecessores do destino até `-1` e devolvido no mesmo tipo `Rota<T>`, sem repetir a origem no final. Quando o destino não é alcançável a partir da origem, o método retorna `null`.

### 2.4. Complexidade da implementação

Considere `V` vértices, `E` arestas não direcionadas e `d(u)` vizinhos do vértice `u`. As análises abaixo consideram cada comparação de valores como constante. Com nomes de tamanho variável, o custo de comparar as strings também precisa ser considerado.

| Operação | Custo no pior caso | Motivo |
|---|---|---|
| Adicionar vértice | O(V) | Percorre os vértices para evitar repetição; inserir na lista custa O(1). |
| Adicionar aresta entre `u` e `v` | O(V + d(u)) | Localiza os extremos e procura uma ligação já existente antes das duas inserções. |
| Consultar peso entre `u` e `v` | O(V + d(u)) | Localiza os extremos e percorre a lista de vizinhos de `u`. |
| Consultar quantidades | O(1) | Lê os contadores de vértices e arestas. |
| Copiar a lista de vértices | O(V) | Percorre a lista uma vez. |
| Caminhamento em largura | O(V + E) | Inicializa as marcações e percorre os vértices e suas adjacências alcançáveis. |
| Preparar a matriz de pesos (`matrizPesos`, usada pelo Caixeiro Viajante) | O(V²) | Preenche a matriz `V x V` e percorre cada vértice e sua lista de vizinhos uma vez (`V² + V + 2E`). |
| Copiar as adjacências para vetores (`preencherAdjacencia`, usada pelo Dijkstra) | O(V + E) | Percorre cada vértice e sua lista de vizinhos uma vez; cada vetor tem o tamanho do grau do vértice (`2E` posições no total). |
| Menor caminho entre dois locais (`Dijkstra`) | O(V² + E) | Copia as adjacências em O(V + E) e executa até `V` iterações. Cada iteração busca o próximo vértice em O(V); o relaxamento percorre só os vizinhos do vértice escolhido, somando O(E) em todas as iterações. A reconstrução da sequência custa até O(V²). Como `E ≤ V(V − 1)/2`, o total também é O(V²). |
| Busca exata da rota (`CaixeiroViajante`) | O(V!) | Enumera as ordens dos V - 1 locais após fixar a origem. A poda descarta ramos ruins na prática, mas o pior caso continua fatorial. |

O grafo ocupa O(V + E), pois cada aresta aparece duas vezes. O caminhamento usa O(V) de memória auxiliar, além do texto de saída. O `Dijkstra` usa O(V + E) de memória auxiliar: os vetores de vizinhos e pesos copiados das listas e os vetores de controle, de tamanho V. O `CaixeiroViajante` usa O(V²) para a matriz de pesos, além de O(V) para os vetores de controle e a pilha de recursão. No `Dijkstra`, o custo total de tempo é O(V² + E). No `CaixeiroViajante`, somando a montagem da matriz, a busca e a reconstrução da sequência (`O(V²)`), o custo total de tempo é O(V² + V!), dominado pelo termo fatorial quando V cresce.

Essas expressões descrevem o crescimento dos algoritmos em função do tamanho da entrada. No Caixeiro Viajante, a poda acelera casos com boas rotas iniciais, mas o limite prático de 10 locais continua necessário porque a enumeração exata não escala polinomialmente. Já o Dijkstra mantém tempo quadrático O(V²) e memória proporcional ao tamanho do grafo, atendendo grafos maiores. O tamanho dos textos produzidos por `toString` também acrescenta custo à geração das saídas.

A memória do Dijkstra foi medida em grafos em forma de grade, parecidos com um mapa de ruas (cada local ligado a até quatro vizinhos, `E ≈ 2V`). Uma versão anterior montava a matriz `V x V` também para o Dijkstra: com cerca de 10 mil locais, a matriz ocupava 400 MB; com cerca de 20 mil locais (1,6 GB de matriz), a execução com 1 GB de memória para a JVM terminava por falta de memória. Com as listas de adjacência, o mesmo caso de 20 mil locais respondeu em cerca de 0,2 s com 1 GB. Para baixar o tempo para O((V + E) log V), seria preciso escolher o próximo vértice com uma fila de prioridade (*heap*), o que não foi feito para manter a estrutura do código.

### 2.5. Conferência do funcionamento

Os testes verificam a biblioteca de listas reaproveitada, vértices repetidos, ligações nos dois sentidos, pesos inválidos, caminhamento com ciclos, componentes desconectados e repetição de consultas.

Para o Caixeiro Viajante, o caso com a loja e três clientes tem as distâncias: Loja-A = 10, Loja-B = 15, Loja-C = 20, A-B = 35, A-C = 25 e B-C = 30. Os três ciclos distintos, desconsiderando o sentido inverso, têm custos 95, 80 e 95. A biblioteca encontra a distância 80 e inclui a volta à loja. Também são testados ausência de rota, origem ausente, pesos zero e fracionários, casos pequenos, preservação do ótimo exato com poda em grafo completo e o limite de 10 locais.

Para o Dijkstra (`TesteDijkstra`), no mesmo grafo de exemplo, a busca entre `A` e `B` encontra `[A, Loja, B]` com distância 25 (menor que a ligação direta de 35). Os testes conferem ainda relaxamento em múltiplas etapas, origem igual ao destino com custo 0, vértice desconectado retornando `null`, pesos zero e fracionários, grafo com 15 vértices (acima do limite do Caixeiro Viajante) e rejeição de entradas inválidas.

Além desses testes de unidade, `TesteIntegracao` executa a biblioteca por meio do menu sobre mapas maiores, entre eles um mapa de 10 locais em que a rota completa ótima tem 52 km. Os valores esperados desses cenários foram calculados de forma independente do programa: por força bruta, testando todas as ordens de visita, para a rota completa, e pelo algoritmo de Floyd-Warshall para os menores caminhos. Os arquivos e resultados estão na seção 4.5 e os testes na seção 3.4. Esses valores são exemplos de entrada conferidos pelos testes, não medições de desempenho.

## 3. Arquitetura do aplicativo

### 3.1. Organização em camadas

Para manter a biblioteca de grafos independente da interface com o usuário e do formato de entrada, o código-fonte em `src/` foi organizado em quatro pacotes com responsabilidades separadas:

| Pacote | Camada | Classes principais | Responsabilidade |
|---|---|---|---|
| `colecao` | Estruturas básicas | `IColecao`, `ListaEncadeada`, `No` | Lista encadeada genérica reaproveitada dos trabalhos anteriores, utilizada internamente pelo grafo e pelas rotas. |
| `grafos` | Biblioteca de grafos | `Grafo`, `Rota`, `CaixeiroViajante`, `Dijkstra` | Representação do grafo por listas de adjacência, caminhamento em largura, busca exata da rota completa e menor caminho entre dois locais. |
| `leitura` | Leitura e validação de dados | `LeitorGrafo`, `ArquivoInvalidoException` | Leitura de arquivos CSV em UTF-8, validação sintática e semântica das linhas e construção do objeto `Grafo<String>`. |
| `app` | Apresentação (menu CMD) | `Aplicativo`, `MenuEntregas` | Interação com o usuário no terminal, acréscimo de locais e ligações após o carregamento, acionamento dos algoritmos e formatação das saídas e mensagens de erro. |

Além dessas camadas de produção, o pacote `testes` reúne os testes automatizados das estruturas, dos algoritmos, do leitor de arquivos e do menu (seção 3.4).

```text
          +-------------------------------------------+
          |  app      Aplicativo, MenuEntregas        |   apresentação
          +-------------------------------------------+
               |                   |             |
               v                   |             |
  +---------------------------+    |             |
  |  leitura  LeitorGrafo     |    |             |   leitura e validação
  +---------------------------+    |             |
               |                   |             |
               v                   v             |
          +-------------------------------------------+
          |  grafos   Grafo, Rota, CaixeiroViajante,  |   biblioteca de grafos
          |           Dijkstra                        |
          +-------------------------------------------+
                                   |             |
                                   v             v
          +-------------------------------------------+
          |  colecao  IColecao, ListaEncadeada, No    |   estruturas básicas
          +-------------------------------------------+
```

O fluxo de dependências é unidirecional (as setas indicam "depende de"):

- `app` depende de `leitura`, `grafos` e `colecao` (para percorrer a cópia dos vértices retornada pelo grafo).
- `leitura` depende apenas de `grafos`.
- `grafos` depende apenas de `colecao`.
- `colecao` não depende de nenhum outro pacote do projeto.

Dessa forma, nenhuma classe de `grafos` faz leitura de arquivo nem imprime mensagens no console, e nenhuma classe de `leitura` conhece o menu. Todo o aplicativo continua sem utilizar listas ou árvores da biblioteca padrão do Java (`java.util.List`, `java.util.Set` ou `java.util.Map`).

### 3.2. Camada de leitura e validação (`leitura`)

A classe `LeitorGrafo` lê arquivos de texto codificados em UTF-8 no formato CSV separado por ponto e vírgula (`;`), seguindo a estrutura:

- `VERTICE;nome` - cadastra um local no grafo.
- `ARESTA;origem;destino;peso` - cadastra uma ligação não direcionada com distância em quilômetros.

O método `LeitorGrafo.carregar(String caminhoArquivo)` valida o caminho informado (rejeitando caminhos vazios, inválidos ou diretórios e propagando `FileNotFoundException` quando o arquivo não existe) e delega a interpretação linha a linha para `LeitorGrafo.carregar(BufferedReader leitor)`. Essa sobrecarga facilita a reutilização e os testes automatizados sem depender apenas de arquivos físicos.

Durante a leitura, o leitor:

1. Remove um eventual marcador BOM (`﻿`) na primeira linha e ignora linhas em branco.
2. Monta o grafo com `String.CASE_INSENSITIVE_ORDER`, garantindo que nomes iguais com diferenças de maiúsculas e minúsculas representem o mesmo local.
3. Valida cada registro com `split(";", -1)`, rejeitando colunas ausentes ou excedentes (por exemplo, nomes contendo ponto e vírgula).
4. Impede locais com nome vazio ou duplicado.
5. Para arestas, exige ponto decimal no peso (rejeitando vírgula com mensagem orientativa), número finito e não negativo, extremos diferentes (sem laços), declaração prévia dos vértices e ausência de ligação duplicada.
6. Rejeita arquivos sem nenhum local cadastrado.

Qualquer problema de formato ou consistência lança `ArquivoInvalidoException`, informando o número da linha e o motivo exato do erro. Caso um carregamento falhe no aplicativo, o mapa que já estava carregado em memória é preservado sem alterações.

### 3.3. Camada de apresentação (`app`)

A classe `Aplicativo` é o ponto de entrada (`main`) e instancia `MenuEntregas` conectado a `System.in` e `System.out`. Opcionalmente, aceita o caminho de um arquivo CSV como primeiro argumento de linha de comando para carregá-lo logo na abertura.

A classe `MenuEntregas` recebe `Scanner` e `PrintStream` no construtor, desacoplando a lógica do menu da entrada e saída padrão - o que permite executar testes de integração simulando comandos pelo menu. Suas responsabilidades são:

- Manter o grafo ativo em memória e exibir no topo de cada iteração o resumo atual (quantidade de locais, quantidade de ligações e arquivo carregado).
- Permitir carregar um arquivo CSV a qualquer momento (retirando aspas externas automaticamente quando o usuário cola caminhos do Windows).
- Permitir acrescentar novos locais e novas ligações após o carregamento do arquivo, validando duplicidades, nomes vazios, uso de ponto e vírgula, extremos inexistentes, laços e distâncias inválidas.
- Exibir a lista de locais e ligações cadastrados com suas respectivas distâncias.
- Executar o caminhamento em largura (`Grafo.caminharEmLargura`), deixando claro que a ordem mostra alcance e não minimiza distâncias.
- Executar a **rota completa** (`CaixeiroViajante.calcular`), solicitando a loja de partida e exibindo a sequência completa de entregas, cada trecho com sua distância, a indicação da volta à loja e a distância total.
- Executar a **entrega expressa** (`Dijkstra.calcular`), solicitando origem e destino e exibindo o menor caminho, os trechos e a distância total - sem aplicar o limite de 10 locais.
- Tratar todas as exceções e casos de contorno com mensagens claras para o usuário: arquivo inválido ou ausente, local inexistente, ausência de rota e limite de locais na rota completa.

### 3.4. Testes automatizados (`testes`)

Os testes não usam bibliotecas externas: cada classe tem um `main` com verificações `assert` e deve ser executada com a opção `-ea`. Sem essa opção, o próprio teste interrompe a execução avisando que as asserções estão desligadas.

| Classe | Camada | O que verifica |
|---|---|---|
| `TesteLista` | `colecao` | Lista ordenada e não ordenada, busca, remoção, contador, `toString` e percurso com `Iterator`. |
| `TesteGrafo` | `grafos` | Vértices sem repetição, arestas nos dois sentidos, laços, repetições, pesos inválidos e caminhamento em largura. |
| `TesteCaixeiroViajante` | `grafos` | Menor ciclo (80 no exemplo), ausência de rota, casos com 1 e 2 locais, poda e limite de 10 locais. |
| `TesteDijkstra` | `grafos` | Caminho indireto menor que o direto, relaxamento em etapas, destino inalcançável e grafos com mais de 10 locais. |
| `TesteLeitorGrafo` | `leitura` | Arquivo de exemplo, BOM, linhas em branco e cada formato inválido com o número da linha. |
| `TesteAplicativo` | `app` | Fluxo completo pelo menu, inclusão de local e ligação, erros e limite de locais. |
| `TesteIntegracao` | todas | Quatro cenários completos pelo menu com os arquivos da pasta `dados/` (seção 4.5): mapa de 10 locais, mapa de 16 locais, inclusão de locais após a leitura e arquivo inválido. |

Em `TesteIntegracao`, todos os menores caminhos verificados são únicos, então a sequência esperada não depende da ordem em que os vizinhos são explorados. Na rota completa, que sempre admite o mesmo ciclo nos dois sentidos, o teste aceita qualquer um deles.

## 4. Manual de uso do sistema

### 4.1. Requisitos

- **JDK 11 ou superior** para compilação (o script gera bytecode compatível com Java 8 ou superior por meio da opção `--release 8`).
- **JRE/JDK 8 ou superior** para execução.
- Caso `javac` não esteja configurado no `PATH`, defina a variável de ambiente `JAVA_HOME` apontando para a pasta do JDK.

### 4.2. Como compilar

No **CMD** do Windows, dentro da pasta raiz do projeto (`tpa-trabalho3-grafos`), execute:

```bat
powershell -NoProfile -ExecutionPolicy Bypass -File .\compilar.ps1
```

No **PowerShell**, o comando pode ser chamado diretamente:

```powershell
./compilar.ps1
```

O script `compilar.ps1` localiza todos os arquivos `.java` dentro de `src/` e compila para o diretório `bin/` com codificação UTF-8 e verificação estrita de avisos (`-Xlint:all,-options`).

### 4.3. Como executar o aplicativo e os testes

Para abrir o aplicativo interativo no CMD ou PowerShell:

```bat
java -cp bin app.Aplicativo
```

Também é possível informar um arquivo CSV diretamente na inicialização para já abrir o menu com o mapa carregado:

```bat
java -cp bin app.Aplicativo dados/entregas_serra.csv
```

Para executar os testes automatizados (o parâmetro `-ea` habilita as asserções `assert`), a partir da pasta raiz do projeto:

```bat
java -ea -cp bin testes.TesteLista
java -ea -cp bin testes.TesteGrafo
java -ea -cp bin testes.TesteCaixeiroViajante
java -ea -cp bin testes.TesteDijkstra
java -ea -cp bin testes.TesteLeitorGrafo
java -ea -cp bin testes.TesteAplicativo
java -ea -cp bin testes.TesteIntegracao
```

### 4.4. Formato do arquivo de entrada (CSV)

O arquivo de entrada deve ser salvo em **UTF-8**, utilizando ponto e vírgula (`;`) como separador e ponto (`.`) como separador decimal. Os vértices devem ser declarados antes das arestas que os referenciam, e os nomes dos locais não podem conter ponto e vírgula. O arquivo não aceita linhas de comentário.

Exemplo disponível em `dados/exemplo_entregas.csv`:

```csv
VERTICE;Loja
VERTICE;A
VERTICE;B
VERTICE;C
ARESTA;Loja;A;10
ARESTA;Loja;B;15
ARESTA;Loja;C;20
ARESTA;A;B;35
ARESTA;A;C;25
ARESTA;B;C;30
```

Cada linha `ARESTA` cria uma ligação bidirecional entre os dois locais informados. Recomenda-se evitar acentos nos nomes dos locais: dependendo da configuração do console do Windows, um nome acentuado digitado no menu pode não corresponder ao mesmo nome lido do arquivo UTF-8.

### 4.5. Arquivos de exemplo e resultados esperados

A pasta `dados/` contém cinco arquivos prontos para testar o sistema. Os arquivos `entregas_serra*.csv` usam nomes de bairros do município da Serra/ES, mas as distâncias são aproximações ilustrativas criadas para os testes, e não medições reais. Todos os resultados abaixo foram calculados de forma independente (força bruta e Floyd-Warshall) e conferidos com a saída do aplicativo em `TesteIntegracao`.

| Arquivo | Conteúdo | O que demonstra | Resultado esperado |
|---|---|---|---|
| `exemplo_entregas.csv` | 4 locais, 6 ligações | Caso pequeno de referência | Rota completa a partir de `Loja`: **80 km**. Expressa `A` → `B`: **25 km** passando pela `Loja`. |
| `entregas_serra.csv` | Loja e 9 bairros (10 locais), 17 ligações | Cenário realista no limite da busca exata | Rota completa a partir de `Loja`: **52 km**. Expressas: `Serra Sede` → `Manguinhos` **22.1 km**; `Jacaraipe` → `Valparaiso` **10.7 km**; `Loja` → `Novo Horizonte` **8.2 km** (não há ligação direta). |
| `entregas_serra_ampliado.csv` | 16 locais, 28 ligações | Mapa acima do limite de 10 locais | Opção 6 recusada, com orientação para usar a opção 7. Expressas: `Serra Sede` → `Bicanga` **20.3 km**; `Nova Almeida` → `Bicanga` **18 km**. |
| `entregas_sem_rota_completa.csv` | 6 locais, 4 ligações (uma árvore e um local isolado) | Ausência de rota e inclusão de locais após a leitura | Opção 6: não existe rota completa. Expressa `Loja` → `Sitio Isolado`: não existe rota. Depois das inclusões da seção 4.7.3: rota completa de **29.5 km**. |
| `exemplo_invalido.csv` | Distância escrita com vírgula na linha 5 | Validação do arquivo | `Erro: arquivo invalido - Linha 5: distancia invalida '3,5'. Use ponto decimal (ex.: 12.5).` O mapa anterior é mantido. |

### 4.6. Guia das opções do menu

Ao iniciar `app.Aplicativo`, o terminal apresenta o estado atual do mapa e as seguintes opções:

```text
----------------------------------------------
Mapa atual: 4 local(is), 6 ligacao(oes) | Arquivo: dados/exemplo_entregas.csv
----------------------------------------------
1 - Carregar arquivo CSV
2 - Listar locais e ligacoes
3 - Adicionar novo local
4 - Adicionar nova ligacao
5 - Exibir caminhamento em largura (BFS)
6 - Calcular rota completa de entregas (Caixeiro Viajante)
7 - Calcular entrega expressa entre dois locais (Dijkstra)
0 - Sair
```

Os nomes dos locais podem ser digitados sem diferenciar maiúsculas de minúsculas (`loja` e `Loja` são o mesmo local); as respostas mostram o nome como foi cadastrado.

- **1 - Carregar arquivo CSV**: solicita o caminho do arquivo (por exemplo, `dados/exemplo_entregas.csv`), valida todas as linhas e substitui o mapa atual em memória. Se o arquivo for inválido ou não existir, exibe o motivo e mantém o mapa anterior.
- **2 - Listar locais e ligacoes**: mostra todos os locais cadastrados e todas as ligações diretas com suas distâncias em quilômetros.
- **3 - Adicionar novo local**: cadastra um novo vértice no mapa atual após o carregamento do arquivo, rejeitando nomes vazios, duplicados ou com ponto e vírgula.
- **4 - Adicionar nova ligacao**: solicita origem, destino e distância em quilômetros, cadastrando a aresta nos dois sentidos entre dois locais já existentes. No menu, a distância pode ser digitada com ponto ou vírgula (`3.5` ou `3,5`); no arquivo CSV, apenas com ponto.
- **5 - Exibir caminhamento em largura (BFS)**: solicita um local de partida e mostra a lista de locais alcançáveis a partir dele, na ordem visitada pela fila.
- **6 - Calcular rota completa de entregas (Caixeiro Viajante)**: solicita a loja de partida e encontra o menor ciclo que visita todos os locais cadastrados uma vez e retorna à loja. Disponível para mapas com até **10 locais** (incluindo a loja).
- **7 - Calcular entrega expressa entre dois locais (Dijkstra)**: solicita um local de origem e um de destino e mostra o menor caminho entre eles, podendo passar por locais intermediários se o trajeto indireto for menor. Não possui o limite de 10 locais.
- **0 - Sair**: encerra o programa.

### 4.7. Exemplos de uso

#### 4.7.1. Arquivo de referência (`exemplo_entregas.csv`)

- **Rota completa (opção 6, loja `Loja`)**:

```text
=== Rota Completa de Entregas ===
Loja de partida: Loja
Sequencia de entregas (com volta a loja): Loja -> A -> C -> B -> Loja
Trechos:
  Loja -> A (10 km)
  A -> C (25 km)
  C -> B (30 km)
  B -> Loja (15 km) [volta a loja]
Distancia total: 80 km
```

*(O percurso inverso `Loja -> B -> C -> A -> Loja` também possui distância total de 80 km e é igualmente ótimo.)*

- **Entrega expressa (opção 7, origem `A`, destino `B`)**:

```text
=== Entrega Expressa (Menor Caminho) ===
Origem: A | Destino: B
Menor caminho: A -> Loja -> B
Trechos:
  A -> Loja (10 km)
  Loja -> B (15 km)
Distancia total: 25 km
```

Nesse exemplo, a ligação direta `A <-> B` custa 35 km, mas o algoritmo de Dijkstra identifica que passar pela `Loja` reduz a distância para 25 km.

- **Caminhamento em largura (opção 5, partida `Loja`)**:

```text
Caminhamento em largura a partir de 'Loja':
Locais alcancaveis: [Loja, C, B, A]
(O caminhamento em largura verifica alcance, sem minimizar distancias.)
```

#### 4.7.2. Entregas na Serra (`entregas_serra.csv`)

Com `java -cp bin app.Aplicativo dados/entregas_serra.csv`, a opção 6 com a loja `Loja` calcula a rota do dia pelos 9 bairros:

```text
=== Rota Completa de Entregas ===
Loja de partida: Loja
Sequencia de entregas (com volta a loja): Loja -> Colina de Laranjeiras -> Serra Sede -> Barcelona -> Feu Rosa -> Jacaraipe -> Manguinhos -> Carapina -> Novo Horizonte -> Valparaiso -> Loja
Trechos:
  Loja -> Colina de Laranjeiras (2.5 km)
  Colina de Laranjeiras -> Serra Sede (9 km)
  Serra Sede -> Barcelona (8.3 km)
  Barcelona -> Feu Rosa (2.9 km)
  Feu Rosa -> Jacaraipe (4.2 km)
  Jacaraipe -> Manguinhos (6.7 km)
  Manguinhos -> Carapina (7.5 km)
  Carapina -> Novo Horizonte (2.7 km)
  Novo Horizonte -> Valparaiso (5 km)
  Valparaiso -> Loja (3.2 km) [volta a loja]
Distancia total: 52 km
```

Se surgir um pedido urgente entre `Serra Sede` e `Manguinhos`, a opção 7 encontra um caminho de 22.1 km por `Barcelona`, `Feu Rosa` e `Jacaraipe`, sem passar pela loja:

```text
=== Entrega Expressa (Menor Caminho) ===
Origem: Serra Sede | Destino: Manguinhos
Menor caminho: Serra Sede -> Barcelona -> Feu Rosa -> Jacaraipe -> Manguinhos
Trechos:
  Serra Sede -> Barcelona (8.3 km)
  Barcelona -> Feu Rosa (2.9 km)
  Feu Rosa -> Jacaraipe (4.2 km)
  Jacaraipe -> Manguinhos (6.7 km)
Distancia total: 22.1 km
```

#### 4.7.3. Acrescentar locais e ligações depois da leitura do arquivo

O arquivo `entregas_sem_rota_completa.csv` descreve ruas sem retorno: a partir da `Loja` só se chega aos bairros passando de novo pelo `Centro`, e o `Sitio Isolado` não tem nenhuma ligação. Por isso a opção 6 responde que não existe rota completa e a opção 7 de `Loja` até `Sitio Isolado` responde que não existe rota.

Sem recarregar o arquivo, o usuário cadastra um novo cliente e as ligações que faltavam:

| Opção | Valores digitados | Resposta do sistema |
|---|---|---|
| 3 | `Vila Nova` | `Local 'Vila Nova' adicionado com sucesso. Total de locais: 7.` |
| 4 | `Distrito Industrial`, `Sitio Isolado`, `5` | `Ligacao adicionada: Distrito Industrial <-> Sitio Isolado (5 km).` |
| 4 | `Sitio Isolado`, `Vila Nova`, `4` | `Ligacao adicionada: Sitio Isolado <-> Vila Nova (4 km).` |
| 4 | `Vila Nova`, `Bairro Norte`, `3,5` | `Ligacao adicionada: Vila Nova <-> Bairro Norte (3.5 km).` |
| 4 | `Bairro Norte`, `Loja`, `6` | `Ligacao adicionada: Bairro Norte <-> Loja (6 km).` |

O cabeçalho do menu passa a mostrar `Mapa atual: 7 local(is), 8 ligacao(oes)`, e as mesmas opções agora encontram resposta:

```text
=== Rota Completa de Entregas ===
Loja de partida: Loja
Sequencia de entregas (com volta a loja): Loja -> Centro -> Bairro Sul -> Distrito Industrial -> Sitio Isolado -> Vila Nova -> Bairro Norte -> Loja
Trechos:
  Loja -> Centro (3 km)
  Centro -> Bairro Sul (2 km)
  Bairro Sul -> Distrito Industrial (6 km)
  Distrito Industrial -> Sitio Isolado (5 km)
  Sitio Isolado -> Vila Nova (4 km)
  Vila Nova -> Bairro Norte (3.5 km)
  Bairro Norte -> Loja (6 km) [volta a loja]
Distancia total: 29.5 km

=== Entrega Expressa (Menor Caminho) ===
Origem: Loja | Destino: Sitio Isolado
Menor caminho: Loja -> Bairro Norte -> Vila Nova -> Sitio Isolado
Trechos:
  Loja -> Bairro Norte (6 km)
  Bairro Norte -> Vila Nova (3.5 km)
  Vila Nova -> Sitio Isolado (4 km)
Distancia total: 13.5 km
```

As inclusões ficam apenas na memória: o arquivo CSV não é alterado.

### 4.8. Mensagens de validação e tratamento de erros

O aplicativo informa claramente ao usuário os principais cenários de erro sem encerrar abruptamente:

| Situação | Comportamento do aplicativo |
|---|---|
| **Arquivo inexistente ou inválido** | Exibe `Erro ao abrir/ler o arquivo` ou `Erro: arquivo invalido - Linha N: ...` indicando exatamente a linha e o problema encontrado (tipo desconhecido, vírgula decimal, peso negativo, local duplicado ou vértice não declarado antes da aresta). O mapa carregado anteriormente continua em uso. |
| **Local inexistente** | Ao adicionar ligação, pedir caminhamento em largura, rota completa ou entrega expressa com um nome ausente do grafo, exibe `Erro: local inexistente no mapa: '...'`. |
| **Ausência de rota** | Quando não existe ciclo completo passando por todos os locais com volta à loja, ou quando não há caminho entre origem e destino na entrega expressa, informa explicitamente que não existe rota para os dados cadastrados. |
| **Limite de locais excedido** | Se o mapa possuir mais de 10 locais e o usuário acionar a opção 6, o aplicativo bloqueia a busca exata com mensagem explicando o limite de 10 locais e orienta o uso da opção 7 (entrega expressa via Dijkstra), que opera normalmente em grafos maiores. |

## 5. Desenvolvimento do trabalho pela equipe

### 5.1. Divisão do trabalho

A divisão abaixo foi levantada a partir do histórico de commits do repositório e do planejamento registrado no `README.md`.

| Integrante | Biblioteca (`colecao`, `grafos`) | Aplicativo (`leitura`, `app`, `dados`) | Testes | Relatório e apoio |
|---|---|---|---|---|
| **Bernardo Simão Rosa** (GitHub `bs20242`) | Adaptação de `IColecao`, `ListaEncadeada` e `No` do Trabalho 2 (contador e `Iterable`); `Grafo` (listas de adjacência, inclusão de vértices e arestas, caminhamento em largura, matriz de pesos); `Rota`; `CaixeiroViajante` (*backtracking* com poda); `Dijkstra` | Arquivo `dados/exemplo_entregas.csv`; script `compilar.ps1` | `TesteLista`, `TesteGrafo`, `TesteCaixeiroViajante`, `TesteDijkstra` | Seções 1 e 2; `README.md`; criação do repositório |
| **Matheus Abreu** (GitHub `MatthewNF06`) | - | Camada `leitura` (`LeitorGrafo`, `ArquivoInvalidoException`); camada `app` (`Aplicativo`, `MenuEntregas`) | `TesteLeitorGrafo`, `TesteAplicativo` | Seções 3 e 4 |
| **Levi Monteiro** | Revisão e complementação dos comentários e Javadoc de todas as classes, sem alteração de lógica; depois, troca da matriz de pesos pelas listas de adjacência no `Dijkstra` (`Grafo.preencherAdjacencia`) | Arquivos `entregas_serra.csv`, `entregas_serra_ampliado.csv`, `entregas_sem_rota_completa.csv` e `exemplo_invalido.csv`, com os resultados esperados | `TesteIntegracao` (testes de integração pelo menu) | Seção 5; atualização das seções 1 a 4 e do manual; consolidação do relatório final em PDF |

Linha do tempo das entregas no repositório:

| Data | Integrante | Entrega |
|---|---|---|
| 16/11/2026 | Bernardo | Biblioteca de grafos, Caixeiro Viajante, testes e primeira versão das seções 1 e 2. |
| 21/11/2026 | Bernardo | Algoritmo de Dijkstra (entrega expressa), poda no Caixeiro Viajante e testes. |
| 28/11/2026 | Matheus | Leitor de CSV, menu no CMD, testes do leitor e do menu, seções 3 e 4. |
| 30/11/2026 | Levi | Arquivos de exemplo, teste de integração, comentários, seção 5, relatório final e redução da memória do Dijkstra. |

### 5.2. Repositório

O código-fonte, os arquivos de exemplo e este relatório estão em:

**<https://github.com/bs20242/tpa-trabalho3-grafos>**

### 5.3. Uso de LLM no desenvolvimento

O quadro abaixo resume o uso de ferramentas de LLM em cada etapa. A etapa final é detalhada em seguida.

| Etapa | Integrante | Ferramenta(s) | Como foi usada | Resultado obtido |
|---|---|---|---|---|
| Biblioteca e seções 1 e 2 | Bernardo | <mark>[A PREENCHER]</mark> | <mark>[A PREENCHER]</mark> | <mark>[A PREENCHER]</mark> |
| Leitura, menu e seções 3 e 4 | Matheus | <mark>[A PREENCHER]</mark> | <mark>[A PREENCHER]</mark> | <mark>[A PREENCHER]</mark> |
| Finalização e seção 5 | Levi | Claude Code (Anthropic), modelo Claude Opus 5.5, como extensão do VS Code | Diagnóstico do que faltava, arquivos de exemplo, teste de integração, comentários, redação do relatório e análise de desempenho, com verificação por compilação e testes | Itens pendentes concluídos; Dijkstra sem a matriz `V x V`; 7 testes passando; erros da ferramenta encontrados e corrigidos na revisão (ver abaixo) |

**Ferramenta usada na etapa final.** Claude Code é um assistente de programação da Anthropic. Foi usado como extensão do Visual Studio Code, com o modelo Claude Opus 5.5. Nessa forma de uso, a ferramenta trabalha diretamente na pasta do projeto: lê os arquivos, executa comandos (compilação, testes, scripts) e edita arquivos.

**Processo.**

1. *Pedido inicial.* O enunciado em PDF foi enviado junto com o pedido de continuar e finalizar o trabalho sem alterar a estrutura do código.
2. *Diagnóstico.* A ferramenta leu o código, o relatório parcial e o histórico de commits, compilou o projeto e executou os seis testes existentes, que passaram. Comparando o projeto com o enunciado, concluiu que faltavam os itens planejados para o Levi no `README.md`: arquivos de exemplo com resultados esperados, testes de integração pelo menu, a seção 5 e o relatório consolidado. Também apontou que parte das classes tinha poucos comentários, o que o enunciado exige.
3. *Arquivos de exemplo.* Os resultados esperados dos novos arquivos foram calculados por um script auxiliar em Python, independente do código Java: força bruta sobre todas as ordens de visita para a rota completa e Floyd-Warshall para os menores caminhos. O script também confirmou que cada menor caminho usado nos testes é único. Só depois os valores foram comparados com a saída do aplicativo, e coincidiram.
4. *Teste de integração.* `TesteIntegracao` simula um usuário digitando no menu em quatro cenários. Para confirmar que as verificações realmente detectam erros, uma cópia do teste com um valor esperado alterado de propósito (29.6 km em vez de 29.5 km) foi executada e falhou no ponto esperado.
5. *Comentários.* Foram acrescentados comentários e Javadoc em todas as camadas, sem alterar instruções. Para comprovar, o projeto foi compilado sem informações de depuração (`javac -g:none`) antes e depois das alterações e os arquivos `.class` foram comparados por hash SHA-256: as 23 classes existentes ficaram idênticas byte a byte, e a única diferença é a nova classe `TesteIntegracao`.
6. *Relatório.* A ferramenta redigiu a seção 5, atualizou os trechos das seções 1 a 4 que ainda se referiam a etapas futuras, acrescentou ao manual os novos arquivos e exemplos (com saídas copiadas de execuções reais do aplicativo) e gerou este PDF.
7. *Análise de desempenho.* Com o trabalho finalizado, foi pedida uma análise do código do ponto de vista da disciplina. A ferramenta mediu tempo e memória em grafos em forma de grade e apontou uma incoerência: o grafo usa listas de adjacência, mas o `Dijkstra` convertia tudo para a matriz `V x V`, o que esgotava 1 GB de memória com cerca de 20 mil locais (seção 2.4). A primeira sugestão foi um Dijkstra com fila de prioridade; por ser uma mudança maior, foi pedida uma alternativa mais simples, que manteve a estrutura do código: o método `Grafo.preencherAdjacencia` e um relaxamento que percorre só os vizinhos reais. Diferentemente do passo 5, esta alteração muda instruções. Por isso, além dos sete testes, que passaram sem modificação, a nova versão foi comparada com a anterior em 400 grafos aleatórios com pesos inteiros de 0 a 3, escolhidos para provocar muitos empates: as rotas foram idênticas em todos os 139.313 pares de origem e destino.

**Resultados.** Os sete testes automatizados passam e a compilação com `-Xlint:all` não gera avisos. A saída da ferramenta também teve erros, que foram encontrados na revisão: em quatro métodos, o novo Javadoc ficou duplicado com o comentário que já existia e precisou ser unificado; e um comando de terminal para inserir comentários nos testes não alterou nenhum arquivo, o que só foi percebido ao conferir o resultado. Esses casos mostram que a saída de um LLM precisa ser conferida por compilação, testes e leitura do código antes de ser aceita.
