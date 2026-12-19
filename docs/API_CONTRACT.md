# API contract (proposed)

This document defines the minimum multi-user contract before the Android worker is allowed to process real jobs. It is a proposal, not an assertion that these endpoints already exist on the server.

## Identity and isolation
- Every request must be authenticated by the server.
- The server derives the account ID from the validated credential. Never trust an owner/user ID supplied in a request body or query parameter as authorization.
- Every task read, update, cancellation, retry and result download must be scoped to the authenticated account.
- Volunteer devices receive work only after explicit opt-in and must be able to pause or revoke participation.

## Proposed endpoints
- GET /v1/me: current authenticated account.
- GET /v1/tasks?cursor=...: paginated tasks belonging to the authenticated account.
- POST /v1/tasks: enqueue an authorized source for processing.
- GET /v1/tasks/{taskId}: read one task owned by the authenticated account.
- POST /v1/tasks/{taskId}/cancel: request cancellation for an owned task.
- GET /v1/volunteer/next: claim eligible volunteer work, only when the device has opted in.
- POST /v1/volunteer/{leaseId}/heartbeat: renew a short lease while work is active.
- POST /v1/volunteer/{leaseId}/complete: submit completion metadata for a valid lease.

## Queue requirements
- Use server-generated task IDs and idempotency keys for task creation.
- Use cursor pagination; do not download the entire global queue to a client.
- Apply per-account quotas and global concurrency limits on the server.
- Use leases with expiry for volunteer work so crashed/offline clients do not hold tasks forever.
- Return explicit states: queued, scheduled, running, paused, completed, failed, canceled.
- Never expose another account's task metadata, source URL, output URL or contribution history.

## Downloader execution
- The server may invoke the Python adapter in server/downloader only after its trusted authorization layer approves the requested media operation.
- The adapter makes one normal yt-dlp attempt. It does not use browser cookies, proxies, external downloader configuration or restriction-bypass options.
- On extraction or transfer failure, mark that task failed with a sanitized error and continue scheduling other tasks. Do not retry with a different mechanism to evade a platform restriction.
- The client must never be able to submit an authorization decision; that decision belongs to the server.

## Media policy
Only accept media sources and operations the requesting user is authorized to download or process. Do not bypass platform restrictions.
