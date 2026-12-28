# Ligero: iOS en Android para teléfonos modestos

**Ligero** es un fork de [iDroid](https://github.com/tiann/iDroid) (GPL-3.0-or-later) pensado
para teléfonos Android con poca memoria y poco almacenamiento. No tiene relación con el proyecto
iDroid ni con Apple: no lo hicieron, no lo probaron ni lo respaldan. Lleva nombre, paquete
(`dev.ligero.panel`), icono y animación de arranque propios, como pide `TRADEMARKS.md`.

iOS sigue siendo de Apple. Ligero no incluye ni redistribuye nada de iOS: la app descarga el
firmware desde los servidores de Apple en tu propio teléfono, igual que iDroid.

## Qué cambia respecto de iDroid

El **perfil Lite** se activa solo en teléfonos con menos de 5,5 GB de RAM (o a mano, con
`LiteProfile.setMode`: `AUTO`, `ON` u `OFF`).

| Capa | Cambio | Efecto esperado |
| --- | --- | --- |
| Kernel (`kernel/proc.cpp`) | Con `IDROID_LITE=1`, jetsam libera memoria antes: los umbrales pasan de 12/12/6/3 % a 18/15/9/4 %, con pisos de 1,6 GB y 900 MB | iOS devuelve memoria antes de que el *low-memory killer* de Android lo cierre entero |
| Kernel | Como máximo **2 apps suspendidas** quedan en memoria y los procesos auxiliares (`.app`) se liberan primero | Menos RAM y menos swap en uso en segundo plano |
| Kernel | Sin variable de entorno, se activa solo si `MemTotal` es menor que 5 GB | Funciona aunque el binario se ejecute fuera de la app |
| App (`Kernel.java`, `SettingsActivity.java`) | Escala de dibujo por defecto **2x** en lugar de 3x, salvo que el usuario elija otra | 4/9 de los píxeles: menos GPU, menos ancho de banda y menos RAM de framebuffer |
| App (`Gpu.java`) | Refresco limitado a **60 Hz** | Menos carga en GPUs chicas (Mali-G57 y similares) y menos batería |
| fwprep (`tools/fwprep/lite.go`) | `fwprep install -lite-languages es,en`: solo descomprime los `.lproj` de tus idiomas (Base e inglés siempre se quedan) | Ahorro estimado de 1,5 a 2,5 GB de almacenamiento en la raíz instalada |
| App (`FirmwareInstall.java`) | En modo Lite pasa automáticamente los idiomas del teléfono a fwprep | Sin configuración manual |

Un bundle que queda sin ninguna de las localizaciones conservadas se mantiene completo, así que
ninguna app se queda sin textos.

## Requisitos (siguen los de iDroid, con el objetivo Lite)

- arm64 con LSE atomics, Linux 4.19+ (5.13+ si la CPU tiene PAuth) y Android 11+.
- GPU compatible con Vulkan para aceleración; sin ella se usa el renderizado por CPU (lento).
- RAM: el objetivo de Lite son **4 GB** (en iDroid es experimental). Activa la expansión de
  memoria (RAM virtual o zram) si tu teléfono la ofrece.
- Almacenamiento: unos 50 GB en iDroid; con Lite, la raíz instalada ocupa varios GB menos.

## Compilar

Igual que iDroid (`docs/building.md`): Android SDK 37, NDK 29, Go, CMake y Ninja. Los
componentes que corren dentro de iOS necesitan macOS con Xcode.

```sh
scripts/build.sh && scripts/build-apk.sh   # más los build-*.sh de los componentes guest
```

## Tests

- `tools/fwprep`: `sh with-apfs.sh test .` (incluye `TestPruneLocalizations`).
- Kernel: `scripts/test-host.sh` (en `procsignaltest` hay un caso nuevo para el perfil Lite).

## Estado

Experimental. Los cambios se verificaron con los tests de fwprep (todos pasan) y con un arnés de
la política de memoria, pero **todavía no se probaron en un teléfono real**. Si lo pruebas en un
equipo de 4 GB, el log `ikernel: jetsam:` muestra cuándo se libera cada proceso.

Licencia: GPL-3.0-or-later, como el original. Basado en iDroid.

## Objetivo principal: Redmi 14C

| Característica | Redmi 14C | Qué hace Ligero |
| --- | --- | --- |
| Procesador | MediaTek Helio G81-Ultra (MT6769), Cortex-A75 + A55, arm64 con LSE | Cumple el requisito; las instrucciones que faltan (PAuth) ya se reescriben al preparar el firmware |
| GPU | Mali-G52 MC2 (Bifrost, 2 núcleos), Vulkan del fabricante por debajo del mínimo | En el primer arranque prueba **PanVK** primero, con el piso reducido (`M2V_SMALL_FLOOR`) y a 60 Hz. Si falla, queda el renderizado por CPU, que es lento |
| RAM | 4, 6 u 8 GB | El perfil Lite se activa solo con 4 y 6 GB. Activa la **extensión de memoria** de HyperOS |
| Pantalla | 720 × 1640 | Escala 2x con 360 puntos de ancho: 720 px exactos, sin reescalar |
| Almacenamiento | 128 o 256 GB eMMC | Solo instala tus idiomas, lo que ahorra varios GB. Deja unos 45 GB libres |

Lo más incierto es la GPU: PanVK sobre Bifrost no se ha probado en un Mali-G52 MC2. Si no
arranca, elige "Renderizado por CPU" en la guía de configuración.

## Windows

Mira `windows/README.md`. Funciona en **Windows 11 ARM64** con WSL2 y Docker, y la pantalla se
usa desde el navegador. En PCs Intel/AMD no funciona.
