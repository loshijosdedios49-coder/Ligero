# SPDX-License-Identifier: GPL-3.0-or-later
# Ligero para Windows: arranca Ligero dentro de WSL2 con Docker y abre el visor en el navegador.
#
# Requisitos (los mismos que la ruta Docker del proyecto original):
#   - Windows 11 en ARM64 (Snapdragon X, etc.). iOS corre directo en un procesador arm64;
#     en un PC x86/x64 (Intel/AMD) no hay forma de ejecutarlo sin emular toda la CPU.
#   - WSL2 (kernel 5.15+, ya trae lo necesario) y Docker Desktop o Docker Engine dentro de WSL.
#   - 8 GB de RAM para el contenedor y ~40 GB libres (menos con -LiteLanguages).
#
# Uso:  powershell -ExecutionPolicy Bypass -File .\Ligero-Windows.ps1 [-LiteLanguages es,en] [-Build]
param(
    [string]$LiteLanguages = "es,en",
    [switch]$Build,
    [int]$Port = 8080
)
$ErrorActionPreference = "Stop"

function Fail($msg) { Write-Host "Ligero: $msg" -ForegroundColor Red; exit 1 }

# 1. Arquitectura.
$arch = $env:PROCESSOR_ARCHITECTURE
if ($env:PROCESSOR_ARCHITEW6432) { $arch = $env:PROCESSOR_ARCHITEW6432 }
if ($arch -ne "ARM64") {
    Fail "este PC es $arch. Ligero necesita Windows en ARM64 (por ejemplo Snapdragon X); en x86/x64 iOS no puede ejecutarse de forma nativa."
}

# 2. WSL2.
$wsl = Get-Command wsl.exe -ErrorAction SilentlyContinue
if (-not $wsl) { Fail "falta WSL. Instálalo con:  wsl --install  y reinicia." }
$status = (& wsl.exe --status 2>&1) -join "`n"
if ($status -notmatch "2") { Write-Host "Ligero: configurando WSL 2 por defecto..."; & wsl.exe --set-default-version 2 | Out-Null }

# 3. Docker.
$docker = Get-Command docker.exe -ErrorAction SilentlyContinue
if (-not $docker) { Fail "falta Docker. Instala Docker Desktop (con el backend WSL 2) y vuelve a ejecutar." }
& docker.exe info *> $null
if ($LASTEXITCODE -ne 0) { Fail "Docker no responde. Abre Docker Desktop y espera a que diga 'Engine running'." }
$mem = [int64](& docker.exe info --format "{{.MemTotal}}")
if ($mem -lt 7GB) {
    Write-Host ("Ligero: Docker tiene {0:N1} GB. Se recomiendan 8 GB (Docker Desktop > Settings > Resources, o .wslconfig memory=8GB)." -f ($mem / 1GB)) -ForegroundColor Yellow
}

# 4. Imagen.
$root = Split-Path -Parent $PSScriptRoot
$image = "ligero:local"
if ($Build -or -not (& docker.exe images -q $image)) {
    Write-Host "Ligero: construyendo la imagen (la primera vez tarda)..."
    & docker.exe build --platform linux/arm64 -t $image $root
    if ($LASTEXITCODE -ne 0) { Fail "falló la construcción de la imagen." }
}

# 5. Arranque. El firmware se descarga de los servidores de Apple al volumen la primera vez (~11 GB).
& docker.exe rm -f ligero *> $null
& docker.exe run -d --name ligero --platform linux/arm64 --init `
    --security-opt seccomp=unconfined `
    -p "127.0.0.1:${Port}:8080" `
    -e IDROID_LITE=1 -e "LIGERO_LITE_LANGUAGES=$LiteLanguages" `
    -v ligero-data:/data $image | Out-Null
if ($LASTEXITCODE -ne 0) { Fail "no se pudo iniciar el contenedor." }

Write-Host "Ligero: iniciado. La primera vez descarga y prepara el firmware; sigue el progreso con:"
Write-Host "    docker logs -f ligero"
Start-Sleep -Seconds 3
Start-Process "http://127.0.0.1:$Port"
