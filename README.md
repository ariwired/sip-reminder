# Sip Reminder

Lembrete de hidratação para Android, de uso pessoal. O app mostra a notificação "Beber água" em intervalos regulares, do mesmo tipo das notificações de mensagem: aparece no topo da tela, vibra e some ao tocar ou arrastar. Não é um despertador e não abre tela cheia. O Mi Fitness repassa a notificação ao Redmi Watch 6 Lite, e o relógio vibra. O consumo é registrado no celular, e o histórico mostra o total de cada dia.

## Para que serve

- Lembrar de beber água durante o dia, com aviso no pulso.
- Registrar quanto foi bebido: três botões rápidos configuráveis (padrão +200, +300 e +500 ml) ou quantidade livre (1 a 5000 ml).
- Acompanhar a meta diária (1000 a 5000 ml) com barra de progresso no app, na notificação e no widget. A meta pode ser calculada pelo peso (35 ml/kg) com o IMC da pessoa, ou digitada.
- Consultar o histórico filtrando por últimos 7 ou 30 dias, por mês, por intervalo de datas ou tudo, com total, média e dias em que a meta foi atingida. Tocar em um dia mostra os registros e permite apagar um registro errado.
- Parar de lembrar no dia em que a meta é atingida (opcional) e reiniciar a contagem a cada copo registrado.
- Ver o gráfico dos últimos 7 dias e o total por dia.
- Registrar pelo widget da tela inicial ou pelo bloco nas configurações rápidas (cortina de notificações), sem abrir o app.
- Pausar os lembretes por 1 hora (reunião, aula, cinema) sem desligá-los.
- Vibração leve de confirmação e animação do total e da barra a cada registro.
- Exportar todos os registros para um arquivo CSV e importar de volta (backup e troca de celular).
- Modo escuro automático, conforme o tema do sistema.

O app não rastreia saúde, não calcula meta e não envia dados a nenhum servidor.

## Como funciona

1. O usuário liga o lembrete e define o intervalo (30 min a 2 h) e a janela de horário (padrão: 08:00 às 22:00).
2. O app agenda um disparo no `AlarmManager` do Android. "Alarme" aqui é só o agendador do sistema: quando ele dispara, o app mostra uma notificação comum com o progresso do dia ("1500 de 2000 ml (75%)"), uma barra de progresso e os três botões rápidos (**+200 ml**, **+300 ml**, **+500 ml**).
3. O Mi Fitness, que mantém o relógio conectado ao celular por Bluetooth, espelha a notificação no Redmi Watch 6 Lite.
4. O usuário registra o consumo de dois modos: pelo botão da notificação (sem abrir o app) ou pela tela principal. Ao registrar, a notificação é removida.
5. Cada registro é gravado em um banco SQLite local. O histórico soma os registros por dia.

O relógio funciona só como tela de aviso. Não há app dentro do relógio: o Redmi Watch 6 Lite não tem SDK público para apps de terceiros, e por isso o aviso depende do espelhamento de notificações do Mi Fitness.

```
 ┌───────────────────────── Celular (Android) ─────────────────────────┐
 │                                                                     │
 │  AlarmManager ──dispara──► ReminderReceiver                         │
 │       ▲                      │  1. mostra a notificação             │
 │       │                      │  2. agenda o próximo disparo         │
 │  ReminderScheduler ◄─────────┘                                      │
 │       ▲                                                             │
 │       │ (reagenda)        Notificação "Beber água"                  │
 │  BootReceiver                │            │                         │
 │  (reinício / atualização)    │            └─ botões "+200/+300/+500"│
 │                              │                    │                 │
 │                              │             DrinkActionReceiver      │
 │                              │                    │                 │
 │  MainActivity ───────────────┼────────────► WaterDb (SQLite)       │
 │  (registro, histórico,       │               tabela "ingestao"      │
 │   configuração)              │                                      │
 │                              ▼                                      │
 │                        Mi Fitness ── Bluetooth ──► Redmi Watch 6 Lite
 └─────────────────────────────────────────────────────────────────────┘
```

## Versões fixadas

O build é reproduzível porque todas as versões estão fixadas no repositório. Não atualize nenhuma delas sem necessidade.

| Componente | Versão | Onde está definida |
|---|---|---|
| Gradle | 8.14.3, com SHA-256 verificado no download | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin | 8.10.1 | `build.gradle.kts` |
| Kotlin | 2.1.21 | `build.gradle.kts` |
| JDK para rodar o Gradle | 21 (Gradle 8.14.3 não roda em Java 25+) | `gradle/gradle-daemon-jvm.properties` |
| Bytecode gerado | Java 17 | `app/build.gradle.kts` |
| Android SDK | compileSdk e targetSdk 35, minSdk 26 (Android 8.0) | `app/build.gradle.kts` |
| JUnit (só testes, não vai no APK) | 4.13.2 | `app/build.gradle.kts` |

Se o Android Studio sugerir atualizar o Android Gradle Plugin (*AGP Upgrade Assistant*), recuse. A atualização muda o build e pode exigir ajustes.

