# Cat Face - หน้าปัดเลี้ยงแมวสำหรับ Garmin Venu

## ขั้นตอน
1. **ออกแบบ** แก้สีแมวที่ `CATS` หรือคำพูดที่ `SAY` ใน `tools/make_art.py` แล้วรันใน Spyder (ต้องมี `pillow`, `numpy`) ภาพทุกไฟล์จะถูกสร้างใหม่เอง
2. **ปรับกติกา** ตัวเลขทั้งหมดอยู่ด้านบนของ `source/CatEngine.mc`
3. **ทดสอบ** VS Code > File > Open Folder > เลือก `CatFace` > เปิด `source/CatFaceView.mc` > กด F5 > เลือก venu
   - เมนูให้อาหาร: Simulator > Settings > Trigger App Settings
   - จอ Always-on: Simulator > Settings > Low Power Mode (ชื่อเมนูอาจต่างกันตามเวอร์ชัน)
4. **Build** Ctrl+Shift+P > Monkey C: Build for Device > venu
5. **ติดตั้ง** เสียบสาย USB > คัดลอก `CatFace.prg` ไปที่ `GARMIN\APPS` > ถอดสาย
6. **เลือกหน้าปัด** กดค้างที่หน้าจอ > เลือก Cat Face > Apply

## ตัวเลขบนจอมาจากไหน
| บนจอ | ที่มา |
|---|---|
| เวลา / วันที่ | System.getClockTime / Time.now |
| % บนสุด | แบตนาฬิกา: System.getSystemStats().battery |
| วงแหวน + เลขล่างสุด | ก้าววันนี้ (เทียบเป้า): ActivityMonitor.getInfo().steps / stepGoal |
| ปลา = อิ่ม | ลด 3 ต่อชั่วโมง, เดินทุก 100 ก้าว +1, ขนม +25 (วันละ 3 ชิ้น) |
| หัวใจ = ความรัก | ลด 2 ต่อชั่วโมง, ยกข้อมือดู +2 (นาทีละครั้ง), Pet +10, Play +15 |
| สายฟ้า = พลังของคุณ | Body Battery: SensorHistory.getBodyBatteryHistory |
| L | 1 + ก้าวสะสมตั้งแต่เริ่มเลี้ยง / 10,000 (L2 ปลอกคอ, L5 โบว์, L10 มงกุฎ) |

## น้องทำอะไรตอนไหน (ดูจากบนลงล่าง ข้อแรกที่ตรงชนะ)
สั่งจากเมนู > เลเวลอัป > 23:00-06:00 นอน > แบตนาฬิกาต่ำกว่า 15% > หิว (ปลาต่ำกว่า 25) > เหงา (หัวใจต่ำกว่า 20) > Body Battery ต่ำกว่า 15 ชวนพัก > เครียดเกิน 70 ชวนหายใจ > เดินเพิ่ม 300 ก้าว กินข้าว > ครบเป้าก้าว ดีใจ > เล่นสลับไปเรื่อยๆ

## ฟอนต์
คำพูดไทยใช้ฟอนต์ Itim (SIL Open Font License) ฝังเป็นภาพ เพราะนาฬิกาไม่มีฟอนต์ไทย
