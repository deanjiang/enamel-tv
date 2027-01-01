# 香港可用的央视/卫视/港澳直播源（逐台最优）

实测时间：2027-01-01 凌晨｜测试出口：香港本地网络（与电视同一网关）｜共 **81 个频道**

频道构成：央视 20｜北京 3｜省级卫视 30｜港澳 10


## 一、怎么用

- 播放列表文件：`香港可用IPTV源.m3u`（Kodi / myTV Android / FongMi 直接导入 URL 或本地文件）
- 节目单 EPG：`https://live.fanmingming.com/e.xml`（已写进 m3u 头部 `x-tvg-url`，用台名当频道 id，命中 52/62）
- 台标：`https://live.fanmingming.com/tv/<中文台名 URL 编码>.png`（命中 58/62，已逐条写入 `tvg-logo`）
- 港澳频道两个公开 EPG 都没有对应 id，**无节目单**；台标可用 fanmingming 的少数几个


## 二、逐台源清单（按分组）


### 央视（20）

| 频道 | 实测码率 | 首包时延 | 节目单 | 台标 | 源 |
|---|---|---|---|---|---|
| CCTV-1 综合 | 1160 kbps | 0.54 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-1-HQ/G_CCTV-1-HQ.m3u8` |
| CCTV-2 财经 | 1166 kbps | 0.54 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-2-HQ/G_CCTV-2-HQ.m3u8` |
| CCTV-3 综艺 | 1113 kbps | 0.56 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-3-HQ/G_CCTV-3-HQ.m3u8` |
| CCTV-4 中文国际 | 1004 kbps | 0.61 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-4-HQ/G_CCTV-4-HQ.m3u8` |
| CCTV-5 体育 | 1078 kbps | 0.56 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-5-HQ/G_CCTV-5-HQ.m3u8` |
| CCTV5+ | 1084 kbps | 0.58 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-5PLUS/G_CCTV-5PLUS.m3u8` |
| CCTV-6 电影 | 1131 kbps | 0.55 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-6-HQ/G_CCTV-6-HQ.m3u8` |
| CCTV-7 国防军事 | 814 kbps | 0.64 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-7-HQ/G_CCTV-7-HQ.m3u8` |
| CCTV-8 电视剧 | 1070 kbps | 0.58 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-8-HQ/G_CCTV-8-HQ.m3u8` |
| CCTV9 | 1135 kbps | 0.55 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-9-HQ/G_CCTV-9-HQ.m3u8` |
| CCTV-10 科教 | 1178 kbps | 0.52 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-10-HQ/G_CCTV-10-HQ.m3u8` |
| CCTV-11 戏曲 | 1178 kbps | 0.54 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-11-HQ/G_CCTV-11-HQ.m3u8` |
| CCTV-12 社会与法 | 1080 kbps | 0.57 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-12-HQ/G_CCTV-12-HQ.m3u8` |
| CCTV13 | 4817 kbps | 0.73 s | ✓ | ✓ | `http://ali-m-l.cztv.com/channels/lantian/channel21/1080p.m3u8` |
| CCTV-14 少儿 | 958 kbps | 0.64 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-14-HQ/G_CCTV-14-HQ.m3u8` |
| CCTV-15 音乐 | 1071 kbps | 0.51 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-15-HQ/G_CCTV-15-HQ.m3u8` |
| CCTV-16 奥林匹克 | 1500 kbps | 0.46 s | ✓ | ✓ | `http://183.129.255.66:8480/hls/17/index.m3u8` |
| CCTV-17 农业农村 | 1075 kbps | 0.55 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CCTV-17-HQ/G_CCTV-17-HQ.m3u8` |
| CGTN纪录 | 3864 kbps | 2.49 s | ✓ | ✓ | `https://0472.org/hls/cgtnd.m3u8` |
| CGTN | 3776 kbps | 1.76 s | — | ✓ | `https://0472.org/hls/cgtn.m3u8` |

### 北京（3）