## Estrutura

```
AguaLembrete/
├── app/
│   ├── build.gradle.kts            configuração do app, assinatura e build types
│   ├── proguard-rules.pro          vazio: o manifest já preserva o que o R8 precisa
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/br/ari/agua/   código-fonte (Kotlin)
│       │   └── res/                layouts, cores, ícones, regras de backup
│       ├── debug/res/              nome "Sip Reminder (debug)" para o build de teste
│       └── test/java/br/ari/agua/  testes de unidade (JVM)
├── gradle/wrapper/                 Gradle Wrapper (jar + versão + checksum)
├── gradle/gradle-daemon-jvm.properties   fixa o JDK 21 para rodar o Gradle
├── gradlew, gradlew.bat            executam o Gradle fixado, sem instalar nada
├── build.gradle.kts, settings.gradle.kts, gradle.properties
└── keystore.properties.example     modelo da configuração de assinatura
```

## 1. Preparar o computador (uma vez)

Requisitos: Windows 10/11, macOS ou Linux, 8 GB de RAM no mínimo (16 GB recomendado para usar o emulador) e cerca de 10 GB livres.

No Windows, os dois instaladores podem ser obtidos pelo `winget`, que confere o SHA-256 de cada um:

```powershell
winget install --id Google.AndroidStudio --exact
winget install --id EclipseAdoptium.Temurin.21.JDK --exact
```

1. Instale o **Android Studio** estável mais recente: <https://developer.android.com/studio>. Na instalação, aceite os componentes padrão (*Android SDK*, *Android SDK Platform-Tools* e *Android Virtual Device*).
2. Instale um **JDK 21**, por exemplo o Eclipse Temurin 21: <https://adoptium.net/temurin/releases/?version=21>. É obrigatório: o Android Studio recente traz o Java 25, e o Gradle 8.14.3 falha com ele (a mensagem de erro é só `What went wrong: 25.0.x`). O arquivo `gradle/gradle-daemon-jvm.properties` faz o Gradle procurar e usar o JDK 21 instalado sozinho, tanto no Android Studio quanto na linha de comando.
3. Abra o Android Studio e conclua o *Setup Wizard* (opção **Standard**).
4. Em **Settings > Languages & Frameworks > Android SDK**:
   - aba **SDK Platforms**: marque **Android 15.0 ("VanillaIceCream") – API 35**;
   - aba **SDK Tools**: confirme **Android SDK Build-Tools** e **Android SDK Platform-Tools**.
   - Clique em **Apply**.

## 2. Abrir o projeto

1. **File > Open** e selecione a pasta `AguaLembrete` (a que contém `settings.gradle.kts`).
2. Se aparecer *Trust Project?*, confirme.
3. Aguarde o **Gradle Sync**. Na primeira vez ele baixa o Gradle 8.14.3 (o checksum é conferido automaticamente), o Android Gradle Plugin e o JUnit. O Android Studio cria o arquivo `local.properties` com o caminho do SDK. Esse arquivo é pessoal e não vai para o git.
4. Se o sync falhar com "SDK not found" ou "failed to find target android-35", volte ao passo 4 da seção 1.
5. Se o sync falhar com "Cannot find a Java installation … matching languageVersion=21", o JDK 21 não está instalado (passo 2 da seção 1).

## 3. Rodar os testes

Os testes de unidade cobrem o cálculo do próximo lembrete: janela no mesmo dia, janela que atravessa a meia-noite, janela de 24 h e o primeiro aviso antes da abertura da janela.

- **Android Studio:** clique com o botão direito em `app/src/test/java` > **Run 'Tests in ...'**.
- **Linha de comando:** veja a seção 7.

## 4. Testar no celular com cabo USB (build debug)

O build **debug** instala como um app separado, `br.ari.agua.debug`, chamado **"Sip Reminder (debug)"**. Ele tem banco e configurações próprios e não interfere no app de uso diário.

1. No celular: **Configurações > Sobre o telefone** e toque 7 vezes em **Versão do SO** (Xiaomi/HyperOS) ou **Número da versão** (outros aparelhos) para liberar as opções de desenvolvedor.
2. Em **Configurações > Configurações adicionais > Opções do desenvolvedor**, ative **Depuração USB**. Em aparelhos Xiaomi, ative também **Instalar via USB**, que exige estar logado na conta Mi.
3. Conecte o cabo e aceite **Permitir depuração USB** no celular.
4. No Android Studio, escolha o celular na lista de dispositivos (barra superior) e clique em **Run ▶**.

### Emulador (sem relógio)

O emulador serve para ver a tela e a notificação, mas não se conecta ao Mi Fitness. Em **Tools > Device Manager > Create Virtual Device**, escolha um Pixel com imagem de **API 35** e clique em **Run ▶**.

## 5. Roteiro de verificação

Siga este roteiro depois de instalar qualquer versão nova.

