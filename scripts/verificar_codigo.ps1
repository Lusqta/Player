# Verifica se todo o código do projeto Aurō Player foi baixado completo e sem corrupção.
# Para Windows (PowerShell).
#
# Como usar:
#   powershell -ExecutionPolicy Bypass -File .\scripts\verificar_codigo.ps1

$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RepoRoot = Resolve-Path (Join-Path $ScriptDir "..")
Set-Location $RepoRoot

$Errors = 0
$CheckedAny = $false

Write-Host "========================================"
Write-Host "  Verificação de Código — Aurō Player"
Write-Host "========================================"
Write-Host "Pasta: $RepoRoot"
Write-Host ""

# 1) Modo pacote ZIP (SOURCE_MANIFEST.sha256 gerado no release source-code)
$ManifestPath = Join-Path $RepoRoot "SOURCE_MANIFEST.sha256"
if (Test-Path $ManifestPath) {
    $CheckedAny = $true
    Write-Host "[1/2] Conferindo arquivos pelo SOURCE_MANIFEST.sha256..."

    $Lines = Get-Content -Path $ManifestPath -Encoding UTF8 | Where-Object {
        $_ -match '^[0-9a-f]{64}  '
    }
    $Total = $Lines.Count
    $AppCount = ($Lines | Where-Object { $_ -match '^[0-9a-f]{64}  app/' }).Count
    $DsCount = ($Lines | Where-Object { $_ -match '^[0-9a-f]{64}  designsystem/' }).Count
    $DscCount = ($Lines | Where-Object { $_ -match '^[0-9a-f]{64}  designsystem-catalog/' }).Count

    $Missing = 0
    $Mismatch = 0
    $BadList = @()

    foreach ($Line in $Lines) {
        $ExpectedHash = $Line.Substring(0, 64).ToLowerInvariant()
        $RelPath = $Line.Substring(66)
        if ($RelPath -eq "SOURCE_MANIFEST.sha256") {
            continue
        }
        $FullPath = Join-Path $RepoRoot ($RelPath -replace '/', [IO.Path]::DirectorySeparatorChar)
        if (-not (Test-Path -LiteralPath $FullPath -PathType Leaf)) {
            $Missing++
            $BadList += "  - FALTANDO: $RelPath"
        } else {
            $ActualHash = (Get-FileHash -LiteralPath $FullPath -Algorithm SHA256).Hash.ToLowerInvariant()
            if ($ActualHash -ne $ExpectedHash) {
                $Mismatch++
                $BadList += "  - ALTERADO/CORROMPIDO: $RelPath"
            }
        }
    }

    Write-Host "  Total esperado no manifesto: $Total arquivos"
    Write-Host "    • app/:                  $AppCount arquivos"
    Write-Host "    • designsystem/:         $DsCount arquivos"
    Write-Host "    • designsystem-catalog/: $DscCount arquivos"

    if ($Missing -eq 0 -and $Mismatch -eq 0) {
        Write-Host "  OK: todos os $Total arquivos estão presentes e intactos!" -ForegroundColor Green
    } else {
        Write-Host "  ERRO: $Missing faltando, $Mismatch alterado(s)/corrompido(s)!" -ForegroundColor Red
        $BadList | Select-Object -First 40 | ForEach-Object { Write-Host $_ }
        $Errors++
    }
    Write-Host ""
}

