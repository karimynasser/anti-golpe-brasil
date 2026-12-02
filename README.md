# Anti-Golpe Brasil

[![CI](https://github.com/karimynasser/anti-golpe-brasil/actions/workflows/ci.yml/badge.svg)](https://github.com/karimynasser/anti-golpe-brasil/actions/workflows/ci.yml)
[![Versão](https://img.shields.io/github/v/release/karimynasser/anti-golpe-brasil?label=vers%C3%A3o)](https://github.com/karimynasser/anti-golpe-brasil/releases/latest)
[![Licença: GPL v3](https://img.shields.io/badge/licen%C3%A7a-GPLv3-blue.svg)](LICENSE)

App Android que protege contra os **golpes que mais fazem vítimas no Brasil**: a falsa central do banco,
apps que leem a tela, Pix e QR code falsos, links de golpe, celular roubado e rastreadores escondidos.
Funciona em qualquer Android 12 ou mais novo, sem root e sem anúncios. **Nenhum dado sai do celular.**

É a parte antigolpe do [Escudo Privado](https://github.com/karimynasser/escudo-privado), num app
separado e mais leve, sem VPN.

## Instalar

1. No celular, abra a [última versão](https://github.com/karimynasser/anti-golpe-brasil/releases/latest)
   e baixe `AntiGolpeBrasil-x.y.apk`.
2. Abra o arquivo e permita "instalar apps desconhecidos" para o navegador.
3. Se o **Auto Blocker** da Samsung bloquear, desligue-o, instale e religue.
4. Siga a configuração inicial (cerca de 2 minutos).

Certificado de assinatura (SHA-256):

```
7A:B1:53:9D:D3:94:71:03:B5:C5:AC:BA:F7:2F:23:7A:33:03:CA:84:A3:C9:48:D4:60:58:AF:6F:C4:64:75:29
```

O app procura versões novas aqui uma vez por dia e só instala se o hash, a assinatura e a versão conferirem.

## O que ele faz

**Golpes bancários**
1. **Banco Seguro**: ao abrir um app de banco, confere se algum app pode ler a tela (acessibilidade),
   desenhar por cima, se a tela está espelhada ou se há app de acesso remoto.
2. **Golpe da falsa central**: durante uma ligação (telefone ou WhatsApp), alerta em tela cheia se você
   abrir o banco, instalar um app, abrir AnyDesk/TeamViewer ou começar a compartilhar a tela.
3. **Vigia de acessibilidade**: avisa na hora quando um app ganha acessibilidade e permite desligar.
4. **Leitor de QR e Pix seguro**: mostra para quem vai o Pix (nome, chave, valor), detecta código
   adulterado (CRC) e verifica links antes de abrir.

**Coação e roubo**

5. **Senha de coação**: um PIN falso que abre o app normalmente, mas corta a internet em silêncio
   (o Pix do criminoso falha) e trava a tela 20 s depois.
6. **Modo viagem**: suspende os apps de banco, esconde o conteúdo das notificações e trava a tela.
7. **Bloqueio automático**: trava se o chip for removido ou se você se afastar do relógio/fone;
   ativa o modo viagem após várias tentativas erradas de desbloqueio.

**Rede e rastreamento**

8. **Rastreadores escondidos**: AirTag, Galaxy SmartTag, Tile e rede do Google; alerta se um deles
   andar com você por mais de 30 minutos.
9. **Alerta de rede 2G** (antena falsa).
10. **Limpeza de Wi-Fi salvos**: encontra e esquece redes abertas salvas.
11. **Vigia de controle remoto**: novo administrador, perfil de trabalho/MDM ou certificado instalado.

**Ferramentas**

12. **Registro à prova de adulteração** (corrente de HMAC).
13. **Atualizações em dia**: patch de segurança do Android e apps abandonados.
14. **Gerador e verificador de senhas** (checagem de vazamento por k-anonimato).
15. **Relatório mensal de segurança** em PDF.

Mais: **antigolpe em mensagens** (links de golpe em SMS/WhatsApp/e-mail) e "Compartilhar > Verificar link".

## Recursos avançados (Shizuku)

Algumas funções precisam de poderes que o Android só dá por ADB. Com o [Shizuku](https://shizuku.rikka.app/)
(gratuito, sem root) o app consegue desligar a acessibilidade de apps espiões, suspender bancos no modo
viagem, listar redes Wi-Fi salvas e ligar o modo avião no pânico. A aba **Proteção > Admin** explica o passo a passo.

## Privacidade

Sem conta, sem anúncios, sem telemetria. Conexões feitas: baixar listas públicas de sites de golpe,
a checagem de senha vazada (só 5 caracteres do hash saem do aparelho) e a busca por atualizações neste repositório.
A câmera só é usada no leitor de QR, e nenhuma imagem é salva.

## Limitações

- Um app comum não vê o conteúdo de ligações nem de outros apps; os alertas se baseiam em *qual* app
  está aberto e em *se* há uma ligação.
- O Shizuku precisa ser iniciado de novo depois de reiniciar o celular.
- Detecção de rastreadores depende do Bluetooth e da localização ligados.

## Compilar

JDK 17 e Android SDK 35: `./gradlew testDebugUnitTest assembleDebug`. O APK oficial é assinado com uma
chave que não está neste repositório.

## Licença

[GNU GPL v3](LICENSE).
