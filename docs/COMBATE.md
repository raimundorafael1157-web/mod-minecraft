# Combate: quadros e regras

Tempos em ticks (20 por segundo). Os números ficam em `AttackType` e `CombatBalance`; as regras, em `Fighter`.
Jogador e rival usam a mesma classe.

## Golpes

| Golpe | Dano | Preparação | Ativo | Recuperação | Total | Atordoa | Empurra |
|---|---|---|---|---|---|---|---|
| 1 `JAB` | 4 | 2 | 2 | 4 | 8 | 13 | 0,35 |
| 2 `CROSS` | 4 | 2 | 2 | 5 | 9 | 14 | 0,35 |
| 3 `KICK` | 6 | 3 | 2 | 5 | 10 | 14 | 0,5 |
| 4 `FINISHER` | 10 | 4 | 2 | 9 | 15 | lança | até 8 |
| Carregado `CHARGED` | 15 | 3 | 3 | 11 | 17 | 14 | 2,5 |

- O golpe começa ao **soltar** o botão. O primeiro tick ativo é `preparação + 1`.
- Alcance de 3 blocos até a superfície do alvo, igual em todas as direções. A checagem cobre o caminho entre os dois ticks.
- Cada golpe acerta uma vez. Acerto anulado por invulnerabilidade também gasta o golpe.
- Quem é atingido perde o golpe em andamento. Golpes que acertam no mesmo tick valem para os dois.

## Combo

- Um toque durante um golpe fica guardado (só um) e sai assim que ele termina.
- Depois disso há **8 ticks** para apertar de novo. Vale o momento do aperto; defender ou esquivar não para a contagem.
- A recuperação dos golpes 1 a 3 e do carregado pode ser cancelada com defesa ou esquiva. A sequência **continua** de onde
  estava. A recuperação do golpe final não pode ser cancelada.
- Segurar **12 ticks** e soltar dá o carregado; aos 40 ele sai sozinho.

## Defesa e esquiva

- Defesa: -75% de dano no semicírculo à frente (menos de 90° para cada lado). De lado e de costas, dano total.
- Três carregados defendidos em até 100 ticks quebram a guarda: 40 ticks sem ação.
- Esquiva: 3 blocos em 4 ticks, invulnerável nos 4 ticks seguintes ao comando, recarga de 15 contada do início.

## Lançamento

- A queda dura de 14 a 24 ticks. No ar o alvo ainda recebe dano, mas a queda não recomeça.
- Ao levantar há 10 ticks de invulnerabilidade, contando o próprio tick em que levanta. Atacar encerra a proteção;
  esquivar não a encurta.

## Por que estes tempos

- **Encadear:** com toques a cada 4 a 8 ticks e atraso de rede variável de 1 a 3, o golpe seguinte chega no máximo 13 ticks
  depois do anterior. O atordoamento cobre isso mesmo contra quem segura a defesa.
- **Não prender:** o recomeço da sequência chega pelo menos 3 ticks depois de o alvo voltar a agir.

`ComboSearchTest` verifica os dois lados. A busca percorre todas as combinações de aperto, soltura, defesa e esquiva, com o
alvo sempre ao alcance e sem se defender, e trata até 2 ticks livres como se o alvo continuasse preso. Não há ciclo: a maior
sequência causa 43 de dano com queda normal e 53 se o alvo ficar no ar até o limite. Rode-o ao mudar qualquer tempo.

## Movimento e impacto

- Os movimentos vêm de `movimentos/golpes.json` (lote 11). `MotionClips` os lê e `FighterPose` escolhe o instante. A
  preparação e a recuperação são esticadas em separado, para o auge cair no primeiro tick em que o servidor aceita o acerto.
- O avanço do desenho some quando o corpo já se desloca: não soma com o movimento real.
- O servidor envia `ImpactPacket` com número, alvo, instante, ponto, normal, família e dano dividido pela vida máxima. O
  cliente ignora número repetido. Desligar os efeitos não muda o resultado.
- `WallCrash` varre o volume do arremessado a cada tick. Conta parede com aproximação de 7,5 blocos por segundo ou mais, uma
  vez por arremesso, sem dano. Rachaduras e detritos são só desenho; os limites da arena são barreiras invisíveis e não racham.
