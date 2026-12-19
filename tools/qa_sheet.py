"""Combine up to eight ordered QA captures into one PNG. Requires Pillow."""
import argparse
from pathlib import Path

from PIL import Image


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("captures", type=Path, nargs="+")
    args = parser.parse_args()
    count = len(args.captures)
    if count > 8:
        parser.error("Choose up to eight representative screens per sheet.")
    cols = count if count <= 4 else (count + 1) // 2
    rows = (count + cols - 1) // cols
    width, height, gap = 360, 800, 8
    sheet = Image.new("RGB", (cols * (width + gap) + gap, rows * (height + gap) + gap), "#dce1e8")
    for index, path in enumerate(args.captures):
        with Image.open(path) as src:
            src.thumbnail((width, height), Image.Resampling.LANCZOS)
            row, col = divmod(index, cols)
            x = gap + col * (width + gap) + (width - src.width) // 2
            y = gap + row * (height + gap) + (height - src.height) // 2
            sheet.paste(src, (x, y))
        print(index + 1, path.name)
    try:
        with args.output.open("xb") as out:
            sheet.save(out, format="PNG")
    except FileExistsError:
        parser.error("Choose a new output path to preserve existing captures.")
    print(f"{count} captures -> {args.output}")


if __name__ == "__main__":
    main()
