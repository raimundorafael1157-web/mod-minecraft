# Roteiro de testes: versão 0.4.0

Instale como no [roteiro da 0.1.0](TESTES_0.1.0.md), trocando o arquivo por **`modminecraft-0.4.0.jar`**. Deixe só uma versão
do mod na pasta `mods`. O [roteiro da 0.3.0](TESTES_0.3.0.md) continua valendo para as transformações, com as mudanças abaixo.

## Transformações

- [ ] O Ki aparece em uma **barra azul**: no canto de cima no mundo, embaixo da vida no duelo.
- [ ] Durante a preparação há linhas de energia em volta do corpo. Use F5 para ver.
- [ ] Em primeira pessoa nada tapa a visão.
- [ ] O nome dos outros jogadores fica acima do cabelo.

Dano, defesa, velocidade e gasto de Ki de cada forma ficam em `config/modminecraft-common.toml`. Feche o jogo para editar.
Em servidor, vale o arquivo do servidor. De fábrica as formas não aumentam nada.

## Iram, Suri e o Salão

Em um mundo criativo com comandos ativados:

- [ ] Os ovos de **Iram** e **Suri** estão na aba do mod. Eles ficam parados, respiram e olham para quem chega perto.
- [ ] `/place template modminecraft:salao_iram` constrói o Salão. Use um terreno plano de 31 × 35 blocos, com um bloco abaixo dos
  pés como nível do piso: `/place template modminecraft:salao_iram ~ ~-1 ~`.

## Trajes de treino

- [ ] Em Menu > **Raça e aparência** > **Visual** há os trajes **Jade**, **Brasa** e **Névoa**, para Humano e Saiyajin.
- [ ] O traje aparece no corpo, no braço em primeira pessoa e no duelo.

## Ainda sem teste real

Controle físico, som e Windows. Dois jogadores e braços finos já foram testados em servidor local.