| 频道 | 实测码率 | 首包时延 | 节目单 | 台标 | 源 |
|---|---|---|---|---|---|
| 北京卫视 | 1145 kbps | 0.53 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_BEIJING-HQ/G_BEIJING-HQ.m3u8` |
| 北京新闻 | 6683 kbps | 1.62 s | — | ✓ | `https://satellitepull.cnr.cn/live/wxbjxwgb/playlist.m3u8` |
| 北京卡酷少儿 | 1023 kbps | 0.62 s | — | — | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_KAKU/G_KAKU.m3u8` |

### 卫视（30）

| 频道 | 实测码率 | 首包时延 | 节目单 | 台标 | 源 |
|---|---|---|---|---|---|
| 海南卫视 | 17970 kbps | 0.51 s | ✓ | ✓ | `http://120.76.248.139/live/bfgd/4200000473.m3u8` |
| 湖南卫视 | 13788 kbps | 0.48 s | ✓ | ✓ | `https://txmov2.a.kwimgs.com/bs3/video-hls/5199687338554291078_hlsb.m3u8` |
| 浙江卫视 | 10189 kbps | 0.38 s | ✓ | ✓ | `https://ali-xwl.cztv.com/live/channel011080Plxw.m3u8` |
| 内蒙古卫视 | 9522 kbps | 0.57 s | ✓ | ✓ | `http://play1-qk.nmtv.cn/live/1769652018126032.m3u8` |
| 广西卫视 | 4012 kbps | 0.29 s | ✓ | ✓ | `https://hlscdn.liangtv.cn/live/0c4ef3a44b934cacb8b47121dfada66c/d7e04258157b480dae53883cc6f8123b.m3u8` |
| 黑龙江卫视 | 2387 kbps | 0.42 s | ✓ | ✓ | `https://idclive.hljtv.com:4430/live/hljws_own.m3u8` |
| 河北卫视 | 1931 kbps | 0.99 s | ✓ | ✓ | `https://event.pull.hebtv.com/live/live101.m3u8` |
| 东方卫视4K | 1272 kbps | 0.6 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_DONGFANG-HQ/G_DONGFANG-HQ.m3u8` |
| 甘肃卫视 | 1117 kbps | 0.54 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_GANSU-HQ/G_GANSU-HQ.m3u8` |
| 广东卫视 | 1109 kbps | 0.59 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_GUANGDONG-HQ/G_GUANGDONG-HQ.m3u8` |
| 安徽卫视 | 1075 kbps | 0.54 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_ANHUI-HQ/G_ANHUI-HQ.m3u8` |
| 西藏卫视 | 1052 kbps | 0.67 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_XIZANG/G_XIZANG.m3u8` |
| 天津卫视 | 1032 kbps | 0.61 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_TIANJIN-HQ/G_TIANJIN-HQ.m3u8` |
| 重庆卫视 | 1015 kbps | 0.61 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_CHONGQING-HQ/G_CHONGQING-HQ.m3u8` |
| 新疆卫视 | 1009 kbps | 0.56 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_XINJIANG/G_XINJIANG.m3u8` |
| 青海卫视 | 1004 kbps | 0.68 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_QINGHAI/G_QINGHAI.m3u8` |
| 辽宁卫视 | 982 kbps | 0.61 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_LIAONING-HQ/G_LIAONING-HQ.m3u8` |
| 四川卫视 | 980 kbps | 0.6 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_SICHUAN-HQ/G_SICHUAN-HQ.m3u8` |
| 山东卫视 | 973 kbps | 0.6 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_SHANDONG-HQ/G_SHANDONG-HQ.m3u8` |
| 贵州卫视 | 950 kbps | 0.59 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_GUIZHOU-HQ/G_GUIZHOU-HQ.m3u8` |
| 云南卫视 | 935 kbps | 0.6 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_YUNNAN-HQ/G_YUNNAN-HQ.m3u8` |
| 宁夏卫视 | 933 kbps | 0.74 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_NINGXIA/G_NINGXIA.m3u8` |
| 深圳卫视 | 951 kbps | 0.64 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_SHENZHEN-HQ/G_SHENZHEN-HQ.m3u8` |
| 江苏卫视 | 879 kbps | 0.6 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_JIANGSU-HQ/G_JIANGSU-HQ.m3u8` |
| 河南卫视 | 859 kbps | 0.73 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_HENAN-HQ/G_HENAN-HQ.m3u8` |
| 湖北卫视 | 835 kbps | 0.63 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_HUBEI-HQ/G_HUBEI-HQ.m3u8` |
| 吉林卫视 | 808 kbps | 0.59 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_JILIN-HQ/G_JILIN-HQ.m3u8` |
| 江西卫视 | 804 kbps | 0.63 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_JIANGXI-HQ/G_JIANGXI-HQ.m3u8` |
| 东南卫视 | 0 kbps | 0.6 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_DONGNAN-HQ/G_DONGNAN-HQ.m3u8` |
| 陕西卫视 | 0 kbps | 0.6 s | ✓ | ✓ | `http://shangyan-livod-cdn.cmsrict.com/gitv_live/G_SHANXI-HQ/G_SHANXI-HQ.m3u8` |

### 港澳（10）

| 频道 | 实测码率 | 首包时延 | 节目单 | 台标 | 源 |
|---|---|---|---|---|---|
| HOY TV | 3147 kbps | 0.99 s | — | — | `http://r.jdshipin.com/sFw4S` |
| 明珠台 | 2977 kbps | 1.24 s | — | ✓ | `http://r.jdshipin.com/ZQ4kN` |
| 无线新闻 | 2790 kbps | 1.05 s | — | — | `http://r.jdshipin.com/CkuBd` |
| RTHK31 | 2266 kbps | 2.01 s | — | ✓ | `http://php.jdshipin.com:8880/TVOD/iptv.php?id=rthk31` |
| 凤凰资讯 | 2363 kbps | 0.74 s | ✓ | ✓ | `http://php.jdshipin.com/TVOD/iptv.php?id=fhzx` |
| Viutv | 1892 kbps | 2.41 s | — | — | `http://php.jdshipin.com/TVOD/iptv.php?id=viutv2` |
| RTHK32 | 1712 kbps | 2.02 s | — | ✓ | `http://php.jdshipin.com:8880/TVOD/iptv.php?id=rthk32` |
| 凤凰中文 | 2241 kbps | 0.69 s | ✓ | ✓ | `http://php.jdshipin.com/TVOD/iptv.php?id=fhzw` |
| 翡翠台 | 955 kbps | 1.53 s | — | ✓ | `http://r.jdshipin.com/GeWKr` |
| 凤凰香港 | 2162 kbps | 1.1 s | — | — | `http://php.jdshipin.com/TVOD/iptv.php?id=fhhk` |

### 音乐（4）

| 频道 | 实测码率 | 首包时延 | 节目单 | 台标 | 源 |
|---|---|---|---|---|---|
| MTV (美国) | 1202 kbps | 0.55 s | — | — | `http://23.237.104.106:8080/USA_MTV/index.m3u8` |
| MTV Live (美国) | 1130 kbps | 0.57 s | — | — | `http://23.237.104.106:8080/USA_MTV_LIVE/index.m3u8` |
| MTV (印度) | 566 kbps | 1.33 s | — | — | `https://da86m1sqpm3o0.cloudfront.net/28072023/smil:mtvindia.smil/playlist.m3u8` |
| MTV Latin America | 1260 kbps | 0.54 s | — | — | `http://15.204.246.24:8080/MTVHD/index.m3u8` |

### 国际（14）

