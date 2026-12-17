import json
import os
import re
import yt_dlp


_VIDEO_MIMES = {
    "mp4": "video/mp4",
    "m4v": "video/mp4",
    "webm": "video/webm",
    "3gp": "video/3gpp",
    "mkv": "video/x-matroska",
    "mov": "video/quicktime",
}

_AUDIO_MIMES = {
    "m4a": "audio/mp4",
    "mp3": "audio/mpeg",
    "aac": "audio/aac",
    "ogg": "audio/ogg",
    "opus": "audio/opus",
    "webm": "audio/webm",
    "wav": "audio/wav",
    "flac": "audio/flac",
}


def _sanitize_title(raw_title: str, ext: str) -> str:
    clean = re.sub(r"[^\w.\-]+", "_", (raw_title or "").strip()).strip("_")[:80]
    if not clean:
        clean = "nx_video"
    if "." not in clean:
        clean = f"{clean}.{ext}"
    return clean


def _is_direct_http_format(fmt: dict) -> bool:
    if fmt.get("has_drm"):
        return False
    url = (fmt.get("url") or "").strip()
    if not (url.startswith("http://") or url.startswith("https://")):
        return False
    protocol = (fmt.get("protocol") or "").lower()
    if "m3u8" in protocol or "dash" in protocol or "f4m" in protocol:
        return False
    ext = (fmt.get("ext") or "").lower()
    if ext in ("m3u8", "mpd"):
        return False
    return True


def _mime_for(fmt: dict, is_audio: bool) -> str:
    ext = (fmt.get("ext") or "").lower()
    if is_audio:
        return _AUDIO_MIMES.get(ext, "audio/mp4")
    return _VIDEO_MIMES.get(ext, "video/mp4")


def _quality_label(fmt: dict, is_audio: bool) -> str:
    ext = (fmt.get("ext") or "m4a" if is_audio else "mp4").upper()
    if is_audio:
        abr = fmt.get("abr")
        if abr:
            return f"অডিও ({ext} {int(abr)}kbps)"
        return f"অডিও ({ext})"
    height = fmt.get("height")
    if height:
        if height >= 2160:
            return "4K (2160p)"
        if height >= 1440:
            return "2K (1440p)"
        if height >= 1080:
            return "1080p HD"
        if height >= 720:
            return "720p HD"
        return f"{int(height)}p"
    note = (fmt.get("format_note") or "").strip()
    return note if note else f"মূল কোয়ালিটি ({ext})"


