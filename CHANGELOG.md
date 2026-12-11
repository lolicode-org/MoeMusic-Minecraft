## 2026-12-09 (v1.6.0)

This update reduces unnecessary requests to the music source and fixes some bugs that could cause a large number of requests to be made in a short period of time. It is strongly recommended that all users update MoeMusic and plugins to reduce the probability of being restricted by music platforms. It is recommended that music source authors upgrade their plugins to API version 2.4.0 and fill in the new attributes to allow the MoeMusic core to correctly determine whether additional requests should be made in certain scenarios. All official plugins have also been updated simultaneously.

- Support Minecraft 26.4.
- Updated API version to 2.4.0.
- Added playback address caching, concurrent request merging, and rate limit circuit breaker mechanism for music sources to reduce repeated requests to the upstream.
- Optimize the playback experience when the music source triggers rate limit: when the upstream music source returns a rate limit error, the songs requested by the user will remain in the queue in the original order (switching to subsequent tracks in the queue or preceded by automatic playback), and playback will resume automatically after the cooldown is completed.
- The autoplay list pull is delayed until the first listener is connected, skipping music sources that do not support or are not configured for autoplay, and supporting automatic backoff and retry recovery after refresh failure or all rate limit.
- In the paused state, new clients that join the game will no longer refresh the playback address or pull the audio stream. Instead, they will open the audio stream when playback is resumed.
- Reinforce server-side playback status switching and asynchronous refresh links (resume, skip, automatic resume, late-join synchronization) to ensure that packets and events are released in strict FIFO order, and the cache and circuit breaker status are cleared in a timely manner during configuration reload or hot update.
- Optimize the search/select paging logic: a single drag of the scroll bar can pull up to one page of remote search, and limit the number of automatic page turns when there are no visible rows due to client-side content filtering.

本次更新大幅减少了向音源发起的非必要请求数，并修复了一些可能导致短时间内发起大量请求的错误。强烈建议所有用户更新 MoeMusic 和所有插件，以减少被音乐平台限流或风控的概率。建议音源插件作者升级适配 API 版本 2.4.0，并为插件填写新增的属性，以允许 MoeMusic 核心正确判断是否应该在某些场景下发起额外请求。

- 适配 Minecraft 26.4。
- 更新 API 版本到 2.4.0。
- 新增播放地址缓存、并发请求合并以及分音源的限流熔断机制，减少对上游接口的重复请求。
- 优化音源触发限流时的播放体验：当上游音源返回限流错误后，用户点歌将按原顺序保留在队列中（期间切换到队列里后续的曲目或由自动播放垫场），冷却结束后自动恢复播放。
- 服务端启动时的自动播放拉取改为延迟到首位听众接入后触发，跳过不支持或未配置自动播放的音源，并在刷新失败或全部限流后支持自动退避重试恢复。
- 暂停状态下，新加入游戏的客户端将不再刷新播放地址或拉取音频流，改为恢复播放时再打开音频流。
- 加固服务端播放状态切换与异步刷新链路（恢复、跳转、自动恢复、后进同步），保证发包与事件按严格 FIFO 顺序发布，并在配置重载或热更新时及时清理缓存与熔断状态。
- 优化音乐播放器界面的搜索/选择分页逻辑：单次拖动滚动条最多拉取一页远程搜索，限制客户端内容过滤导致没有可见行时的自动翻页次数。
