# Truco — Regras para uso do Claude Code

Este arquivo é lido automaticamente pelo Claude Code. As regras abaixo valem para
TODAS as sessões neste projeto. Em caso de dúvida, pergunte antes de agir.

## Regras obrigatórias

### 1. Git: só leitura
- Permitido só ler: `git status`, `git diff`, `git log`, `git show`, `git blame`,
  `git ls-files`, `git rev-parse`.
- Proibido qualquer comando que altere o repositório (commit, add, rm, mv, stash,
  checkout, switch, restore, reset, merge, rebase, cherry-pick, revert, pull, fetch,
  push, branch, tag, clean, config, remote, worktree, submodule) e `gh`.
- O controle de versão é responsabilidade exclusiva do desenvolvedor.
- Ao final de uma mudança, sugerir texto de commit: sem `Co-Authored-By`; se útil,
  lista curta das mudanças.

### 2. Nunca apagar arquivos
- Não apagar, mover, renomear nem esvaziar arquivos/pastas (`rm`, `del`,
  `Remove-Item`, `mv`, `Move-Item`, `ren`, `git rm`...).
- Se uma exclusão parecer necessária, apenas sugira e explique o motivo.
  A ação fica com o desenvolvedor.

### 3. Criar ou alterar arquivos: só com confirmação
Antes de criar ou editar QUALQUER arquivo:
1. Mostre o caminho e o conteúdo novo, ou o trecho antes/depois.
2. Explique o motivo.
3. Aguarde confirmação explícita ("pode fazer", "sim").
A confirmação vale só para a mudança apresentada. Uma nova mudança exige nova confirmação.

### 4. Não compilar nem rodar o app sem autorização
- Por padrão, NÃO executar `gradlew`, `adb` nem instalar o app. Pergunte antes.
- Se autorizado: somente em EMULADOR (`adb devices` + `adb -s emulator-XXXX`).
  Nunca instalar nem enviar comandos a um celular físico.

### 5. Banco de dados (Room) — proteger o histórico do usuário
- Qualquer mudança em entidade (`classe/*` com `@Entity`) exige:
  1. incrementar `AppRoomDatabase.DBVERSION`;
  2. criar `MIGRATION_X_Y` com o SQL e registrá-la em `addMigrations(...)`;
  3. conferir o schema gerado em `app/schemas/`.
- Proibido `fallbackToDestructiveMigration()` e qualquer mudança que apague dados.
- Não alterar o nome do banco (`"app_database"`), senão os dados existentes se perdem.
- Nomes de colunas seguem o padrão PascalCase existente (`PartidaID`, `PontosTime1`).

### 6. Arquivos sensíveis
- Não alterar `build.gradle`, `app/build.gradle`, `settings.gradle`, `gradle.properties`,
  `local.properties`, `app/jks/*.jks` sem seguir a regra 3 e explicar o impacto.
- Nunca copiar/expor senhas ou chaves (o `app/build.gradle` contém credenciais do keystore).

## Contexto do projeto

App Android (Java 11, minSdk 34, compileSdk/targetSdk 36) para marcar o placar de truco
entre 2 times. Ao marcar cada mão, o "pé" (quem dá as cartas) roda para o próximo
jogador. Tudo fica em banco local (Room) para histórico e estatísticas.

### Glossário (domínio → código)
| Domínio | No código |
|---|---|
| Pé (quem dá as cartas) | `Partida.JogadorID`, `jogadorPe` em `JogoFragment` |
| Mão / rodada (vale 1, 3, 6, 9 ou 12) | `PartidaJogada` (uma linha por mão) |
| Queda (time chega a 12 pontos) | `Partida.VitoriaTime1/2`, `PartidaJogador.QuedasGanhas/Perdidas` |
| Partida (sessão de jogo, várias quedas) | `Partida` |
| Estatística do jogador na partida | `PartidaJogador` (vitórias/derrotas = mãos em que ele era o pé) |
| Ordem de rodízio do pé | `Jogador.Ordem` (1..N, 0 = fora da partida) |

### Arquitetura
- Activity única (`MainActivity`) + Navigation Drawer + Fragments em `ui/`.
- Sem ViewModel/MVVM: os Fragments acessam os DAOs direto
  (`AppRoomDatabase.getDatabase(ctx)`, com `allowMainThreadQueries()`).
- Partida ativa guardada em SharedPreferences (`KEY_PARTIDAID_ATIVA`).
- Nova partida avisa o `JogoFragment` via `LocalBroadcastManager` (`ACTION_NOVA_PARTIDA`).
- Gráficos com MPAndroidChart. Sem testes automatizados.
- Seguir o padrão existente; não introduzir nova arquitetura/biblioteca sem pedir.

## Convenções
- Código em português (classes, métodos, recursos); termos técnicos genéricos podem
  ficar em inglês.
- Textos de interface em `strings.xml` em código novo ou alterado (nunca fixos no
  layout ou no Java, nem "OK"). Não refatorar textos antigos sem pedir.
- Arquivos em UTF-8, fim de linha CRLF.
