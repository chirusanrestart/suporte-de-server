"""Single-attempt yt-dlp adapter for media the caller is authorized to download.

The server must provide a real authorization_check that verifies rights
before this function is called. No browser cookies, proxies, credential files,
or restriction-bypass options are configured. Failures are not retried.
"""
from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import Callable

try:
    import yt_dlp
except ImportError as exc:
    raise RuntimeError(
        "yt-dlp is not installed. Install server/downloader/requirements.txt."
    ) from exc


@dataclass(frozen=True)
class DownloadResult:
    ok: bool
    file_path: str | None
    title: str | None
    error: str | None


AuthorizationCheck = Callable[[str], bool]


def download_authorized_video(
    url: str,
    output_dir: str | Path,
    authorization_check: AuthorizationCheck,
) -> DownloadResult:
    """Attempt one download; fail closed when authorization or extraction fails.

    authorization_check must validate permission using trusted application
    data. Do not replace it with a client-supplied boolean or URL-only check.
    """
    if not isinstance(url, str) or not url.strip():
        return DownloadResult(False, None, None, "URL vazia ou inválida.")

    if not callable(authorization_check):
        return DownloadResult(
            False, None, None, "Verificador de autorização obrigatório."
        )

    try:
        authorized = authorization_check(url)
    except Exception as exc:
        return DownloadResult(
            False, None, None, f"Falha ao verificar autorização: {exc}"
        )

    if authorized is not True:
        return DownloadResult(
            False, None, None, "Download não autorizado para esta fonte."
        )

    destination = Path(output_dir).resolve()
    destination.mkdir(parents=True, exist_ok=True)
    output_template = str(destination / "%(id)s.%(ext)s")
    progress_state: dict[str, str | None] = {"title": None}

    def capture_progress(data: dict) -> None:
        info = data.get("info_dict") or {}
        if info.get("title"):
            progress_state["title"] = str(info["title"])

    options = {
        "outtmpl": output_template,
        "noplaylist": True,
        "quiet": True,
        "no_warnings": True,
        "retries": 0,
        "fragment_retries": 0,
        "extractor_retries": 0,
        "file_access_retries": 0,
        "progress_hooks": [capture_progress],
    }

    try:
        # One normal yt-dlp extraction/download attempt.
        # No cookies, proxy, external downloader, or bypass configuration.
        with yt_dlp.YoutubeDL(options) as downloader:
            info = downloader.extract_info(url.strip(), download=True)
            if not info:
                return DownloadResult(False, None, None, "A fonte não retornou mídia.")

            prepared = downloader.prepare_filename(info)
            file_path = Path(prepared)
            if not file_path.is_file():
                requested_id = str(info.get("id") or "")
                matches = list(destination.glob(f"{requested_id}.*")) if requested_id else []
                file_path = matches[0] if matches else file_path

            if not file_path.is_file():
                return DownloadResult(
                    False, None, str(info.get("title") or "") or None,
                    "O processamento terminou, mas o arquivo não foi localizado.",
                )

            return DownloadResult(
                True,
                str(file_path),
                str(info.get("title") or "") or progress_state["title"],
                None,
            )
    except Exception as exc:
        # Do not retry or switch to a restriction-bypass method.
        return DownloadResult(False, None, progress_state["title"], str(exc))
