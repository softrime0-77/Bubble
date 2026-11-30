# App Store iPhone 6.3" 스크린샷(1206×2622): Play 스토어용 1080×1920 이미지를 늘려 위아래 배경을 이어 붙임
# 사용: python3 tools/appstore/shots.py docs/store/phone_ko docs/store/iphone_63_ko
import sys, glob, os
from PIL import Image
src, out = sys.argv[1], sys.argv[2]
W, H = 1206, 2622
os.makedirs(out, exist_ok=True)
for f in sorted(glob.glob(os.path.join(src, '*.jpg'))):
    im = Image.open(f).convert('RGB')
    s = im.resize((W, round(im.height * W / im.width)), Image.LANCZOS)
    pad = H - s.height
    top = pad // 2
    canvas = Image.new('RGB', (W, H))
    # 위·아래 여백: 원본 맨 윗줄 / 맨 아랫줄 색을 늘려 그라데이션이 이어지게
    canvas.paste(s.crop((0, 0, W, 1)).resize((W, top)), (0, 0))
    canvas.paste(s.crop((0, s.height - 1, W, s.height)).resize((W, pad - top)), (0, top + s.height))
    canvas.paste(s, (0, top))
    name = os.path.splitext(os.path.basename(f))[0]
    canvas.save(os.path.join(out, name + '.png'), optimize=True)
    print(name, canvas.size)
