# MyFinance — rivojlanish holati

## 1-bosqich (tugadi, CI'da tekshirilishi kerak)
O'zgargan: AndroidManifest.xml, app/build.gradle.kts, Data.kt (exportSchema, deleteCat), Calc.kt (csvCell), Backup.kt (yangi),
AppVm.kt (kategoriya boshqaruvi, zaxira tekshiruvi, CSV), Screens1.kt (AddScreen/AddForm), Screens2.kt (Sozlamalar, Kategoriyalar),
MainActivity.kt (saqlanadigan navigatsiya, status bar, splash), CI (test + build joblari), Gradle wrapper, unit testlar.

Baza o'zgarishi: yo'q (versiya 1, mavjud ma'lumotlar xavfsiz). Tashqi kalitlar 2-bosqichdagi v1->v2 migratsiyasiga ko'chirildi.

## Navbatda
2-bosqich: DB v2 (hisoblar, o'tkazmalar, valyuta, FK, indekslar) + migratsiya + moliyaviy yadro (Undo, dublikat, bo'lib to'lash, qaytarish).
## Ma'lum muammolar
- Dashboard/Statistika hisob-kitoblari hali composable ichida (7-8 bosqichda ViewModel'ga ko'chadi).
- Telefonda qo'lda sinov o'tkazilmagan.
