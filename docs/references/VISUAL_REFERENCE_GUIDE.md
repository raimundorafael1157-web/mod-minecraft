# Guia de referências visuais — duelo 1x1 (versão 0.1.0)

Escopo: arena de treino, lutadores e poses (golpe, defesa, esquiva, lançamento), câmera, HUD e efeitos de impacto.
Referências: *Dragon Ball Z: Budokai Tenkaichi 3* (BT3), *Dragon Block C* (DBC) e *DragonMine Z* (DMZ).
Pesquisa feita em 22/12/2026.

**Como ler.** Cada tema separa três coisas:

- **Observado:** está na imagem ou no texto que foi aberto; o código entre colchetes leva à fonte, na seção 8.
- **Interpretação:** nossa leitura do porquê. Pode estar errada.
- **Decisão:** o que o mod deve fazer. É escolha nossa, não cópia.

Medidas em pixels foram tiradas a olho com uma grade sobre a imagem: valem cerca de ±3% da tela. Cores são a média
de uma área de 40x40 px da captura, já com luz e compressão; servem de direção, não de valor exato.

**"Hoje"** é o código do commit `922b62f`. HUD, animações, câmera, efeitos e arena estavam sendo alterados em outras tarefas ao
mesmo tempo: confira o código atual antes de aplicar um item. As capturas do nosso jogo citadas como [N] são desse mesmo commit.

**Regra de recursos.** Nenhuma imagem, textura, som ou modelo dessas obras entra no repositório: só links. As texturas, os
ícones e as poses do mod são próprios. Personagens, retratos, logotipos e a tipografia do BT3 também não devem ser copiados.

## 1. Resumo: o que mais aproxima o mod da referência

| Prioridade | Melhoria | Onde |
|---|---|---|
| P1 | Pôr o jogador à direita e o rival à esquerda, bem separados | `DuelCamera` |
| P1 | Campo de visão menor no duelo, para os lutadores ocuparem mais tela | `DuelCamera` (evento de FOV) |
| P1 | Impacto forte em camadas: clarão, raios e anel, em cerca de 5 ticks | `DuelEffects` |
| P1 | Base de luta mais larga e baixa | `FighterModel.stance` |
| P2 | Corpo inclinado e braços abertos nos golpes | `FighterModel.attack` |
| P2 | Lançamento girando, com braços e pernas soltos | `FighterModel.tumble`, `FighterRenderer` |
| P2 | Câmera desliza para o lado durante a troca de golpes | `DuelCamera` |
| P2 | Vida esvazia do centro para fora; trecho perdido em vermelho | `DuelHud` |
| P2 | Contador de combo com número destacado, pulso e dano somado | `DuelHud` |
| P3 | Piso mais claro e com menos grade; torres mais altas e afinadas | `TrainingArena` |
| P3 | Esquiva com inclinação para o lado do movimento e riscos curtos | `FighterModel`, `DuelEffects` |

Os números sugeridos estão na seção 7. Nada aqui muda dano, tempos, alcance ou distâncias da especificação.

## 2. Câmera de combate

**Observado**

- Em posição neutra e à distância, o jogador aparece de costas, inteiro, na metade direita, e o rival na metade esquerda, ao
  fundo: jogador em ~65% da largura e rival em ~34% [B1]; ~63% e ~30% [G6]. Mais perto: ~53% e ~38% [B2].
- Altura do jogador em relação à tela: ~40% [B1], ~40% [G6], ~58% [B2]. O rival distante cai para ~11% [B1].
- O horizonte fica acima do meio da tela em [B1] e [B2]; a câmera olha um pouco para baixo e sobra chão sob os pés.
- Em golpe de perto, os dois aparecem quase de perfil e o atacante chega a ~80% da altura [B3]. Perfil também em
  [B4], [B5] e [B6].
- Na sequência [G2], o enquadramento começa atrás do atacante e, por volta de 1,5 s, passa para uma vista mais próxima e
  lateral, com cortes entre golpes.
