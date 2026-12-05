# KAGE AI tuzilmasi

Bitta modul (`app`), ichida paketlar vazifasiga qarab ajratilgan:

| Paket | Vazifa | Holat |
|---|---|---|
| `KageApp.kt`, `MainActivity.kt` | Kirish nuqtasi | Tayyor |
| `di/` | Qo'lda DI konteyner (`AppContainer`) | Tayyor |
| `domain/` | Modellar, repository interfeyslari, use-case'lar, `ContextWindow` | Tayyor |
| `data/` | Repository implementatsiyalari, Keystore, tarmoq tekshiruvi | Tayyor |
| `ai/api` | `AiProvider` interfeysi va umumiy tiplar (`AiError`, `AiOutcome`) | Tayyor (2-bosqich) |
| `ai/gemini` | `GeminiProvider` (REST, `HttpURLConnection`) | Tayyor (2-bosqich) |
| `memory/` | Room: suhbatlar va xabarlar bazasi | Tayyor (2-bosqich) |
| `presentation/` | Compose ekranlar: bosh, chat, tarix, sozlamalar | Tayyor |
| `voice/`, `character/`, `overlay/` | Keyingi bosqichlar | Bo'sh |

## Qatlamlar va bog'liqlik yo'nalishi

```
presentation  ->  domain  <-  data  ->  ai, memory
```

- `presentation` faqat use-case'larni biladi (Room yoki HTTP'ni bilmaydi).
- `domain` Android'ga bog'liq emas (faqat `ai.api` dagi umumiy tiplar ishlatiladi).
- `data` interfeyslarni amalga oshiradi va `ai`, `memory`ni bog'laydi.

## Yangi AI provayder qo'shish (Groq, OpenRouter)

1. `ai/<nom>/` ichida `AiProvider` interfeysini amalga oshiring.
2. `AppContainer`da `aiProvider` o'rniga yangisini (yoki tanlovchini) bering.
3. Kalit saqlash va chat qismlari o'zgarmaydi.

## Kontekst nazorati

`domain/chat/ContextWindow` AI'ga faqat oxirgi 20 ta xabar va ~12 000 belgigacha
bo'lgan qismni yuboradi. Suhbat foydalanuvchi xabaridan boshlanadi.

## Ma'lumotlar bazasi migratsiyasi

- `KageDatabase` versiyasi: 1. `exportSchema = true`, sxemalar `app/schemas/` ichiga yoziladi.
- Sxema o'zgarsa: `version` ni oshiring, `KageDatabase.MIGRATIONS` ga `Migration(from, to)` qo'shing.
  `fallbackToDestructiveMigration()` ishlatilmaydi, shuning uchun tarix yo'qolmaydi.
