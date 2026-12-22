# Roteiro de testes: versão 0.3.0

Instale como no [roteiro da 0.1.0](TESTES_0.1.0.md), trocando o arquivo por **`modminecraft-0.3.0.jar`**. Deixe só uma versão
do mod na pasta `mods`. Em servidor, todos precisam da mesma versão.

## Transformações do Saiyajin

Escolha **Saiyajin** em Menu > **Raça e aparência**. Use F5 para ver o personagem.

- [ ] **R2 / RT / G** sobe uma forma por vez: Super Saiyajin 1, 2 e 3. Há uma preparação de 1 segundo.
- [ ] **L1 + R2 / LB + RT / Shift + G** volta à forma base.
- [ ] Cada forma muda o cabelo e a cauda. Com **Skin do mod**, muda também o rosto e a roupa.
- [ ] O Ki aparece em texto acima da barra de itens e diminui enquanto a forma está ativa.
- [ ] Quando o Ki acaba, o personagem volta sozinho à forma base.
- [ ] Com **Humano**, o botão não transforma.
- [ ] A forma continua ao entrar e ao sair do duelo.
- [ ] Morrer, sair do mundo ou trocar de raça encerra a transformação.

| Forma | Ki gasto por segundo, de 100 | Duração com Ki cheio |
|---|---|---|
| Super Saiyajin 1 | 2 | 50 s |
| Super Saiyajin 2 | 4 | 25 s |
| Super Saiyajin 3 | 8 | 12,5 s |

## O que ainda é provisório

- As formas não aumentam dano, defesa nem velocidade. Esses números precisam ser definidos no projeto.
- O gasto acima veio do teste visual do lote 05. Voltar à forma base enche o Ki na hora.
- A barra de Ki desenhada é do lote 02 e ainda não entrou.

## Ainda sem teste real

Skin de braços finos, dois jogadores no mesmo servidor, controle físico, som e Windows.
