# KAGE AI tuzilmasi

Bitta modul (`app`), ichida paketlar vazifasiga qarab ajratilgan:

| Papka (paket) | Vazifa | Holat |
|---|---|---|
| `KageApp.kt`, `MainActivity.kt` | Ilovaning kirish nuqtasi | Tayyor (1-bosqich) |
| `di/` | Qo'lda DI konteyner | Tayyor |
| `domain/` | Modellar, repository interfeyslari, use-case'lar | Tayyor |
| `data/` | Repository implementatsiyalari | Tayyor |
| `presentation/` | Compose ekranlar, ViewModel, tema | Tayyor |
| `ai/` | AiProvider, Gemini, lokal AI | 2 va 7-bosqich |
| `memory/` | Suhbat tarixi va xotira | 5-bosqich |
| `voice/` | STT va TTS | 6-bosqich |
| `character/` | Qahramonlar galereyasi va pack'lar | 4 va 8-bosqich |
| `overlay/` | Floating servis va overlay oynasi | 3-bosqich |

Bosqichlar: 1 skelet, 2 chat+Gemini, 3 overlay, 4 galereya, 5 xotira, 6 ovoz, 7 lokal AI, 8 animatsiya.
