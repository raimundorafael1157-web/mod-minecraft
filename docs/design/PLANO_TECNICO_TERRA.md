# Plano técnico da Terra

Só planejamento: nada aqui foi implementado nem medido. Fonte principal: `Atlas_Terra_Ilustrado.pdf` (páginas citadas como p. N).
Complementos: `Terra_01` (vale) e `Terra_02` (serra e vila). O duelo na arena simples continua funcionando durante todo o trabalho.

> **Atualização de 22/12/2026.** O lote 03 trouxe um protótipo pronto em pacote de dados (`izlab:continua`), com 15 biomas extensos que
> se repetem, em vez de uma única ocorrência de cada região. O lote 06 trouxe 12 locais únicos por mundo. Essa direção passa a valer
> onde contradisser o texto abaixo.
>
> Testado em servidor Forge 47.4.32 com semente 8282: o pacote carrega sem erros e os 15 biomas são encontrados com `/locate`.
> Os 10 marcos saem com `"size": 0`, e com esse valor o jogo não coloca nenhuma peça (seis buscados, nenhum encontrado).
> Com `"size": 1`, em mundo novo, `/locate` encontra os 10. O que se viu no jogo está na seção 10.

## 1. Recomendação

Uma **dimensão própria** (`<mod>:earth`) com um **`ChunkGenerator` próprio em Java**, que consulta um **plano de regiões** calculado
a partir da semente. O terreno marcante (agulhas, arco, mesas, caldeira) é forma calculada pelo gerador. Os prédios são estruturas
do Minecraft. A vegetação são *features* próprias, colocadas por último.

A razão é a natureza do atlas: ele não pede paisagens parecidas com uma descrição. Pede medidas exatas, dez regiões ligadas numa ordem
e espaços livres garantidos. Isso exige decidir o mapa antes de gerar o primeiro bloco.

## 2. Opções comparadas

| Opção | A favor | Contra |
|---|---|---|
| **A. Só JSON:** `minecraft:noise`, ruído e `multi_noise` | Pouco código; usa o caminho mais testado do jogo | O ruído não garante campo de 72 × 72, vão de 16 nem ligação entre duas regiões. Biomas aparecem por clima, não por rota |
| **B. `ChunkGenerator` próprio** *(recomendada)* | Medidas exatas; água e rotas planejadas; testável sem abrir o jogo | Mais código: altura, superfície, água, biomas e consultas de altura são nossa responsabilidade |
| **C. Gerador de ruído com `DensityFunction` e `BiomeSource` próprios** | Reaproveita superfície e aquíferos | O ruído costuma ser calculado em células e interpolado, o que borra bordas exatas. A água continua difícil de controlar |
| **D. Terreno pronto em moldes ou mundo pré-construído** | Visual controlado à mão | Não varia com a semente (exigido na p. 24), arquivos grandes e emendas visíveis |

Dimensão separada, e não troca do mundo normal: mundos existentes não mudam, os testes são descartáveis e a arena atual já usa esse
caminho. Tornar a Terra o mundo inicial pode vir depois, com um tipo de mundo próprio.

## 3. Como o gerador funciona

### 3.1 Plano de regiões (`EarthPlan`)

Classe pura, sem blocos, no mesmo espírito de `combat/`: recebe a semente e devolve posições, altitudes, rotas e áreas reservadas.
O resultado é imutável e guardado uma vez por semente, porque os chunks são gerados em várias threads. Nenhum chunk pode depender da ordem
em que os outros são gerados.

A ordem segue a p. 2:

1. Costa, altitudes e bacias.
2. Áreas de combate, rotas e portas de entrada (**áreas reservadas**).
3. Leitos e encostas.
4. Água.
5. Estruturas, com nova tentativa em outro ponto se não couberem. A falha registra posição e motivo.
6. Vegetação, que consulta as áreas reservadas e nunca entra nelas.

A semente chega ao gerador em `createState(…, long seed)`, chamado pelo `ChunkMap` antes de gerar chunks.

### 3.2 Etapas do jogo

| Etapa do Minecraft | Uso |
|---|---|
| `createStructures` | Vila, cidade, cais, abrigo e farol nas posições do plano |
| `createBiomes` | `BiomeSource` próprio lendo o plano |
| `fillFromNoise` | Rocha, formas marcantes e água |
| `buildSurface` | Grama, areia, neve, faixas coloridas |
| `applyCarvers` | Vazio: sem cavernas nesta etapa |
| `applyBiomeDecoration` | Construções e, por último, vegetação |

