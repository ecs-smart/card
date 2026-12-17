ECS SYSTEM - تطبيق أندرويد (النسخة 1.1: مع إشعارات الأعطال)

== الرفع على GitHub ==
ارفع محتويات الفولدر ده على الريبو (بنفس الطريقة)، وحط معاها ملف google-services.json جوّه فولدر app
(المسار النهائي: app/google-services.json). البناء بيشتغل لوحده من تاب Actions.
من غير الملف ده التطبيق بيتبني عادي بس من غير إشعارات.

== إعداد Firebase (مرة واحدة) ==
1) console.firebase.google.com > Add project > اسمه ECS (Analytics ممكن تقفلها).
2) Add app > Android > Package name بالظبط: com.ecs.app > Register app > نزّل google-services.json.
   (كمّل باقي الخطوات بـ Next/Continue من غير ما تعمل حاجة تانية.)
3) Project settings (الترس) > Service accounts > Generate new private key > هينزل ملف JSON.
4) في Apps Script: Project Settings (الترس) > Script properties > Add script property
   Property: FCM_SA    Value: الصق محتوى ملف الـ JSON كله.
5) حدّث Code (الباك إند) و Index (الواجهة) بالملفات الجديدة، وبعدين Deploy > Manage deployments > Edit > New version > Deploy.
6) ثبّت الـ APK الجديد، افتحه، سجّل دخول، ووافق على إذن الإشعارات.
7) تجربة: في محرر Apps Script اختار الدالة testPush > Run، لازم يوصلك إشعار.