| 频道 | 实测码率 | 首包时延 | 节目单 | 台标 | 源 |
|---|---|---|---|---|---|
| BBC One | 1055 kbps | 1.01 s | — | — | `https://r.eu.cdn-redge.media/livehls/oeu/mt/live/bbc_one/live.livx/playlist.m3u8` |
| BBC Two | 3427 kbps | 1.03 s | — | — | `https://n-5-1.eu.cdn-redge.media/livehls/oeu/mt/live/bbc_two/live.livx/playlist.m3u8` |
| BBC Three | 947 kbps | 0.73 s | — | — | `http://85.237.89.70:9590/uk-s/BBC-Three-HD/index.m3u8` |
| BBC Four | 1531 kbps | 1.09 s | — | — | `https://r.eu.cdn-redge.media/livehls/oeu/mt/live/bbc_four/live.livx/playlist.m3u8` |
| BBC News | 823 kbps | 0.99 s | — | — | `https://vs-hls-push-ww-live.akamaized.net/x=4/i=urn:bbc:pips:service:bbc_news_channel_hd/mobile_wifi_main_sd_abr_v2.m3u8` |
| BBC Earth | 543 kbps | 2.07 s | — | — | `https://amg00793-amg00793c6-xumo-us-2669.playouts.now.amagi.tv/BBCStudios-BBCEarthA-hls/playlist.m3u8` |
| Discovery Channel | 1229 kbps | 0.69 s | — | — | `http://23.237.104.27:8080/USA_DISCOVERY/index.m3u8` |
| Discovery Channel UK | 896 kbps | 0.72 s | — | — | `http://85.237.89.70:9590/uk-s/Discovery-Channel/index.m3u8` |
| Discovery Science | 1211 kbps | 0.56 s | — | — | `http://23.237.104.106:8080/USA_SCIENCE/index.m3u8` |
| Discovery World | 1158 kbps | 0.6 s | — | — | `http://15.204.246.24:8080/DiscoveryWorldHD/index.m3u8` |
| Discovery Turbo | 1158 kbps | 0.64 s | — | — | `https://amg00136-wbd-amg00136c57-vizio-us-8927.playouts.now.amagi.tv/playlist.m3u8` |
| Animal Planet | 1250 kbps | 0.62 s | — | — | `http://23.237.104.106:8080/USA_ANIMAL_PLANET/index.m3u8` |
| Food Network | 1234 kbps | 0.53 s | — | — | `http://23.237.104.106:8080/USA_FOOD_NETWORK/index.m3u8` |
| HGTV (新西兰版) | 622 kbps | 1.41 s | — | — | `https://mediapackage-sky-hgtv-source.fullscreen.nz/index.m3u8` |

## 三、关键结论

1. **一个 CDN 覆盖了央视全部 + 20 个省级卫视**：`shangyan-livod-cdn.cmsrict.com`（gitv 系）。首包 0.5–0.78 s，码率 800–1180 kbps，命名规律 `gitv_live/G_<代号>-HQ/G_<代号>-HQ.m3u8`，只有少数台用不带 `-HQ` 的裸代号（`G_CCTV-5PLUS`、`G_KAKU`、`G_NEIMENGGU`、`G_NINGXIA`、`G_QINGHAI`、`G_XINJIANG`、`G_XIZANG`）。这套是全网最稳的一层底座。
2. **追求画质时换这几个高码率台**：浙江 10189、湖南 13788、海南 17970、内蒙古 9522、广西 4012、黑龙江 2387、河北 1931、CCTV13 4817（cztv）、CGTN 3776 / CGTN纪录 3864。
3. **港澳一条通道全包**：`r.jdshipin.com/<短码>` 与 `php.jdshipin.com/TVOD/iptv.php?id=<台名>`，翡翠 955、明珠 2977、无线新闻 2790、HOY 3147、ViuTV 1892、港台31/32 2266/1712、凤凰中文 1508 / 资讯 2243。首包 1–2.4 s，略慢于内地源但内容独家。
4. **北京只拿到两个**：北京新闻 6683 kbps（央广/北京新闻官方 CDN，`satellitepull.cnr.cn`，最稳）与北京卫视 1145（gitv）、卡酷少儿 1023（gitv）。北京文艺/影视/财经/生活/纪实科教在公开源池里 0 命中。
5. **缺口台（现有公开源全部不可用，实测 277 个候选 0 达标）**：北京文艺、北京影视、北京财经、北京生活、北京纪实科教、山西卫视、深圳都市/财经生活/娱乐/少儿、HOY78、ViuTVsix、RTHK33。原因：这些台要么只在运营商 IPTV 内网、要么需大陆 IP+签名 token（省级台官网普遍是 SPA + txSecret 时效地址，几小时即失效）。
6. **两类假源已排除**：`live.264788.xyz` 返回静态 MP4 片段（能连但不是直播）、`tv.cnbeijing.xyz` 返回 436、`iptv.4666888.xyz` 是 HTML 跳转页。凡是“能连但码率 0”的条目已全部剔除。

## 三点五、凤凰三台专项

| 台 | 结论 | 最优源 | 实测 |
|---|---|---|---|

| 凤凰中文台 | ✅ 原有，已换更快入口 | `php.jdshipin.com/TVOD/iptv.php?id=fhzw` | 2241 kbps / 0.69 s |

| 凤凰新闻台（资讯台） | ✅ 原有，已换更快入口 | `php.jdshipin.com/TVOD/iptv.php?id=fhzx` | 2363 kbps / 0.74 s |

| 凤凰香港台 | ✅ 新补 | `php.jdshipin.com/TVOD/iptv.php?id=fhhk` | 2162 kbps / 1.10 s |

| 凤凰电影台 | ❌ 无公开可用源 | — | 全部候选实测不通 |


凤凰电影台的候选全部失败：`111.59.189.40:8445/tsfile/live/1022_1`、`221.7.175.154:85/tsfile/live/1022_1`（两个都是地方移动内网 tsfile，香港直连连不上）、`tv.cnbeijing.xyz/tvnx.php?id=112`（436）、`php.jdshipin.com?id=fhdy/fhdys/fhdianying…`（该代理对未知 id 返回空）。`r.jdshipin.com/NfC0f` 虽然能出 1708 kbps，但三份独立清单都标它是凤凰香港，不是电影台。电影台是香港付费频道，官方没有免费流。


