# API kalit xavfsizligi

## Nima qilinadi

- Kalitni foydalanuvchi ilovaning o'zida kiritadi. U kodda, repozitoriyada,
  workflow faylida va loglarda yo'q.
- Kalit qurilmada **AES-256-GCM** bilan shifrlanadi. Shifrlash kaliti
  **Android Keystore** ichida turadi va qurilmadan chiqmaydi. Shifrlangan matn
  ilovaning shaxsiy `SharedPreferences` faylida saqlanadi.
- Kalit faqat Google Gemini serveriga (`generativelanguage.googleapis.com`)
  `x-goog-api-key` sarlavhasida yuboriladi (URL ichida emas, shuning uchun
  server yoki proksi loglariga URL orqali tushmaydi).
- Foydalanuvchi kalitni istalgan vaqtda almashtirishi yoki o'chirishi mumkin.
  O'chirilganda shifrlangan matn ham, Keystore kaliti ham o'chiriladi.
- Ilova `allowBackup=false`, ya'ni kalit Android zaxira nusxasiga tushmaydi.

## Cheklov (muhim)

Keystore **qurilmadagi saqlashni** himoya qiladi (boshqa ilovalar fayl ichidan
kalitni o'qiy olmaydi). Lekin Android mijoz ilovasida ishlatiladigan API kalitini
**mutlaq maxfiy qila olmaydi**:

- Root qilingan qurilmada yoki ilova jarayoniga ulangan vosita bilan kalit
  ishlatilish paytida xotiradan olinishi mumkin.
- Telefon egasi o'z kalitini o'zi ko'ra oladi (u o'zi kiritgan).

Shuning uchun: kalitni Google AI Studio'da faqat KAGE AI uchun alohida
yarating, kerak bo'lsa cheklang va qurilma yo'qolsa darhol o'chiring (revoke).

## Maxfiylik

- Chat tarixi faqat qurilmadagi Room bazasida saqlanadi.
- Internetga barcha xabarlar avtomatik yuborilmaydi: har bir AI so'rovida faqat
  oxirgi suhbatning cheklangan konteksti (oxirgi 20 xabar, ~12 000 belgigacha) ketadi.
- Gemini bepul tarifida Google so'rov matnini o'z mahsulotlarini yaxshilash uchun
  ishlatishi mumkin. Maxfiy ma'lumot yozmang.
