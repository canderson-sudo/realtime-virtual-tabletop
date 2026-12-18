from io import BytesIO

from fastapi.testclient import TestClient
from PIL import Image

from worker.main import app

client = TestClient(app)


def make_picture(fmt: str, size=(300, 200), mode="RGB", color="red", exif=None) -> bytes:
    """Draws a plain test picture in memory and returns the file bytes."""
    out = BytesIO()
    extra = {"exif": exif} if exif else {}
    Image.new(mode, size, color).save(out, fmt, **extra)
    return out.getvalue()


def upload(data: bytes, max_side: int = 4096):
    return client.post(f"/images?max_side={max_side}", files={"file": ("map.bin", data)})


def test_png_becomes_webp():
    answer = upload(make_picture("PNG"))
    assert answer.status_code == 200
    assert answer.headers["content-type"] == "image/webp"
    assert (answer.headers["x-width"], answer.headers["x-height"]) == ("300", "200")
    assert Image.open(BytesIO(answer.content)).format == "WEBP"


def test_big_picture_is_shrunk_keeping_shape():
    answer = upload(make_picture("JPEG", size=(2000, 1000)), max_side=512)
    assert (answer.headers["x-width"], answer.headers["x-height"]) == ("512", "256")


def test_gps_and_camera_data_is_removed():
    exif = Image.Exif()
    exif[0x010F] = "SpyCam"  # "Make" tag: the camera maker
    answer = upload(make_picture("JPEG", exif=exif.tobytes()))
    cleaned = Image.open(BytesIO(answer.content))
    assert len(cleaned.getexif()) == 0


def test_transparency_is_kept():
    answer = upload(make_picture("PNG", mode="RGBA", color=(255, 0, 0, 128)))  # half see-through
    assert Image.open(BytesIO(answer.content)).mode == "RGBA"


def test_not_a_picture_is_refused():
    answer = upload(b"<?php system($_GET['x']); ?>")
    assert answer.status_code == 400


def test_decompression_bomb_is_refused():
    # A tiny file that claims to be 10000 x 10000 pixels
    answer = upload(make_picture("PNG", size=(10000, 10000), mode="1"))
    assert answer.status_code == 400
    assert "too large" in answer.json()["detail"]
