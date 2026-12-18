"""The worker's web API. Only the Java server talks to it (it's never exposed to the internet)."""
from fastapi import FastAPI, HTTPException, Query, UploadFile
from fastapi.responses import Response

from worker.images import BadImage, clean_image

MAX_UPLOAD_BYTES = 30 * 1024 * 1024  # 30 MB

app = FastAPI(title="Cheeseboard worker")


@app.get("/health")
def health() -> dict:
    return {"status": "UP"}


@app.post("/images")
async def images(file: UploadFile, max_side: int = Query(4096, ge=64, le=8192)) -> Response:
    """Takes any picture, gives back a clean WebP. Size goes in the X-Width / X-Height headers."""
    upload = await file.read(MAX_UPLOAD_BYTES + 1)
    if len(upload) > MAX_UPLOAD_BYTES:
        raise HTTPException(413, "file is larger than 30 MB")
    try:
        clean = clean_image(upload, max_side)
    except BadImage as e:
        raise HTTPException(400, str(e)) from e
    return Response(
        content=clean.data,
        media_type="image/webp",
        headers={"X-Width": str(clean.width), "X-Height": str(clean.height)},
    )
