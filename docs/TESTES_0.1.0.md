# Roteiro de testes: versão 0.1.0

Para o teste de **24/12/2026, à noite**. Não precisa saber programar: siga a ordem, marque o que
funcionou e anote o que ficou estranho.

Marque assim: `[x]` funcionou, `[ ]` não funcionou ou não deu para testar.

## 1. Preparar o jogo

1. No launcher do Minecraft, abra a versão **1.20.1** normal uma vez, chegue ao menu e feche.
2. No site oficial do Forge (files.minecraftforge.net), escolha **1.20.1** e baixe o instalador da versão **47.4.32**.
3. Abra o instalador, deixe marcado **Install client** e confirme. Se o arquivo não abrir, instale o Java 17 e tente de novo.
4. Abra a pasta do Minecraft. No Windows: aperte `Windows + R`, digite `%appdata%\.minecraft` e aperte Enter.
5. Entre na pasta `mods` (crie se não existir) e copie para ela o arquivo **`modminecraft-0.1.0.jar`**.
   Não use o arquivo que tem `unobfuscated` no nome. Deixe só este mod na pasta durante o teste.
6. No launcher, escolha a instalação do **Forge 1.20.1** e clique em Jogar.
7. No menu do jogo, clique em **Mods**. **Mod Minecraft 0.1.0** deve aparecer na lista.
8. Em Opções > Idioma, escolha **Português (Brasil)**. Os nomes deste roteiro são os dessa tradução.

## 2. Conectar o controle

- **Cabo USB:** ligue o controle no computador. É o jeito mais simples; comece por ele.
- **Bluetooth, PS4:** segure **PS + Share** até a luz piscar rápido e adicione o controle nas configurações de Bluetooth.
- **Bluetooth, PS5:** segure **PS + Create** até a luz piscar rápido e adicione.
- **Bluetooth, Xbox:** ligue o controle, segure o botão de parear (em cima, perto do cabo) até o logotipo piscar rápido e adicione.

Com o jogo aberto, deve surgir no canto o aviso **Controle conectado** com o nome dele. Se não surgir, vá à parte 6.
O controle só responde com a janela do Minecraft em primeiro plano.

## 3. Abrir um mundo

Use um **mundo novo**. Se quiser usar um que já existe, faça antes uma cópia: selecione o mundo > Editar > **Fazer cópia**.

Ao criar ou abrir o mundo, o Minecraft pode avisar que ele usa **ajustes experimentais**. É esperado: o aviso aparece por causa
da dimensão da arena. Clique com o **mouse** em **Continuar** (ou **Sim**, ao criar).

O menu inicial, o inventário e a pausa do Minecraft ainda precisam de mouse e teclado. **Daqui em diante, dentro do mundo, use só o
controle.**

## 4. Botões

| Ação | PlayStation | Xbox | Teclado e mouse |
|---|---|---|---|
| Andar | Analógico esquerdo | Analógico esquerdo | W A S D |
| Câmera | Analógico direito | Analógico direito | Mouse |
| Atacar | □ | X | Botão esquerdo |
| Ataque carregado | Segurar □ e soltar | Segurar X e soltar | Segurar o esquerdo e soltar |
| Defender | Segurar ○ | Segurar B | Segurar o direito |
| Esquivar | Direção + ✕ | Direção + A | Direção + Alt esquerdo |
| Pular | R1 | RB | Espaço |
| Travar ou soltar o alvo | R3 (apertar o analógico) | RS | R |
| Menu de treinamento | Options | Menu | K |
| Nos menus do mod: confirmar | ✕ | A | Enter |
| Nos menus do mod: voltar | ○ | B | Esc |

Nos menus do mod, escolha com o direcional ou o analógico esquerdo.

△/Y, L2/LT, R2/RT, L3/LS e o direcional estão **reservados**: não fazem nada na luta nesta versão. Voo, Ki e transformações ainda
não existem. L1/LB agacha fora do duelo e não faz nada dentro dele.

## 5. Teste

### 01. Controle

- [ ] O aviso **Controle conectado** apareceu com o nome certo.
- [ ] Fora do duelo, dá para andar, olhar em volta e pular.
- [ ] **Options/Menu** abre o menu **Treinamento**, e dá para navegar nele só com o controle.
- [ ] Em **Configurar controle**, os símbolos são os do seu controle. Se não forem, mude em **Ícones**.
- [ ] Dá para mudar **Zona morta** (0 a 40%) e **Câmera** (25 a 200%).
- [ ] Troque o botão de Ataque, feche, confira no duelo e depois use **Restaurar padrão**.
- [ ] Desligue o controle: aparece **Controle desconectado** e o personagem não fica andando sozinho. Ligue: ele volta.

Anotações: ______________________________________________

### 02. Arena e começo do duelo

Antes de começar, guarde onde você está e o que tem no inventário.

- [ ] **Options/Menu > Iniciar duelo** leva para a arena, de frente para o Rival de Treinamento.
- [ ] A contagem é 3, 2, 1 e **LUTEM!**, e ninguém ataca antes dela terminar.
- [ ] Os botões aparecem na parte de baixo da tela durante a contagem.
- [ ] Não dá para sair da arena.

