ECS SYSTEM - تطبيق أندرويد (APK)

التطبيق بيفتح نظامك مباشرة (من غير iframe)، فكل حاجة بتشتغل زي ما هي في المتصفح.

--- بناء الـ APK مجانًا على GitHub (من غير ما تنزّل أي برنامج) ---
1) اعمل حساب على github.com، وبعدين New repository (اسمه أي حاجة، Private عادي).
2) افتح الريبو > Add file > Upload files، واسحب كل محتويات الفولدر ده
   (لازم يظهر معاها فولدر .github). وبعدين Commit changes.
3) افتح تاب Actions. هتلاقي "Build APK" شغال لوحده، استنى حوالي 3-5 دقايق لحد ما يبقى علامة صح خضرا.
   (لو مشتغلش: Actions > Build APK > Run workflow)
4) افتح العملية اللي خلصت، وانزل لتحت لقسم Artifacts، ونزّل ECS-SYSTEM-apk. فك الـ zip هتلاقي app-debug.apk.
5) ابعت الملف للتليفون وافتحه. أندرويد هيطلب تسمح بالتثبيت من المصدر ده، وافق.
6) أول فتح: الصق رابط الـ Web App (https://script.google.com/macros/s/.../exec) مرة واحدة.

--- في Apps Script ---
Deploy > Manage deployments > Edit > Version: New version > Deploy
Execute as: Me | Who has access: Anyone

--- ملاحظات ---
- لو عايز الرابط يتثبّت جوّه التطبيق، حطه في app/src/main/res/values/strings.xml في default_url قبل البناء.
- لتغيير الرابط بعدين: لو النظام مفتحش هتظهر رسالة فيها زرار "تغيير الرابط".
- زر الرجوع: ضغطتين للخروج.