| # | Ação | Resultado esperado |
|---|---|---|
| 1 | Abra o app e ligue **Lembrar de beber água** | Pede permissão de notificação; depois mostra "Próximo lembrete: …" |
| 2 | Anote o horário do próximo lembrete, feche o app e abra de novo | O horário **continua o mesmo** (abrir o app não adia o lembrete) |
| 3 | Mude o intervalo de 1 h para 30 min | O próximo lembrete passa a ser daqui a 30 min |
| 4 | Toque na engrenagem ⚙ (canto superior esquerdo) > **Testar notificação** | Notificação "Beber água" com o progresso do dia no topo da tela, com vibração |
| 5 | Na notificação, toque em **+500 ml** | A notificação some e "+500 ml registrados" aparece; o total sobe ao abrir o app e o próximo lembrete passa a contar a partir de agora |
| 5a | Toque e segure o botão **+200**, mude para 250 e salve | O botão passa a mostrar +250; a próxima notificação e o widget também |
| 5b | Mude a meta para 1000 ml e registre até passar dela | Aparece "Meta do dia atingida!"; com "Parar de lembrar ao atingir a meta" ligado, o texto vira "Meta atingida! Lembretes voltam em …" (amanhã, no início da janela) |
| 5c | Exporte o CSV, toque em **Importar CSV** e escolha o mesmo arquivo | "0 novos, N já existiam": nada é duplicado |
| 5d | Na tela inicial, toque e segure > **Widgets** > Sip Reminder, e use um botão do widget | O total do widget sobe na hora |
| 5e | Ative o tema escuro do sistema e abra o app | Fundo escuro, textos claros, gráfico legível |
| 5f | Em **Quanto devo beber? > Calcular pelo peso e altura**, informe 70 kg e 170 cm | "IMC: 24,2 kg/m² — Peso adequado (eutrófico)" e "2.450 ml por dia"; ao tocar em **Usar**, a meta da tela principal vira 2.450 ml e a seção passa a mostrar "2.450 ml por dia" com o IMC |
| 5g | Na mesma tela, informe 50 kg, 160 cm e 70 anos | "2.000 ml por dia", com o aviso do mínimo para 60 anos ou mais |
| 5h | Em **Ver histórico**, confira o calendário no topo e use ◀ ▶; depois escolha "Por mês" e "Intervalo de datas" no filtro | Dias com registro aparecem coloridos, com ✓ onde a meta foi atingida; a lista e o resumo mudam conforme o período |
| 5i | No histórico, toque em um dia e depois em um registro | Aparece a confirmação para apagar; ao confirmar, o total do dia diminui |
| 5j | Toque em **Pausar 1 h** | Aparece "Pausado até HH:MM · próximo …" e o botão vira **Retomar**; nenhum lembrete chega durante a pausa |
| 5k | Abra a cortina de notificações > editar (lápis) > arraste **Beber água** para os blocos ativos; toque nele | O total sobe; o bloco mostra "Hoje: X de Y ml" e fica aceso ao bater a meta |
| 5l | Toque em um botão rápido | Vibração curta (se a vibração ao toque estiver ligada no sistema) e o número e a barra sobem com animação |
| 6 | Toque em **Desfazer último** e confirme | O total volta ao valor anterior |
| 7 | Reinicie o celular e abra o app | "Próximo lembrete" continua preenchido |
| 8 | Com o Mi Fitness configurado (seção 9), toque em ⚙ > **Testar notificação** | O relógio vibra e mostra "Beber água" |

Para conferir se o disparo está agendado no sistema (com o cabo conectado):

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell dumpsys alarm | Select-String "br.ari.agua"
```

## 6. Gerar o APK de release assinado

O APK de uso diário precisa ser assinado com uma chave sua. **Toda atualização precisa da mesma chave.** Se a chave for perdida, será preciso desinstalar o app para instalar uma versão nova, e isso apaga o histórico.

### 6.1 Criar a chave (uma vez)

Crie a chave **fora da pasta do projeto**, para que ela nunca seja copiada ou versionada junto com o código. No PowerShell:

```powershell
New-Item -ItemType Directory -Force "$env:USERPROFILE\chaves" | Out-Null
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v `
  -keystore "$env:USERPROFILE\chaves\agua-release.jks" `
  -alias agua -keyalg RSA -keysize 4096 -validity 10000
