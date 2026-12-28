# LinguaForge 0.1.0 (Forge 1.16.5)

## Instalar no Windows
Baixe e abra `instalar.bat`.

## Compilar
Requer JDK 8, internet e Gradle 7.x. Na pasta do projeto: `gradle build`.
O .jar sai em `build/libs`. Copie para a pasta `mods`.

## Usar
1. Rode um LibreTranslate local: `pip install libretranslate` e `libretranslate --load-only en,pb`.
2. Copie `glossario.json` para `config/linguaforge/`.
3. No jogo, escolha o idioma Português (Brasil).

Correções manuais: `config/linguaforge/correcoes.json`, no formato {"texto em inglês": "sua tradução"}.
Opções: `config/linguaforge/linguaforge.properties` (chaves `url` e `target`).

## O que cobre
- Itens, blocos, menus e dicas vindos de arquivos de idioma.
- Missões do FTB Quests: altera os .snbt e guarda os originais em `linguaforge/original`.
  Reinicie o jogo (ou recarregue as missões) depois que a tradução terminar.
- Livros do Patchouli: gera o resource pack `LinguaForge`; ative-o no jogo.
  Funciona só em livros que carregam conteúdo de resource packs.
- Textos fixos no código: apenas dicas de itens simples.

## Limites conhecidos
- Telas que usam `I18n` diretamente continuam em inglês.
- Outros textos fixos no código exigiriam Mixins (não incluídos).
- O mod compila no GitHub Actions, mas ainda não foi testado no jogo.