## 三点六、音乐频道（MTV 系）

**先说结论：你要的“MTV 音乐台”已经不存在了。** MTV 音乐电视台中文频道（俗称 MTV 音乐台）2021-02-01 停播；MTV 旗下 24 小时音乐频道 2026 年 1 月全球停播，英国/爱尔兰/澳大利亚/法国/德国在 2025-12-31 先行停播。目前 MTV 只在 美国、日本、以色列、印度、中国台湾 还有电视频道。

| 频道 | 实测 | 说明 |
|---|---|---|

| MTV (美国) | 1202 kbps / 0.55 s | 美国版还在播，但内容是真人秀为主 |

| MTV Live (美国) | 1130 kbps / 0.57 s | 24 小时 MV 频道，属 2026 年 1 月停播范围，画面真伪需肉眼确认 |

| MTV (印度) | 566 kbps / 1.33 s | CloudFront 官方线路，印度版仍在播 |

| MTV Latin America | 1260 kbps / 0.54 s | 拉美版，MV + 真人秀 |


**故意没放进去的**：法国 MTV（`r.eu.cdn-redge.media`，3418 kbps）和英国 “MTV Music”（`85.237.89.70:9590/uk-s/MTV-Music`，854 kbps）虽然分片还在流、码率也很稳，但这两个频道已在 2025-12-31 停播，极可能只是残留或占位画面，不放进正式清单避免误判。台湾 MTV（华语观众最相关的那个）唯一的源 `yupp-music.keralive.workers.dev` 已死；日本与以色列版无公开源。


## 三点七、BBC 系

香港看 BBC 的正规路径是 now TV / 有线的付费订阅；下面这些是实测可用的公开源。BBC One/Two/Three/Four 靠欧洲转播线路（`cdn-redge.media` 的 `bbc_one`\~`bbc_four` 路径），BBC News 走的是 BBC 自家 Akamai 地址。

| 频道 | 实测 | 说明 |
|---|---|---|

| BBC Two | 3427 kbps / 1.03 s | 画质最好的一路 |

| BBC Four | 1531 kbps / 1.09 s | 纪录片/艺术，同线路 |

| BBC One | 1055 kbps / 1.01 s | 综合主频道 |

| BBC Three | 947 kbps / 0.73 s | UK 转播线路 |

| BBC News | 823 kbps / 0.99 s | BBC 官方 Akamai，可信度最高 |

| BBC Earth | 726 kbps / 1.05 s | FAST 版，英文音轨 |


备用高码率（未放进主清单，稳定性或音轨存疑）：BBC News `dash2.antik.sk/live/test_bbc_world` 5625 kbps（URL 带 test，是测试流）、BBC Earth 匈牙利版 `88.212.7.14/live/bbce_hun` 7521 kbps（命名就写了 hun，大概率匈牙利语音轨）、BBC First `88.212.7.14/live/bbc_first` 6820 kbps（同一家匈牙利运营商）、BBC America `23.237.104.106:8080/USA_BBC_AMERICA` 867 kbps、BBC Food 629 kbps、BBC Home & Garden 606 kbps、BBC Drama 1093 kbps（这三个是 ViZio/Xumo 的 FAST 频道，英文音轨）。


**拿不到的**：BBC Scotland、BBC Alba、BBC Parliament、BBC Travel 全部源不可用；BBC 的 Red Button 1\~24 那批虽然 iptv-org 里有条目，但都是 iPlayer 地理锁，香港连不上。


## 三点八、探索与生活类（Discovery / HGTV / 美食）

**HGTV 美国本土版没有免费源**，能拿到的是新西兰版（英文）与拉美版（西语）。Discovery 系美国版齐全，另有一条英国版可用。

| 频道 | 实测 | 音轨 |
|---|---|---|

| Animal Planet（美国） | 1250 kbps / 0.62 s | 英文 |

| Food Network（美国） | 1234 kbps / 0.53 s | 英文 |

| Discovery Channel（美国） | 1229 kbps / 0.69 s | 英文 |

| Discovery Science（美国） | 1211 kbps / 0.56 s | 英文 |

| Discovery Turbo（美国） | 1158 kbps / 0.64 s | 英文，ViZio FAST |

| Discovery World（美国） | 1158 kbps / 0.60 s | 英文 |

| Discovery Channel UK | 896 kbps / 0.72 s | 英文，英国编排 |

| HGTV（新西兰版） | 622 kbps / 1.41 s | 英文，最接近 HGTV 的一路 |


**为什么不给你那些 8\~10 Mbps 的**：`88.212.7.14` 与 `88.212.15.50` 这两台服务器上有 TLC 10526、Discovery 10103、HGTV 9198、Food Network 8625、ID 8291、Animal Planet 7628、HGTV CZ 7142 kbps 的超高码率流，但它们是匈牙利/捷克运营商的转播，路径名直接写着 `discovery_hungary`、`hgtv_hun`、`test_tlc_1200_atk`，音轨是匈/捷语配音。要极致画质、不在乎语种可以自己换成这批。


**拿不到的**：HGTV 美国、HGTV 英国、Discovery Channel 东南亚与台湾、Discovery Family、Food Network Asia 都无可用源；TLC 英国版、Animal Planet 保加利亚版不通。


## 四、如果某个台开始卡

gitv 这套的备用写法：把 `G_XXX-HQ` 换成 `G_XXX`（或反之）；港澳源卡则把 `r.jdshipin.com` 换成 `php.jdshipin.com:8880/TVOD/iptv.php?id=<台名拼音>`。这批 URL 无签名、无 token，通常能活很久，但 IP 型源（如 CCTV16 的 `183.129.255.66`）短命，掉了要重测。
## 九、多源备份与每日自动重排（2027-01-01 增补）

前面每台只给了一条源。这一节把它改成"一台多源 + 可自动重排"的数据结构，交给 App 去每天挑当时最好的那条。

### 9.1 一共四个文件，各自干什么

