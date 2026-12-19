# YouTube downloader adapter

This is a server-side adapter, not Android code. Install its dependency with:

    python -m pip install -r server/downloader/requirements.txt

The server must call download_authorized_video only after its trusted
authorization layer confirms that the account is allowed to download/process
the source. The callback must use server-side account and permission data,
never a client-provided authorization flag.

The adapter makes one normal yt-dlp attempt. It does not configure browser
cookies, proxies, credential files, external downloaders, or restriction
bypass options. If yt-dlp fails, the function returns ok=False; the queue
worker should mark the task failed and continue with the next task.

This adapter is not connected to the Android app yet. The backend still needs
to provide authentication, task ownership checks, queue scheduling, storage,
and a result-download endpoint.