- Depois do golpe que lança, a câmera fica com o atacante e o alvo encolhe ao longe [G3].

**Interpretação**

- Lados fixos evitam que as costas do jogador cubram o rival. O perfil no contato mostra o braço ou a perna estendida, que
  de costas some atrás do corpo.
- Os cortes rápidos funcionam em sequências automáticas; aqui o jogador controla cada golpe e um corte poderia desorientar.

**O que o código faz hoje** (`DuelCamera`, `CameraMath`)

- Fica atrás do jogador, deslocada `SHOULDER = 1.1` para a direita, e olha para o ponto médio. No início da luta, o jogador
  aparece em ~46% da largura e o rival em ~51% [N]: lado oposto ao do BT3 e quase alinhados.
- Não há controle de FOV. O jogador ocupa ~27% da altura no início [N]; o cálculo com FOV 70 dá 26% a 5 blocos e 43% a 3.
- O ângulo atrás do jogador é o mesmo em neutro e em combate.

**Decisão**

1. Inverter o ombro (câmera à **esquerda** do jogador) e aumentar o deslocamento para ~2,2 blocos. Com FOV 50, o cálculo dá
   jogador em ~62% e rival em ~46% na separação inicial.
2. FOV de 50 a 55 só durante o duelo, com transição suave e volta ao valor do jogador ao sair. A 5 blocos, FOV 50 leva o
   jogador a ~39% da altura, perto do BT3, **sem mudar** a distância 5 (3 a 10) da especificação. Efeitos de FOV devem
   respeitar a opção de acessibilidade do Minecraft.
3. Com menos de ~4 blocos e alguém atacando ou atingido, girar 25° a 35° para o lado, em ~0,4 s, e voltar devagar. Sem
   cortes. O desvio manual do jogador tem precedência.
4. No lançamento, manter a câmera no atacante e deixar o alvo se afastar. O afastamento atual por distância já ajuda.

## 3. Lutadores e poses

### Proporção, cor e material

**Observado**

- BT3: sombreado em faixas chapadas, contorno escuro e cores saturadas; roupa em poucas massas grandes (laranja e azul, azul e
  branco) [B1] [B2] [B3]. A média da roupa laranja em [B1] é `#903d07`, na sombra.
- DMZ: corpo em blocos na proporção do jogador do Minecraft; cabelo em volumes 3D com pontas, maior que a cabeça; roupa em
  textura de pixels, com luvas e botas claras [M1] [M2].
- DBC: mesma base em blocos, cabelo ou chifres em volumes simples [D1] [D2].

**Interpretação.** À distância, o que identifica cada lutador é a silhueta da cabeça e duas ou três cores grandes, não o
detalhe. Mãos e pés claros ajudam a ler o golpe.

**Hoje.** `FighterModel` usa o modelo do jogador; o rival tem cabelo claro, roupa azul-petróleo e faixa laranja, todos
próprios. O jogador usa a própria skin.

**Decisão.** Manter a proporção do Minecraft e as cores do rival, que contrastam com piso e grama. Se a textura for refeita,
clarear luvas e botas. Cabelo em volume próprio para o rival é desejável, mas fica para depois das poses.

### Base de luta

**Observado.** Pernas bem abertas, joelhos dobrados, tronco baixo, punhos à altura do peito [B1] [G6] [B7, lutador ao fundo].
Alguns ficam eretos de braços cruzados [B2].

**Hoje.** `stance` levanta os braços, mas separa as pernas só ±0,25 rad para frente e para trás: o corpo continua reto.

**Decisão.** Baixar o corpo 1 a 1,5 pixel do modelo, abrir as pernas também para os lados (`zRot` ~±0,18) e girar o tronco
~0,3 rad, com um ombro à frente. O modelo não tem joelho; a abertura precisa compensar. Os pés não podem entrar no chão.

### Golpes

**Observado**

