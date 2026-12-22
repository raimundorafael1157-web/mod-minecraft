# Roteiro de testes: versão 0.5.0

Instale como no [roteiro da 0.1.0](TESTES_0.1.0.md), trocando o arquivo por **`modminecraft-0.5.0.jar`**. Deixe só uma versão
do mod na pasta `mods`. O [roteiro da 0.4.0](TESTES_0.4.0.md) continua valendo para o resto.

**Crie um mundo novo com comandos ativados.** A Terra e a Sala do Tempo são dimensões próprias. O jeito de chegar nelas
durante o jogo ainda não foi definido, então por enquanto se vai por comando.

| Comando | O que faz |
|---|---|
| `/terra` | Leva ao centro da Terra |
| `/terra marcos` | Lista os marcos e as coordenadas deles neste mundo |
| `/terra marco kame` | Leva até perto do marco; troque `kame` por outro nome da lista |
| `/execute in minecraft:overworld run tp @s ~ 100 ~` | Volta ao mundo comum |

O modo criativo com voo facilita. Na primeira visita, o lugar leva alguns segundos para aparecer.

## Terra

- [ ] Os 12 marcos do lote 06 existem uma vez cada: 10 lugares na lista, mais o Templo do Kami em cima da torre `karin`
  e a Sala do Tempo, que se visita por dentro do templo.
- [ ] Nenhuma construção flutua, afunda ou fica dentro da água. Kame e Torneio são ilhas no mar.
- [ ] A casa do Mestre Kame está fechada entre a parede e o telhado.
- [ ] A torre Karin está clara, mesmo na sombra do templo.
- [ ] Destrua um pedaço de um marco, saia do mundo e volte: o estrago continua lá e nada se repete.

## Sala do Tempo

- [ ] Em `/terra marco karin`, voe até o templo. No fundo do salão principal há uma porta de ferro.
- [ ] Clique com o botão direito: você chega dentro da Sala, com o vazio branco em volta.
- [ ] A porta da Sala traz de volta para o mesmo lugar.

## Ainda sem teste real

Controle físico, som, Windows e o mod Distant Horizons.
