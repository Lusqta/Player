#!/usr/bin/env sh
# Verifica se todo o código do projeto Aurō Player foi baixado completo e sem corrupção.
# Funciona em Linux, macOS e Git Bash (Windows).
#
# Modos:
#   1) Modo pacote (ZIP): quando existe SOURCE_MANIFEST.sha256 na raiz, confere o SHA-256 de cada arquivo.
#   2) Modo Git: quando existe .git, confere integridade do repositório, arquivos no disco e branches remotas.

set -eu

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
REPO_ROOT="$(CDPATH= cd -- "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

has_cmd() {
    command -v "$1" >/dev/null 2>&1
}

sha256_of() {
    if has_cmd sha256sum; then
        sha256sum "$1" | awk '{print $1}'
    elif has_cmd shasum; then
        shasum -a 256 "$1" | awk '{print $1}'
    else
        echo ""
    fi
}

ERRORS=0
CHECKED_ANY=0

echo "========================================"
echo "  Verificação de Código — Aurō Player"
echo "========================================"
echo "Pasta: $REPO_ROOT"
echo ""

# 1) Modo pacote ZIP (manifesto gerado automaticamente no release source-code)
if [ -f "SOURCE_MANIFEST.sha256" ]; then
    CHECKED_ANY=1
    echo "[1/2] Conferindo arquivos pelo SOURCE_MANIFEST.sha256..."
    TOTAL=$(grep -c '^[0-9a-f]\{64\}  ' SOURCE_MANIFEST.sha256 || true)
    APP_COUNT=$(grep -c '^[0-9a-f]\{64\}  app/' SOURCE_MANIFEST.sha256 || true)
    DS_COUNT=$(grep -c '^[0-9a-f]\{64\}  designsystem/' SOURCE_MANIFEST.sha256 || true)
    DSC_COUNT=$(grep -c '^[0-9a-f]\{64\}  designsystem-catalog/' SOURCE_MANIFEST.sha256 || true)

    MISSING=0
    MISMATCH=0
    BAD_LIST=""
    while IFS= read -r line; do
        case "$line" in
            ''|'#'*) continue ;;
        esac
        expected_hash=$(printf '%s' "$line" | cut -c1-64)
        rel_path=$(printf '%s' "$line" | cut -c67-)
        if [ "$rel_path" = "SOURCE_MANIFEST.sha256" ]; then
            continue
        fi
        if [ ! -f "$rel_path" ]; then
            MISSING=$((MISSING + 1))
            BAD_LIST="${BAD_LIST}\n  - FALTANDO: $rel_path"
        else
            actual_hash=$(sha256_of "$rel_path")
            if [ "$actual_hash" != "$expected_hash" ]; then
                MISMATCH=$((MISMATCH + 1))
                BAD_LIST="${BAD_LIST}\n  - ALTERADO/CORROMPIDO: $rel_path"
            fi
        fi
    done < SOURCE_MANIFEST.sha256

    echo "  Total esperado no manifesto: $TOTAL arquivos"
    echo "    • app/:                  $APP_COUNT arquivos"
    echo "    • designsystem/:         $DS_COUNT arquivos"
    echo "    • designsystem-catalog/: $DSC_COUNT arquivos"

    if [ "$MISSING" -eq 0 ] && [ "$MISMATCH" -eq 0 ]; then
        echo "  OK: todos os $TOTAL arquivos estão presentes e intactos!"
    else
        echo "  ERRO: $MISSING faltando, $MISMATCH alterado(s)/corrompido(s)!"
        # shellcheck disable=SC2059
        printf "%b\n" "$BAD_LIST" | head -n 40
        ERRORS=$((ERRORS + 1))
    fi
    echo ""
fi