```

O `keytool` pede uma senha e alguns dados (nome etc.; podem ficar em branco). Guarde o `.jks` e a senha em um lugar seguro, como um gerenciador de senhas, e faça uma cópia de backup fora do computador.

### 6.2 Configurar a assinatura

1. Copie `keystore.properties.example` para `keystore.properties`, na raiz do projeto.
2. Preencha os campos. Use **barras normais** (`/`) no caminho, porque a barra invertida é um caractere especial nesse formato:

   ```properties
   storeFile=C:/Users/SEU_USUARIO/chaves/agua-release.jks
   storePassword=a senha da chave
   keyAlias=agua
   keyPassword=a senha da chave
   ```

Se algum campo estiver vazio, o build para com a mensagem `keystore.properties: campo '...' ausente ou vazio`. O arquivo `keystore.properties` está no `.gitignore` e guarda a senha em texto puro: não compartilhe esse arquivo e não o coloque em nuvem sincronizada.

### 6.3 Compilar

- **Android Studio:** no painel **Gradle** (lado direito), rode `AguaLembrete > app > Tasks > build > assembleRelease`.
- **Linha de comando:** veja a seção 7.

O APK sai em `app/build/outputs/apk/release/app-release.apk`. Sem `keystore.properties`, o Gradle gera `app-release-unsigned.apk`, que o Android recusa instalar.

Como alternativa sem `keystore.properties`, o assistente **Build > Generate Signed App Bundle or APK... > APK** também funciona com a mesma chave criada em 6.1.

### 6.4 Conferir a assinatura

```powershell
$bt = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" | Sort-Object Name | Select-Object -Last 1
& "$($bt.FullName)\apksigner.bat" verify --print-certs app\build\outputs\apk\release\app-release.apk
```

A saída deve mostrar `Signer #1 certificate DN` com os dados informados no `keytool`. Anote o `SHA-256 digest`: ele precisa ser o mesmo em todas as versões futuras.

## 7. Linha de comando (opcional)

O Gradle Wrapper (`gradlew.bat` no Windows, `./gradlew` no macOS/Linux) baixa e usa a versão exata do Gradle e escolhe o JDK 21 sozinho. Abra o projeto no Android Studio ao menos uma vez antes, para que ele crie o `local.properties`. Se o terminal disser que `java` não foi encontrado, aponte o `JAVA_HOME` para qualquer JDK instalado, como `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"`. No PowerShell, na pasta do projeto:

```powershell
.\gradlew.bat testDebugUnitTest      # testes de unidade
.\gradlew.bat assembleDebug          # APK debug: app\build\outputs\apk\debug\
.\gradlew.bat installDebug           # instala o debug no celular conectado
.\gradlew.bat assembleRelease        # APK assinado (exige keystore.properties)
.\gradlew.bat clean                  # apaga o que foi compilado
```

## 8. Instalar o release no celular

**Com cabo** (depuração USB ligada):

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\release\app-release.apk
```

O `-r` atualiza mantendo os dados. Se aparecer `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, o APK foi assinado com outra chave.

**Sem cabo:**

1. Copie o APK para o celular e abra-o pelo gerenciador de arquivos.
2. Quando o Android pedir, permita **Instalar apps desconhecidos** apenas para esse gerenciador. Depois de instalar, desative de novo.
3. O Play Protect pode avisar "app desconhecido", porque o app não veio da Play Store. Toque em **Instalar mesmo assim**.

## 9. Configurar no celular e no relógio (uma vez)

1. Abra o app e ligue **Lembrar de beber água**. Aceite a permissão de notificações.
2. Toque na engrenagem ⚙ (canto superior esquerdo) para abrir **Ajustes**, toque em **Liberar da otimização de bateria** e confirme. Enquanto isso não for feito, a tela principal mostra um aviso.
3. **Celular Xiaomi/Redmi/POCO:** em **Configurações > Apps > Sip Reminder**, ative **Início automático** e, em **Economia de bateria**, escolha **Sem restrições**. Sem isso, o HyperOS costuma cortar os lembretes.
4. Em **Ajustes**, toque em **Testar notificação**. A notificação precisa aparecer ao menos uma vez para o app entrar na lista do Mi Fitness.
5. No **Mi Fitness**, nas configurações de notificações do relógio, ative o app **Sip Reminder**. O celular precisa estar conectado ao relógio por Bluetooth.
6. Teste de novo: o relógio deve vibrar com "Beber água".

Se a notificação não chegar ao relógio, confira se o modo Não Perturbe está desligado no relógio e no celular. O build debug aparece no Mi Fitness como outro app, **Sip Reminder (debug)**, e precisa ser ativado separadamente.

## Arquitetura

Aplicativo de um único módulo (`app`), em Kotlin, sem bibliotecas de terceiros no APK. As telas usam as views nativas do Android (`Activity` e layouts XML), sem Compose e sem AndroidX. Os arquivos ficam em `app/src/main/java/br/ari/agua/`.