- Chute: perna estendida acima da horizontal, tronco recuado e braços abertos em contrapeso [B3].
- Soco: braço esticado até o alvo, ombro à frente, outro braço recolhido e pernas afastadas [B6] [G5].
- Outros golpes acertam com o corpo no ar ou muito inclinado [B8] [B5].
- Carregado: o corpo abaixa e fica parado por mais de 0,7 s antes do impacto [G1, 0,67 a 1,4 s].

**Interpretação.** A força vem do corpo inteiro: preparação baixa, extensão numa linha só e contrapeso.

**Hoje.** Cada golpe tem pose e tempo próprios, e `extension` já acelera na preparação. O tronco gira, mas quase não avança
no jab e no cruzado; as pernas mal participam.

**Decisão.** Jab e cruzado: inclinar 0,15 a 0,2 rad à frente e recuar a perna de trás. Chute: subir para ~-1,9 rad e abrir mais
os braços. Finalizador: começar baixo e subir com o golpe, como a trajetória do alvo. Carregado: começar com o corpo baixo e
terminar com a linha mais longa de todas. Os `startup`, `active` e `recovery` ficam iguais.

### Defesa

**Observado.** Em [B7], a lutadora próxima está ereta, com os dois antebraços juntos diante do rosto. A fonte não diz que ela
está defendendo. O texto [T2] diz que segurar o botão trava o giro e que existem guardas alta e baixa.

**Interpretação.** É provável que [B7] mostre a guarda, porque a pose cobre o rosto; não achamos imagem com legenda confirmando.

**Hoje.** `guard` já cruza os braços à frente e baixa a cabeça: compatível com [B7].

**Decisão.** Manter. Aproximar os antebraços do rosto, encolher levemente o tronco e dar um recuo curto (2 a 3 ticks) ao
bloquear, para o jogador ver que a defesa funcionou. Guardas alta e baixa ficam fora.

### Esquiva

**Observado.** Um lutador desvia ereto, com riscos verticais escuros ao redor, enquanto o soco passa [B9]. Em outro caso, o
tronco se joga para trás e para o lado, e o risco acompanha o punho que errou [B10].

**Hoje.** `DODGING` usa uma única inclinação para a frente (0,45 rad), seja qual for a direção; ao evitar um golpe, sai uma
nuvem pequena.

**Decisão.** Inclinar para o lado do deslocamento e mostrar poucos riscos curtos por ~4 ticks, o mesmo tempo da
invulnerabilidade. Sem teletransporte nem corpo invisível: a esquiva é um deslocamento de 3 blocos.

### Atingido e lançado

**Observado.** O alvo voa com o corpo dobrado, membros soltos e orientação variando de um quadro para o outro; diminui rápido na
tela [G3, 1,27 a 1,7 s] [G4]. O atacante conclui o movimento parado no lugar [G3]. O texto [T1] confirma que o golpe
totalmente carregado manda o oponente longe.

**Hoje.** `LAUNCHED` deita o corpo a 80° em 5 ticks e balança braços e pernas ±0,2 rad: a orientação fica fixa no voo.

**Decisão.** Girar o corpo durante o voo (meia volta a uma volta) e terminar deitado antes do fim do estado; membros com
fases diferentes. O giro é só visual e não altera a caixa de colisão. O atacante deve segurar a pose final 2 a 3 ticks, se couber
na recuperação atual.

## 4. Efeitos de impacto

**Observado**

- Golpe comum: brilho pequeno, branco no centro e amarelo na borda, no ponto de contato [B3] [B4] [B8].
- Golpe forte, quadro a quadro a ~33 ms [G3, quadros 35 a 41]: 1) bola branca que cobre os dois corpos; 2) raios brancos,
  amarelos e laranja até a borda da tela; 3) anel fino; 4) resto laranja-avermelhado que some. Cerca de 7 quadros, ~0,23 s.
  O mesmo padrão aparece em [G2, quadros 79 a 84].
- Há linhas finas saindo do contato em [B4] e [B5], e anéis transparentes em outra captura [B11].
- O dano sobe aos poucos ao lado do contador, enquanto o efeito some [G3].

