# Protótipo: gravidade do planeta do Sr. Kaio

Só bolas de blocos para testar a gravidade. Não há arte nem ligação com o resto do jogo.

- Precisa de Gravity Control 2 (Forge 1.20.1, MIT) e Cloth Config 11.1. Sem eles o mod abre, mas sem `/kaio`.
- `/kaio 10|16|24|32|48`: vai ao planeta desse raio. `/kaio peso <gravidade> <velocidade>`: ajusta o peso.
- `/kaio registrar`: grava no log do servidor direção, chão e posição a cada tick.

## Como funciona
- `Planet` escolhe um dos seis lados pela posição, com folga na divisa. Jogo e servidor fazem a mesma conta.
- `PlanetGravity` aplica o lado, o peso e a altura do passo: um bloco, ou dois onde três lados se encontram.
  Acima de dois blocos do chão, a força aponta exatamente para o centro.
- `PlanetView` e `RotationAnimationMixin` inclinam câmera e corpo aos poucos; por isso a troca de lado não aparece.
- `PlanetPose`, `EntityViewMixin` e `ItemAimMixin` usam a mesma inclinação para os olhos e a mira, no jogo e no servidor:
  o bloco apontado é o do centro da tela.
- A inclinação vale para todo ser vivo: outros jogadores, personagens e animais.
- O contador de "voo" do servidor é zerado no planeta; quedas longas não expulsam com `allow-flight=false`.

## Falta
- Criaturas: só o visual foi conferido; andar atrás de alguém e lutar pelas divisas, não.
- Golpes e rajadas entre dois jogadores em lados diferentes: não testado.
- A gravidade ajustada por comando é gravada no mundo; a velocidade, não.