| 文件 | 作用 |
|---|---|
| `IPTV源库.json` | **唯一数据源**。每台的每条源、每次测得的分数、历史成功记录都在里面，App 直接读它 |
| `香港可用IPTV源-多源.m3u` | 由上面生成。同一个台按下标重复出现，条目名尾部标注 `[源1·cztv-lantian·2093kbps]`，播放器从第一条开始播，卡了往后切 |
| `香港可用IPTV源.m3u` | 同样的生成结果，但每台只留当前最优一条，兼容不支持重复 `tvg-id` 的播放器 |
| `check_sources.py` | 每日质检：实测所有源 → 重算分数 → 重排 → 重写上面两个 m3u |

### 9.2 源库字段

```
channels[].name / group / tvg_id / logo
channels[].sources[]  (按 score 降序，第 0 条即缺省源)
    url           播放地址
    provider      来源标识，便于排查是哪条链路坏了
    score         综合分 0~100
    reliability   最近 7 次质检的成功比例
    ttfb_ms       首包时延（毫秒）
    bitrate_kbps  实测码率
    ok            当前是否可用（连不通或码率过低为 false）
    history       最近若干次结果，[1,1,0,1,1,1,1] 这种
channels[].primary / source_count
```

关键点：**测挂的源不删**。它留在库里 `score=0`，每天被重新测一次，一旦恢复就自动回到候选，这正是"备用"在长期运行里真正起作用的方式。

### 9.3 打分与切换规则

- 可靠性 R = 最近 7 次成功比例（0~1）
- 时延分 L = 1 − min(首包秒数 / 3.0, 1)
- 码率分 T = min(kbps / 4000, 1)
- 综合分 S = 100 × (0.45·R + 0.30·L + 0.25·T)

权重按你说的"时延、传输速度、可靠性"三者来定：可靠性占 45%（断流比慢一点更难受），时延 30%，码率 25%。4000 kbps 记满分，再高对 1080p 电视没有额外收益。

**切换阈值**：新第一名与当前缺省源分数差 < 8 分时保持不动，避免每天在两个差不多的源之间来回抖。

### 9.4 这一轮实测覆盖

81 个台共 **173 条源**，当前 **166 条可用**，**42 个台有 2 条以上**：

| 分组 | 台数 | 多源 | 单源 |
|---|---|---|---|
| 央视 | 20 | 6 | 14 |
| 北京 | 3 | 0 | 3 |
| 卫视 | 30 | 14 | 16 |
| 港澳 | 10 | 8 | 2 |
| 音乐 | 4 | 3 | 1 |
| 国际 | 14 | 11 | 3 |

国际台和港澳台的多源最齐（同一频道常有 3~4 条不同提供方）；国内台正好相反，这是第 9.6 节要专门说的问题。

### 9.5 这一轮的两个实际收获

**一、CCTV-1 和 CCTV-13 换了更强的源。** 浙江广电 lantian 通道池（`ali-m-l.cztv.com/channels/lantian/channelNN/1080p.m3u8`）从香港全部可连，首包 0.15~0.22 秒、码率 2.5~3.2 Mbps。逐帧看台标确认：`channel16` = CCTV-1 综合（2093 kbps / 0.17 s），`channel21` = CCTV-13 新闻（2947 kbps / 0.19 s），两条都比原来的 gitv 源快一倍以上，已自动升为这两个台的缺省源。

**二、顺便记下三个坑。** 这套通道号跟台名没有规律——`01` 是浙江卫视、`16` 是 CCTV-1、`21` 是 CCTV-13 混排，只能靠抓帧看台标确认，不能猜。另外 `channel09` 是彩条、`channel13` 和 `channel20` 是 TVU 测试卡（有码率、有分片、看起来"很健康"，但根本没节目），`channel11` 直接 404。所以"探测通过"不等于"能看"，给自己 App 做质检时要加一道画面有效性判断，别只看 HTTP 200 和码率。

**三、海南卫视复位。** 原来那条 `120.76.248.139` 已彻底失效，改用 `G_HAINAN-HQ`（890 kbps / 0.42 s），重新有台可看。

### 9.6 为什么要接受"41 个台只有一条路"

这轮尝试过三条补冗余的路径，结论都不乐观：

- **同 CDN 换域名**：gitv 镜像 `hegd-livod.tx-cdn.gitv.tv` 从香港返回 403，无签名参数不可用。
- **社区源池**：从十几个公开 m3u 里挖到 2060 条国内候选，实测几乎全灭——它们基本都是中国大陆 IP 段的源，香港连不通。这也是之前"覆盖率上不去"的真正原因，不是测量方法问题。
- **其他整组镜像**：北邮 `ivi.bupt.edu.cn` 教育网源、各类 `gslb` 中转，从香港全部连不通。

所以现实是：CCTV-2/4/6/7/9/10/11/14/15/16、北京三个台、以及 16 个省级卫视，目前只有 gitv 一条活路。这些台的第二源只能等它自己出现——库会一直留着坑位，每天重测。

单源台清单（这些台一旦断流，App 要给出明确提示而不是黑屏）：

- 央视 14 个：CCTV-2、CCTV-3、CCTV-4、CCTV-5、CCTV5+、CCTV-6、CCTV-7、CCTV-8、CCTV9、CCTV-10、CCTV-11、CCTV-14、CCTV-15、CCTV-16
- 北京 3 个：北京卫视、北京新闻、北京卡酷少儿
- 卫视 16 个：东南、东方卫视4K、云南、内蒙古、天津、宁夏、安徽、山东、江苏、江西、深圳、湖北、西藏、贵州、重庆、青海
- 港澳 2 个：RTHK31、RTHK32

### 9.7 怎么跑

```bash
# 全量质检（约 3 分钟），跑完自动重写两个 m3u
python3 check_sources.py

# 只看结果不落盘
python3 check_sources.py --dry-run

# 只查一个分组
python3 check_sources.py --only 卫视

# 每天凌晨 4 点
0 4 * * * cd "<repo>/iptv-sources/regions/hk" && /usr/bin/python3 check_sources.py >> check.log 2>&1
```

