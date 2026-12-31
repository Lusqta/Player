# Aurō Player

Um reprodutor de música offline para Android com visual escuro minimalista, equalizador completo e foco na sua própria biblioteca.

[![Baixar APK](https://img.shields.io/badge/Baixar_APK-v1.1.1-00C853?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Lusqta/Player/releases/latest)
[![Versões](https://img.shields.io/badge/Todas_as_versões-Releases-blue?style=for-the-badge&logo=github)](https://github.com/Lusqta/Player/releases)

## Instalar

1. Baixe o arquivo `AuroPlayer-latest.apk` na [página de lançamentos](https://github.com/Lusqta/Player/releases/latest).
2. Abra o arquivo baixado no celular.
3. Se o sistema pedir, permita a instalação a partir do navegador ou gerenciador de arquivos.
4. Toque em **Instalar** (ou **Atualizar**).

> Requer Android 8.0 ou superior.

## O que o app faz

- **Suas músicas, offline:** toca arquivos locais em WAV, FLAC, MP3, AAC, M4A, ALAC, OGG e Opus direto das pastas que você escolher.
- **Som do seu jeito:** equalizador de 10 bandas com presets salvos, ajuste de pré-amp, graves, agudos, balanço estéreo, modo mono, reprodução contínua (gapless), transição suave (crossfade) e nivelamento de volume (ReplayGain).
- **Biblioteca organizada:** navegue por artistas, álbuns, gêneros, anos, pastas, playlists e mais tocadas (semana, mês, ano ou tudo), com suporte a múltiplos artistas e filtro para ignorar áudios curtos.
- **Personalização:** crie coleções de álbuns, escreva anotações nos álbuns, escolha capas ou GIFs personalizados (com opção de pausar GIFs), personalize a página de artistas (cor, tipografia e logo) e reorganize a tela inicial.
- **Letras sincronizadas:** acompanhe a letra em tempo real usando arquivos `.lrc` na mesma pasta da música.
- **Controles práticos:** fila reordenável, histórico de reprodução, favoritos, classificação por estrelas, busca rápida e temporizador para parar a música.
- **Backup fácil:** exporte e restaure suas playlists, coleções, anotações, capas personalizadas e estatísticas em um arquivo `.zip`.
- **Visual escuro limpo:** fundo preto puro com destaque de cores extraído da capa do álbum.

## Baixar todo o código e conferir

Este repositório tem duas branches principais:

- **`main`:** player original + módulo do Design System (`designsystem` e `designsystem-catalog`).
- **`ui-preview`:** cópia de teste do player real com o novo visual e animações aplicados.

> O botão verde **Code → Download ZIP** do GitHub baixa **apenas** a branch `main` e não traz recibo de conferência.

### Opção 1 — Pacote pronto com recibo de verificação (mais fácil)

Baixe na página **[Código-fonte Verificado (`source-code`)](https://github.com/Lusqta/Player/releases/tag/source-code)** (atualizada automaticamente a cada envio):

- `AuroPlayer-codigo-main.zip` — todos os arquivos da branch `main` + `SOURCE_MANIFEST.sha256`
- `AuroPlayer-codigo-ui-preview.zip` — todos os arquivos da branch `ui-preview` + `SOURCE_MANIFEST.sha256`
- `AuroPlayer-repositorio-completo.bundle` — **todo** o repositório (todas as branches, tags e histórico) em um único arquivo
- `SHA256SUMS.txt` — impressão digital (SHA-256) de cada arquivo acima

Depois de extrair um dos ZIPs, rode o verificador para confirmar que **nenhum arquivo faltou ou corrompeu**:

- **Windows (PowerShell):**
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\scripts\verificar_codigo.ps1
  ```
- **Linux / macOS / Git Bash:**
  ```bash
  sh scripts/verificar_codigo.sh
  ```

### Opção 2 — Via Git (para baixar tudo de uma vez)

```bash
git clone https://github.com/Lusqta/Player.git
cd Player
git fetch --all --tags
sh scripts/verificar_codigo.sh
```

Para trocar para a versão de teste com o novo visual:

```bash
git checkout ui-preview
```

O verificador confirma a integridade do repositório, conta os arquivos de `app/`, `designsystem/` e `designsystem-catalog/` e avisa se alguma branch do GitHub ainda não foi baixada.

