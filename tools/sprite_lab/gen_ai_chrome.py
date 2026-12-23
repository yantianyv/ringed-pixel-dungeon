"""Generate the AI settings Chrome atlas: 6x6 beveled pixels matching chrome.png's button layout."""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "core/src/main/assets/interfaces/ai_chrome.png"

# 6x6 button outline copied from the RED_BUTTON / GREY_BUTTON cells in chrome.png.
# Row/column order of the color roles: highlight, light, face, upper-mid, slight-dark, dark.
MATRIX = [
    [None, "hi", "hi", "hi", "hi", None],
    ["hi", "light", "face", "face", "mid", "dark"],
    ["hi", "face", "face", "face", "face", "dark"],
    ["hi", "face", "face", "face", "face", "dark"],
    ["light", "slight", "face", "face", "mid", "dark"],
    [None, "dark", "dark", "dark", "dark", None],
]

PALETTES = [
    {
        "hi": (241, 198, 106),
        "light": (210, 153, 66),
        "mid": (199, 140, 52),
        "slight": (168, 112, 34),
        "face": (187, 128, 42),
        "dark": (124, 80, 28),
    },
    {
        "hi": (142, 196, 218),
        "light": (92, 145, 168),
        "mid": (76, 128, 152),
        "slight": (53, 103, 126),
        "face": (66, 119, 143),
        "dark": (39, 73, 92),
    },
]


def main():
    atlas = Image.new("RGBA", (6 * len(PALETTES), 6), (0, 0, 0, 0))
    for index, palette in enumerate(PALETTES):
        for y, row in enumerate(MATRIX):
            for x, role in enumerate(row):
                if role is not None:
                    atlas.putpixel((index * 6 + x, y), palette[role] + (255,))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(OUT)
    print(f"wrote {OUT} ({atlas.width}x{atlas.height})")


if __name__ == "__main__":
    main()