Limites do 1.20.1 a respeitar:

- Uma *feature* só escreve no próprio chunk e nos vizinhos imediatos. Copas largas precisam caber nisso.
- Uma estrutura só é encontrada por chunks a até 8 de distância do chunk inicial. Por isso a cidade de 128 × 128 deve partir do centro.
- `getBaseHeight` e `getBaseColumn` precisam devolver a mesma altura que o terreno gerado, ou as estruturas ficam suspensas.

### 3.3 Altitudes

Proposta: `min_y` 0, altura 320, mar em 63.

| Local | Y | Conta |
|---|---|---|
| Fundo do mar aberto | 15 a 39 | 24 a 48 de profundidade |
| Cidade e porto | 66 | Pouco acima do mar |
| Planícies | 72 | Morros até 86 |
| Lagoa final do bambuzal | 74 | Recebe o rio |
| Rio na vila | 80 | Desce da serra |
| Lago da serra | 82 | |
| Campo do vale | 88 | Torres até 118 e 130 |
| Topo da queda central | 126 | 82 + 44 |
| Topo interno do arco | 140 a 144 | Vão de 14 ou 18 |
| Lago da cordilheira | 150 | |
| Sela e teto da passagem aérea | 186 e 206 | 150 + 36 + 20 |
| Picos | 214 e 238 | 150 + 64 e 150 + 88 |

Sobram 82 blocos acima do pico maior, o que responde à dúvida da p. 14 sobre o teto do mundo.

### 3.4 Mapa inicial e conexões

Posições do centro, com norte para cima (Z negativo). São ponto de partida: a semente varia a costa, o relevo intermediário e desloca as
regiões dentro de uma folga, sem trocar a vizinhança.

| Região | X, Z | Conexões da p. 2 atendidas |
|---|---|---|
| 1. Vale das Agulhas Gêmeas | 0, 0 | Norte: planícies. Leste: serra |
| 2. Serra das Três Quedas e vila | 480, −60 | Vale, bambuzal, cordilheira |
| 3. Deserto das Mesas | 0, −960 | Planícies, região vulcânica |
| 4. Arquipélago Tropical | −960, −520 | Porto, oceano |
| 5. Floresta de Bambu | 330, −360 | Vila, planícies |
| 6. Cordilheira Nevada | 620, −760 | Serra, planícies (trilha alta) |
| 7. Planícies de Combate | 0, −480 | Vale, cidade, deserto, bambuzal, cordilheira |
| 8. Cidade do Oeste | −540, −500 | Planícies, arquipélago |
| 9. Região Vulcânica | −420, −1320 | Deserto, costa oceânica |
| 10. Oceano e farol | −1500, −900 | Arquipélago, costa vulcânica |

A costa fica a oeste. Entre regiões entram **biomas próprios de transição**: rio, margem, praia, mar raso e encosta. Eles são necessários
porque a p. 2 proíbe completar com biomas padrão, e não contam como novas regiões.

### 3.5 Água e lava estáveis

- Usar o fluido `minecraft:water`, com a cor definida por bioma. Os "identificadores próprios" pedidos na serra ficam no bioma e nos blocos do
  leito. Um fluido próprio traria nado, barco, balde e renderização para refazer, sem ganho visual claro.
- Lagos e mar: só blocos-fonte, com fundo e margens sólidos até o nível da água.
- Rio: trechos planos de fontes separados por degraus baixos, para a água não secar nem se espalhar.
- Quedas: fontes na borda, coluna de água caindo gerada pronta e bacia de fontes embaixo.
- Lava: canais 3 abaixo da trilha, paredes sólidas e bacias fechadas, sem encontrar água.
- Verificação automática: nenhum bloco de fluido com ar ao lado ou embaixo fora das quedas previstas.

### 3.6 Blocos, construções e biomas

Começar com blocos comuns do jogo para aprovar forma e escala. Depois trocar pelos próprios: calcário claro e faixa laranja; tronco ocre e
folhas azuladas; colmo gigante, inclusive dourado; arenitos, basalto claro e rocha rubra; paredes, janelas e telhados das cúpulas. A troca
passa por uma tabela única de materiais por região.

