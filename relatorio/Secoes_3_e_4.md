## 3. Arquitetura do aplicativo

### 3.1. Organização em camadas

Para manter a biblioteca de grafos independente da interface com o usuário e do formato de entrada, o código-fonte em `src/` foi organizado em quatro pacotes com responsabilidades separadas:

| Pacote | Camada | Classes principais | Responsabilidade |
|---|---|---|---|
| `colecao` | Estruturas básicas | `IColecao`, `ListaEncadeada`, `No` | Lista encadeada genérica reaproveitada dos trabalhos anteriores, utilizada internamente pelo grafo e pelas rotas. |
| `grafos` | Biblioteca de grafos | `Grafo`, `Rota`, `CaixeiroViajante`, `Dijkstra` | Representação do grafo por listas de adjacência, caminhamento em largura, busca exata da rota completa e menor caminho entre dois locais. |
| `leitura` | Leitura e validação de dados | `LeitorGrafo`, `ArquivoInvalidoException` | Leitura de arquivos CSV em UTF-8, validação sintática e semântica das linhas e construção do objeto `Grafo<String>`. |
| `app` | Apresentação (menu CMD) | `Aplicativo`, `MenuEntregas` | Interação com o usuário no terminal, acréscimo de locais e ligações após o carregamento, acionamento dos algoritmos e formatação das saídas e mensagens de erro. |

Além dessas camadas de produção, o pacote `testes` reúne os testes automatizados das estruturas, dos algoritmos, do leitor de arquivos e do menu.

O fluxo de dependências é unidirecional:

- `app` depende de `leitura`, `grafos` e `colecao` (para percorrer a cópia dos vértices retornada pelo grafo).
- `leitura` depende apenas de `grafos`.
- `grafos` depende apenas de `colecao`.
- `colecao` não depende de nenhum outro pacote do projeto.

Dessa forma, nenhuma classe de `grafos` faz leitura de arquivo nem imprime mensagens no console, e nenhuma classe de `leitura` conhece o menu. Todo o aplicativo continua sem utilizar listas ou árvores da biblioteca padrão do Java (`java.util.List`, `java.util.Set` ou `java.util.Map`).

### 3.2. Camada de leitura e validação (`leitura`)

A classe `LeitorGrafo` lê arquivos de texto codificados em UTF-8 no formato CSV separado por ponto e vírgula (`;`), seguindo a estrutura:

- `VERTICE;nome` — cadastra um local no grafo.
- `ARESTA;origem;destino;peso` — cadastra uma ligação não direcionada com distância em quilômetros.

O método `LeitorGrafo.carregar(String caminhoArquivo)` valida o caminho informado (rejeitando caminhos vazios, inválidos ou diretórios e propagando `FileNotFoundException` quando o arquivo não existe) e delega a interpretação linha a linha para `LeitorGrafo.carregar(BufferedReader leitor)`. Essa sobrecarga facilita a reutilização e os testes automatizados sem depender apenas de arquivos físicos.

Durante a leitura, o leitor:

1. Remove um eventual marcador BOM (`\uFEFF`) na primeira linha e ignora linhas em branco.
2. Monta o grafo com `String.CASE_INSENSITIVE_ORDER`, garantindo que nomes iguais com diferenças de maiúsculas e minúsculas representem o mesmo local.
3. Valida cada registro com `split(";", -1)`, rejeitando colunas ausentes ou excedentes (por exemplo, nomes contendo ponto e vírgula).
4. Impede locais com nome vazio ou duplicado.
5. Para arestas, exige ponto decimal no peso (rejeitando vírgula com mensagem orientativa), número finito e não negativo, extremos diferentes (sem laços), declaração prévia dos vértices e ausência de ligação duplicada.
6. Rejeita arquivos sem nenhum local cadastrado.

Qualquer problema de formato ou consistência lança `ArquivoInvalidoException`, informando o número da linha e o motivo exato do erro. Caso um carregamento falhe no aplicativo, o mapa que já estava carregado em memória é preservado sem alterações.

### 3.3. Camada de apresentação (`app`)

A classe `Aplicativo` é o ponto de entrada (`main`) e instancia `MenuEntregas` conectado a `System.in` e `System.out`. Opcionalmente, aceita o caminho de um arquivo CSV como primeiro argumento de linha de comando para carregá-lo logo na abertura.

A classe `MenuEntregas` recebe `Scanner` e `PrintStream` no construtor, desacoplando a lógica do menu da entrada e saída padrão — o que permite executar testes de integração simulando comandos pelo menu. Suas responsabilidades são:

