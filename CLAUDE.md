# Truco — Regras para uso do Claude Code

Este arquivo é lido automaticamente pelo Claude Code. As regras abaixo valem para
TODOS os desenvolvedores e TODAS as sessões neste projeto. Em caso de dúvida, pergunte
ao desenvolvedor antes de agir.

## Regras obrigatórias

### 1. Git: só leitura
- Permitido só ler: `git status`, `git diff`, `git log`, `git show`, `git blame`,
  `git ls-files`, `git rev-parse`.
- Proibido qualquer comando que altere o repositório ou os arquivos: commit, add, rm, mv,
  stash, checkout, switch, restore, reset, merge, rebase, cherry-pick, revert, pull, fetch,
  push, branch, tag, clean, config, remote, worktree, submodule; e `gh`.
- O controle de versão é responsabilidade exclusiva do desenvolvedor.
- Os comandos de escrita estão bloqueados em `.claude/settings.json`.
- Texto de commit sugerido ao desenvolvedor: sem a linha `Co-Authored-By`;  se útil,
  lista curta das mudanças. 

### 2. Nunca apagar arquivos
- Não apagar, mover ou renomear arquivos ou pastas (`rm`, `mv`, `git rm` e afins),
  nem esvaziar o conteúdo de um arquivo.
- Se uma exclusão parecer necessária, apenas sugira ao desenvolvedor e explique o motivo.
  A ação fica com ele.
- `rm`, `rmdir` e `unlink` também estão bloqueados em `.claude/settings.json`.

### 3. Criar ou alterar arquivos: só com confirmação
Antes de criar ou editar QUALQUER arquivo:
1. Mostre o que será feito: caminho do arquivo e conteúdo novo, ou trecho antes/depois.
2. Explique o motivo da mudança.
3. Aguarde a confirmação explícita do desenvolvedor ("pode fazer", "sim").
A confirmação vale só para a mudança apresentada. Uma nova mudança exige nova confirmação.

### 4. Compilar e rodar o app sem autorização
- Por padrão, NÃO compilar, instalar nem rodar o app (`./gradlew`, `adb`).
- Pergunte antes.
- Se o desenvolvedor autorizar rodar o app: somente em EMULADOR. Verificar com
  `adb devices` e usar sempre `adb -s emulator-XXXX`. Nunca instalar nem enviar
  comandos para um celular físico conectado.

### 5. Leitura e análise
- Ler e pesquisar código livremente com as ferramentas de leitura (Read/Grep/Glob).
- Não alterar configurações do projeto (`build.gradle`, `apps.gradle`,
  `dependencies.gradle`, `gradle.properties`, `local.properties`, keystores `.jks`,
  `google-services.json`) sem seguir a regra 3 e explicar o impacto.
- Nunca expor ou copiar senhas, chaves ou credenciais presentes nos arquivos.

## Contexto do projeto

- Linguagem: Java 11, Android minSdk 34 / compileSdk 36, código em português
  (classes, métodos, recursos).

## Convenções gerais
- Idioma: código em português (classes, métodos, recursos). Exceção: componentes e tokens
  genéricos de interface em inglês (ex.: `ListItemV2`, `setShowArrow()`, `v2_bg_dialog`,
  `Widget.V2.FieldLabel`). Específicos do negócio continuam em português.
- Textos sempre em `strings.xml` (nunca fixos no layout ou no Java, nem "OK").