# 2) Modo Git (repositório clonado)
if [ -d ".git" ] && has_cmd git; then
    CHECKED_ANY=1
    echo "[Git] Verificando integridade do repositório..."
    if git fsck --no-progress >/dev/null 2>&1; then
        echo "  OK: objetos Git íntegros (sem corrupção)."
    else
        echo "  ERRO: falha no 'git fsck'. Clone o repositório novamente."
        ERRORS=$((ERRORS + 1))
    fi

    TRACKED_TOTAL=$(git ls-files | wc -l | tr -d ' ')
    APP_TRACKED=$(git ls-files app/ | wc -l | tr -d ' ')
    DS_TRACKED=$(git ls-files designsystem/ | wc -l | tr -d ' ')
    DSC_TRACKED=$(git ls-files designsystem-catalog/ | wc -l | tr -d ' ')
    CUR_BRANCH=$(git branch --show-current 2>/dev/null || echo "(detached)")
    CUR_SHA=$(git rev-parse --short HEAD)

    echo "  Branch atual: $CUR_BRANCH ($CUR_SHA)"
    echo "  Arquivos rastreados: $TRACKED_TOTAL"
    echo "    • app/:                  $APP_TRACKED"
    echo "    • designsystem/:         $DS_TRACKED"
    echo "    • designsystem-catalog/: $DSC_TRACKED"

    MISSING_TRACKED=$(git ls-files -d | wc -l | tr -d ' ')
    if [ "$MISSING_TRACKED" -eq 0 ]; then
        echo "  OK: todos os arquivos rastreados existem no disco."
    else
        echo "  AVISO: $MISSING_TRACKED arquivo(s) rastreado(s) foram apagados localmente:"
        git ls-files -d | head -n 20 | sed 's/^/    - /'
        ERRORS=$((ERRORS + 1))
    fi

    # Verifica se está raso (shallow clone)
    if [ "$(git rev-parse --is-shallow-repository 2>/dev/null || echo false)" = "true" ]; then
        echo "  AVISO: este clone é parcial (shallow). Para baixar todo o histórico, rode:"
        echo "    git fetch --unshallow --all --tags"
    fi

    # Compara branches remotas (se tiver internet e remote origin)
    if git remote get-url origin >/dev/null 2>&1; then
        REMOTE_HEADS=$(git ls-remote --heads origin 2>/dev/null || true)
        if [ -n "$REMOTE_HEADS" ]; then
            echo ""
            echo "[Git] Conferindo branches do GitHub:"
            printf '%s\n' "$REMOTE_HEADS" | while IFS= read -r entry; do
                r_sha=$(printf '%s' "$entry" | awk '{print $1}')
                r_ref=$(printf '%s' "$entry" | awk '{print $2}')
                r_name=${r_ref#refs/heads/}
                r_short=$(printf '%s' "$r_sha" | cut -c1-7)
                if git cat-file -e "${r_sha}^{commit}" 2>/dev/null; then
                    echo "  OK: branch '$r_name' ($r_short) presente neste clone."
                else
                    echo "  FALTANDO: branch '$r_name' ($r_short) ainda não foi baixada."
                    echo "            Rode: git fetch --all --tags"
                fi
            done
        else
            echo "  (Sem acesso à rede para conferir o GitHub agora — checagem local feita.)"
        fi
    fi

    # Procura arquivos de código soltos fora do Git
    UNTRACKED_SRC=$(git ls-files --others --exclude-standard | grep -E '\.(kt|java|cpp|h|c|xml|kts|gradle|pro)$' || true)
    if [ -n "$UNTRACKED_SRC" ]; then
        echo ""
        echo "  AVISO: existem arquivos de código locais ainda não versionados:"
        printf '%s\n' "$UNTRACKED_SRC" | head -n 20 | sed 's/^/    - /'
    fi
    echo ""
fi

if [ "$CHECKED_ANY" -eq 0 ]; then
    echo "Não encontrei SOURCE_MANIFEST.sha256 nem a pasta .git nesta pasta."
    echo "Se você baixou pelo botão 'Code -> Download ZIP' do GitHub, ele não inclui"
    echo "recibo de verificação nem todas as branches."
    echo ""
    echo "Baixe o pacote verificado em:"
    echo "  https://github.com/Lusqta/Player/releases/tag/source-code"
    exit 1
fi

if [ "$ERRORS" -eq 0 ]; then
    echo "========================================"
    echo "  RESULTADO: TUDO CERTO E COMPLETO!"
    echo "========================================"
    exit 0
else
    echo "========================================"
    echo "  RESULTADO: FORAM ENCONTRADOS $ERRORS PROBLEMA(S)."
    echo "========================================"
    exit 1
fi