**Interpretação.** O tamanho separa golpe leve de forte antes de qualquer número. A ordem branco, amarelo, laranja dá a sensação
de calor que se dissipa. A duração supõe que os GIFs estão na velocidade do jogo.

**Hoje.** `DuelEffects` usa partículas do Minecraft no centro do alvo: `CRIT` (14 ou 40) e, nos fortes, `FLASH` e `END_ROD`.
Bloqueio, quebra de guarda e esquiva já têm partículas e sons distintos. Faltam a cor laranja, a direção e o anel. Na captura de um golpe forte [N], o `FLASH` vira
uma mancha azul-clara, translúcida, com cerca de metade da largura da tela, e as faíscas ficam pequenas e espalhadas. Não há
tremor de câmera nem pausa no impacto.

**Decisão**

1. Pôr o efeito no ponto de contato (na superfície do alvo, do lado do atacante), não no centro do corpo.
2. Leve: brilho branco-amarelo de até 0,6 bloco por 2 a 3 ticks.
3. Forte: trocar o `FLASH` por um clarão próprio, menor e mais opaco, de 1 tick; raios orientados no sentido do golpe e anel que abre até ~2 blocos; total de 5 ticks. Cores
   sugeridas: `#FFFFFF`, `#FFE68A`, `#FF9A3C`, `#C8431E`. Texturas próprias.
4. Tremor curto só nos golpes fortes (até ~0,15 bloco, 4 ticks), com opção para desligar. A pausa de 1 a 2 quadros deve ser
   só visual, na animação, para não mexer nas janelas do servidor.
5. Nunca clarear a tela inteira: o BT3 faz isso [G2], mas atrapalha a leitura e pode incomodar quem é sensível a flashes.
   Limitar o clarão ao redor do contato.

## 5. HUD

**Observado**

- Barras espelhadas no alto, retrato na ponta externa e moldura escura no centro com o tempo ou `∞`. O conjunto ocupa ~12% da
  altura da tela, e o quadro central, ~10% da largura [B1] [B2] [B3].
- A vida que resta fica junto ao **retrato**; o trecho vazio aparece junto ao **centro** [B3] [G1].
- O dano recente fica vermelho por instantes, na divisa entre o que resta e o que já foi [B3] [G1].
- Cor cheia verde; em outros momentos, amarela ou vermelho-escura [B3] [B10]. O texto [T3] explica: cada barra vale 10.000 e as
  setas acima são barras de reserva.
- Contador à esquerda, entre ~30% e ~40% da altura: número grande vermelho, `HITS!` amarelo inclinado e o dano em laranja abaixo
  [B3] [B4] [B5]. Quando é o rival que causa dano, o número aparece à direita [G6, início].
- DBC: só foram abertas telas do visor de poder e de menus, não o HUD de combate [D4]. O addon não oficial [D3] usa barra
  vermelha inclinada no canto superior direito.

**Interpretação.** A borda que se move no centro da tela é mais fácil de notar durante a luta. A cor diferente mostra a camada da
vida, e não só perigo.

**Hoje.** `DuelHud` já tem barras espelhadas, relógio central, trilha clara do dano, combo à esquerda em `height / 3` (mesma área
do BT3) e aviso de vida baixa. Diferenças: a vida que resta encosta no **relógio** e esvazia pelas pontas externas; a trilha é
branca; o combo é uma linha de cor única; não há dano somado.

**Decisão**

1. Inverter o sentido: esvaziar do centro para fora. É a mudança mais visível, e só mexe em `segment`. Atualizar o comentário.
2. Trilha vermelho-viva no lugar da branca. Manter o verde cheio e o alerta laranja abaixo de 25%; como a vida é uma barra única de
   100, não usar camadas nem setas.
3. Combo em duas partes: número grande e palavra menor, com pulso de ~4 ticks a cada acerto. Dano somado abaixo, com o dado que o
   servidor já conhece; se exigir mudar o pacote, fazer em tarefa própria.