| Arquivo | Responsabilidade |
|---|---|
| `MainActivity.kt` | Tela principal: total e progresso de hoje, botões rápidos (toque e segure para editar), quantidade livre, desfazer, seção "Quanto devo beber?", configuração dos lembretes e da meta, aviso de bateria, gráfico e acesso ao histórico e aos ajustes. |
| `SettingsActivity.kt` | Ajustes (engrenagem no canto superior esquerdo): cálculo da meta, liberação da otimização de bateria, teste da notificação, instruções do Mi Fitness e atalho para as configurações do app no Android. |
| `HistoryActivity.kt` / `History.kt` | Tela de histórico (filtros, resumo, registros do dia, exportar e importar) e a lógica pura de períodos e resumo. |
| `GoalActivity.kt` / `Hydration.kt` | Tela da meta e o cálculo puro de IMC e água, com as fontes. |
| `Ui.kt` | Recuo das barras do sistema, cabeçalho com botão voltar, formatação de datas e números. |
| `Intake.kt` | Ponto único de mudança do consumo: registra, apaga e importa, e em seguida reagenda o lembrete, remove a notificação e atualiza o widget. |
| `WaterDb.kt` | Banco SQLite (`SQLiteOpenHelper`). Insere registros, soma o total do dia, agrupa por dia, totais de um período, devolve e apaga o último registro, lista todos e importa sem duplicar. |
| `CsvExport.kt` / `CsvImport.kt` | Gera o CSV de backup e lê esse mesmo formato, validando cada linha. |
| `WeekChartView.kt` | Gráfico de barras dos últimos 7 dias com a linha da meta, desenhado em `Canvas`. |
| `WaterWidget.kt` | Widget da tela inicial (`AppWidgetProvider`). |
| `WaterTileService.kt` | Bloco das configurações rápidas (`TileService`): registra o 3º botão rápido e mostra o total do dia. |
| `Prefs.kt` | `SharedPreferences`: lembrete ligado ou desligado, intervalo, hora de início, hora de fim e horário do próximo disparo. |
| `ReminderScheduler.kt` | Calcula o próximo disparo e agenda um único alarme exato. Trata a janela de horário, inclusive a que atravessa a meia-noite. |
| `Notifications.kt` | Cria o canal de notificação (importância alta, para aparecer no topo da tela), monta a notificação com progresso e botões, e cria os `PendingIntent` usados também pelo widget. |
| `Receivers.kt` | `ReminderReceiver` (disparo), `DrinkActionReceiver` (botões da notificação e do widget) e `BootReceiver` (reinício e atualização do app). |
| `Prefs.kt` | Também guarda meta, "parar ao atingir a meta" e as quantidades dos botões rápidos. |

### Interface

Componentes nativos do Android (sem bibliotecas), seguindo as diretrizes do Material 3. Os tokens ficam em `res/values/colors.xml` (claro) e `res/values-night/colors.xml` (escuro); os estilos em `res/values/styles.xml`.

| Elemento | Padrão |
|---|---|
| Botões | Três níveis: `Widget.App.Button.Filled` (ação principal, uma por área), `Widget.App.Button` (secundária, fundo suave, padrão do tema) e `Widget.App.Button.Text` (ação de baixa ênfase). Cantos arredondados, sem caixa alta, altura mínima de 48 dp. |
| Texto | `Text.App.Headline` (22 sp, título da tela), `Title` (17 sp), `Body` (15 sp), `Caption` (13 sp, texto de apoio) e `Section` (rótulo acima de um grupo). |
| Campos | Fundo preenchido com cantos de 12 dp e contorno na cor principal ao focar (`Widget.App.EditText`, padrão do tema). |
| Cartões | `Widget.App.Card`: fundo `card`, cantos de 20 dp, margem interna de 16 dp. |
| Espaçamento | Múltiplos de 4/8 dp; 16 dp nas laterais da tela; 12 dp entre cartões; 24 dp antes de um rótulo de seção. |
| Navegação | Tela principal com engrenagem (Ajustes) à esquerda do título; telas internas com o cabeçalho `header_back` (seta voltar + título). |
| Acessibilidade | Alvos de toque de no mínimo 48 dp, `contentDescription` em botões só com ícone, contraste de texto de pelo menos 4,5:1 nos dois temas, textos em `strings.xml`. |

### Fluxo de agendamento

O app mantém **um disparo agendado por vez**, em vez de uma série de alarmes repetidos. Quando ele dispara, `ReminderReceiver` mostra a notificação e já agenda o seguinte. As regras são:

- O próximo aviso é agora + intervalo, com os segundos zerados.
- Se esse horário cair fora da janela, o aviso vai para o início da próxima janela. Com a janela das 08:00 às 22:00 e intervalo de 60 min, um aviso previsto para as 22:30 é adiado para as 08:00 do dia seguinte.
- Se o lembrete for ligado fora da janela, o primeiro aviso sai na abertura dela. Ligado às 07:30, com intervalo de 2 h, o primeiro aviso sai às 08:00, e não às 09:30.
- A hora de fim é exclusiva: com fim às 22:00, o último aviso possível é antes das 22:00.
- Registrar um copo (no app, na notificação ou no widget) reinicia a contagem: quem acabou de beber só é lembrado depois de um intervalo inteiro.
- Com a meta do dia atingida e **Parar de lembrar ao atingir a meta** ligado, o próximo aviso vai para o primeiro horário do dia seguinte (o início da janela, ou a meia-noite se a janela atravessar a meia-noite). Desfazer um registro e ficar abaixo da meta volta ao ritmo normal.
- **Pausar 1 h** (abaixo de "Lembrar de beber água") grava o fim da pausa e reagenda: nenhum lembrete é marcado antes desse horário. Se a pausa terminar fora da janela, o próximo aviso vai para o início da janela seguinte. **Retomar** encerra a pausa antes da hora. Os lembretes voltam sozinhos ao fim da pausa.
- Ao abrir o app, se o horário do próximo lembrete já passou há mais de 2 minutos sem disparar (o sistema cancelou o alarme), o app agenda de novo sozinho.

