# Terra 01 • Vale das Agulhas Gêmeas

**Estilo visual aprovado pelo jogador em 21/12/2026.** A aprovação se refere à arte conceitual do vale. O nome, as medidas e a distribuição do terreno são propostas de design para validação. A imagem ilustra uma direção artística. Ainda não há uma captura desse local dentro do mod.

**Para o Claude** • Leia o AGENTS.md do projeto. Use esta ficha quando chegar a etapa de criação de biomas. A prioridade atual permanece o duelo contra a IA e o suporte a controle. O duelo de teste pode usar uma arena simples até a integração com a Terra.

## O que manter nos próximos cenários da Terra

- **Blocos visíveis.** Recortar as encostas em degraus, formar as copas em camadas e deixar as faces cúbicas legíveis de perto.
- **Cores de anime.** Usar luz quente no topo das rochas e sombras frias nas faces laterais. Diminuir o contraste das montanhas distantes para separar os planos.
- **Orientação pelo cenário.** Dar a cada região uma silhueta que o jogador reconheça durante o voo. Neste vale, uma faixa mineral alaranjada liga visualmente as duas agulhas.
- **Espaço para lutar.** Nas áreas de duelo, concentrar os detalhes nas bordas. Manter o piso central com pouco contraste para destacar os lutadores e a direção dos golpes.

A Terra também terá outras paisagens. Variar a vegetação, a paleta e a geologia conforme a região. Reservar as duas agulhas e a faixa mineral para este vale.

## Ficha de funcionalidade

### 1. Nome

**PT-BR** • Vale das Agulhas Gêmeas  
**EN-US** • Twin Spires Valley

### 2. O que é

Bioma próprio da Terra com uma clareira natural de combate, duas formações de calcário e uma passagem entre elas. Gravidade terrestre convencional. O terreno terá geração própria, sem recorrer a um bioma vanilla como substituto.

### 3. Comportamento

Ao chegar por terra, o jogador enxerga a passagem entre as rochas do outro lado da clareira. A agulha esquerda é mais alta para quem olha da entrada. À direita, um riacho com uma queda curta acompanha a borda. As árvores têm tronco ocre e copas baixas em camadas verde-azuladas. As flores laranja crescem nas encostas.

Durante o duelo, o chão contínuo permite correr, esquivar e perseguir o alvo sem saltos involuntários. A região entre a área de combate e os obstáculos acomoda a câmera em terceira pessoa. Na exploração livre, o jogador pode atravessar o vão entre as torres pelo chão ou, quando disponível, em voo.

### 4. Números propostos para o protótipo

| Elemento | Medida | Motivo |
|---|---|---|
| Área central de duelo | 48 × 48 blocos | Preservar o tamanho previsto na versão 0.1.0 |
| Espaço livre sobre o centro | Pelo menos 40 blocos | Permitir lançamentos e testes aéreos |
| Margem externa livre | 12 blocos por lado | Acomodar a câmera de até 10 blocos com 2 de folga |
| Área total sem obstáculos | 72 × 72 blocos | Incluir a margem em torno da clareira |
| Altura das agulhas | 42 e 30 blocos acima do campo | Distinguir os lados durante uma rotação |
| Passagem entre as bases | Pelo menos 16 blocos livres | Permitir a travessia com a câmera em terceira pessoa |
| Faixa alaranjada | 3 blocos de espessura em cada torre | Tornar a dupla reconhecível à distância |
| Riacho | 3 a 5 blocos de largura, queda de 2 blocos | Orientar o jogador sem cortar o campo |

### 5. Como obter

Encontrado por exploração na Terra do mod. Para o primeiro teste, usar uma ocorrência reproduzível em mundo de desenvolvimento. Registrar a semente, a dimensão e as coordenadas. Definir a frequência de geração após avaliar a escala em jogo.

### 6. Pronto quando

- [ ] O identificador de bioma da clareira pertence ao mod. Reabrir o mundo mantém as torres, o riacho e a passagem no mesmo lugar.
- [ ] A área de 72 × 72 tem piso contínuo, sem árvores, água, buracos ou saliências que atrapalhem a luta ou a câmera. A borda se mistura naturalmente às encostas.
- [ ] Dois lutadores iniciam a 10 blocos um do outro. Com o controle, circular o alvo e completar um combo com lançamento sem travar no chão.
- [ ] Ao girar a câmera nos quatro cantos e no centro, o terreno não invade a visão da câmera. Avaliar o enquadramento com o alvo dentro do alcance de 40 blocos previsto para o duelo.
- [ ] Um teste separado verifica a perda do alvo além de 40 blocos. O comportamento deve ser previsível e permitir retomar a mira quando o rival voltar ao alcance.
- [ ] Quando o voo estiver disponível, atravessar o vão em ambos os sentidos e conferir a rota de cima. Registrar essa verificação em separado se o voo ainda estiver pendente.

## Referências visuais consultadas

| Fonte | Observação e aplicação |
|---|---|
| [Dragon Ball Z, episódio 9 • quadro publicado pela HobbyConsolas](https://imagenes.hobbyconsolas.com/files/image_640_auto/uploads/imagenes/2023/04/25/69017dada8f9e.png) | Campo verde-claro diante de rochas com faces claras e sombras azuladas. Inspira a separação entre piso e horizonte. |
| [Dragon Ball Z Kakarot • captura do RPG Site](https://assets.rpgsite.net/images/images/000/083/177/original/Dragon-Ball-Z-Kakarot_20191127_02.jpg) | Vista aérea de formações rochosas em camadas, com espaço entre elas. Inspira a passagem de voo. |
| [Sugestão da comunidade JinGames para Dragon Block C](https://imgur.com/gcc7het) | O terreno escavado forma degraus em blocos. No vale, deslocar os degraus para fora do campo. A imagem é uma proposta de fã. |

As referências orientam a composição. Criar texturas e modelos próprios. A imagem conceitual aprovada é o parâmetro visual principal para este vale.
