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
**Claude** num relance — os mesmos limites compartilhados pelo app Claude, pelo
claude.ai e pelo Claude Code. **Entre uma vez com sua conta Claude; nenhuma
chave ou token para copiar.**

- **Sessão** — a janela móvel de 5 horas, com o horário de reset
- **Semana** — a janela móvel de 7 dias, com o horário de reset

Ele lê os mesmos números da página *Configurações → Uso* do claude.ai (e do
`/usage` do Claude Code), e o design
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
- 🔑 **Sem chave** — toque em *Entrar com Claude* e faça login como num navegador; o widget guarda a sessão
- 📱 **Abre o app Claude** — tocar no widget abre direto o app oficial do Claude; ⚙ abre as configurações
- 🇧🇷 **Português (BR) e inglês** — segue o idioma do celular
- 🔄 **Atualização automática** — a cada 30 minutos via WorkManager, mais um botão ⟳ manual
- 📴 **Amigável offline** — os resultados ficam em cache; sem internet ou com a API congestionada, o widget mostra os dados salvos com um aviso em vez de martelar o endpoint
- 🪶 **Minúsculo** — nenhuma dependência de terceiros além de AndroidX core + WorkManager

## Como funciona

Tocar em **Entrar com Claude** abre o claude.ai dentro do app. Depois do login,
o widget guarda essa sessão (só no celular) e lê
`GET https://claude.ai/api/organizations/{org}/usage` — a requisição por trás
da página *Configurações → Uso* do claude.ai. Ela devolve os objetos
`five_hour` e `seven_day`, cada um com `utilization` (0–100) e `resets_at`. Se
a verificação anti-robô do claude.ai recusar uma requisição HTTP simples, o app
pergunta por uma WebView invisível, que passa como um navegador normal.

> **Por que não ler o login direto do app Claude?** O Android isola os dados de
> cada app; nenhum outro app consegue ler a sessão do app Claude sem root.
> Entrar uma vez aqui é o mais próximo disso — mesma conta, mesmos limites — e
> tocar no widget abre o app Claude.

O caminho antigo continua em *Avançado*: cole um token OAuth do Claude Code e o
widget chama `GET https://api.anthropic.com/api/oauth/usage`.

## Começando

1. **Requisitos** — um celular Android 8.0+ e um plano Claude **Pro/Max**.
2. **Instale** — baixe o `claude-limit-widget-debug` da execução mais recente do
   workflow [**Build APK**](https://github.com/NONATO-03/claude-limit-widget/actions)
   (descompacte → instale o APK), ou compile do código-fonte (abaixo).
3. **Adicione o widget** — segure a tela inicial → *Widgets* → **Limites do Claude**.
4. **Entre** — toque em **Entrar com Claude** e faça login com a conta que você
   usa no app Claude. Depois, **Pronto**.

Dicas de login:

- Use **Continuar com e-mail**. O Google bloqueia o próprio login dentro de
  outros apps (*"disallowed_useragent"*); se sua conta Claude é do Google,
  digite esse mesmo Gmail — o claude.ai associa as contas pelo e-mail.
- Se o claude.ai mandar um **link** por e-mail em vez de um código, copie e
  toque em **Colar link** na tela de login (ou compartilhe o link com o
  *Limites do Claude*).
- Se o widget disser que você saiu da conta, toque em ⚙ → **Entrar de novo**.
  **Sair** nas configurações apaga a sessão e os números salvos.

### Avançado: token do Claude Code

Se o login não funcionar para você, abra *Avançado: usar um token do Claude
Code* nas configurações e cole o `accessToken` de um computador onde o Claude
Code está logado:

| Sistema | Onde |
| --- | --- |
| **Windows** | `%USERPROFILE%\.claude\.credentials.json` → `claudeAiOauth.accessToken` |
| **Linux / WSL** | `~/.claude/.credentials.json` → `claudeAiOauth.accessToken` |
| **macOS** | Acesso às Chaves → busque *"Claude Code-credentials"* |

```sh
jq -r '.claudeAiOauth.accessToken' ~/.claude/.credentials.json
```

Esses tokens expiram em poucas horas — por isso o login virou o padrão.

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
│   ├── ConfigActivity.kt      # configurações: entrar, sair, token avançado
│   ├── LoginActivity.kt       # login no claude.ai numa WebView
│   ├── ClaudeApp.kt           # abre o app oficial do Claude
│   ├── UsageApi.kt            # uso do claude.ai + endpoint do token do Claude Code
│   ├── WebViewFetcher.kt      # plano B com motor de navegador para o claude.ai
│   ├── UsageWorker.kt         # atualização via WorkManager (30 min + manual)
│   ├── Usage.kt               # modelo de dados + formatação do reset
│   └── Prefs.kt               # sessão/token + cache de uso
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

**Meu login fica seguro?**
A sessão fica no armazenamento privado do app e na WebView dele, e só é
enviada para o `claude.ai`. **Sair** apaga as duas.

**Dá para usar o login do app Claude sem entrar de novo?**
Não. O Android isola os dados de cada app, então nenhum outro app consegue
lê-los. Você entra uma vez aqui; o widget guarda a sessão até o claude.ai
encerrá-la.

**O widget diz que a API está congestionada.**
O endpoint de uso limita requisições de forma agressiva. O widget recua e
mostra os dados em cache; ele se recupera sozinho num ciclo seguinte.

**Funciona com o plano gratuito?**
Os limites de sessão/semana são um recurso de assinatura — sem assinatura,
não há nada para exibir.

## Aviso

Projeto de hobby não oficial — sem afiliação ou endosso da Anthropic. Os
endpoints de uso não são documentados e podem mudar ou desaparecer. A faísca neste
app é uma homenagem original desenhada à mão, não o ativo da Anthropic.

## Licença

[MIT](LICENSE)
