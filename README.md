# Sip Reminder

**Beba água sem precisar lembrar.** O Sip Reminder avisa no celular e no pulso na hora certa, registra cada copo com um toque e mostra quanto falta para a meta do dia. É leve, funciona offline e não manda nenhum dado para fora do aparelho.

[![Baixar APK](https://img.shields.io/github/v/release/ariwired/sip-reminder?label=baixar%20APK&color=4f8ef7)](https://github.com/ariwired/sip-reminder/releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84)

<p align="center">
  <img src="docs/assets/1-inicio.jpg" width="200" alt="Tela inicial: total de hoje, barra de progresso da meta e botões rápidos de +200, +300 e +500 ml">
  <img src="docs/assets/2-lembretes.jpg" width="200" alt="Lembretes: a cada 1 h, das 08:00 às 22:00, com meta diária, opção de parar ao atingir a meta e gráfico dos últimos 7 dias">
  <img src="docs/assets/3-meta.jpg" width="200" alt="Meta diária: cálculo pelo peso com IMC, classificação e quantidade recomendada por dia">
  <img src="docs/assets/4-ajustes.jpg" width="200" alt="Ajustes: meta de água, bateria liberada e teste da notificação no relógio">
</p>

<p align="center"><sub>Início · Lembretes · Meta pelo peso · Ajustes</sub></p>

## Por que usar

- **Lembretes no seu ritmo.** Você escolhe o intervalo (de 30 min a 2 h) e o horário em que quer ser lembrado. Fora dele, o app fica quieto.
- **Aviso no pulso.** A notificação chega ao relógio pelo Mi Fitness. Foi testado com o Redmi Watch 6 Lite.
- **Um toque para registrar.** Use os botões +200, +300 e +500 ml direto na notificação, no widget da tela inicial ou no bloco das configurações rápidas, sem abrir o app. As quantidades dos botões podem ser trocadas.
- **Meta sob medida.** A meta diária pode ser calculada pelo seu peso (35 ml/kg), com o IMC e a classificação, seguindo fontes do Ministério da Saúde e da EBSERH. Se preferir, digite o valor que quiser.
- **Sabe a hora de parar.** Quando a meta do dia é atingida, os lembretes podem parar até o dia seguinte. Dá também para pausar por 1 hora durante uma reunião ou aula.
- **Histórico de verdade.** Um calendário pinta cada dia conforme o consumo, um gráfico mostra a semana e você pode filtrar por mês ou por intervalo de datas. Um registro errado pode ser apagado.
- **Backup em CSV.** Exporte tudo para um arquivo e importe de volta ao trocar de celular, sem duplicar nada.
- **Modo escuro** automático, seguindo o tema do sistema.

## Privacidade em primeiro lugar

O app não tem permissão de internet. Seus registros, peso e altura ficam só no celular, e nada vai para servidores, contas ou nuvem. O APK não usa nenhuma biblioteca de terceiros: é só Kotlin e Android.

## Instalar

1. Baixe o `app-release.apk` da [última versão](https://github.com/ariwired/sip-reminder/releases/latest).
2. Abra o arquivo no celular e permita a instalação de apps desconhecidos quando o Android pedir.
3. Abra o app, ligue **Lembrar de beber água** e, nos **Ajustes**, toque em **Liberar da otimização de bateria**.
4. Para receber os avisos no relógio, toque em **Testar notificação** e ative o Sip Reminder nas notificações do Mi Fitness.

Em celulares Xiaomi, Redmi e POCO, ative também o **Início automático** do app. Sem ele, o sistema pode cortar os lembretes.

O APK é assinado. A impressão digital SHA-256 do certificado é:

```
44b1ccb2e5941cd2898a87b3d3f1a8bae8db91e9870e643141fc39ca5b3d5e7e
```

## Documentação técnica

A [documentação técnica](docs/README.md) explica a arquitetura, o agendamento dos lembretes, o banco de dados, a segurança e as limitações, e também como compilar, testar e assinar o app.

## Licença

[MIT](LICENSE)
