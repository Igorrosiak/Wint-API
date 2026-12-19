# ADR-0008: Store media in S3-compatible object storage

- Status: accepted
- Date: 2026-12-18

## Context

Users upload profile photos. Keeping binaries in PostgreSQL bloats backups and puts image traffic on the database. Local disk does not work with several instances.

## Decision

- Photos go to S3-compatible object storage behind a small `ObjectStorage` port (`put`, `get`, `delete`). AWS S3 or Cloudflare R2 in production; **S3Mock** in Docker Compose and in tests. MinIO stopped publishing container images in 2025.
- Uploads are identified by their bytes, never by the client's file name or content type. The image size is checked before decoding. The image is cropped square, scaled to 400 px and re-encoded, which drops EXIF metadata (including GPS position) and any payload hidden in a file that only looks like an image.
- Each upload gets a new, random key, and the user row stores only the key. The previous object is deleted after the transaction commits, so a failed request never leaves a profile pointing at a missing photo.
- `GET /api/v1/media/avatars/**` serves objects with `Cache-Control: public, max-age=31536000, immutable`. Keys never change content, so a CDN can be added in front without invalidation.

## Consequences

- The database stays small and the API keeps no files.
- An upload that fails after the object is written, or a failed delete of a replaced photo, leaves an orphaned object. `AvatarJanitor` sweeps them daily: objects older than 24 hours that no profile references are deleted (metric `wint.avatars.orphans.deleted`).
- **Scaling path:** serve media from the bucket through a CDN, or hand out presigned URLs, so image bytes no longer pass through the API.