Esse modelo traz duas consequências:

- Mudar intervalo, horário ou meta, ou ligar o lembrete, reagenda a partir de agora (o mesmo `PendingIntent` substitui o anterior). Só abrir a tela não reagenda nada.
- O Android apaga os disparos agendados ao reiniciar o aparelho ou atualizar o app. `BootReceiver` reagenda nesses dois casos.

Sem a permissão de alarme exato, o app usa um disparo inexato (`setAndAllowWhileIdle`), e o Android pode atrasar o aviso em alguns minutos.

### Banco de dados

SQLite local, arquivo `agua.db` no armazenamento privado do app. Cada registro é um copo:

| Coluna | Tipo | Conteúdo |
|---|---|---|
| `id` | INTEGER, chave primária | identificador |
| `dia` | TEXT | data local em ISO (`2026-11-28`) |
| `ml` | INTEGER, maior que 0 | quantidade |
| `criado_em` | INTEGER | instante do registro, em milissegundos |

O total de um dia é `SUM(ml)` filtrado por `dia`. Guardar um registro por copo, em vez de um total por dia, permite desfazer o último registro. O índice em `dia` acelera a soma por dia.

O caminho no aparelho é `/data/data/br.ari.agua/databases/agua.db` (no build debug, `br.ari.agua.debug`). Essa pasta só é acessível ao próprio app: nem o gerenciador de arquivos nem o cabo USB a enxergam.

### Exportar CSV

O botão **Exportar CSV (backup)**, abaixo do histórico, abre o seletor de arquivos do Android. O usuário escolhe onde salvar (Downloads, Google Drive etc.), e o app recebe acesso só a esse arquivo, sem pedir permissão de armazenamento. O arquivo usa UTF-8 e vírgula como separador (`CsvExport.kt`):

```csv
id,dia,hora,ml,criado_em
1,2026-11-27,09:05,500,1795781100000
2,2026-11-28,14:30,250,1795887000000
```

`hora` está no fuso do celular; `criado_em` é o instante exato em milissegundos (UTC). No Excel em português, abra pelo menu **Dados > De Texto/CSV** e escolha o delimitador vírgula. O arquivo exportado fica fora do app: quem tiver acesso à pasta escolhida consegue lê-lo.

### Importar CSV

O botão **Importar CSV** lê um arquivo nesse mesmo formato e pede confirmação antes de gravar. Regras:

- A primeira linha precisa ser exatamente `id,dia,hora,ml,criado_em`; senão o arquivo é recusado inteiro.
- Cada linha é validada sozinha (5 colunas, `ml` de 1 a 5000, `dia` em data ISO válida, `criado_em` positivo). Linhas inválidas são ignoradas e contadas na confirmação.
- `id` e `hora` são ignorados: o banco gera um `id` novo.
- Um registro com o mesmo `criado_em` e `ml` de um já existente é considerado duplicado e não entra. Importar o mesmo arquivo duas vezes não duplica nada.
- Arquivos acima de 5 MB são recusados (cerca de 100 mil registros; um uso normal gera poucos KB por ano).
- Tudo é gravado em uma única transação.

Para passar o histórico do build debug para o release (ou para um celular novo): exporte em um, importe no outro.

### Bloco nas configurações rápidas

Na cortina de notificações, toque no lápis (editar) e arraste **Beber água** para os blocos ativos. Cada toque registra a quantidade do **terceiro botão rápido** (500 ml por padrão; segure o botão no app para mudar). O bloco mostra o total do dia (Android 10+) e fica aceso quando a meta é atingida. Funciona também com a tela bloqueada, porque registrar água não expõe dados.

### Ícone

Ícone adaptativo em três camadas vetoriais: fundo em degradê azul (`ic_launcher_background`), gota com água pela metade, onda, brilho e bolhas (`ic_launcher_foreground`) e uma versão monocromática (`ic_launcher_monochrome`) para os ícones temáticos do Android 13+.

### Widget

Na tela inicial, toque e segure um espaço vazio > **Widgets** > **Sip Reminder**. O widget mostra o total de hoje, o progresso da meta e os três botões rápidos; tocar fora dos botões abre o app. Ele é atualizado a cada registro e a cada lembrete, e o sistema o atualiza a cada 30 minutos, o que também zera o total depois da meia-noite.

### Cálculo da meta e do IMC

A tela da meta abre pela seção **Quanto devo beber?** da tela principal, pelo botão **Alterar** ao lado da meta ou por **Ajustes > Calcular / alterar meta**. Depois do primeiro cálculo, a seção mostra a recomendação e o IMC direto na tela principal. Com peso, altura e idade (opcional), ela mostra o IMC, a classificação e a água recomendada, e atualiza enquanto você digita. O cálculo é só para adultos (18 anos ou mais) e está em `Hydration.kt`.

