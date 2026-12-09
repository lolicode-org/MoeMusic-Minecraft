## 2026-12-09 (v1.6.0)

- Updated API version to 2.4.0 with playback URL expiry/non-expiring metadata (`expiresAtEpochMs`, `neverExpires`) and source capability properties (`supportsDeferredMetadataRefresh`, `supportsAutoplay`).
- Added TTL-aware playback URL caching, singleflight request coalescing, and per-source bucketed rate-limit circuit breaking (`SEARCH` vs `PLAYBACK`) to reduce redundant upstream API traffic and avoid search rate limits interrupting active playback.
- Improved playback behavior when an upstream source is rate-limited: queued user tracks are preserved in FIFO order while healthy sources or autoplay fill in, players receive a dedicated deferred notice instead of a skipped-track error, and playback automatically recovers once cooldown expires while listeners are present.
- Deferred initial server autoplay fetches until the first active listener joins, skipped sources that do not support or configure autoplay, and added automatic recovery after empty or rate-limited autoplay refreshes.
- Avoided refreshing playback URLs or pre-opening upstream audio streams for paused late-join snapshots until playback resumes.
- Hardened server playback state transitions and async URL refreshes (resume, seek, auto-resume, catch-up sync) with serialized FIFO packet/event publication and live cache invalidation on config reloads.
- Improved search/selection pagination in the music player GUI and Terminal TUI: capped scrollbar dragging to one remote page per gesture, capped consecutive remote auto-refills that yield zero visible filtered rows, cleared stale selection sessions when starting new searches, and unified shared pagination state logic.

- 更新 API 版本到 2.4.0，新增播放地址过期时间/永不过期标记（`expiresAtEpochMs`、`neverExpires`）以及音源能力属性（`supportsDeferredMetadataRefresh`、`supportsAutoplay`）。
- 新增基于 TTL 的播放地址缓存、并发请求合并（singleflight）以及按音源分桶的限流熔断机制（分离 `SEARCH` 与 `PLAYBACK`），减少对上游接口的重复请求，并避免搜索风控影响正常播放。
- 优化音源触发限流时的队列播放体验：被限流音源的用户点歌将按原顺序保留在队列中等待恢复（期间优先播放其他健康音源或由自动播放垫场），聊天提示改为暂缓保留说明而非“已跳过”，并在仍有听众在线时于冷却结束后自动恢复播放。
- 服务端启动时的自动播放拉取改为延迟到首位听众接入后触发，跳过不支持或未配置自动播放的音源，并在刷新失败或全部限流后支持自动退避重试恢复。
- 暂停状态下的后进客户端同步不再刷新播放地址或预建立上游音频连接，改为恢复播放时再打开音频流。
- 加固服务端播放状态切换与异步刷新链路（恢复、跳转、自动恢复、后进同步），保证发包与事件按严格 FIFO 顺序发布，并在配置重载或热更新时及时清理缓存与熔断状态。
- 优化音乐播放器界面与终端 TUI 的搜索/选择分页逻辑：单次拖动滚动条最多拉取一页远程搜索，限制客户端内容过滤导致连续零可见行时的自动补页次数，新建搜索时清理残留的选择会话，并统一共享分页状态管理。

## 2026-09-16 (v1.5.1)
- Added config to limit the max number of tracks in the user queue (default 500).

- 添加了限制玩家点歌队列中最大曲目数量的设置（默认500首）。

## 2026-09-16 (v1.5.0)

- Added support for Minecraft 26.3.
- Updated api version to 2.3.0.
- Added automatic plugin deduplication; duplicate, incompatible, or broken plugins will no longer prevent the game from starting, and an in-game issue screen will display on startup to help diagnose and resolve them.
- Plugins built with modern templates can now also be installed directly into the "mods/" directory as standard Minecraft mods.
- Added configuration options to limit the maximum number of queued tracks and total queue duration allowed per player.
- Expanded request rate limiting to cover skip, vote, playback controls, and queue modifications, with corresponding settings in the config screen.
- Added an in-progress notice when attempting to skip a track that is already switching.
- Added delay and rate limiting to singleplayer automatic track skipping on playback failure to avoid freezing or flooding music sources when consecutive tracks fail.
- Added support for `fabric-permission-api-v1` on Fabric (26.1+).
- Added the missing "Allow duplicate track submission" option to the in-game permission configuration screen.
- Harmonized server logging policies across all platforms: removed some high frequency logs to prevent flooding, while added audit journals for track submissions, queue modifications, and skip votes.
- Formatted core server logs on Paper, Purpur, and Folia with the standard [MoeMusic] plugin prefix instead of full internal Java package names.
- Adjusted the default permission level and rate limit. Existing users won't be affected.

- 适配 Minecraft 26.3。
- 更新 API 版本到 2.3.0。
- 增加插件自动去重机制；重复、不兼容或损坏的插件将不再阻止游戏正常启动，并在启动时展示诊断报告界面以便排查问题。
- 使用新版模板构建的插件现已支持直接放入 "mods/" 目录作为普通模组安装。
- 新增单玩家待播放曲目数上限与总时长上限的配置项，防止单个玩家占用过多队列。
- 扩展了请求频率限制，支持对切歌、投票、播放控制及队列修改等操作进行限频，并可在配置界面中调整。
- 在曲目正在切换时尝试切歌将提示正在切换，避免重复触发。
- 为单人模式下播放失败的自动切歌增加了延迟与频次限制，避免连续失效曲目导致游戏卡顿或频繁请求音源。
- 在 Fabric 平台（26.1及以上版本）上新增对 `fabric-permission-api-v1` 的支持。
- 在游戏内权限设置界面中补全了“允许重复提交乐曲”的权限等级配置项。
- 统一各平台服务端的日志输出规范：移除了部分可能被高频触发的日志，同时添加了对点歌、队列变更及投票等关键操作的审计日志。
- 在 Paper、Purpur 及 Folia 服务端上统一将核心日志前缀格式化为标准的 [MoeMusic] 插件标签，而非显示完整的 Java 包名。
- 调整了默认的权限和频率限制数值。现有用户不会受到影响。
