#!/usr/bin/env python3
"""Dessine les tenues des dresseurs (textures 64x128 du modèle `cobblemon:trainer.geo`).

Une tenue = une palette et quelques accessoires, dessinés pixel par pixel. Relancer après un changement :
    python3 tools/skins/make_skins.py
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/cobblemonduo/textures/npcs/trainer"

LIGHT, TAN, DARK = "#f2c9a5", "#c98f64", "#8a5a3c"

# hair : court, long, pointes ; hat : casquette, capuche, bandeau, chapeau ; extra : écharpe, cape, lunettes, masque, gants
SKINS = {
    "default": dict(skin=LIGHT, hair="#5a3a22", style="court", eyes="#3b6fb5", top="#c23b3b", trim="#f4f1e6", legs="#33415c", shoes="#2a2a30", hat="casquette"),
    "pluie": dict(skin=LIGHT, hair="#2f6fc4", style="long", eyes="#1f4f94", top="#f2c230", trim="#fff0a8", legs="#2b4a80", shoes="#f2c230", hat="capuche"),
    "soleil": dict(skin=TAN, hair="#e8602c", style="pointes", eyes="#a8401c", top="#d8402c", trim="#ffc843", legs="#5a2a22", shoes="#ffc843", hat="lunettes_front", extra=("gants",)),
    "sable": dict(skin=DARK, hair="#2a211c", style="court", eyes="#6b4a1e", top="#d9bd86", trim="#8c6a3c", legs="#a88a58", shoes="#5c4428", hat="bandeau", extra=("écharpe",)),
    "distorsion": dict(skin=LIGHT, hair="#e6dcf5", style="long", eyes="#8a3fc0", top="#5b3591", trim="#f08fd0", legs="#2c1f4a", shoes="#1d1530", hat="chapeau"),
    "vent": dict(skin=LIGHT, hair="#7fd6c2", style="pointes", eyes="#2c8f86", top="#e9f7f3", trim="#3fb8a6", legs="#4b6c78", shoes="#3fb8a6", hat="", extra=("écharpe",)),
    "seisme": dict(skin=TAN, hair="#6b3e22", style="court", eyes="#4a6b2a", top="#8a5a34", trim="#e0a040", legs="#4c5a34", shoes="#33281e", hat="casque", extra=("gants",)),
    "bouclier": dict(skin=LIGHT, hair="#23232b", style="court", eyes="#b03048", top="#2b2f3e", trim="#7f8aa8", legs="#1c1f2a", shoes="#12141c", hat="capuche", extra=("masque",)),
    "patron": dict(skin=TAN, hair="#b9bcc6", style="court", eyes="#8c1f28", top="#1f1f27", trim="#d4af37", legs="#1f1f27", shoes="#0e0e12", hat="", extra=("cravate", "lunettes")),
}


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


def shade(color, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in color)


class Skin:
    def __init__(self, spec):
        self.s = spec
        self.image = Image.new("RGBA", (64, 128))
        self.skin, self.hair, self.top, self.trim, self.legs, self.shoes = (
            rgb(spec[key]) for key in ("skin", "hair", "top", "trim", "legs", "shoes"))

    def rect(self, x, y, w, h, color):
        self.image.paste(color + (255,), (x, y, x + w, y + h))

    def box(self, u, v, w, h, d, color, rows=None):
        """Remplit un pavé déplié : dessus clair, côtés plus sombres, bas ombré. `rows` limite la hauteur peinte."""
        first, last = rows or (0, h)
        if first == 0:
            self.rect(u + d, v, w, d, shade(color, 1.08))
        if last == h:
            self.rect(u + d + w, v, w, d, shade(color, 0.7))
        for x, width, light in ((0, d, 0.86), (d, w, 1), (d + w, d, 0.86), (2 * d + w, w, 0.92)):
            for row in range(first, last):
                self.rect(u + x, v + d + row, width, 1, shade(color, light * (0.9 if row >= last - 1 else 1)))

    def head(self):
        s = self.s
        self.box(0, 0, 8, 8, 8, self.skin)
        for y in (0, 2, 4):  # paupières et bouche du modèle
            self.rect(0, y, 6, 2, self.skin)
        eyes = rgb(s["eyes"])
        for white, iris in ((9, 10), (14, 13)):
            self.rect(white, 12, 1, 1, (250, 250, 250))
            self.rect(iris, 12, 1, 1, eyes)
        for x in (9, 13):
            self.rect(x, 11, 2, 1, shade(self.hair, 0.8))
        self.rect(11, 14, 2, 1, shade(self.skin, 0.72))
        # Cheveux : dessus, derrière, côtés, frange
        length = {"court": 4, "pointes": 5, "long": 8}[s["style"]]
        self.rect(8, 0, 8, 8, shade(self.hair, 1.08))
        self.rect(24, 8, 8, max(6, length), shade(self.hair, 0.92))
        for x in (0, 16):
            self.rect(x, 8, 8, length, shade(self.hair, 0.86))
        self.rect(8, 8, 8, 2, self.hair)
        for x in (8, 11, 15):
            self.rect(x, 10, 1, 1, self.hair)
        if s["style"] == "long":
            self.rect(8, 10, 1, 6, self.hair)
            self.rect(15, 10, 1, 6, self.hair)
        if s["style"] == "pointes":  # mèches en relief
            for x in range(32, 64, 2):
                self.rect(x, 8, 1, 3, shade(self.hair, 1.15))
            self.rect(40, 0, 8, 8, self.hair)

    def hat(self):
        hat = self.s["hat"]
        if hat in ("casquette", "casque"):
            self.box(32, 0, 8, 8, 8, self.top if hat == "casquette" else self.trim, (0, 3))
            self.rect(40, 10, 8, 1, shade(self.trim, 0.75) if hat == "casque" else self.trim)
            self.rect(43, 8, 2, 2, (255, 250, 210) if hat == "casque" else self.trim)
        elif hat == "capuche":
            self.box(32, 0, 8, 8, 8, self.top)
            self.image.paste((0, 0, 0, 0), (41, 10, 47, 16))
            self.rect(41, 9, 6, 1, self.trim)
        elif hat == "chapeau":
            self.box(32, 0, 8, 8, 8, self.top, (0, 3))
            self.rect(32, 9, 32, 1, self.trim)
            self.rect(32, 10, 32, 1, shade(self.top, 0.8))
        elif hat == "bandeau":
            self.box(32, 0, 8, 8, 8, self.top, (0, 2))
            self.rect(32, 10, 32, 1, self.trim)
        elif hat == "lunettes_front":
            self.rect(32, 10, 32, 1, (60, 40, 36))
            for x in (41, 45):
                self.rect(x, 9, 2, 2, self.trim)

    def body(self):
        s, extra = self.s, self.s.get("extra", ())
        self.box(16, 16, 8, 12, 4, self.top)
        self.rect(16, 30, 24, 1, shade(self.legs, 0.7))
        self.rect(23, 30, 2, 1, self.trim)
        self.rect(23, 20, 2, 10, self.trim)
        self.rect(22, 20, 4, 1, self.skin)
        for u, v in ((40, 16), (32, 48)):  # bras
            self.box(u, v, 4, 12, 4, self.top)
            for row, color in ((7, self.trim), (8, self.skin), (9, self.skin), (10, self.skin), (11, self.skin)):
                glove = "gants" in extra and row > 8
                self.rect(u, v + 4 + row, 16, 1, shade(self.shoes if glove else color, 0.95 if row == 11 else 1))
            self.rect(u + 8, v, 4, 4, self.shoes if "gants" in extra else self.skin)
        for u, v in ((0, 16), (16, 48)):  # jambes
            self.box(u, v, 4, 12, 4, self.legs)
            self.rect(u, v + 13, 16, 3, self.shoes)
            self.rect(u, v + 13, 16, 1, shade(self.shoes, 1.25))
            self.rect(u + 8, v, 4, 4, shade(self.shoes, 0.7))
        if "écharpe" in extra:
            self.box(16, 32, 8, 12, 4, self.trim, (0, 3))
            self.rect(25, 39, 2, 5, shade(self.trim, 0.85))
        if "masque" in extra:
            self.rect(0, 13, 24, 3, self.trim)
            self.rect(8, 13, 8, 1, shade(self.trim, 1.2))
        if "cravate" in extra:
            self.rect(21, 20, 6, 3, (240, 240, 240))
            self.rect(23, 20, 2, 8, rgb(s["eyes"]))
            self.rect(27, 24, 1, 1, self.trim)
        if "lunettes" in extra:
            self.rect(8, 12, 8, 1, (15, 15, 20))
            self.rect(9, 12, 2, 2, (15, 15, 20))
            self.rect(13, 12, 2, 2, (15, 15, 20))
            self.rect(9, 12, 1, 1, (110, 120, 150))
            self.rect(13, 12, 1, 1, (110, 120, 150))

    def draw(self):
        self.head()
        self.hat()
        self.body()
        return self.image


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, spec in SKINS.items():
        Skin(spec).draw().save(OUT / f"{name}.png")
        print(name)


if __name__ == "__main__":
    main()