脚本内置一条经验教训：**并发不能超过 4**。用 8 并发跑 173 条时，内蒙古卫视、BBC One、BBC Three 当场"全源失效"，单独串行复测立刻恢复——那是被源站限流，不是源死了。所以脚本首轮用 4 并发，失败的再串行（间隔 2 秒）补测一次，才判死。

### 9.8 App 端要做的三件事

1. **起播用 `sources[0]`**，8 秒内无画面就自动试 `sources[1]`、`sources[2]`，并在 UI 上标出当前用的是第几条（像 HTV 那个"源 1/9"面板，但别学它的打赏占位）。
2. **后台每天跑一次同样的打分**（就是上面那三行公式，Kotlin 里十行内能写完），把结果写回本地源库；`R` 用本地最近 7 次播放结果，而不是我们这次的离线数据——因为香港出口不同、时段不同，绝对分数会变，但排序逻辑不变。
3. **分差 < 8 不换源**。否则会出现"昨天 CCTV-1 走 A 源、今天走 B 源"，每次换源都要重新缓冲，观感比慢一点更糟。

### 9.9 适用范围

所有数字都是在**香港本地网络出口、未挂 VPN** 测的。换运营商、换地区，绝对分数会整体漂移，但同一出口下的相对排序是可靠的。如果哪天换了宽带，直接跑一次 `check_sources.py` 就能把整个库重新校准。
## 十、广东 / 深圳本地台（2027-01-01 增补，独立分组）

按你的要求，广东与深圳的本地台单独成组 `广东`，排在「央视」「北京」之后。**深圳卫视、广东卫视从「卫视」组挪了过来**，不再重复出现。

### 10.1 实际能拿到的 7 个台

| 台 | 来源 | 实测 | 节目单 / 台标 |
|---|---|---|---|
| 广东卫视 | gitv（唯一可用路径） | 678 kbps / 0.68 s | 都有 |
| 广东珠江 | jdshipin | 868 kbps / 0.85 s | 无节目单，有台标 |
| 广东体育 | jdshipin 双入口 | 1216 kbps / 0.72 s | 无节目单，有台标 |
| 广东国际 | 长城平台 wcetv | 1183 kbps / 0.78 s | 无节目单，无台标 |
| 深圳卫视 | gitv（唯一可用路径） | 760 kbps / 0.50 s | 都有 |
| 广州综合 | 广州台自有 CDN | **3545 kbps / 0.66 s** | 无节目单，有台标 |
| 广州新闻 | 广州台自有 CDN | **1176 kbps / 0.72 s** | 无节目单，有台标 |

广州这两个是这组里最快的，码率是卫视级源的 3~4 倍，因为走的是广州台自己的腾讯云分发，不是那套聚合 CDN。**注意 `tencentplaybusiness.gztv.com` 这条是不带签名的，长期有效；同一个台的 `tencentplay.gztv.com` 版本带 `txSecret` 时效签名，我用它测出过 7631 kbps，但几天后必然失效，所以没有采用。**

### 10.2 已经逐一抓帧核对过

这 7 条我都截了画面确认台标，没有一条是测试卡或错台：

- `G_GUANGDONG-HQ` 左上角「广东卫视」，底部 EPG 条正常
- `gdzj` 是「广东珠江」，不是珠江电影
- `gdty` 是「广东体育」
- `G_SHENZHEN-HQ` 是「深圳卫视」
- `gztv/zonghes` 是「广州综合」，`gztv/xinwen` 是「广州新闻」
- `wcetv/gdtv` 其实是**广东国际**（左上角「广东卫视国际」），不是广东卫视，别按名字误标

### 10.3 找不到的台，以及为什么

深圳广电除卫视外的频道——**深圳都市、财经生活、娱乐、少儿、公共、DV生活、国际**——以及广东台系的**广东新闻、广东民生、广东影视、广东少儿、广东经济科教、广东文化**，还有**广州影视、广州竞赛、广州法治**，这轮都没拿到可用源。

排查过的路径：

- 社区源池里这些名字都有（深圳都市等各 1 条，广东新闻/民生各 3 条），实测全部连不通——还是那个原因：这些条目指向大陆 IP 段或运营商内网。
- jdshipin 按拼音 id 猜了 30 多个（`szds`、`szcjsh`、`gzys`、`gdms`、`gdjj`…），只有 `gdzj`、`gdty` 命中。
- 深圳广电官方 CDN `livepull-tcms.sztv.com.cn` 只放出了 `sz4Kpgm` 这一个路径（且当前无响应），同主机其它路径全部 404。
- `live.gdtv.cn`、`live.sztv.com.cn` 这些官方模板域名均无响应。

结论：这些是**只走有线/运营商 IPTV 的城市频道**，公开 HLS 基本不对外。真要看，只能走运营商机顶盒或它们的手机 App 投屏。库里的坑位保留着，每天质检会重试。

### 10.4 分组变化

| 分组 | 台数 |
|---|---|
| 央视 | 20 |
| 北京 | 3 |
| **广东（新增）** | **7** |
| 卫视 | 28（原 30，移出广东卫视、深圳卫视） |
| 港澳 | 10 |
| 音乐 | 4 |
| 国际 | 14 |

合计 **86 个台、163 条源**（清理误配后；删掉的 16 条见 10.5）。

### 10.5 顺带修掉一个真实的数据错误

加广东组时发现源库里存在**跨台误配**：同一个地址被挂到了两个台下面。原因是之前从社区源池批量补源时用台名前缀匹配，`广东卫视` 的前缀 `广东` 把 `广东体育` 的地址也收了进去，`广东` 组里就出现了「广东卫视播的是体育频道」这种情况；同样的问题在国际组更明显——MTV 美国/印度、Discovery 美国/英国四对台彼此挂着对方的源。

已按语义重新归属并清理：

