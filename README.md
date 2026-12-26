# บ้านแมว: หน้าปัด Garmin และธีมโทรศัพท์
เปี๊ยก (Highlow) ชิโร่ (Chiro) รถถัง (Euro) และเฟอเรโร่ (Ferrero) บนนาฬิกา Garmin Venu และ Xiaomi 15T Pro

| โฟลเดอร์ | คืออะไร |
|---|---|
| `PhoneTheme/` | แอป Android "บ้านแมว": วิดเจ็ตแมว 3D + วอลเปเปอร์มีชีวิต + ชุดไอคอน + ไฟล์ธีม HyperOS (.mtz) |
| `PhoneTheme/dist/` | ไฟล์พร้อมลง: `CatTheme.apk`, `CatTheme.mtz` |
| `Garmin/` | หน้าปัด CatFace และแอป BodyCat, BodyClock, SpendCat, BreatheCat + `cloud/` |
| `Garmin/ready_to_install/` | ไฟล์ `.prg` สำหรับคัดลอกไป `GARMIN\APPS` |

## ลงบนโทรศัพท์
1. ส่ง `PhoneTheme/dist/CatTheme.apk` เข้าโทรศัพท์ แตะไฟล์ แล้วอนุญาตให้ติดตั้งจากแหล่งนี้
2. เปิดแอป **บ้านแมว** เลือกแมว แล้วกด **ตั้งเป็นวอลเปเปอร์**
3. วิดเจ็ต: แตะชื่อแมวในแอป หรือกดค้างที่หน้าโฮม > Widgets > บ้านแมว
4. แหย่แมว: แตะหัว พุง อุ้งเท้า หรือหางบนวิดเจ็ต หรือเปิด "แหย่แมวเต็มจอ" ในแอป
5. เสียงแมว: เลือก **พูดเสียงคน** หรือ **ร้องเสียงแมว** แล้วกด **ทั้งแก๊งคุยและตีกัน** แล้วแตะแมว หรือกด **กดแล้วพูดกับแมว** (ขอสิทธิ์ไมโครโฟน)
6. เสียงแจ้งเตือน/ปลุก: กด **เพิ่มเสียงแมวเข้าเครื่อง** แล้วเลือกเสียงในตั้งค่าเสียงและแอปนาฬิกา

## สร้างใหม่เอง
- โทรศัพท์: `bash PhoneTheme/build.sh` (JDK 17 ขึ้นไป, Gradle, Python + pillow + numpy; ไม่ต้องใช้ Android Studio)
- นาฬิกา: คัดลอก `Config.example.txt` เป็น `source/Config.mc` ใน `CatFace` และ `SpendCat` ก่อน แล้ว Build ใน VS Code

ฟอนต์ Itim: SIL Open Font License 1.1

เสียงพูดรถถังและเฟอเรโร่: สังเคราะห์จาก VachanaTTS (MIT, huggingface.co/VIZINTZOR/VachanaTTS)
