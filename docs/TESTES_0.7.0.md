# Roteiro de testes: versão 0.7.0

Instale como no [roteiro da 0.1.0](TESTES_0.1.0.md), trocando o arquivo por **`modminecraft-0.7.0.jar`**. Deixe só uma versão
do mod na pasta `mods`. **Crie um mundo novo**: o Salão do Iram só nasce em terreno ainda não gerado.

| Ação | PlayStation | Xbox | Teclado |
|---|---|---|---|
| Pergaminho dos Mestres | Share | Back | J |
| Atalhos | Direcional ↑ | Direcional ↑ | V |
| Carregar Ki (segure) | L2 | LT | C |

Para testar mais rápido, com comandos ativados: `/ficha ki <0-100>` ajusta o seu Ki.

## Pergaminho dos Mestres

- [ ] As cinco abas abrem: Atributos, Formas, Técnicas, Missões e Mapa.
- [ ] Comprar um ponto de atributo gasta TP. Os atributos ainda não mudam a luta: a tela avisa.

## Campanha

- [ ] Mapa > Salão do Iram > Viajar leva até o Iram. Clique nele com o botão direito.
- [ ] Aceite e inicie "O primeiro sino". Defender três golpes conclui a missão e paga 60 TP uma vez só.
- [ ] Sair no meio da luta guarda o que já foi contado.
- [ ] Os outros 11 anfitriões são um ponto dourado brilhante, até terem aparência própria.
- [ ] A Sala do Tempo só se visita pela porta do Templo do Kami.

## Carga de Ki e aura

- [ ] Segurar o botão enche a barra e mostra a aura; soltar para.
- [ ] Levar um golpe interrompe. É preciso soltar e apertar de novo.
- [ ] O Ki não se enche mais sozinho, nem ao voltar à forma base.
- [ ] A aura fica dourada no Super Saiyajin e ganha raios nas formas 2 e 3.
- [ ] Voando, o anel e as pedras do chão somem.
- [ ] Em primeira pessoa aparecem só a barra e o anel baixo.
- [ ] Raça e aparência > **Aura...** muda cor por forma, intensidade, raios, pedras, movimento reduzido, volume e detalhes.

## Golpes e impacto (lote 11, itens 07 e 08)

- [ ] Os quatro golpes têm movimentos próprios: direto de esquerda, cruzado de direita, chute de esquerda e finalizador.
- [ ] O clarão aparece no ponto em que o golpe toca: laranja no leve, dourado no forte, azul na defesa.
- [ ] Esquiva limpa só faz som de vento, sem clarão.
- [ ] Arremessado contra o limite da arena, o lutador bate uma vez: clarão vermelho, som e postura de batida. Não há dano extra.
- [ ] O tremor da câmera é curto e desliga em **Configuração do Controle > Tremor**, ou com o movimento reduzido.
- [ ] Dano, tempo dos golpes e contagem de missões são os mesmos da versão anterior.

Agarrar e arremessar vieram como experimentais no lote 11 e ficaram de fora. O voo de combate espera o item 02 do lote 10.

## Ainda sem teste real

Controle físico, som, Windows, desempenho em placa de vídeo e dois jogadores reais ao mesmo tempo.

## Esperando decisão de design

- Fórmulas do lote 07: vida, Ki máximo, efeito dos atributos na luta e domínio das formas. O Ki máximo segue em 100.
- Aparência dos outros 11 anfitriões.
- Como se chega à Terra pela primeira vez. Hoje dá para viajar pelo mapa de qualquer lugar, fora de combate.
