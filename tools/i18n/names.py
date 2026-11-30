#!/usr/bin/env python3
"""계급 · AI 난이도 · 캐릭터 이름 목록(Lang.pick / pick)에 th · vi · id를 붙입니다. 일본어 이름(목록 마지막)으로 찾음."""
import pathlib, re
ROOT = pathlib.Path(__file__).resolve().parents[2]
NAMES = {
    "土": ("ดิน", "Đất", "Tanah"),
    "銅": ("ทองแดง", "Đồng", "Tembaga"),
    "銀": ("เงิน", "Bạc", "Perak"),
    "金": ("ทอง", "Vàng", "Emas"),
    "ルビー": ("ทับทิม", "Hồng ngọc", "Rubi"),
    "サファイア": ("ไพลิน", "Lam ngọc", "Safir"),
    "ダイヤ": ("เพชร", "Kim cương", "Berlian"),
    "ピンクダイヤ": ("เพชรชมพู", "Kim cương hồng", "Berlian Pink"),
    "かんたん": ("ง่าย", "Dễ", "Mudah"),
    "ふつう": ("ปกติ", "Thường", "Normal"),
    "むずかしい": ("ยาก", "Khó", "Sulit"),
    "ちゅうくらいのとけいハムスター": ("แฮมสเตอร์นาฬิกากลาง", "Hamster đồng hồ vừa", "Hamster Waktu Sedang"),
    "ちいさなとけいハムスター": ("แฮมสเตอร์นาฬิกาเล็ก", "Hamster đồng hồ nhỏ", "Hamster Waktu Kecil"),
    "おおきなとけいハムスター": ("แฮมสเตอร์นาฬิกาใหญ่", "Hamster đồng hồ lớn", "Hamster Waktu Besar"),
    "ハムスター": ("แฮมสเตอร์", "Hamster", "Hamster"),
    "ピンクハムスター": ("แฮมสเตอร์ชมพู", "Hamster hồng", "Hamster Pink"),
    "くろハムスター": ("แฮมสเตอร์ดำ", "Hamster đen", "Hamster Hitam"),
    "ゆきハムスター": ("แฮมสเตอร์หิมะ", "Hamster tuyết", "Hamster Salju"),
    "きんハムスター": ("แฮมสเตอร์ทองคำ", "Hamster vàng", "Hamster Emas"),
    "みずハムスター": ("แฮมสเตอร์น้ำ", "Hamster nước", "Hamster Air"),
    "ペンギン": ("เพนกวิน", "Chim cánh cụt", "Penguin"),
    "しゅっせきハムスター": ("แฮมสเตอร์เช็กอิน", "Hamster điểm danh", "Hamster Absen"),
    "ほのおハムスター": ("แฮมสเตอร์ไฟ", "Hamster lửa", "Hamster Api"),
    "れんしょうハムスター": ("แฮมสเตอร์ชนะรวด", "Hamster chuỗi thắng", "Hamster Beruntun"),
    "ユニコーンハムスター": ("แฮมสเตอร์ยูนิคอร์น", "Hamster kỳ lân", "Hamster Unicorn"),
    "まねきハムスター": ("แฮมสเตอร์นำโชค", "Hamster may mắn", "Hamster Hoki"),
}
FILES = ["app/src/main/java/com/bubble/game/game/Catalog.kt", "app/src/main/java/com/bubble/game/game/Ai.kt", "ios/Bubble/L10n.swift"]
total = 0
for rel in FILES:
    f = ROOT / rel
    s = f.read_text(encoding="utf-8")
    def rep(m):
        global total
        ja = m.group(1)
        if ja not in NAMES:
            return m.group(0)
        total += 1
        return m.group(0)[:-1] + ", " + ", ".join(f'"{x}"' for x in NAMES[ja]) + m.group(0)[-1]
    # 목록의 마지막 원소가 일본어 이름인 경우 (이미 붙어 있으면 마지막이 일본어가 아니라서 건너뜀)
    s = re.sub(r'"([^"]+)"(?:\)|\])', rep, s)
    f.write_text(s, encoding="utf-8")
print("lists", total)