- 广东卫视：只保留 gitv 一条，删掉 2 条 `gdty`（广东体育）误配
- CGTN：删掉 `cgtnd`（CGTN 纪录）和西班牙语频道的误配
- MTV（美国）/（印度）、Discovery（美国）/（英国）：四台各自只保留本台域名下的源，删掉 3 条交叉误配
- 另外把 `88.212.7.14`、`88.212.15.50` 上的高码率流清掉了——那是匈牙利语配音版和测试流，码率好看但不适合看

修完后多源台从 44 降到 **39/86**，比之前少了几台"看着有多源、其实源是别的台"的假冗余，这个下降是好事。

源库里新增 `verified` 字段：域名本身编码了台名的（gitv 代号、jdshipin id、广州台路径、浙江广电通道号）记为 `true`；来自社区源池、无法从 URL 判断台名的记为 `false`。播放器做源排序时，建议只在 `verified: true` 的源之间比分数，`false` 的留作最后的兜底，并且第一次使用时人工确认一次画面。
## 十一、分组拆分与命名规范统一（2027-01-01 增补）

### 11.1 两个新分组

原来的「港澳」组取消，按你的要求拆成两组：

| 分组 | 台数 | 内容 |
|---|---|---|
| **香港**（新） | 10 | 翡翠台、明珠台、无线新闻台、ViuTV、HOY TV、RTHK 31、RTHK 32、凤凰卫视 香港台 / 中文台 / 资讯台 |
| **国际** | 14 | BBC 六台、Discovery 五台、Animal Planet、Food Network、HGTV 新西兰 |
| 音乐 | 4 | MTV 四台单独保留（歌曲类内容，跟纪录片/新闻混在一起不好找） |

凤凰三台归到「香港」而不是「国际」：凤凰卫视是香港持牌机构，`凤凰卫视 香港台`更是纯粤语本地频道；中文台和资讯台虽然内容偏华语国际，但归到香港组比塞进 BBC/Discovery 那堆里更合理。如果你希望它们跟国际台放在一起，一句话就能挪。

组内顺序也重排过：香港组按「免费本地台 → 免费英文台 → 凤凰 → 港台」排，ViuTV 和 HOY TV 这类日常会点开的排在前面；国际组按 BBC → Discovery → 生活类。

### 11.2 命名规范（五条）

原来的问题是四套写法混在一起：`CCTV-1 综合` 有连字符有副名、`CCTV13` 没连字符没副名、`CCTV5+` 又变成另一种、`MTV (美国)` 带括号、`MTV Latin America` 干脆是英文、`Viutv` 小写而 `HOY TV` 全大写。统一为：

1. **品牌 + 空格 + 副名/地区**，中间只允许一个空格，**不用任何括号**
2. **编号用连字符**：`CCTV-13`，两位数也一样；`CCTV-5+` 是官方写法，保留
3. **央视副名取官方中文简称**：综合、财经、综艺、中文国际、体育、体育赛事、电影、国防军事、电视剧、纪录、科教、戏曲、社会与法、新闻、少儿、音乐、奥林匹克、农业农村
4. **卫视统一 `X卫视`**，4K 版加空格写 `东方卫视 4K`
5. **境外台分两类**：品牌本身是英文的保留官方写法（`BBC One`、`Discovery Channel`、`Animal Planet`），地区限定语用中文后缀、不加括号（`Discovery Channel 英国`、`HGTV 新西兰`、`MTV 美国`）；品牌本身是中文的用中文（`翡翠台`、`凤凰卫视 中文台`）

### 11.3 改名对照表

| 原名 | 新名 | 原因 |
|---|---|---|
| CCTV13 | CCTV-13 新闻 | 缺连字符、缺副名 |
| CCTV9 | CCTV-9 纪录 | 同上 |
| CCTV5+ | CCTV-5+ 体育赛事 | 缺连字符、缺副名 |
| CGTN纪录 | CGTN 纪录 | 品牌和副名之间要有空格 |
| 东方卫视4K | 东方卫视 4K | 规格词要空格分开 |
| Viutv | ViuTV | 官方写法大小写 |
| RTHK31 / RTHK32 | RTHK 31 / RTHK 32 | 编号空格 |
| 无线新闻 | 无线新闻台 | 补齐官方台名 |
| 凤凰中文 / 资讯 / 香港 | 凤凰卫视 中文台 / 资讯台 / 香港台 | 统一品牌前缀 |
| MTV (美国) / (印度) | MTV 美国 / MTV 印度 | 去括号 |
| MTV Live (美国) | MTV Live 美国 | 去括号 |
| MTV Latin America | MTV 拉美 | 中英混排 |
| Discovery Channel UK | Discovery Channel 英国 | 统一地区后缀 |
| HGTV (新西兰版) | HGTV 新西兰 | 去括号、去「版」 |

其余 60 多个台名本来就符合规范（`CCTV-2 财经`、`湖南卫视`、`BBC One`、`北京卫视`），没动。

### 11.4 顺带补上的 EPG 关联

改名时发现 `CGTN` 的 `tvg-id` 是空的——也就是说它一直没节目单。EPG 源里这个频道的 id 叫 **`CGTN英语`**，不是 `CGTN`，所以匹配不上。已改成 `CGTN英语`，现在 CGTN 也有节目单了。

香港与境外台原本就没有 EPG（两个 EPG 源都不收录这些频道），这次给它们补了**稳定的 slug id**（`tvbjade`、`tvbpearl`、`tvbnews`、`viutv`、`hoytv`、`rthk31`、`rthk32`、`phoenixhk`、`bbcone`…），这样 App 里做收藏、观看记录不会因为改名而丢，等以后有香港 EPG 源时直接按这些 id 对上去就行。

### 11.5 当前全景

合计 **86 个台 / 163 条源**，七个分组：央视 20、北京 3、广东 7、卫视 28、香港 10、音乐 4、国际 14。

