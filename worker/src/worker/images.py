"""Cleaning uploaded pictures.

Every upload is opened, checked, shrunk if needed and saved again as WebP.
Re-saving means only real pixels survive: hidden data (GPS location, camera
details, anything booby-trapped) is left behind.
"""
from dataclasses import dataclass
from io import BytesIO

from PIL import Image, ImageOps

ALLOWED_FORMATS = ["PNG", "JPEG", "WEBP", "GIF"]
MAX_PIXELS = 64_000_000  # 8000 x 8000; bigger "images" are usually attacks ("decompression bombs")
Image.MAX_IMAGE_PIXELS = MAX_PIXELS  # Pillow's own safety limit, set to match ours


class BadImage(ValueError):
    """The upload isn't a picture we accept. The message says why."""


@dataclass
class CleanImage:
    data: bytes   # the WebP file
    width: int
    height: int


def clean_image(upload: bytes, max_side: int) -> CleanImage:
    try:
        # formats=... means Pillow won't even try other (riskier) decoders
        picture = Image.open(BytesIO(upload), formats=ALLOWED_FORMATS)
    except Exception as e:
        raise BadImage("not a PNG, JPEG, WebP or GIF picture") from e

    # Image.open only reads the header, so we can check the size before decoding everything
    width, height = picture.size
    if width * height > MAX_PIXELS:
        raise BadImage(f"picture is too large ({width}x{height}); max is about 8000x8000")

    try:
        picture.load()  # now decode the actual pixels
    except Exception as e:
        raise BadImage("picture is damaged") from e

    picture = ImageOps.exif_transpose(picture)  # phone photos: turn the right way up
    picture = picture.convert("RGBA" if picture.has_transparency_data else "RGB")
    picture.thumbnail((max_side, max_side), Image.Resampling.LANCZOS)  # shrink, keeping proportions

    out = BytesIO()
    picture.save(out, "WEBP", quality=85, method=4)  # no exif= argument, so no metadata is written
    return CleanImage(out.getvalue(), picture.width, picture.height)
