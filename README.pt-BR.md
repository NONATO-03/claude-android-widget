<p align="center">
  <img src="assets/banner.png" alt="Claude Limit Widget" width="100%" />
</p>

<p align="center">
  <a href="README.md">English</a> · <b>Português (BR)</b>
</p>

<p align="center">
  <a href="https://github.com/NONATO-03/claude-limit-widget/actions/workflows/android.yml"><img src="https://github.com/NONATO-03/claude-limit-widget/actions/workflows/android.yml/badge.svg" alt="Build APK" /></a>
  <img src="https://img.shields.io/badge/plataforma-Android%208%2B-3DDC84?logo=android&logoColor=white" alt="Android 8+" />
  <img src="https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/licen%C3%A7a-MIT-D97757" alt="MIT" />
</p>

# Claude Limit Widget

Um widget de tela inicial para Android que mostra seus limites de uso do
**Claude Code** num relance:

- **Sessão** — a janela móvel de 5 horas, com o horário de reset
- **Semana** — a janela móvel de 7 dias, com o horário de reset

Ele lê os mesmos números do comando `/usage` do próprio Claude Code, e o design
é 100 % Claude: creme quente, tinta suave, medidores em terracota, detalhes em
serifa, uma faísca desenhada à mão e uma linha de status escrita na voz
editorial da Claude.

## Capturas de tela

| Claro | Escuro (no limite) |
| :---: | :---: |
| ![Widget no modo claro](assets/widget-light.png) | ![Widget no modo escuro](assets/widget-dark.png) |

## Recursos

- 📊 **Os dois limites, ao vivo** — utilização da sessão (5 h) e da semana (7 d) com horários de reset
- 🎨 **Tema Claude de ponta a ponta** — creme `#FAF9F5`, tinta `#141413`, terracota `#D97757`; o modo escuro segue o carvão `#262624` da Claude automaticamente
- 🔥 **Estados de aquecimento** — medidores e porcentagens ficam vermelho-escuros a partir de 85 %, e a linha de status muda com o uso: *"All quiet — plenty of headroom." → "Warming up nicely." → "Running hot — pace yourself." → "Redline — a limit is imminent."*
- 🔄 **Atualização automática** — a cada 30 minutos via WorkManager, mais um botão ⟳ manual
- 📴 **Amigável offline** — os resultados ficam em cache; sem internet ou com a API congestionada, o widget mostra os dados salvos com um aviso em vez de martelar o endpoint
- 🪶 **Minúsculo** — nenhuma dependência de terceiros além de AndroidX core + WorkManager

## Como funciona

O widget chama o endpoint de uso OAuth da Anthropic —
`GET https://api.anthropic.com/api/oauth/usage` com o header
`anthropic-beta: oauth-2025-04-20` — usando o seu token OAuth do Claude Code.
A resposta contém os objetos `five_hour` e `seven_day`, cada um com
`utilization` (0–100) e `resets_at`. É exatamente o que o comando `/usage`
do Claude Code mostra.

> **Importante:** isso precisa do token que o **Claude Code (o CLI do
> terminal)** guarda quando você loga com a sua assinatura do Claude. *Não*
> é a chave de API de desenvolvedor do Console, e não existe como ler esses
> limites de uma sessão web comum do claude.ai — esses números só existem
> atrás do token do próprio Claude Code.

## Começando

### 1. Requisitos

- Um celular Android 8.0+
- Uma assinatura **Claude Pro/Max**, logada no **Claude Code** em algum computador

### 2. Instale o app

Baixe o `claude-limit-widget-debug` da execução mais recente do workflow
[**Build APK**](https://github.com/NONATO-03/claude-limit-widget/actions)
(descompacte → instale o APK), ou compile do código-fonte (abaixo).

### 3. Copie seu token

No computador onde o Claude Code está logado:

| Sistema | Onde |
| --- | --- |
| **Windows** | `%USERPROFILE%\.claude\.credentials.json` → `claudeAiOauth.accessToken` |
| **Linux / WSL** | `~/.claude/.credentials.json` → `claudeAiOauth.accessToken` |
| **macOS** | Acesso às Chaves → busque *"Claude Code-credentials"* |

Comando único no Windows (PowerShell):

```powershell
(Get-Content "$env:USERPROFILE\.claude\.credentials.json" | ConvertFrom-Json).claudeAiOauth.accessToken
```

Comando único no Linux / WSL / macOS com jq:

```sh
jq -r '.claudeAiOauth.accessToken' ~/.claude/.credentials.json
```

### 4. Adicione o widget

Segure um espaço vazio da tela inicial → *Widgets* → **Claude Code limits** →
cole o token → **Save & refresh**. Pronto.

> ⚠️ **Os tokens expiram em poucas horas.** Se o widget disser que o token foi
> rejeitado, abra o Claude Code, mande qualquer mensagem pra ele (isso renova o
> token guardado), e copie e cole o token novo. Trate o token como uma senha —
> ele fica no armazenamento privado do app e só é enviado para
> `api.anthropic.com`.

## Compilando do código-fonte

Abra o projeto no Android Studio, ou na linha de comando:

```sh
gradle :app:assembleDebug   # Gradle 8.7+, JDK 17, Android SDK 35
```

(O wrapper não está no repositório; o Android Studio ou `gradle wrapper`
configuram um.)

## Estrutura do projeto

```
app/src/main/
├── java/dev/nonato/claudelimits/
│   ├── ClaudeLimitWidget.kt   # AppWidgetProvider: renderiza o widget
│   ├── ConfigActivity.kt      # tela de entrada do token
│   ├── UsageApi.kt            # chama o endpoint de uso OAuth
│   ├── UsageWorker.kt         # atualização via WorkManager (30 min + manual)
│   ├── Usage.kt               # modelo de dados + formatação do reset
│   └── Prefs.kt               # armazenamento do token + cache de uso
└── res/
    ├── layout/widget_claude_limits.xml   # o widget em si
    ├── drawable/ic_spark.xml             # homenagem à faísca, à mão
    └── values{,-night}/colors.xml        # paleta Claude, claro e escuro
```

## Paleta de design

| Papel | Claro | Escuro |
| --- | --- | --- |
| Fundo | `#FAF9F5` | `#262624` |
| Texto | `#141413` | `#FAF9F5` |
| Destaque / medidores | `#D97757` | `#D97757` |
| Trilho do medidor | `#ECE9DF` | `#3B3A36` |
| Quente (≥ 85 %) | `#B0432F` | `#E0574B` |

## Perguntas frequentes

**Por que não tem botão "Entrar com a Claude"?**
A Anthropic não oferece um fluxo OAuth para apps de terceiros; o login usado
pelo Claude Code é privado dele. Colar o token que o Claude Code já possui é
o caminho confiável.

**O widget diz que a API está congestionada.**
O endpoint de uso limita requisições de forma agressiva. O widget recua e
mostra os dados em cache; ele se recupera sozinho num ciclo seguinte.

**Funciona com o plano gratuito?**
Os limites de sessão/semana são um recurso de assinatura — sem assinatura,
não há nada para exibir.

## Aviso

Projeto de hobby não oficial — sem afiliação ou endosso da Anthropic. O
endpoint de uso não é documentado e pode mudar ou desaparecer. A faísca neste
app é uma homenagem original desenhada à mão, não o ativo da Anthropic.

## Licença

[MIT](LICENSE)
