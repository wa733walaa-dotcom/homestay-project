# خطوات تشغيل مشروع Homestay على GitHub Codespaces

## أولاً: جهّز الملفات

1. افتح الـ ZIP بتاع المشروع
2. ضيف فولدر اسمه `.devcontainer` جوه المشروع
3. حط فيه ملف `devcontainer.json` (المرفق)
4. حط ملف `start.sh` في جذر المشروع (نفس مكان run.bat)

هيبقى شكل المشروع كده:
```
code_Q26040222/
├── .devcontainer/
│   └── devcontainer.json   ← ملف جديد
├── start.sh                ← ملف جديد
├── backend-spring/
├── frontend/
├── data/
│   └── homestay.db         ← مهم جداً!
└── run.bat
```

---

## ثانياً: ارفع على GitHub

1. روح على https://github.com وعمل account لو مش عندك
2. اضغط **New repository**
3. اسميه `homestay-project`
4. اضغط **Create repository**
5. ارفع ملفات المشروع كلها (drag & drop)

---

## ثالثاً: افتح Codespace

1. جوه الـ repository، اضغط الزرار الأخضر **Code**
2. اختار تبويب **Codespaces**
3. اضغط **Create codespace on main**
4. استنى دقيقتين — هيفتح VS Code في المتصفح
5. المشروع هيبدأ يشتغل تلقائياً!

---

## رابعاً: افتح الموقع

- لما يخلص، هيظهر notification "Open in Browser"
- أو افتح: http://localhost:8888

---

## لو حصل مشكلة

افتح Terminal جوه Codespace واكتب:
```bash
bash start.sh
```

---

## مهم جداً: الـ Database

لازم يكون عندك ملف `homestay.db` جوه فولدر `data/`
لو مش موجود، دور على `homestay_database_export.db` في ملفات المشروع