| Item | Regra | Fonte |
|---|---|---|
| Água | peso (kg) × 35 ml, arredondado a 50 ml | [EBSERH, "Dicas refrescantes para um verão mais saudável"](https://www.gov.br/ebserh/pt-br/comunicacao/noticias/dicas-refrescantes-para-um-verao-mais-saudavel) |
| Mínimo para 60 anos ou mais | 2.000 ml | [Ministério da Saúde, Alimentação saudável para a pessoa idosa](https://bvsms.saude.gov.br/bvs/publicacoes/alimentacao_saudavel_idosa_profissionais_saude.pdf) |
| IMC | peso ÷ altura² (m), uma casa decimal | — |
| Faixas de adulto | < 18,5 baixo peso; 18,5–24,9 adequado; 25–29,9 sobrepeso; 30–34,9 / 35–39,9 / ≥ 40 obesidade I / II / III | [Ministério da Saúde/Conitec, PCDT de Sobrepeso e Obesidade em Adultos](https://www.gov.br/conitec/pt-br/midias/protocolos/resumidos/PCDTResumidodeSobrepesoObesidade.pdf.pdf/@@download/file) |
| Faixas de 60 anos ou mais | ≤ 22 baixo peso; > 22 e < 27 adequado; ≥ 27 sobrepeso | [SISVAN/DATASUS](http://tabnet.datasus.gov.br/cgi/SISVAN/CNV/notas_sisvan.html) |

Observações:

- A altura só entra no IMC. Nenhuma das fontes usa a altura para calcular a água.
- Não há uma diretriz única do Ministério da Saúde com fórmula por peso. A regra de 35 ml/kg vem da EBSERH (empresa pública federal) e também é usada por secretarias estaduais de saúde. Em outros materiais, o Ministério fala em cerca de 2 litros por dia, um pouco mais para quem tem mais massa corporal.
- O resultado é limitado à faixa do app (1.000 a 5.000 ml), e a tela avisa quando esse limite ou o mínimo para 60 anos ou mais mudou o valor.
- É uma estimativa para pessoas saudáveis. A tela avisa que quem tem doença renal ou cardíaca, ou retém líquidos, deve seguir a orientação médica.
- Peso, altura e idade ficam salvos só no aparelho (`SharedPreferences`), para preencher a tela de novo. Esses dados estão fora do backup e não entram no CSV.

### Tela de histórico

Ela abre pelo botão **Ver histórico completo, filtros e backup**, na tela principal.

- **Calendário do mês** (topo da tela, `MonthCalendarView.kt`): grade de domingo a sábado, com ◀ ▶ para trocar o mês (até o mês atual). Cada dia é pintado conforme o consumo: sem cor (sem registro), cor fraca (abaixo de 50% da meta), média (50–99%) e cheia com ✓ (meta atingida). Hoje tem contorno, e dias futuros ficam apagados. Tocar em um dia mostra os registros dele. Embaixo aparece o total do mês e em quantos dias a meta foi atingida. Escolher "Por mês" no filtro leva o calendário para o mesmo mês.
- **Período:** últimos 7 dias, últimos 30 dias (ambos incluem hoje), por mês (lista só os meses com registro), intervalo de datas (se as datas estiverem invertidas, o app corrige) ou tudo.
- **Resumo:** total do período, média por dia com registro, quantidade de dias com registro e em quantos a meta foi atingida. A comparação usa a meta **atual**, porque o app não guarda metas antigas.
- **Lista:** um dia por linha, com total e percentual da meta (✓ quando atinge). Tocar no dia lista os copos com horário, e tocar em um copo oferece apagá-lo.
- **Backup:** exportar e importar o CSV ficam nesta tela. A exportação sempre inclui tudo, independentemente do filtro.

### Por que SQLite local e não Supabase

Para um usuário só, que guarda dia e quantidade, um banco remoto só acrescenta custo: exige internet, deixa uma chave de acesso dentro do APK, pede regras de acesso no servidor e impede o uso offline. O armazenamento local é mais simples e mais privado. A desvantagem é que **desinstalar o app ou trocar de celular apaga o histórico**. Se um dia for preciso sincronizar entre aparelhos, o ponto de troca é a classe `WaterDb`, e o restante do app não muda.

## Segurança

### O que o app garante

- **Sem acesso à internet.** O manifest não pede `INTERNET` e remove explicitamente `INTERNET` e `ACCESS_NETWORK_STATE` (`tools:node="remove"`), então nenhuma dependência futura consegue reintroduzir essas permissões no APK.
- **Sem bibliotecas de terceiros no APK.** Só a biblioteca padrão do Kotlin e as APIs do Android. O JUnit é usado só nos testes e não entra no APK.
- **Dados só no aparelho.** O banco e as preferências ficam no armazenamento privado do app, que nenhum outro app lê.
- **Sem backup nem transferência.** `allowBackup="false"` e `fullBackupContent="false"` bloqueiam o backup até o Android 11. No Android 12+, `data_extraction_rules.xml` exclui todos os dados tanto do backup em nuvem quanto da transferência entre aparelhos, que o `allowBackup` sozinho não bloqueia mais.
- **Componentes fechados.** `ReminderReceiver` e `DrinkActionReceiver` não são exportados, e todos os `PendingIntent` são explícitos e imutáveis (`FLAG_IMMUTABLE`). Só o próprio app aciona esses componentes.
- `BootReceiver` é exportado porque o sistema precisa chamá-lo, mas só responde a `BOOT_COMPLETED` e `MY_PACKAGE_REPLACED`, que são broadcasts protegidos: só o sistema consegue enviá-los. O que ele faz é apenas reagendar.
- `WaterTileService` é exportado porque a cortina de notificações precisa chamá-lo, mas exige a permissão `BIND_QUICK_SETTINGS_TILE`, que só o sistema tem.
- `WaterWidget` é exportado porque o launcher precisa chamá-lo. O pior que outro app consegue com ele é pedir para redesenhar o widget: ele não recebe dados de fora e não grava nada.
- Os botões da notificação e do widget mandam só o número do botão (0, 1 ou 2), e o receiver ignora qualquer outro valor. A quantidade vem das preferências do próprio app, nunca do intent.
- Exportar e importar usam o seletor de arquivos do sistema (Storage Access Framework): o app não pede permissão de armazenamento e só acessa o arquivo que o usuário escolher. A importação valida cada linha, limita o tamanho do arquivo e grava em transação.
- `MainActivity` é exportada por ser a tela inicial, mas não lê dados de `Intent`, então outro app que a abra não consegue injetar valores.
- **Entrada validada** na tela (1 a 5000 ml) e de novo no banco (`require` no código e `CHECK (ml > 0)` na tabela). As consultas usam parâmetros (`?`), sem concatenar texto do usuário.

### Build e cadeia de fornecimento

- O Gradle Wrapper confere o **SHA-256** da distribuição baixada (`distributionSha256Sum`). Um download adulterado é recusado.
- O `gradle-wrapper.jar` versionado é o oficial da tag `v8.14.3`. Para conferir: o SHA-256 dele deve ser `7d3a4ac4de1c32b59bc6a4eb8ecb8e612ccd0cf1ae1e99f66902da64df296172`, o mesmo publicado em <https://services.gradle.org/distributions/gradle-8.14.3-wrapper.jar.sha256>.

  ```powershell
  Get-FileHash gradle\wrapper\gradle-wrapper.jar -Algorithm SHA256
  ```

- Os repositórios são só `google()` e `mavenCentral()`, declarados em um único lugar (`FAIL_ON_PROJECT_REPOS`).
- O release é minificado com R8, não depurável (`isDebuggable = false`) e assinado só com os esquemas v2 e v3. O esquema v1 (JAR), mais fraco, fica desligado, porque o minSdk 26 não precisa dele.
- O bloco de metadados de dependências que o Android Gradle Plugin embute no APK está desligado (`dependenciesInfo`), porque só serve para a Play Store.
- Chave e senhas ficam fora do git (`keystore.properties`, `*.jks`, `*.keystore`), e APKs gerados também (`*.apk`, `*.aab`). A chave é criada fora da pasta do projeto.

### Permissões

| Permissão | Para quê |
|---|---|
| `POST_NOTIFICATIONS` | Mostrar o lembrete (Android 13+ pergunta ao usuário) |
| `SCHEDULE_EXACT_ALARM` (até Android 12L) e `USE_EXACT_ALARM` (Android 13+) | Disparar no horário certo |
| `RECEIVE_BOOT_COMPLETED` | Reagendar após reiniciar |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Só abre a tela do sistema; a decisão é do usuário |

`USE_EXACT_ALARM` é aceita sem restrição em APK instalado manualmente. A Play Store só a permite em apps de despertador e agenda; se um dia o app for publicado lá, ela precisa ser removida, e o app passa a usar só `SCHEDULE_EXACT_ALARM` (que o usuário concede nas configurações) ou o disparo inexato.

## Limitações

- O histórico fica só neste celular. Não há backup automático nem sincronização, de propósito (veja Segurança); o backup é exportar e importar o CSV manualmente.
- Os botões rápidos funcionam na notificação do celular. Se eles aparecem no relógio depende do Mi Fitness, e não deve ser esperado; o texto com o progresso aparece.
- Em celulares Xiaomi, o HyperOS pode cancelar os disparos agendados se o app for encerrado à força ou se o **Início automático** estiver desligado. O app reagenda ao ser aberto, mas os avisos entre o corte e a abertura se perdem.
- O widget pode mostrar o total de ontem por até 30 minutos depois da meia-noite.
- A meta é a mesma todos os dias, e o histórico compara os dias antigos com a meta atual.
- O cálculo da meta é só para adultos e não considera clima, atividade física, gestação, amamentação nem doenças.