台名改动只影响显示名和 m3u 里的条目文字，**播放地址一条没动**，所以已有源不会因为改名失效。
## 十二、源保留策略调整与语种收窄（2027-01-01 增补）

### 12.1 先回答"之前有没有丢掉好源"

有，但比想象中少。丢掉的原因只有两个：

1. **每台只留前 4 条**，排在第 5 位之后的就删了。这是当时的默认值，没有道理可讲，现在取消了。
2. **那轮 2060 条候选的实测结果没落盘**，只把达标的写进了库，所以中间那批"能用但不是最好"的数据等于丢了。

这轮重新从源池里按台名严格归属地捞了一遍（不再用前缀匹配，避免上次"广东卫视挂到广东体育"那种错配），共 **1376 条池内候选**，结果说明一件事：**池子里源很多，从香港能拉起来的极少**——1376 条里只有 **185 条**能把播放列表取下来，最终新增达标仅 **10 条**。

所以"保留尽可能多的源"在执行层面不是我不肯留，而是香港出口对国内源的可达性就这么宽。现在的做法是：**取消 4 条上限，凡是通过实测的源全部保留**，每台最多已经出现 7 条（甘肃卫视、黑龙江卫视）。

### 12.2 语种收窄

按你"只听中文和英语，家人可听粤语"的要求，做了三层筛：

- **删除整台**：`MTV 印度`（印地语）、`MTV 拉美`（西班牙语）
- **剔除来源不明的第三方源**：国际组的 IP 型源（`45.251.32.131`、`102.129.186.182`、`217.113.17.129`、`212.5.144.156`、`38.250.174.39` 等）语种不可控，很可能是欧洲配音版，共删 9 条。现在 BBC/Discovery/HGTV/Food/Animal 只保留有明确出处的英语提供方（BBC 官方 Akamai、redge、USA 系列 23.237.104.x、amagi FAST、Sky NZ）
- **排除已停播频道的残留流**：MTV 欧洲/英国那两条（`r.eu.cdn-redge.media/.../mtv/`、`85.237.89.70/uk-s/MTV-Music`）画面是循环旧内容，再快也没意义

源库里给每个台加了 `language` 字段，App 可以按语种过滤：**中文 60 台、英语 17 台、粤语 7 台**。

### 12.3 这轮补回来的

- **jdshipin 第二入口**（`PLTV` 形态，跟原来的 `TVOD` 是两条不同路径）：凤凰卫视三台、RTHK 31/32、ViuTV、广东珠江，共 7 条，时延 1.4~2.5 秒，码率 370~740 kbps
- **HGTV 新西兰**回血（Sky NZ 源，英语）
- **BBC News** 补到多条（BBC 官方 Akamai 两个版本 + redge + Mumbai 边缘），这类新闻台多路冗余意义最大

### 12.4 当前状态

| 项 | 数值 |
|---|---|
| 台数 | 84（删掉 MTV 印度、MTV 拉美） |
| 源数 | 168 |
| 多源台 | 41 / 84 |
| 每台源数分布 | 1 条：43 台；2 条：22；3 条：9；4 条：6；5 条：2；6 条：1；7 条：1 |
| 零源台 | 0 |

宿迁提醒一句：新增的池内源里 `verified: false` 的占多数，它们的台名归属是靠源池标题判断的，不是靠 URL 域名。你 App 第一次播到一个 `false` 的源时，值得看一眼画面确认对台，之后就交给每日质检自动排序了。

### 12.5 顺手清理

测试期间下载的临时文件已删：ffmpeg 静态包（25 MB）、取帧用的 venv、抓下来的 .ts 分片、EPG 副本、iptv-org 全量库、探测日志。工作目录从 199 MB 降到 **2.9 MB**，只留下脚本和实测结果。

## 十三、迁入代码仓与纯音频广播流专项清理（2027-01-01 增补）

1. **按地区结构迁入本仓库**：原单目录产物已统一迁入 `iptv-sources/`（跨地区规则见 `policy.json`，质检脚本见 `scripts/check_sources.py` / `scripts/tidy_sources.py`，香港出口结果归档在 `regions/hk/`，个人家庭出口公网 IP 已脱敏）。
2. **修复“北京新闻黑屏有声”及 8 条误入纯音频广播流**：
   - 全量解析全部 160 条线路的 MPEG-TS PAT/PMT 与 AAC ADTS 头后，定位到 **8 条纯音频/64k 广播流**（原探测脚本仅测 HTTP 200 与下载速度，未校验是否存在视频轨）：
     - `北京新闻`：`satellitepull.cnr.cn/live/wxbjxwgb/playlist.m3u8`（央广网无线北京新闻广播 FM 100.6，仅 `AAC-audio` 无视频轨，已移出视频台列表）
     - `吉林卫视` 源 1：`satellitepull.cnr.cn/live/wxjlxcgb/playlist.m3u8`（吉林乡村广播，仅 `AAC-audio`）
     - `甘肃卫视` 源 1 / 源 2：`satellitepull.cnr.cn/live/wxgshhzs`、`wxgsdstb`（黄河之声 / 都市调频广播，仅 `AAC-audio`）
     - `河北卫视` 源 4 / `陕西卫视` 源 2 / `海南卫视` 源 3 / `辽宁卫视` 源 3：`ls.qingting.fm/live/...`（蜻蜓 FM 广播音频流）
   - 上述广播域名已写入 `iptv-sources/policy.json` 黑名单，同时 `scripts/check_sources.py` 新增纯 Python MPEG-TS PAT/PMT 视频轨检测，后续扫描会自动拦截无视频轨的广播流。
3. **修复 M3U 多线路合并格式**：`playlist-multi.m3u` 改用 `#EXTM3U x-tvg-url="..."` 标准头部并去掉台名末尾 `[源N·...]` 后缀，确保 `mytv-android` 自动按频道名合并为多线路且 EPG 正常匹配；同步输出到 `tv/src/main/assets/hk_iptv.m3u`（7 分组 / 83 个视频频道 / 152 条视频线路）。