As cúpulas são anéis calculados, com diâmetro e cor como parâmetros. Uma só peça serve à vila e à cidade. Interiores usam moldes próprios.
Biomas em JSON, com nomes em `pt_br.json` e `en_us.json`, e sem criaturas do jogo comum até decisão do proprietário.

## 4. Ordem de entrega

Cada etapa termina com relatório no formato da p. 24 e pode ser jogada sozinha.

| # | Entrega | Inclui | Depende de |
|---|---|---|---|
| 0 | Fundação | Dimensão vazia, `EarthPlan`, comando para localizar regiões, verificadores automáticos | Versão 0.1.0 aprovada |
| 1 | **Vale das Agulhas Gêmeas** | Campo de 72 × 72, torres, faixa, riacho, vegetação da borda | 0 |
| 1b | Duelo no vale | Lutar no campo, com a arena simples ainda disponível | 1 |
| 2 | Planícies de Combate | Faixa de 160 × 48; maior teste de troca de chunks | 1 |
| 3 | Serra, só relevo e água | Quedas, lago, rio, arco, trilha | 1 |
| 4 | Vila da Ponte Vermelha | Ponte, cinco prédios, cúpulas reutilizáveis | 3 |
| 5 | Floresta de Bambu | Clareira, fim do rio, saída para as planícies | 2 e 4 |
| 6 | Cordilheira Nevada | Lago, passo, abrigo | 2 e 3 |
| 7 | Deserto das Mesas | Cânion, janela, rampa | 2 |
| 8 | Costa, cidade e porto | Mar raso, distrito, torre | 2 e 4 |
| 9 | Arquipélago Tropical | Ilhas, canal, cais | 8 |
| 10 | Região Vulcânica | Caldeira, lava contida, saída para o litoral | 7 e 8 |
| 11 | Oceano e farol | Mar aberto, ilhas, farol | 9 e 10 |

O plano completo das dez posições já existe na etapa 0. As regiões ainda não feitas aparecem como relevo simples. Cada nova etapa muda o
terreno, então os testes usam **mundo novo** a cada entrega.

**Ponto de atenção da etapa 1b:** hoje `DuelSession` está ligada a `TrainingArena`, com barreiras, limites e proteção contra quebra de blocos.
Será preciso separar "local do duelo" em uma interface e decidir o que acontece quando alguém sai do campo.

## 5. O que cada região exige

| Região | Ponto técnico mais difícil |
|---|---|
| Vale | Nenhum degrau nos 72 × 72; borda que se mistura ao relevo sem invadir a margem |
| Serra e vila | Três quedas na mesma bacia; trilha que se sobe a pé até Y 126; vista livre da ponte ao arco |
| Deserto | Rampa longa: 28 a 52 de subida a 1 por 3 pedem de 84 a 156 blocos, com curvas |
| Arquipélago | Canal de 12 × 4 contínuo entre recifes rasos |
| Bambuzal | Colmos de até 32 com trilha de 4 × 5 livre em todas as curvas |
| Cordilheira | Neve acumulada fora da porta e da trilha; gelo sem buracos |
| Planícies | 160 blocos quase planos cruzando dez chunks sem pausa nem salto |
| Cidade | Maior estrutura; precisa de costa larga ou deve ser omitida com motivo |
| Vulcão | Lava contida ao recarregar; trilha legível sem partículas |
| Oceano | Distância e profundidade; barco e posição preservados ao salvar |

**Degraus.** Um jogador sobe até 0,6 de bloco sem pular. Onde o atlas pede percurso "sem salto manual" (planícies) ou "sem salto" (cidade),
cada desnível de 1 precisa de laje ou escada. Nas trilhas da serra e da cordilheira, degraus de 1 com salto parecem aceitáveis.

## 6. Contradições e lacunas nos documentos

A p. 2 diz que as tabelas prevalecem sobre as imagens. Os itens abaixo continuam em aberto mesmo com essa regra.

