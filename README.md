# Mod Minecraft

Base de um mod para **Minecraft Java 1.20.1 (Forge 47.4.32)**. Nome e tema ainda a definir.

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