# 2) Modo Git (repositório clonado)
$GitDir = Join-Path $RepoRoot ".git"
$GitCmd = Get-Command git -ErrorAction SilentlyContinue
if ((Test-Path $GitDir) -and $GitCmd) {
    $CheckedAny = $true
    Write-Host "[Git] Verificando integridade do repositório..."
    & git fsck --no-progress *> $null
    if ($LASTEXITCODE -eq 0) {
        Write-Host "  OK: objetos Git íntegros (sem corrupção)." -ForegroundColor Green
    } else {
        Write-Host "  ERRO: falha no 'git fsck'. Clone o repositório novamente." -ForegroundColor Red
        $Errors++
    }

    $Tracked = & git ls-files
    $TrackedTotal = $Tracked.Count
    $AppTracked = ($Tracked | Where-Object { $_ -like "app/*" }).Count
    $DsTracked = ($Tracked | Where-Object { $_ -like "designsystem/*" }).Count
    $DscTracked = ($Tracked | Where-Object { $_ -like "designsystem-catalog/*" }).Count
    $CurBranch = (& git branch --show-current)
    if (-not $CurBranch) { $CurBranch = "(detached)" }
    $CurSha = (& git rev-parse --short HEAD)

    Write-Host "  Branch atual: $CurBranch ($CurSha)"
    Write-Host "  Arquivos rastreados: $TrackedTotal"
    Write-Host "    • app/:                  $AppTracked"
    Write-Host "    • designsystem/:         $DsTracked"
    Write-Host "    • designsystem-catalog/: $DscTracked"

    $MissingTracked = & git ls-files -d
    if (-not $MissingTracked) {
        Write-Host "  OK: todos os arquivos rastreados existem no disco." -ForegroundColor Green
    } else {
        Write-Host "  AVISO: arquivos rastreados apagados localmente:" -ForegroundColor Yellow
        $MissingTracked | Select-Object -First 20 | ForEach-Object { Write-Host "    - $_" }
        $Errors++
    }

    $IsShallow = (& git rev-parse --is-shallow-repository)
    if ($IsShallow -eq "true") {
        Write-Host "  AVISO: este clone é parcial (shallow). Para baixar todo o histórico, rode:" -ForegroundColor Yellow
        Write-Host "    git fetch --unshallow --all --tags"
    }

    $OriginUrl = (& git remote get-url origin 2>$null)
    if ($OriginUrl) {
        $RemoteHeads = & git ls-remote --heads origin 2>$null
        if ($RemoteHeads) {
            Write-Host ""
            Write-Host "[Git] Conferindo branches do GitHub:"
            foreach ($Entry in $RemoteHeads) {
                $Parts = $Entry -split '\s+'
                if ($Parts.Count -ge 2) {
                    $RSha = $Parts[0]
                    $RName = $Parts[1] -replace '^refs/heads/', ''
                    $RShort = $RSha.Substring(0, 7)
                    & git cat-file -e "${RSha}^{commit}" 2>$null
                    if ($LASTEXITCODE -eq 0) {
                        Write-Host "  OK: branch '$RName' ($RShort) presente neste clone." -ForegroundColor Green
                    } else {
                        Write-Host "  FALTANDO: branch '$RName' ($RShort) ainda não foi baixada." -ForegroundColor Yellow
                        Write-Host "            Rode: git fetch --all --tags"
                    }
                }
            }
        } else {
            Write-Host "  (Sem acesso à rede para conferir o GitHub agora — checagem local feita.)"
        }
    }
    Write-Host ""
}

if (-not $CheckedAny) {
    Write-Host "Não encontrei SOURCE_MANIFEST.sha256 nem a pasta .git nesta pasta." -ForegroundColor Yellow
    Write-Host "Se você baixou pelo botão 'Code -> Download ZIP' do GitHub, ele não inclui"
    Write-Host "recibo de verificação nem todas as branches."
    Write-Host ""
    Write-Host "Baixe o pacote verificado em:"
    Write-Host "  https://github.com/Lusqta/Player/releases/tag/source-code"
    exit 1
}

if ($Errors -eq 0) {
    Write-Host "========================================"
    Write-Host "  RESULTADO: TUDO CERTO E COMPLETO!" -ForegroundColor Green
    Write-Host "========================================"
    exit 0
} else {
    Write-Host "========================================"
    Write-Host "  RESULTADO: FORAM ENCONTRADOS $Errors PROBLEMA(S)." -ForegroundColor Red
    Write-Host "========================================"
    exit 1
}
