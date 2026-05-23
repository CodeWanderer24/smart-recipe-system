import os
from PIL import Image, ImageDraw

dirs = r'c:\Users\DELL\Desktop\Couser\毕设\System\smart-recipe\recipe-uniapp-app\static\tabbar'
os.makedirs(dirs, exist_ok=True)

files = [
    ('home', False),
    ('home_active', True),
    ('family', False),
    ('family_active', True),
    ('list', False),
    ('list_active', True),
    ('mine', False),
    ('mine_active', True)
]

for name, is_active in files:
    img = Image.new('RGBA', (81, 81), (255, 255, 255, 0))
    d = ImageDraw.Draw(img)
    color = '#FF6B35' if is_active else '#999999'
    d.ellipse([10, 10, 71, 71], outline=color, width=4)
    if is_active:
        d.ellipse([25, 25, 56, 56], fill=color)
    img.save(os.path.join(dirs, f'{name}.png'))

print("Icons generated successfully.")
