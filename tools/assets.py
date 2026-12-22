"""Generates all textures and both language files. Run from the project root."""
import json, math, random, os
from PIL import Image, ImageDraw, ImageFilter

random.seed(7)
BASE = 'src/main/resources/assets/aethervisuals'

def save(img, path):
    full = f'{BASE}/textures/{path}.png'
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)

def new(w=64, h=64):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)

def grey(v, a=255):
    return (v, v, v, a)

# wings: root at the left edge, tip to the right
img, d = new()
for row, (n, length, base, v) in enumerate([(9, 34, 26, 185), (8, 24, 19, 215), (7, 15, 13, 240)]):
    for i in range(n):
        x = 3 + i * 56 / n
        y = base - i * (2.2 - row * 0.3)
        d.polygon([(x, y), (x + 9, y - 3), (x + 7 + i, y + length), (x + 3 + i * .8, y + length + 3)], fill=grey(v), outline=grey(v - 50))
d.polygon([(0, 24), (20, 10), (46, 3), (63, 2), (58, 10), (20, 24), (0, 36)], fill=grey(250), outline=grey(190))
save(img, 'wing/angel')

for name, fingers, claw in (('demon', 3, False), ('dragon', 4, True)):
    img, d = new()
    joint = (20, 8)
    tips = [(63, 6)] + [(60 - i * 44 // fingers, 40 + i * 18 // fingers) for i in range(fingers)]
    poly = [(0, 24), joint, tips[0]]
    for a, b in zip(tips, tips[1:] + [(2, 44)]):
        poly += [((a[0] + b[0]) / 2 - 3, (a[1] + b[1]) / 2 - 9), b]
    d.polygon(poly, fill=grey(150 if claw else 125, 235))
    if claw:
        for _ in range(260):
            x, y = random.randrange(64), random.randrange(64)
            if img.getpixel((x, y))[3]:
                d.rectangle([x, y, x + 1, y + 1], fill=grey(random.choice((125, 175)), 235))
    for t in tips:
        d.line([joint, t], fill=grey(245), width=2)
        if claw:
            d.polygon([t, (t[0] - 1, t[1] + 5), (t[0] - 3, t[1])], fill=grey(255))
    d.line([(0, 24), joint], fill=grey(255), width=4)
    d.polygon([(18, 8), (21, 0), (23, 8)], fill=grey(255))
    save(img, f'wing/{name}')

img, d = new()
d.ellipse([2, 1, 62, 38], fill=grey(235, 225), outline=grey(70), width=3)
d.ellipse([3, 30, 44, 63], fill=grey(200, 225), outline=grey(70), width=3)
for x, y, r in ((46, 14, 7), (30, 9, 3), (27, 49, 6), (54, 25, 3)):
    d.ellipse([x - r, y - r, x + r, y + r], fill=grey(255), outline=grey(90), width=2)
for end in ((58, 8), (58, 28), (40, 55), (20, 60)):
    d.line([(0, 30), end], fill=grey(110), width=1)
save(img, 'wing/butterfly')

img, d = new()
for i, (x, y) in enumerate([(63, 1), (60, 17), (54, 33), (43, 47), (30, 58), (16, 62)]):
    d.polygon([(0, 26), (x * .5 - 2, y * .5 + 4), (x, y), (x * .6 + 6, y * .6 + 12)], fill=grey(250 - i % 2 * 70, 205), outline=grey(255, 255))
save(img, 'wing/crystal')

# capes: greyscale, tinted by the chosen colour
def cape(name, deco):
    img, d = new(40, 64)
    for x in range(40):
        fold = 205 + int(30 * math.sin(x / 40 * math.pi * 5))
        for y in range(64):
            v = max(0, min(255, fold - y // 3 + random.randint(-6, 6)))
            img.putpixel((x, y), grey(v))
    deco(img, d)
    save(img, f'cape/{name}')

def stars(img, d):
    for _ in range(45):
        x, y = random.randrange(2, 38), random.randrange(2, 62)
        d.point((x, y), fill=(255, 255, 255, 255))
    for x, y in ((9, 12), (29, 27), (13, 45), (31, 54)):
        d.line([(x - 2, y), (x + 2, y)], fill=grey(255))
        d.line([(x, y - 2), (x, y + 2)], fill=grey(255))

def royal(img, d):
    d.rectangle([0, 0, 39, 63], outline=(255, 215, 90, 255), width=3)
    d.rectangle([0, 0, 39, 8], fill=(245, 245, 245, 255))
    for x in range(4, 40, 8):
        d.rectangle([x, 3, x + 1, 6], fill=(40, 40, 40, 255))
    d.polygon([(12, 36), (12, 24), (16, 29), (20, 21), (24, 29), (28, 24), (28, 36)], fill=(255, 215, 90, 255))

def shadow(img, d):
    for x in range(40):
        cut = random.randint(3, 14)
        for y in range(64 - cut, 64):
            img.putpixel((x, y), (0, 0, 0, 0))
        for y in range(64):
            r, g, b, a = img.getpixel((x, y))
            img.putpixel((x, y), (r * 3 // 5, g * 3 // 5, b * 3 // 5, a))

def crystal(img, d):
    for _ in range(26):
        x, y = random.randrange(40), random.randrange(64)
        d.polygon([(x, y - 6), (x + 4, y), (x, y + 6), (x - 4, y)], fill=grey(random.randint(190, 255), 215), outline=grey(255))

for n, f in (('stars', stars), ('royal', royal), ('shadow', shadow), ('crystal', crystal)):
    cape(n, f)

# cape patterns: white on transparent, tinted by the second colour
img, d = new(40, 64)
for y in range(8, 64, 12):
    d.rectangle([0, y, 39, y + 2], fill=grey(255))
save(img, 'pattern/stripes')
img, d = new(40, 64)
for y in range(6, 60, 14):
    for x in range(4, 36, 11):
        for _ in range(4):
            d.line([(x + random.randrange(6), y + random.randrange(8)) for _ in range(2)], fill=grey(255))
save(img, 'pattern/runes')
img, d = new(40, 64)
for y in range(8, 70, 16):
    for x in range(0, 48, 13):
        d.polygon([(x, y - 6), (x + 5, y), (x, y + 6), (x - 5, y)], outline=grey(255))
save(img, 'pattern/diamonds')

def glow(size=32, power=1.6):
    img = Image.new('RGBA', (size, size))
    c = (size - 1) / 2
    for x in range(size):
        for y in range(size):
            r = math.hypot(x - c, y - c) / c
            img.putpixel((x, y), (255, 255, 255, int(255 * max(0, 1 - r) ** power)))
    return img

def halo_of(img):
    out = glow(32, 2)
    out.putalpha(out.getchannel('A').point(lambda a: a // 3))
    out.alpha_composite(img)
    return out

save(glow(), 'fx/glow')
save(Image.new('RGBA', (4, 4), (255, 255, 255, 255)), 'fx/white')
img, d = new()
for r, w in ((30, 2), (24, 1), (11, 1)):
    d.ellipse([32 - r, 32 - r, 31 + r, 31 + r], outline=grey(255), width=w)
for i in range(12):
    a = i * math.pi / 6
    x, y = 32 + 27 * math.cos(a), 32 + 27 * math.sin(a)
    d.polygon([(x, y - 3), (x + 2, y), (x, y + 3), (x - 2, y)], fill=grey(255))
for i in range(2):
    d.polygon([(32 + 24 * math.cos(a), 32 + 24 * math.sin(a)) for a in (i * math.pi + math.pi / 2 + k * 2 * math.pi / 3 for k in range(3))], outline=grey(255, 170))
save(img, 'fx/rune')
img, d = new(16, 64)
d.polygon([(8, 0), (13, 10), (10, 44), (6, 44), (3, 10)], fill=grey(235), outline=grey(255))
d.rectangle([2, 44, 13, 47], fill=grey(170))
d.rectangle([6, 48, 9, 60], fill=grey(130))
d.rectangle([5, 60, 10, 63], fill=grey(200))
save(img, 'fx/blade')

img, d = new(32, 32)
d.polygon([(16, 1), (22, 13), (26, 22), (21, 30), (11, 30), (6, 22), (10, 12), (13, 16)], fill=grey(215))
d.polygon([(16, 14), (20, 23), (16, 28), (12, 23)], fill=grey(255))
save(halo_of(img), 'aura/fire')
img, d = new(32, 32)
d.polygon([(16, 2), (22, 16), (16, 30), (10, 16)], fill=grey(225), outline=grey(255))
d.line([(16, 2), (16, 30)], fill=grey(255))
save(halo_of(img), 'aura/ice')
img, d = new(32, 32)
d.line([(20, 1), (11, 13), (19, 16), (9, 31)], fill=grey(255), width=3)
d.line([(19, 16), (27, 22)], fill=grey(230), width=1)
save(halo_of(img), 'aura/electric')
img = glow(32, 0.7)
px = img.load()
for x in range(32):
    for y in range(32):
        r = math.hypot(x - 15.5, y - 15.5)
        px[x, y] = (20, 0, 30, px[x, y][3]) if r < 8 else px[x, y]
save(img, 'aura/void')
img, d = new(32, 32)
d.polygon([(16, 1), (19, 13), (31, 16), (19, 19), (16, 31), (13, 19), (1, 16), (13, 13)], fill=grey(255))
save(halo_of(img), 'aura/starlight')

icon, d = new(128, 128)
d.rounded_rectangle([0, 0, 127, 127], 24, fill=(24, 18, 48, 255))
wing = Image.open(f'{BASE}/textures/wing/angel.png').resize((60, 80))
icon.alpha_composite(wing, (64, 24))
icon.alpha_composite(wing.transpose(Image.FLIP_LEFT_RIGHT), (4, 24))
icon.save(f'{BASE}/icon.png')

# key: (German, English)
T = {
    'cat.wings': ('Flügel', 'Wings'), 'cat.capes': ('Capes', 'Capes'), 'cat.auras': ('Auren', 'Auras'),
    'cat.cosmetics': ('Cosmetics', 'Cosmetics'), 'cat.titles': ('Titel', 'Titles'), 'cat.sky': ('Himmel', 'Sky'),
    'cat.effects': ('Effekte', 'Effects'), 'cat.animations': ('Animationen', 'Animations'), 'cat.hud': ('HUD', 'HUD'),
    'cat.performance': ('Performance', 'Performance'),
    'on': ('An', 'On'), 'off': ('Aus', 'Off'), 'preview': ('Vorschau (ziehen)', 'Preview (drag)'),
    'preview_world': ('Nur in einer Welt', 'Only in a world'), 'reset_all': ('Alles zurücksetzen', 'Reset all'),
    'reset_confirm': ('Wirklich alle Einstellungen zurücksetzen?', 'Really reset every setting?'),
    'hud_editor': ('HUD-Editor öffnen', 'Open HUD editor'), 'reset_hud': ('HUD zurücksetzen', 'Reset HUD'),
    'hud_help': ('Ziehen: bewegen · Mausrad: Größe · Rechtsklick: an/aus · R: zurücksetzen',
                 'Drag: move · Wheel: scale · Right click: toggle · R: reset'),
}
O = {
    'wings': ('Flügel', 'Wings'), 'wingStyle': ('Design', 'Design'), 'wingColor': ('Farbe innen', 'Inner colour'),
    'wingColor2': ('Farbe Spitzen', 'Tip colour'), 'wingSize': ('Größe', 'Size'), 'wingSpeed': ('Schlagtempo', 'Flap speed'),
    'wingGlow': ('Leuchten', 'Glow'), 'cape': ('Cape', 'Cape'), 'capeStyle': ('Design', 'Design'), 'capeColor': ('Farbe', 'Colour'),
    'capePattern': ('Muster', 'Pattern'), 'capePatternColor': ('Musterfarbe', 'Pattern colour'), 'capeLength': ('Länge', 'Length'),
    'capeWidth': ('Breite', 'Width'), 'capeMotion': ('Bewegung', 'Motion'), 'capeGlow': ('Leuchten', 'Glow'),
    'aura': ('Aura', 'Aura'), 'auraStyle': ('Design', 'Design'), 'auraColor': ('Farbe', 'Colour'), 'auraIntensity': ('Intensität', 'Intensity'),
    'auraSize': ('Größe', 'Size'), 'auraSpeed': ('Tempo', 'Speed'), 'halo': ('Heiligenschein', 'Halo'), 'haloStyle': ('Halo-Design', 'Halo design'),
    'haloColor': ('Halo-Farbe', 'Halo colour'), 'crown': ('Krone', 'Crown'), 'crownStyle': ('Kronen-Design', 'Crown design'),
    'crownColor': ('Kronenfarbe', 'Crown colour'), 'horns': ('Hörner', 'Horns'), 'hornStyle': ('Horn-Design', 'Horn design'),
    'hornColor': ('Hornfarbe', 'Horn colour'), 'backDeco': ('Rückendeko', 'Back decoration'), 'backStyle': ('Deko-Design', 'Decoration design'),
    'backColor': ('Deko-Farbe', 'Decoration colour'), 'cosmeticGlow': ('Leuchten', 'Glow'), 'title': ('Titel', 'Title'),
    'titlePreset': ('Vorlage', 'Preset'), 'customTitle': ('Eigener Titel', 'Custom title'), 'titleColor': ('Verlauf Start', 'Gradient start'),
    'titleColor2': ('Verlauf Ende', 'Gradient end'), 'titleGlow': ('Schimmern', 'Shimmer'), 'titleIcon': ('Symbole', 'Icons'),
    'showOwnTitle': ('Eigenen Titel zeigen', 'Show own title'), 'titleDistance': ('Sichtweite', 'View distance'),
    'sunsets': ('Sonnenauf-/untergänge', 'Sunrise and sunset'), 'colors': ('Himmelsfarben', 'Sky colours'), 'strength': ('Stärke', 'Strength'),
    'profile': ('Farbprofil', 'Colour profile'), 'dayColor': ('Eigen: Tag', 'Custom: day'), 'nightColor': ('Eigen: Nacht', 'Custom: night'),
    'duskColor': ('Eigen: Dämmerung', 'Custom: dusk'), 'starfield': ('Sternfeld', 'Starfield'), 'shootingStars': ('Sternschnuppen', 'Shooting stars'),
    'aurora': ('Polarlichter', 'Aurora'), 'auroraColor': ('Polarlichtfarbe', 'Aurora colour'), 'potionRing': ('Trankring', 'Potion ring'),
    'speedTrail': ('Tempo-Partikel', 'Speed particles'), 'fireResistance': ('Feuerresistenz-Effekt', 'Fire resistance effect'),
    'nightVision': ('Nachtsicht-Akzent', 'Night vision accent'), 'smooth': ('Weiche Übergänge', 'Smooth transitions'),
    'movementReaction': ('Richtungsreaktion', 'React to direction'), 'cameraBob': ('Sanftes Kamerawippen', 'Soft camera bobbing'),
    'cameraBobStrength': ('Wipp-Stärke', 'Bobbing strength'), 'itemSway': ('Item-Bewegung', 'Item sway'),
    'reducedMotion': ('Reduzierte Bewegung', 'Reduced motion'), 'enabled': ('HUD', 'HUD'), 'background': ('Hintergrund', 'Background'),
    'rounded': ('Abgerundet', 'Rounded'), 'opacity': ('Deckkraft', 'Opacity'), 'backgroundColor': ('Hintergrundfarbe', 'Background colour'),
    'textColor': ('Textfarbe', 'Text colour'), 'accentColor': ('Akzentfarbe', 'Accent colour'), 'particles': ('Partikelmenge', 'Particle amount'),
    'renderDistance': ('Effekt-Renderdistanz', 'Effect render distance'), 'quality': ('Effektqualität', 'Effect quality'),
    'stars': ('Anzahl Sterne', 'Star count'), 'preset': ('Preset', 'Preset'), 'coords': ('Koordinaten', 'Coordinates'), 'fps': ('FPS', 'FPS'),
    'ping': ('Ping', 'Ping'), 'playtime': ('Spielzeit', 'Play time'), 'armor': ('Rüstung', 'Armor'), 'effects': ('Trankeffekte', 'Potion effects'),
}
V = {
    'ANGEL': ('Engel', 'Angel'), 'DEMON': ('Dämon', 'Demon'), 'DRAGON': ('Drache', 'Dragon'), 'BUTTERFLY': ('Schmetterling', 'Butterfly'),
    'CRYSTAL': ('Kristall', 'Crystal'), 'STARS': ('Sternenmantel', 'Star cloak'), 'ROYAL': ('Königlich', 'Royal'),
    'SHADOW': ('Schatten', 'Shadow'), 'NONE': ('Keines', 'None'), 'STRIPES': ('Streifen', 'Stripes'), 'RUNES': ('Runen', 'Runes'),
    'DIAMONDS': ('Rauten', 'Diamonds'), 'FIRE': ('Feuer', 'Fire'), 'ICE': ('Eis', 'Ice'), 'ELECTRIC': ('Elektrizität', 'Electricity'),
    'VOID': ('Void', 'Void'), 'STARLIGHT': ('Sternenlicht', 'Starlight'), 'RING': ('Ring', 'Ring'), 'DOUBLE': ('Doppelring', 'Double ring'),
    'SUNBURST': ('Strahlenkranz', 'Sunburst'), 'TIARA': ('Diadem', 'Tiara'), 'SHARDS': ('Schwebende Splitter', 'Floating shards'),
    'RAM': ('Widder', 'Ram'), 'UNICORN': ('Einhorn', 'Unicorn'), 'ORBS': ('Lichtkugeln', 'Orbs'), 'BLADES': ('Klingen', 'Blades'),
    'CELESTIAL': ('Celestial', 'Celestial'), 'MYSTIC': ('Mystic', 'Mystic'), 'CUSTOM': ('Eigene', 'Custom'), 'AETHER': ('Aether', 'Aether'),
    'SUNSET': ('Abendrot', 'Sunset'), 'ARCTIC': ('Arktis', 'Arctic'), 'NEBULA': ('Nebel', 'Nebula'), 'LOW': ('Niedrig', 'Low'),
    'BALANCED': ('Ausgewogen', 'Balanced'), 'HIGH': ('Hoch', 'High'), 'ULTRA': ('Ultra', 'Ultra'),
}
os.makedirs(f'{BASE}/lang', exist_ok=True)
for lang, i in (('de_de', 0), ('en_us', 1)):
    out = {'key.aethervisuals.menu': ('AetherVisuals-Menü öffnen', 'Open AetherVisuals menu')[i],
           'key.category.aethervisuals.main': 'AetherVisuals'}
    for prefix, table in (('', T), ('opt.', O), ('val.', V)):
        for k, v in table.items():
            out[f'aethervisuals.{prefix}{k}'] = v[i]
    with open(f'{BASE}/lang/{lang}.json', 'w') as f:
        json.dump(out, f, ensure_ascii=False, indent=2)

# self-check: every enum value and option field has a label
src = open('src/main/java/dev/kryzven/aethervisuals/Look.java').read() + open('src/client/java/dev/kryzven/aethervisuals/client/Config.java').read()
import re
for body in re.findall(r'enum (?!HudId)\w+ \{([^}]*)\}', src):
    for name in re.findall(r'[A-Z_]+', body):
        assert name in V, name
menu = open('src/client/java/dev/kryzven/aethervisuals/client/gui/ConfigScreen.java').read()
for name in re.findall(r'"(?:look|sky|effects|anim|hud|perf)\.(\w+)"', menu):
    assert name in O, name
print('assets ok')