| # | Onde | Problema | Proposta |
|---|---|---|---|
| 1 | Cidade, p. 17 e 18 | A praça tem raio 16 e os anéis, raio 11. Sobram 5 blocos por lado, mas a via de voo de 16 deve contornar a torre | Praça de 56 de diâmetro, ou contorno acima dos telhados com 16 livres fora dos anéis |
| 2 | Cidade, p. 18 | A faixa livre de 16 ocupa toda a avenida de 16. Árvores e postes da arte não cabem | Faixa livre a partir de 6 de altura, com decoração mais baixa que isso |
| 3 | Vulcão, p. 20 | A volta é "pela borda", que tem 22 a 36 de altura, mas a lava fica só 3 abaixo da trilha | Volta pelo pé interno da borda, como sugere o corte da página |
| 4 | Serra, p. 6 | O corredor de voo começa 8 acima do rio e tem 16 de largura; o rio tem 10 a 14 e as copas, 10 a 18 | Recuar as copas ao menos 8 do eixo do rio e manter a ponte abaixo de 8 |
| 5 | Vila | `Terra_02` pede a vila "junto ao lago"; o atlas, p. 23, "a jusante do lago" | Vila logo após a saída do lago, atendendo aos dois |
| 6 | Deserto, p. 8 | Janela com base em 18 e altura 16 exige parede acima de 34, mas há mesas de 28 | Janela só na mesa mais alta, de 44 a 52 |
| 7 | Deserto, p. 8 | Curva de raio 18 com leito de 32 quase fecha por dentro, se o raio for medido no centro | Medir os 18 na margem interna |
| 8 | Bambuzal, p. 12 | Clareira de treino de 28 é menor que o campo de duelo de 48 | Só treino livre; duelo completo no vale e nas planícies |
| 9 | Rio | Nasce na serra e passa pelo bambuzal, mas nenhuma ficha diz onde termina | Lagoa fechada no bambuzal |
| 10 | Riacho do vale | Leva "até a mata da serra", sem dizer para que lado corre | Corre do vale para a serra e entra no rio abaixo da vila |
| 11 | Biomas | O atlas tem dez regiões, mas pede praias, rios e fundos próprios | Biomas de transição da seção 3.4 |

Vale e atlas concordam nas medidas principais (48, 72, 42 e 30, vão de 16, riacho de 3 a 5). As alturas livres diferem por região de
propósito: 40 no vale e 48 nas planícies.

## 7. Riscos

| Risco | Efeito | Como reduzir |
|---|---|---|
| Distant Horizons | Pode não gerar bem ao longe com gerador próprio, ou mostrar arco e água errados | Testar na etapa 1, antes de fazer as outras regiões. O mod deve funcionar sem ele |
| Custo de gerar chunks | Pausas na perseguição e no voo | Alturas por coluna, plano em memória, poucas buscas; medir com o terreno novo e com o já gerado |
| Emendas entre chunks | Fendas e árvores cortadas | Tudo depende só de semente e coordenada; teste gera os chunks em ordens diferentes |
| Atualização de fluidos | Água ou lava vazando ao recarregar | Regras da seção 3.5 e teste após recarregar |
| Mundo antigo com versão nova | Paredes na divisa entre terreno velho e novo | Gravar a versão do gerador nos dados da dimensão e avisar; mundo novo enquanto for teste |
| Aviso de ajustes experimentais | Assusta quem abre o mundo | Já ocorre com a arena; explicar no roteiro de testes |
| Voo ainda não existe | Parte dos critérios não pode ser concluída | Medir os espaços por teste automático e marcar o voo como pendente |
| Tamanho do escopo | Atrasa o combate | Uma região por entrega; o primeiro duelo não depende das outras nove |

## 8. Como testar

**Sem abrir o jogo (JUnit, sobre o `EarthPlan`):** 1.000 sementes. Conferir que as dez regiões existem, que as rotas da p. 2 têm caminho, que as
áreas reservadas não se cruzam e que as medidas estão nas faixas.

**Dentro do jogo (GameTest em mundo gerado):** ler os blocos e conferir os critérios medíveis.

| Critério do atlas | Teste |
|---|---|
| 72 × 72 sem obstáculos | Mesma altura em toda a área; 40 livres acima dos 48 × 48 |
| Vãos, janelas e corredores | Caixa do tamanho mínimo atravessa sem tocar em bloco |
| Trilhas, ruas e rampas | Busca de caminho com largura e altura livres e degrau máximo de 1, ou 0,5 onde não se pode pular |
| Água e lava contidas | Regra da seção 3.5 antes e depois de recarregar |
| Nado e barco | Busca de caminho na superfície, com largura e fundo mínimos |
| Construções apoiadas | Nenhum piso sobre ar; portas com altura livre; nenhuma folha dentro |
| Só conteúdo do mod | Todo bioma da dimensão pertence ao mod |
| Mesmo mundo ao reabrir | Resumo dos blocos idêntico após salvar, recarregar e gerar em outra ordem |

