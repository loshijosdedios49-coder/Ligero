# Ligero en Windows

Ligero corre en Windows a través de **WSL2 + Docker**, sobre la ruta Docker del proyecto
original. La pantalla de iOS se ve y se usa en el navegador (http://127.0.0.1:8080), con mouse y
teclado.

## Requisitos

| | |
| --- | --- |
| Procesador | **Windows 11 en ARM64** (Snapdragon X Elite/Plus, etc.). En PCs Intel/AMD **no funciona**: iOS se ejecuta directo en un procesador arm64, y emular toda la CPU sería inusable. |
| WSL | WSL2 (`wsl --install`) |
| Docker | Docker Desktop con backend WSL 2, o Docker Engine dentro de una distro WSL |
| Memoria | 8 GB para el contenedor (`%UserProfile%\.wslconfig` → `memory=8GB`) |
| Disco | ~40 GB; con `-LiteLanguages` algo menos |

## Uso

```powershell
cd Ligero\windows
powershell -ExecutionPolicy Bypass -File .\Ligero-Windows.ps1 -LiteLanguages es,en
```

La primera vez construye la imagen y descarga el firmware desde Apple, unos 11 GB. Después
arranca en segundos. Para detenerlo, usa `.\Detener-Ligero.ps1`.

## Cómo funciona

`Ligero-Windows.ps1` revisa que el equipo sea ARM64 y tenga WSL2 y Docker, construye la imagen
`linux/arm64` desde el `Dockerfile` del repositorio y la ejecuta con el perfil Lite
(`IDROID_LITE=1`). Después abre el visor web (`docker/web-panel.py`).