Anotações: ______________________________________________

### 03. Câmera

- [ ] O personagem fica virado para o rival, e os dois aparecem na tela.
- [ ] A câmera se afasta quando vocês se afastam e se aproxima quando chegam perto.
- [ ] O analógico direito desvia a câmera, e ela volta sozinha ao soltar.
- [ ] **R3/RS** solta o alvo e mostra **Alvo livre**. Apertar de novo trava.
- [ ] Perto da parede, a câmera não atravessa o cenário nem treme.

Anotações: ______________________________________________

### 04. Ataques e combo

- [ ] Quatro toques em ritmo normal dão quatro golpes diferentes, e o último arremessa o rival.
- [ ] O contador de golpes aparece a partir do segundo acerto.
- [ ] Segurar o ataque por pouco mais de meio segundo e soltar dá um golpe mais forte.
- [ ] Segurando por uns 2 segundos, o carregado sai sozinho. É assim mesmo.
- [ ] Atacar de longe não acerta.
- [ ] Um golpe tira vida uma vez só.

Dano esperado (a vida é 100): 4, 4, 6 e 10 no combo; 15 no carregado.

Anotações: ______________________________________________

### 05. Defesa e esquiva

- [ ] Segurando a defesa de frente para o rival, cada golpe tira bem menos vida.
- [ ] Direção + esquiva desloca o personagem rápido para aquele lado.
- [ ] Sem direção, a esquiva não acontece. É assim mesmo.
- [ ] Esquivar duas vezes seguidas exige uma pequena espera (menos de um segundo).
- [ ] Esquivar na hora certa evita o golpe.
- [ ] Apanhando, sempre chega um momento em que dá para reagir.

Anotações: ______________________________________________

### 06. Rival

- [ ] Ele se aproxima, ataca, às vezes defende e às vezes esquiva.
- [ ] Ele não fica parado por muito tempo nem preso na parede.
- [ ] Ficando sem fazer nada, você perde.
- [ ] Dá para vencer. Dificuldade: fácil / boa / difícil.

Anotações: ______________________________________________

### 07. Fim da luta

- [ ] Quando a vida de alguém acaba, aparece **K.O.** por cerca de 3 segundos.
- [ ] O resultado mostra VITÓRIA ou DERROTA, tempo, maior combo e dano causado.
- [ ] **Revanche** recomeça com as duas vidas cheias e um só rival.
- [ ] **Sair** devolve você ao mesmo lugar, com o mesmo inventário, vida e fome. (○/B não sai desta tela, de propósito.)
- [ ] No meio de outra luta, **Options/Menu > Abandonar duelo** também devolve. O jogo não pausa com esse menu aberto.
- [ ] Comece uma luta, aperte Esc no teclado, salve e saia para o menu principal. Ao abrir o mundo, você está no lugar de origem.

Anotações: ______________________________________________

### Por último

- [ ] Repita uma luta com o controle por Bluetooth, se começou pelo cabo.
- [ ] Jogue cinco lutas seguidas. O jogo continua fluido e não fecha sozinho.

O que foi mais divertido? _________________________________

O que mais incomodou? ____________________________________

## 6. Se o controle não for reconhecido

Tente nesta ordem, parando quando funcionar:

1. Clique dentro da janela do Minecraft e aperte um botão do controle.
2. Troque o cabo (alguns só carregam) ou a porta USB. No Bluetooth, remova o controle do computador e pareie de novo.
3. Feche outros programas que usam o controle. Se a **Steam** estiver aberta, feche-a e abra o jogo de novo.
4. **Lista de controles.** Baixe `gamecontrollerdb.txt` do projeto SDL_GameControllerDB, no GitHub. Salve na pasta `config`, dentro
   da pasta do Minecraft, com o nome exato **`modminecraft-gamecontrollerdb.txt`**. Feche e abra o jogo: o arquivo só é lido ao iniciar.
5. **Steam Input.** Na Steam, use "Adicionar um jogo não Steam", escolha o launcher do Minecraft, ative o Steam Input para ele nas
   opções de controle e abra o launcher pela Steam.
6. Se nada resolver, envie o arquivo de log (parte 7). Quando o controle é visto mas não é conhecido, o log tem uma linha que começa
   com `Controle sem mapeamento`, com o código que falta.

Enquanto isso, dá para testar a luta com teclado e mouse.

## 7. Como relatar um problema

Copie e preencha, um por problema:

```
O que eu estava fazendo:
O que eu esperava:
O que aconteceu:
Acontece sempre, às vezes ou foi uma vez só?
Controle (modelo) e conexão (USB ou Bluetooth):
```

Junte:

- uma foto ou um vídeo curto da tela. **F2** salva uma captura na pasta `screenshots`;
- o arquivo **`logs/latest.log`** da pasta do Minecraft. Copie **antes** de abrir o jogo de novo, porque ele é substituído;
- se o jogo fechou sozinho, o arquivo mais recente da pasta `crash-reports`.