**No cliente, com imagem:** entrada sul do vale, vista da ponte ao arco, câmera nos quatro cantos do campo, mira a 39, 40 e 41 blocos, e os
registros pedidos em cada ficha.

**No computador do proprietário:** FPS médio, piores quedas e memória, em 1080p, nas duas passagens da p. 24 e com e sem Distant Horizons.
Outra máquina não substitui essa medição.

## 9. O que depende do proprietário

1. **Como se chega à Terra?** Menu do mod, portal ou mundo inicial. Sugestão: menu nos testes e mundo inicial depois.
2. **Uma só cópia de cada região ou repetição pelo mundo?** Sugestão: uma na primeira versão, com mar em volta.
3. **Praça e via de voo da cidade** (itens 1 e 2 da seção 6), porque mudam a silhueta.
4. **Fim do rio** (item 9): lagoa fechada ou ligação até o mar, com ponte no caminho entre vale e planícies.
5. **Mundo editável?** O jogador pode quebrar blocos, minerar e construir na Terra?
6. **Criaturas, minérios e cavernas:** nenhum documento trata deles. O plano supõe que não existam por enquanto.
7. **Aprovação visual:** só a arte do vale está aprovada por escrito. As outras nove precisam de confirmação antes dos blocos próprios.
8. **Distant Horizons:** qual versão entrará no modpack.

## 10. Achados ao rodar os lotes 03 e 06 no jogo

Vistos em um mundo de teste (semente 8282) com a correção `size: 1` nos marcos. O mapa cobre 8.192 × 8.192 blocos ao redor do centro.

| Achado | Medida | A resolver no projeto |
|---|---|---|
| Caldeira vulcânica quase não existe | cerca de 0,03% da área, sem lava | Aumentar a área e definir a cratera |
| Cidade do Oeste e Mesas Vermelhas pequenas | 0,7% e 1,3%; as planícies têm 31,5% | Rever a divisão de áreas |
| Marcos repetidos | 93 grupos de palmeiras e 49 dojos | Escolher quantos por mundo |
| A fenda não apareceu | 0 na área medida | Rever onde ela pode surgir |
| Construções flutuando ou dentro da água | Agulhas e uma casa da cidade no ar; dojo dentro do rio | Exigir terreno plano e seco, com fundação |
| Torre Karin no escuro | Luz 0 na base, na sombra do Templo do Kami; 15 fora dela | Iluminar a torre ou mudar a posição relativa |
| Casa do Mestre Kame aberta | Vão entre a parede e o telhado | Fechar o vão |
| Interiores repetidos e vazios | O mesmo conjunto de estante, luz e bancada nos 9 vistos | Mobiliar cada lugar |

As construções do lote 06 foram vistas na galeria do pacote, não no mundo da Terra.

### Situação na versão 0.5.0

Os lotes 03 e 06 estão no mod, com nomes finais em `modminecraft:`.

| Achado | Situação |
|---|---|
| Construções flutuando ou na água | Resolvido: só nascem em chão seco e pouco inclinado, com fundação e borda ligada ao terreno |
| Torre Karin no escuro | Resolvido com luz invisível em volta da torre |
| Vão no telhado do Kame | Fechado com o mesmo concreto da parede |
| Tamanho das regiões, repetição e interiores | Aguardam design |

**Marcos únicos.** O endereço de cada um é escolhido a partir da semente antes de a Terra gerar qualquer pedaço, e fica gravado
em `data/modminecraft_marcos.dat`. A montagem é feita pela própria geração do mundo, e não por uma tarefa em etapas como sugeria o
lote 06: cada pedaço é gravado uma vez só, então fechar o jogo no meio não perde, repete nem refaz nada.

**Onde mexer.** Terreno exigido, margem e peças ficam em `data/modminecraft/worldgen/structure`; quantidade e distância, em
`worldgen/structure_set`; tamanho das regiões, em `worldgen/density_function/terra/interior.json` e `litoral.json`.