4. Moldura com pontas inclinadas em desenho próprio. Retratos não são prioridade; a cabeça da skin seria a opção simples.
5. Sem barra de energia, estoque ou ícones de técnica: Ki e transformações estão fora do escopo.

## 6. Arena de treino

**Observado**

- BT3: plataforma quadrada quase branca (`#fefefe`), com dois degraus baixos, quatro torres cônicas nos cantos, grama clara
  (`#a7d45e`), céu azul (`#75ccfe`) e colinas ao fundo [B12]. A torre da frente mede ~0,3 do lado da plataforma.
- DBC: mesma ideia em blocos: piso claro com juntas cinza em grade, um degrau de um bloco e torres brancas escalonadas que
  afinam [D1].
- DMZ: grande piso claro e liso em volta do templo [M3].
- A sombra dos lutadores é bem definida e escura no chão claro [B2] [B3] [B12].

**Interpretação.** Piso claro e vazio destaca roupas saturadas. As juntas dão noção de distância, e as torres, de direção.

**Hoje.** `TrainingArena` tem piso de pedra lisa no centro, anel de quartzo, grama até a linha branca do limite e quatro pilares de 9
blocos fora da área. Na captura [N], o centro é cinza médio e a borda da pedra lisa forma uma grade escura **a cada bloco**, mais
forte que a das referências. O céu do bioma é `#66BCFF` e a grama, `#7EC85F`: já próximos da referência.

**Decisão**

1. Pilares de 14 a 15 blocos (~0,3 de 48), afinando em três níveis: base 3x3, meio em cruz ou muro, ponta fina. Continuam fora
   da área e em blocos do Minecraft.
2. Trocar a pedra lisa do centro por um bloco mais claro e sem borda desenhada (por exemplo, quartzo liso ou concreto cinza-claro)
   e marcar juntas só a cada 4 blocos, com contraste baixo. A grade atual, a cada bloco, compete com os pés dos lutadores.
3. Degrau apenas sugerido por cor na borda, sem desnível: um bloco dentro da área mudaria movimento e lançamento.
4. Preservar 48x48x40, a linha do limite e as barreiras. Colinas ao longe são opcionais e ficam por último.
5. Não reproduzir o desenho exato da arena do BT3; a forma genérica de ringue branco com quatro marcos basta.

**Atenção:** `ensureBuilt` só constrói quando não acha a barreira-marcador. Mundos em que a arena já existe não receberão o visual
novo sem uma versão no marcador ou reconstrução.

## 7. Melhorias priorizadas

| # | Mudança | Valor inicial | Como conferir | Custo |
|---|---|---|---|---|
| 1 | Câmera à esquerda, ombro maior | `SHOULDER` -2,2 | Na contagem: jogador à direita, rival à esquerda, sem se cobrirem | baixo |
| 2 | FOV do duelo | 50 a 55, transição ~0,5 s | Jogador com 35% a 40% da altura a 5 blocos; FOV volta ao sair | baixo |
| 3 | Impacto forte em camadas | 1 + 4 ticks, anel de 2 blocos | Distinguir leve e forte sem som | médio |
| 4 | Base de luta | -1 a -1,5 px; `zRot` ±0,18; tronco 0,3 rad | Silhueta mais larga que a do jogador parado | baixo |
| 5 | Golpes com o corpo inteiro | inclinação 0,15 a 0,2; chute -1,9 rad | Reconhecer os 5 golpes numa captura parada | médio |
| 6 | Voo com giro | 0,5 a 1 volta | Orientação muda no ar; cai deitado | baixo |
| 7 | Câmera lateral no contato | 25° a 35°, abaixo de 4 blocos | Braço e perna visíveis; sem oscilar no limite | médio |
| 8 | Vida do centro para fora, trilha vermelha | `segment`, `trail` | A 50%, a parte cheia toca a ponta externa | baixo |
| 9 | Combo com pulso | 4 ticks, 2 tamanhos | Legível em 1280x720 | baixo |
| 10 | Piso claro, torres e juntas | 14 a 15 blocos; junta a cada 4 | Mundo novo **e** mundo antigo | baixo |
| 11 | Esquiva direcional | mesma inclinação, eixo do movimento | Esquerda, direita e trás diferentes | médio |
| 12 | Tremor de câmera | 0,15 bloco, 4 ticks, desligável | Só em golpe forte | baixo |