def extract_media(url: str, js_runtime_path: str = "") -> str:
    clean_url = (url or "").strip()
    if not clean_url:
        return json.dumps({"ok": False, "error": "লিংকটি খালি"}, ensure_ascii=False)

    ydl_opts = {
        "quiet": True,
        "no_warnings": True,
        "skip_download": True,
        "noplaylist": True,
        "extract_flat": False,
        "socket_timeout": 15,
        "nocheckcertificate": False,
    }
    if js_runtime_path and os.path.exists(js_runtime_path):
        ydl_opts["js_runtimes"] = {"quickjs": {"path": js_runtime_path}}

    try:
        with yt_dlp.YoutubeDL(ydl_opts) as ydl:
            info = ydl.extract_info(clean_url, download=False)
    except Exception as exc:
        msg = str(exc)
        lower = msg.lower()
        if "drm" in lower or "protected" in lower:
            user_msg = "এই ভিডিওটি DRM-সুরক্ষিত। DRM সুরক্ষা বাইপাস করা হয় না।"
        elif "login" in lower or "sign in" in lower or "cookies" in lower or "private" in lower:
            user_msg = "ভিডিওটি প্রাইভেট বা লগইন-সুরক্ষিত। পাবলিক ভিডিও লিংক দিন।"
        elif "js" in lower or "ejs" in lower or "n challenge" in lower or "signature" in lower:
            user_msg = (
                "YouTube JS চ্যালেঞ্জ সমাধানের জন্য ডিভাইসে QuickJS (qjs) বাইনারি প্রয়োজন "
                "(yt-dlp-ejs সক্রিয় করতে)।"
            )
        else:
            user_msg = f"স্ট্রীম বিশ্লেষণ করা যায়নি: {msg[:180]}"
        return json.dumps({"ok": False, "error": user_msg}, ensure_ascii=False)

    if not info:
        return json.dumps({"ok": False, "error": "ভিডিওর কোনো তথ্য পাওয়া যায়নি"}, ensure_ascii=False)

    if "entries" in info and info["entries"]:
        entries = [e for e in info["entries"] if e]
        if not entries:
            return json.dumps({"ok": False, "error": "প্লেলিস্টে কোনো পাবলিক ভিডিও নেই"}, ensure_ascii=False)
        info = entries[0]

    raw_title = info.get("title") or info.get("id") or "nx_video"
    formats = [f for f in (info.get("formats") or []) if isinstance(f, dict) and _is_direct_http_format(f)]

    # Progressive video+audio streams (playable & downloadable directly without ffmpeg muxing)
    progressive = [
        f for f in formats
        if (f.get("vcodec") or "none") != "none" and (f.get("acodec") or "none") != "none"
    ]
    progressive.sort(
        key=lambda f: (
            int(f.get("height") or 0),
            1 if (f.get("ext") or "").lower() == "mp4" else 0,
            float(f.get("tbr") or 0.0),
        ),
        reverse=True,
    )

    variants = []
    seen_labels = set()
    for fmt in progressive:
        label = _quality_label(fmt, is_audio=False)
        if label in seen_labels:
            continue
        seen_labels.add(label)
        size_bytes = int(fmt.get("filesize") or fmt.get("filesize_approx") or 0)
        variants.append({
            "id": str(fmt.get("format_id") or f"v_{len(variants)}"),
            "label": label,
            "url": fmt["url"],
            "mimeType": _mime_for(fmt, is_audio=False),
            "ext": (fmt.get("ext") or "mp4").lower(),
            "isAudio": False,
            "sizeBytes": max(0, size_bytes),
        })
        if len(variants) >= 5:
            break

    # Best direct audio-only stream (m4a preferred)
    audio_only = [
        f for f in formats
        if (f.get("vcodec") or "none") == "none" and (f.get("acodec") or "none") != "none"
    ]
    audio_only.sort(
        key=lambda f: (
            1 if (f.get("ext") or "").lower() in ("m4a", "mp3") else 0,
            float(f.get("abr") or f.get("tbr") or 0.0),
        ),
        reverse=True,
    )
    if audio_only:
        best_audio = audio_only[0]
        size_bytes = int(best_audio.get("filesize") or best_audio.get("filesize_approx") or 0)
        variants.append({
            "id": str(best_audio.get("format_id") or "audio_best"),
            "label": _quality_label(best_audio, is_audio=True),
            "url": best_audio["url"],
            "mimeType": _mime_for(best_audio, is_audio=True),
            "ext": (best_audio.get("ext") or "m4a").lower(),
            "isAudio": True,
            "sizeBytes": max(0, size_bytes),
        })

    # Direct single-URL fallback if formats list lacked progressive entries
    direct_url = (info.get("url") or "").strip()
    if not variants and direct_url.startswith(("http://", "https://")) and ".m3u8" not in direct_url.lower():
        ext = (info.get("ext") or "mp4").lower()
        is_audio = ext in _AUDIO_MIMES
        variants.append({
            "id": "default",
            "label": _quality_label(info, is_audio=is_audio),
            "url": direct_url,
            "mimeType": _mime_for(info, is_audio=is_audio),
            "ext": ext,
            "isAudio": is_audio,
            "sizeBytes": int(info.get("filesize") or info.get("filesize_approx") or 0),
        })

    if not variants:
        return json.dumps(
            {
                "ok": False,
                "error": "সরাসরি ডাউনলোডযোগ্য একক MP4/M4A স্ট্রিম পাওয়া যায়নি (শুধু HLS/আলাদা DASH স্ট্রিম রয়েছে)।",
            },
            ensure_ascii=False,
        )

    primary_ext = variants[0]["ext"]
    return json.dumps(
        {
            "ok": True,
            "title": _sanitize_title(raw_title, primary_ext),
            "variants": variants,
        },
        ensure_ascii=False,
    )
