# YTM Comments control scope audit

Date: 2026-12-14

## Existing Morphe Comments hooks are not the target

Two current Morphe YTM mechanisms mention Comments, but neither establishes the playlist-page header control.

### 1. CommentsFilter

Source:
`extensions/music/src/main/java/app/morphe/extension/music/patches/components/CommentsFilter.java`

This filter matches comment composer and comment-content paths, including:

- `comment_composer.e`
- `comment_filter_context.e`
- `community_guidelines.e`
- `id.comment.quick_emoji.button`
- `composer_gif_button.e`
- `comment_image_attachment.e`
- `composer_timestamp_button.e`

It also has an injection point to hide the Comments information button inside the comments UI. These are controls/content inside the comments panel, not the Comments action in an individual playlist page header.

### 2. MusicActionButtonsFilter

Source:
`extensions/music/src/main/java/app/morphe/extension/music/patches/components/MusicActionButtonsFilter.java`

The paired patch is explicitly named **Hide music action buttons** and its settings are under the player. Its known Comments action marker belongs to the player action bar. It must not be applied globally to a playlist page header.

## Consequence

The word "Comments" in existing Morphe sources is not enough to identify the requested target. Reusing either existing filter would risk hiding or changing the wrong Comments control.

The target still needs an observed individual-playlist header component identifier, path, accessibility label, and tap command. Until those are known for YTM 9.50.51, there is no safe exact replacement hook.

## Existing reusable infrastructure

Morphe's shared Litho filter infrastructure supports registering an independent extension filter using `addLithoFilter(...)`. The YTM Downloads patch demonstrates the page-header identifiers and playlist-ID buffer parsing, but its filter is gated by Downloads-specific state. The independent capture design is documented separately.

## Release decision

Do not publish a patch that repurposes the player Comments marker or the comments-panel filter as a playlist-header replacement. Those hooks are demonstrably scoped to different UI.
