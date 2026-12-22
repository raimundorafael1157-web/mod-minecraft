# Guia para assistentes de IA

Leia antes de propor ou alterar código.

## Projeto

- Minecraft Java 1.20.1, Forge 47.4.32, Java 17, mapeamentos oficiais da Mojang.
- Não use APIs de Fabric, NeoForge ou de outras versões do Minecraft.
- `mod_id`: `modminecraft` (provisório). Se mudar, atualize `gradle.properties`, `ModMinecraft.MOD_ID` e as pastas em `assets/` e `data/`.
- Registros em `src/main/java/br/modminecraft/registry/`, sempre com `DeferredRegister`.
- Todo texto visível vai em `pt_br.json` e `en_us.json`.
- Código que só existe no cliente fica isolado, para não quebrar servidor dedicado.
- Texturas, modelos e sons próprios; nada extraído de outros jogos ou mods.

## Divisão de trabalho

- **ChatGPT:** ideias, design das mecânicas, textos, conceito das texturas e revisão de código.
- **Claude:** implementação, compilação, testes e commits.
- Uma tarefa por vez, e só um assistente altera o código de cada vez.

## Formato para pedir uma funcionalidade

1. **Nome** (português e inglês)
2. **O que é:** item, bloco, mob, mecânica...
3. **Comportamento:** o que acontece e quando
4. **Números:** dano, vida, duração, chance
5. **Como obter:** receita, drop ou geração no mundo
6. **Pronto quando:** como conferir no jogo

## Antes de concluir

Rode `./gradlew build`. Não diga que algo funciona sem ter compilado e testado.
