# Mod Minecraft

Mod para **Minecraft Java 1.20.1 (Forge 47.4.32)**. Versão 0.6.0: duelo 1 contra 1 contra um rival controlado
pela IA, campanha de missões, ficha de atributos e carga de Ki. O nome exibido ainda é provisório.

## Jogar

1. Entre em um mundo. Se aparecer o aviso de "ajustes experimentais", clique em **Continuar**: a arena é uma dimensão própria do mod.
2. Aperte **Options/Start** no controle ou **K** no teclado e escolha iniciar o duelo. O comando `/duelo` faz o mesmo.
3. Para desistir, use o mesmo menu ou `/duelo sair`. Você volta ao lugar de origem com seus itens, vida e experiência.

| Ação | PlayStation | Xbox | Teclado e mouse |
|---|---|---|---|
| Atacar (segure para carregar) | □ | X | Botão esquerdo |
| Defender | ○ | B | Botão direito |
| Esquivar, com uma direção | ✕ | A | Alt esquerdo |
| Travar ou soltar o alvo | R3 | RS | R |
| Transformar (próxima forma) | R2 | RT | G |
| Voltar à forma base | L1 + R2 | LB + RT | Shift + G |
| Carregar Ki (segure) | L2 | LT | C |
| Pergaminho dos Mestres | Share | Back | J |
| Atalhos | Direcional ↑ | Direcional ↑ | V |
| Menu | Options | Start | K |

Os botões, a zona morta e a sensibilidade mudam no menu. Controles físicos ainda não foram testados: veja o
[roteiro de testes](docs/TESTES_0.1.0.md). As regras da luta estão em [docs/COMBATE.md](docs/COMBATE.md).

Na primeira entrada em um mundo, o mod pergunta a raça. O **Saiyajin** pode usar a skin da conta, com cabelo 3D por cima, ou a
skin do mod. Dá para mudar depois em Menu > **Raça e aparência**. O que testar está em [docs/TESTES_0.2.0.md](docs/TESTES_0.2.0.md).

O Saiyajin tem as formas **Super Saiyajin 1, 2 e 3**. De fábrica elas só mudam o visual e gastam Ki. Dano, defesa,
velocidade e gasto ficam em `config/modminecraft-common.toml`. O que testar está em [docs/TESTES_0.4.0.md](docs/TESTES_0.4.0.md).

A campanha começa no **Pergaminho dos Mestres > Mapa > Salão do Iram**. O que testar está em
[docs/TESTES_0.6.0.md](docs/TESTES_0.6.0.md). A Terra também pode ser visitada com o comando `/terra`: veja
[docs/TESTES_0.5.0.md](docs/TESTES_0.5.0.md).

Os planos para Terra, Sala do Tempo, pós-vida e planetas estão em [docs/design/DIMENSOES.md](docs/design/DIMENSOES.md).

## Compilar

Precisa do Java 17 ou mais novo para rodar o Gradle; o Java 17 do mod é baixado automaticamente se faltar.

- Windows: `gradlew.bat build`
- Linux/macOS: `./gradlew build`

O arquivo para jogar é `build/libs/modminecraft-<versão>.jar`, **sem** `-unobfuscated` no nome.
Copie para a pasta `mods` de uma instalação com Forge 1.20.1.

Para testar direto do projeto: `gradlew.bat runClient`.

## Como confirmar que funcionou

No modo criativo aparece a aba **Mod Minecraft** com o **Bloco de Teste** (textura de ouro).

## Trabalhar com ChatGPT e Claude

Veja [AGENTS.md](AGENTS.md): regras do projeto e divisão de trabalho.
