# DEADSHOT AI — YouTube Autonomous Publishing

## Product decision
ZIP delivery is not the user-facing delivery workflow. A finished documentary or Short remains in app-private project storage and proceeds to an approval-bound YouTube publishing workflow. No ZIP is required for normal production.

## Per-video workflow
1. Finish render and independent media QA (including checksum, actual MP4 tracks, dimensions, duration, frame rate and audio format).
2. Prepare a metadata draft for that exact video: title, description, hashtags, search tags, chapters/timestamps where applicable, key points, category, language, audience declaration and thumbnail.
3. Run metadata validation and show a complete review screen. Chapters are generated only when real timeline/scene timecodes are available; never invent timestamps.
4. User reviews/edits metadata and selects visibility: Private, Unlisted, Public or a scheduled publish time.
5. Bind approval to the exact video SHA-256, metadata SHA-256, visibility and approval time. Any edit, re-render, thumbnail replacement that changes the approved package, or visibility change invalidates approval and requires review again.
6. Obtain Google OAuth authorization through the supported Google identity/YouTube Data API flow. Explain requested scopes; do not collect passwords or embed client secrets in the APK.
7. Upload with resumable upload, initially Private where API semantics allow; attach metadata and thumbnail; verify returned video ID/status. Publish or schedule only after the exact approval is revalidated immediately before the visibility-changing API call.
8. Save upload result, video ID, URL, visibility, timestamps, metadata snapshot and error/retry state to Creator History. Retry resumable failures safely without duplicate uploads.

## Approval and safety
- No autonomous Public/Unlisted/Scheduled publication. Explicit user approval is required for every video.
- Changing title/description/tags/chapters/thumbnail/visibility after approval invalidates the approval.
- Made-for-kids and synthetic/altered-content declarations must be surfaced for user confirmation where applicable; do not infer legally significant declarations silently.
- Never upload a failed-QA video or a video with unresolved rights/research blockers.
- Show quota/auth/network errors and keep the local final MP4. Do not claim an upload succeeded until YouTube returns a verified video ID.
- User can choose to upload as Private first and then approve a separate publish action. This is the safest default.

## Implementation boundary
CreatorYouTubePublishingContract.kt defines metadata validation, chapter data, visibility, approval binding and an OAuth-backed publisher interface. The actual Google OAuth + YouTube Data API adapter, resumable upload implementation, metadata drafting from structured timeline, approval UI and Creator History persistence remain implementation tasks. The contract intentionally does not fake network publication.

## YouTube metadata requirements
- Main documentary and each Short receive separate metadata drafts.
- Description may include a concise summary, source/reference section and disclosure text; chapters only for long-form videos with verified timecodes.
- Hashtags and tags are distinct fields; avoid keyword stuffing.
- Key points are included in description when useful, not as fabricated chapter timestamps.
- Thumbnail is attached through the supported thumbnail API after upload and is part of the review state.
