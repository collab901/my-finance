# MyFinance — rivojlanish holati

## Audit (Phase 0): bajarildi
To'liq audit yozuvi suhbatda taqdim etilgan. Asosiy topilmalar: tiklash (restore) hamma ma'lumotni o'chiradi,
pul modeli faqat UZS (valyuta yo'q), butunlik xotirada tekshiriladi (FK yo'q), ma'lumotlar shifrlanmagan,
CI testsiz APK yasaydi, DB xatolari ilovani qulatadi.

## Bu iteratsiyada bajarilgan (kompilyatsiya VA testlar TASDIQLANMAGAN)
Muhit: Android SDK va Maven yo'q, shuning uchun gradle build/test ishga tushirilmadi.
- Calc.kt / Screens1.kt: qisqa oy nomlari (UZ_MONTHS_SHORT) — Iyun/Iyul endi farqlanadi.
- Screens1.kt: "Umumiy balans" -> "Jami sof natija" (bu barcha vaqt uchun sof natija, hisob balansi emas);
  "Yaqin 7 kunda" endi muddati o'tganlarni sanamaydi.
- AppVm.kt: DB yozuvlari safe() orqali; xatolar errors oqimiga chiqadi (MainActivity toast ko'rsatadi).
- AppVm.kt: standart kategoriyalar faqat jadval bo'sh bo'lsa yaratiladi (dublikat oldini olish).
- AppVm.kt / Backup.kt: tiklashdan oldin joriy ma'lumotning zaxira nusxasi filesDir/pre-restore-*.json
  ga yoziladi (oxirgi 3 ta saqlanadi). Yozilmasa tiklash to'xtaydi.
- Backup.kt / Screens2.kt: import fayli 20 MB bilan cheklangan (readLimited).
- .github/workflows/main.yml: build job test job'iga bog'liq (needs: test).
- .gitignore: keystore/secrets naqshlari qo'shildi.
- CalcTest.kt: qisqa oy nomlari noyob ekanini tekshiruvchi test qo'shildi.

## DB v2 (qisman, kompilyatsiya tekshirilmagan)
- txns.currency TEXT NOT NULL DEFAULT 'UZS' qo'shildi (MIGRATION_1_2: ALTER TABLE, ma'lumot o'chmaydi).
- Zaxira: currency maydoni eksport qilinadi; eski zaxiralarda yo'q bo'lsa UZS deb olinadi. Valyuta kodi tekshiriladi.
- Hali yo'q: FK, noyob indekslar (jadvalni qayta qurish + dublikat tozalash kerak), v1 sxemasi (schemas/1.json) commit qilinmagan,
  migratsiya testi (androidTest, MigrationTestHelper) yozilmagan. Valyuta tanlash UI'si yo'q.
- Phase 1: repository/domain qatlami, ViewModel StateFlow, agregatlarni testlanadigan funksiyalarga ko'chirish.
- Phase 2–3: undo, dublikat, split, refund; hisoblar va o'tkazmalar.
- Phase 4–6: byudjetlar (haftalik/rollover), qarzlar, jamg'armalar, takrorlanuvchi operatsiyalar, WorkManager eslatmalar.
- Phase 7–8: analitika diapazonlari, dashboard vidjetlari.
- Phase 9: UI polish, accessibility (contentDescription), dark/light tekshiruvi.
- Phase 10–11: PIN/biometriya, Keystore, shifrlangan zaxira, FLAG_SECURE.
- Phase 12: til sozlamasi (strings.xml), valyuta sozlamasi, qo'lda kurs kiritish.
- Phase 14–15: Room/migratsiya/Compose testlari, release build, lint, targetSdk yangilash.

## Ma'lum muammolar
- Yuqoridagi o'zgarishlar kompilyatsiyadan o'tishi tekshirilmagan — birinchi navbatda CI "Build APK" ni ishga tushiring.
- Telefonda qo'lda sinov o'tkazilmagan.
- Pre-restore zaxira ilova ichida saqlanadi; foydalanuvchiga ko'rinmaydi. Nusxa olish uchun JSON eksportdan foydalaning.

## Keyingi qadam
CI natijasini tekshirish, so'ngra Step B (DB v2 + migratsiya testi).