Os itens 1, 2 e 7 devem ser testados juntos, com parede e teto por perto: a câmera deslocada também passa por `clip`. O valor
negativo de `SHOULDER` significa esquerda. Todos os números são ponto de partida e precisam de ajuste com o jogo aberto.

**Fora desta versão**, embora apareça nas referências: aura, raios e esferas de energia, voo, transformações, perseguição
após o lançamento, cenas de técnica especial e cenários de outros planetas.

## 8. Fontes

Todas as imagens abaixo foram abertas e olhadas. Dos GIFs, foram vistos quadros extraídos (20 por GIF em G1 a G5, 10 em G6;
em G2 e G3, também 8 quadros seguidos do impacto), não a reprodução contínua.

### BT3 — imagens (Dragon Ball Wiki, Fandom)

Links diretos para o arquivo, obtidos pela API pública da wiki; as páginas HTML da wiki não abriram para nós (403).

| Código | Conteúdo | Link |
|---|---|---|
| B1 | Neutro à distância, casa do Goku | <https://static.wikia.nocookie.net/dragonball/images/f/f0/BT3_Goku%27s_House.png/revision/latest> |
| B2 | Neutro de perto, geleira | <https://static.wikia.nocookie.net/dragonball/images/2/25/BT3_Glacier.png/revision/latest> |
| B3 | Chute em combo, HUD | <https://static.wikia.nocookie.net/dragonball/images/c/cf/Fasha_VS_Bardock_Tenkaichi_3.jpg/revision/latest> |
| B4 | Chute de técnica, 7 acertos | <https://static.wikia.nocookie.net/dragonball/images/6/60/Budokai_Tenkaichi_3_-_Meteor_Combination.png/revision/latest> |
| B5 | Troca de golpes com linhas de impacto | <https://static.wikia.nocookie.net/dragonball/images/1/1b/Budokai_Tenkaichi_3_-_Punishing_Rush.png/revision/latest> |
| B6 | Soco, sem HUD | <https://static.wikia.nocookie.net/dragonball/images/f/f2/BT3Goku_duels_Kid_Buu.png/revision/latest> |
| B7 | Base de luta ao fundo; braços diante do rosto | <https://static.wikia.nocookie.net/dragonball/images/1/19/Yamcha%26ChiChi%28BT3%29.jpg/revision/latest> |
| B8 | Joelhada ou chute no ar | <https://static.wikia.nocookie.net/dragonball/images/c/c1/Dragon-ball-z-budokai-tenkaichi-3--20071211035322554.jpg/revision/latest> |
| B9 | Esquiva com riscos verticais | <https://static.wikia.nocookie.net/dragonball/images/c/c7/BT3_-_Frieza_dodges_Goku%27s_punch.png/revision/latest> |
| B10 | Esquiva com o tronco | <https://static.wikia.nocookie.net/dragonball/images/1/16/Dragon_Ball_Z_Budokai_Tenkaichi_3_-PS2Screenshots17064Sonic_Sway_07.jpg/revision/latest> |
| B11 | Anéis transparentes | <https://static.wikia.nocookie.net/dragonball/images/c/cb/BT3_SS_Mid_Goku_vs_Frieza.png/revision/latest> |
| B12 | Arena vista de longe | <https://static.wikia.nocookie.net/dragonball/images/a/aa/BT3_Cell_Arena.png/revision/latest> |

### BT3 — movimento e texto (SuperCombo Wiki)