- Manter o grafo ativo em memória e exibir no topo de cada iteração o resumo atual (quantidade de locais, quantidade de ligações e arquivo carregado).
- Permitir carregar um arquivo CSV a qualquer momento (retirando aspas externas automaticamente quando o usuário cola caminhos do Windows).
- Permitir acrescentar novos locais e novas ligações após o carregamento do arquivo, validando duplicidades, nomes vazios, uso de ponto e vírgula, extremos inexistentes, laços e distâncias inválidas.
- Exibir a lista de locais e ligações cadastrados com suas respectivas distâncias.
- Executar o caminhamento em largura (`Grafo.caminharEmLargura`), deixando claro que a ordem mostra alcance e não minimiza distâncias.
- Executar a **rota completa** (`CaixeiroViajante.calcular`), solicitando a loja de partida e exibindo a sequência completa de entregas, cada trecho com sua distância, a indicação da volta à loja e a distância total.
- Executar a **entrega expressa** (`Dijkstra.calcular`), solicitando origem e destino e exibindo o menor caminho, os trechos e a distância total — sem aplicar o limite de 10 locais.
- Tratar todas as exceções e casos de contorno com mensagens claras para o usuário: arquivo inválido ou ausente, local inexistente, ausência de rota e limite de locais na rota completa.

---

## 4. Compilação, execução e guia de uso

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
java -cp bin app.Aplicativo dados/exemplo_entregas.csv
```

Para executar os testes automatizados (o parâmetro `-ea` habilita as asserções `assert`):

```bat
java -ea -cp bin testes.TesteLista
java -ea -cp bin testes.TesteGrafo
java -ea -cp bin testes.TesteCaixeiroViajante
java -ea -cp bin testes.TesteDijkstra
java -ea -cp bin testes.TesteLeitorGrafo
java -ea -cp bin testes.TesteAplicativo
```

### 4.4. Formato do arquivo de entrada (CSV)

O arquivo de entrada deve ser salvo em **UTF-8**, utilizando ponto e vírgula (`;`) como separador e ponto (`.`) como separador decimal. Os vértices devem ser declarados antes das arestas que os referenciam, e os nomes dos locais não podem conter ponto e vírgula.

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

Cada linha `ARESTA` cria uma ligação bidirecional entre os dois locais informados.

### 4.5. Guia das opções do menu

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

1. **Carregar arquivo CSV**: solicita o caminho do arquivo (por exemplo, `dados/exemplo_entregas.csv`), valida todas as linhas e substitui o mapa atual em memória. Se o arquivo for inválido ou não existir, exibe o motivo e mantém o mapa anterior.
2. **Listar locais e ligacoes**: mostra todos os locais cadastrados e todas as ligações diretas com suas distâncias em quilômetros.
3. **Adicionar novo local**: cadastra um novo vértice no mapa atual após o carregamento do arquivo, rejeitando nomes vazios, duplicados ou com ponto e vírgula.
4. **Adicionar nova ligacao**: solicita origem, destino e distância em quilômetros, cadastrando a aresta nos dois sentidos entre dois locais já existentes.
5. **Exibir caminhamento em largura (BFS)**: solicita um local de partida e mostra a lista de locais alcançáveis a partir dele, na ordem visitada pela fila.
6. **Calcular rota completa de entregas (Caixeiro Viajante)**: solicita a loja de partida e encontra o menor ciclo que visita todos os locais cadastrados uma vez e retorna à loja. Disponível para mapas com até **10 locais** (incluindo a loja).
7. **Calcular entrega expressa entre dois locais (Dijkstra)**: solicita um local de origem e um de destino e mostra o menor caminho entre eles, podendo passar por locais intermediários se o trajeto indireto for menor. Não possui o limite de 10 locais.
0. **Sair**: encerra o programa.

### 4.6. Exemplos de uso

Considerando o arquivo `dados/exemplo_entregas.csv` já carregado:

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

### 4.7. Mensagens de validação e tratamento de erros

O aplicativo informa claramente ao usuário os principais cenários de erro sem encerrar abruptamente:

| Situação | Comportamento do aplicativo |
|---|---|
| **Arquivo inexistente ou inválido** | Exibe `Erro ao abrir/ler o arquivo` ou `Erro: arquivo invalido - Linha N: ...` indicando exatamente a linha e o problema encontrado (tipo desconhecido, vírgula decimal, peso negativo, local duplicado ou vértice não declarado antes da aresta). |
| **Local inexistente** | Ao adicionar ligação, pedir caminhamento em largura, rota completa ou entrega expressa com um nome ausente do grafo, exibe `Erro: local inexistente no mapa: '...'`. |
| **Ausência de rota** | Quando não existe ciclo completo passando por todos os locais com volta à loja, ou quando não há caminho entre origem e destino na entrega expressa, informa explicitamente que não existe rota para os dados cadastrados. |
| **Limite de locais excedido** | Se o mapa possuir mais de 10 locais e o usuário acionar a opção 6, o aplicativo bloqueia a busca exata com mensagem explicando o limite de 10 locais e orienta o uso da opção 7 (entrega expressa via Dijkstra), que opera normalmente em grafos maiores. |