| Código | Conteúdo | Link |
|---|---|---|
| G1 | *Dragon Smash*, 4,9 s | <https://wiki.supercombo.gg/images/d/dd/DBZBT3_Dragon_Smash_VA_LA.gif> |
| G2 | *Heavy Crush*, 3,3 s | <https://wiki.supercombo.gg/images/f/f7/DBZBT3_Heavy_Crush.gif> |
| G3 | *Rolling Hurricane*, 2,9 s | <https://wiki.supercombo.gg/images/7/79/DBZBT3_Rolling_Hurricane.gif> |
| G4 | *Air Combo 1*, 3,1 s | <https://wiki.supercombo.gg/images/0/09/DBZBT3_Air_Combo_1.gif> |
| G5 | *Target Rush* | <https://wiki.supercombo.gg/images/9/9d/DBZBT3_Target_Rush.gif> |
| G6 | *Reflecting*, neutro à distância | <https://wiki.supercombo.gg/images/7/7a/DBZBT3_Reflecting.gif> |
| T1 | Ofensiva (texto lido em parte) | <https://wiki.supercombo.gg/w/Dragon_Ball_Z:_Budokai_Tenkaichi_3/Offense> |
| T2 | Defesa (texto lido em parte) | <https://wiki.supercombo.gg/w/Dragon_Ball_Z:_Budokai_Tenkaichi_3/Defense> |
| T3 | Vida e reservas (trecho lido) | <https://wiki.supercombo.gg/w/Dragon_Ball_Z:_Budokai_Tenkaichi_3/Miscellaneous> |

### Mods

| Código | Conteúdo | Link |
|---|---|---|
| M1 | DMZ: roupas e cabelo | <https://cdn.modrinth.com/data/KzaFOUnM/images/0888cc44d9765b05e48bbf19ac5412e859ae3cf2.png> |
| M2 | DMZ: armaduras | <https://cdn.modrinth.com/data/KzaFOUnM/images/2d2a5a43045f987e099984dd5b8bd1e4b5d0403b.png> |
| M3 | DMZ: piso claro e templo | <https://cdn.modrinth.com/data/KzaFOUnM/images/b1ce2d12e0ee277b2e95f3a270af22cb30261a40.png> |
| — | DMZ: galeria e descrição | <https://modrinth.com/mod/dragonminez> |
| D1 | DBC: arena e personagem | <https://static.wikia.nocookie.net/dragonblockc/images/c/ca/Cell_arena.png/revision/latest> |
| D2 | DBC: personagem | <https://static.wikia.nocookie.net/dragonblockc/images/2/2f/Raditz.png/revision/latest> |
| D3 | Addon **não oficial**, outra versão do jogo: HUD e menus | <https://www.9minecraft.net/?p=927653> |
| D4 | DBC: visor de poder | <https://static.wikia.nocookie.net/dragonblockc/images/3/3e/Scouter_BP_redear_functino.png/revision/latest> |

A autoria e a data das capturas em wikis nem sempre são informadas; algumas podem vir de emulador ou de material de divulgação.

### Nosso jogo

[N]: oito capturas do `.jar` de produção do commit `922b62f`, em 1280x720, feitas na tarefa 10 (só locais, fora do repositório). Mostram
início, câmera travada, órbita, alvo livre e um golpe forte. Não mostram com clareza chute, finalizador, esquiva nem lançamento: sobre
essas poses, "Hoje" vem da leitura do código.

### O que não foi possível ver

- **Vídeos:** nenhum foi assistido. O YouTube respondeu com erro 429 ao abrir a página de um vídeo. Ritmo e movimento vêm só
  dos GIFs acima.
- **CurseForge, ModpackIndex, Moddex e MetaMods:** recusaram o acesso (403), e o Sportskeeda também (405).
- **DBC e DMZ em combate:** não achamos imagem pública de soco, defesa, lançamento, câmera ou HUD de luta do mod
  original. Não há conclusão sobre animação de combate deles neste guia.
- **Defesa no BT3:** nenhuma imagem com legenda confirmando a guarda; ver a ressalva em [B7].
- **Arquivos dos mods:** não foram baixados nem abertos.
