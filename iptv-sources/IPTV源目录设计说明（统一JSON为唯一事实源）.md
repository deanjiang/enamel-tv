# IPTV 源目录：以统一 JSON 为唯一事实源

2027-01-02 · schema 1.0 · catalog v1（由 v6 双清单 + 历史 report + 抓帧证据迁移而来）

---

## 0. 一句话结论

你提的这套架构我完全认同，并且已经落地成可运行的 v1：**539 条记录（432 条在册 + 107 条已下线）、118 个频道、1021 条实测观测**，全部塞进一个 `IPTV源目录.json`；并且已经验证——从这个 JSON 生成的两份 m3u，与现在手上的 v6 两份清单**逐行完全一致（含顺序、台标、分组）**。也就是说，它今天就能接管 v6，不是纸面方案。

但有 **三处你的假设需要修正**，其中第一条会直接决定数据结构，见第 2 节。

---

## 1. 我完全同意的部分

1. **一条 URL 一条记录**。不再有"香港清单里 5 条、大陆清单里 3 条"这种双份真相。同一个 URL 出现两次，就是数据错误。
2. **一条记录内并存多出口结果**。`tests.hk` / `tests.cn` 各自独立，互不覆盖。
3. **内容判断只做一次，钉在记录上**。画面是哪个台、有没有视频、分辨率多少——这是源的属性，不该在每个出口重做一遍。
4. **删除 = 注释，不删记录**。`state: retired` 或 `tests[出口].excluded: true`，理由用文字写在 `drop.reason_text`，14 天后可复测（`recheck_after_days`），回来了就 `restore`。
5. **m3u 由数据生成**。export 是构建步骤，手改 m3u 从此没有意义。

这套结构最直接的好处，就是你上一轮担心的那类事故（BBC Earth 在大陆清单里整台消失）**在结构上不可能再发生**：只要记录还在，它就有 `tests.cn.obs` 或 `tests.cn.result`，要么在册、要么带理由被剔除，绝不会"凭空不见"。

---

## 2. 需要修正的三处（重要）

### 2.1 "内容跟出口无关" —— 大体成立，但有反例，必须留例外层

你的判断在绝大多数源上是对的（同一 URL，香港和大陆拿到的是同一条流）。但我们自己的实测数据里已经出现三类反例：

| 反例 | 现象 | 出处 |
|---|---|---|
| `58.54.146.106:85/tsfile/live/0007_1` | 香港出图是**重影**的 CCTV-7，大陆出图是**干净**的 CCTV-7 | v3 复核 |
| `27.129.145.110:4433/hls/11` | 香港**无画面**，大陆是干净的 CCTV-11 | v3 复核 |
| 百度 liveshow 系列 | 两出口都“能拉流”，但内容是**固定广告片段循环**，不同时间抓到的画面还不一样 | v3 复核 |

前两条是同一路径、不同出口拿到不同转码流（CDN 边缘节点配置不一致）；后一条是源本身在轮播。**结论：`content` 存"全局结论"，同时留 `content_overrides.{出口}` 和 `disputes[]` 两个口子**，允许"香港看到重影、大陆看到干净"这种记录同时存在，而不是二选一丢掉信息。

### 2.2 "删除只是注释" —— 需要分清三种粒度，否则会退化成 v3 的错误

现实里的下线不是"整条死掉"这一种，而是三种，必须分开记，否则会把"只是大陆拿不到"误记成"这个台没了"：

| 粒度 | 字段 | 例子 |
|---|---|---|
| 频道整体下线 | `channels[].state = empty` + 该台所有源 `state=retired` | 星空卫视：6 条候选双侧全失败，一个真源都没有 |
| 单出口剔除 | `tests[出口].excluded = true` + `exclude_reason` | CCTV-11：香港剔除、大陆保留；大湾区卫视：大陆 503、香港保留 |
| 单出口只是连不上 | `excluded = false`，但 `result = fail` + `recheck = true` | 广西卫视那条 `101.66.198.104:9901`：v3 大陆那轮"三轮全失败"，但香港同样一条是好的——大概率是当时 CDN 抖动，不该永久判死 |

第三种尤其重要：迁移时发现**大陆侧有 27 条剔除理由其实是"抓帧失败/取不到分片"，属于连通性问题，不是内容不对**。这些已经打上 `recheck: true`，会进待复测队列，而不是被当成"永远不能用"。

### 2.3 "不用导出 m3u，直接交 JSON" —— 播放器那一端做不到

电视上的播放器（Aerial TV、TVBox、以及你之后可能换的任何一款）只认 m3u 或订阅 URL，没有一款能读 JSON。所以正确的分工是：

- **JSON = 源数据（source of truth）**，你和我唯一编辑的东西；
- **m3u = 构建产物（build artifact）**，每次由 `export` 生成，永不手改。

如果你希望"只维护一份东西"，那已经做到了：改 JSON → 跑一条命令 → m3u 出来。目录里现在同时存在的 v2…v6 六套 m3u 才是真正的负担，它们应该被这一份 JSON + 两条 export 命令替代。

---

## 3. 库的结构

```
IPTV源目录.json
├── meta        schema 版本 / 目录版本 / 更新时间 / 出口定义 / 策略(TTL) / 统计
├── channels[]  频道定义：id、name、group、logo、order_hk、order_cn、egress_live、state
└── sources[]   一条 URL 一条：见下表
```

| 字段 | 含义 |
|---|---|
| `id` | `s_` + URL 的 sha1 前 12 位，稳定、可读、可引用 |
| `url` | 原始地址，**唯一键** |
| `channel` | 当前归属频道（`null` = 不归属任何台，通常是已下线的错台源） |
| `channel_label` | 被下线时它当时挂的台名（保留历史，不能因为删了就忘了它冒充过谁） |
| `state` | `active` / `retired` |
| `tests.hk`、`tests.cn` | 每个出口一组：`result`、`trust`、`excluded`、`exclude_reason`、`exclude_code`、`recheck`、`last`、`last_obs`、`obs[]` |
| `tests.*.obs[]` | **每轮实测都追加，永不覆盖**：`at / src / ok / note / mae / w / h`。判断不一致时，历史全都留着 |
| `content` | 内容结论：`verdict`(疑似哪个台)、`has_video`、`width/height`、`static`、`mae`、`confidence`、`evidence`、`at`、`egress` |
| `drop` | 下线记录：`at / by / reason_code / reason_text / recheck_after_days / restore_rule` |
| `rank.hk`、`rank.cn` | 在该出口清单里的原始顺序（保证 export 与 v6 逐行一致，也方便以后按时延重排） |
| `notes[]` | 自由文字：冲突、抖动、待裁决 |
| `history[]` | 迁移 / 改挂 / 恢复等动作流水 |

四个 `result` 状态的含义（这是整套逻辑的核心）：

| 值 | 含义 | 是否进 m3u |
|---|---|---|
| `ok` | 该出口在册（清单基准） | ✅ |
| `fail` | 该出口明确不行（有理由，或实测全失败） | ❌ |
| `unknown` | **该出口完全没测过**（没有观测、也不在清单） | ❌ |
| `candidate` | 该出口抓帧成功，但清单还没收 | ❌（提示你补） |

`unknown` 之所以要单独存在，就是为了你说的那句"哪个地域没测比较容易识别出来"——`todo --kind connectivity --egress cn` 直接把这张单子打出来。

---

## 4. 一条真实记录长什么样

**BBC Earth（大陆可播、香港也可播，你上一轮纠错的那个）**

```json
{
 "id": "s_1b768ba0f493",
 "url": "http://88.212.7.14/live/bbce_hun/index.m3u8",
 "channel": "BBC Earth", "state": "active",
 "tests": {
   "hk": {"result": "ok", "trust": "inherited", "excluded": false,
          "obs": [{"at": "2027-01-02", "src": "cap_hk", "ok": true, "mae": 1.96, "w": 384, "h": 216},
                  {"at": "2027-01-02", "src": "cap_hkmiss", "ok": true, "mae": null}]},
   "cn": {"result": "ok", "trust": "inherited", "excluded": false, "obs": []}
 },
 "content": {"verdict": "BBC Earth", "has_video": true, "width": 384, "height": 216,
             "static": false, "mae": null, "confidence": "medium",
             "evidence": "cap:cap_hkmiss", "at": "2027-01-02", "egress": "hk"}
}
```

**CCTV-7（双出口画面不一致，必须分开记）**

```json
"tests": {
  "hk": {"result": "fail", "excluded": true,
         "exclude_reason": "v3/hk：抓帧三轮均失败（判定死链）", "exclude_code": "dead",
         "recheck": false},
  "cn": {"result": "ok", "trust": "inherited", "excluded": false}
}
```

**星空卫视（整台下线，但证据与理由全留着）**

```json
{
 "id": "s_05147a2427a5", "url": "http://live.azstartv.com/azstar/smil:azstar.smil/playlist.m3u8",
 "channel": null, "channel_label": "星空卫视", "state": "retired",
 "drop": {"at": "2027-01-02", "by": "v6/hk", "reason_code": "wrong_channel",
          "reason_text": "香港出图：台标「AZ」+ 阿塞拜疆语歌唱节目《Səs Yarışı》，非中文/粤语，属阿塞拜疆 Star TV",
          "recheck_after_days": 14, "restore_rule": "任一出口复测可播即可 restore"}
}
```

---

## 5. 为什么"实测结果"不能自动改写状态

迁移时踩到的真实情况：`cap_hk` 那一轮批量抓帧，有几十条在册源被判 `ok:false`（playlist 拉不到、分片 0 字节）。如果让"最近一次实测"直接决定状态，这些源会立刻从清单里掉出去——而我们后来复测，其中相当一部分只是那一刻的 CDN 抖动。第一版脚本就是这么写的，结果导出只剩 358 条（应为 369），当场露馅。

所以规则定成：

- **清单归属是基准**：在册 → `ok`；只有"明确的剔除记录（带内容级理由）"或人工裁决才能改它；
- **实测只进 `obs[]`**，并单独给一个 `last_obs`；最近一次失败会在 `notes` 里留一句"清单仍在册，待复测"，但不自动推翻；
- **不在册的源**，才由观测推导 `fail` / `candidate`。

这样既满足了"每次发版校验存量源"，又不会因为一次抖动把好源踢掉。

---

## 6. 迁移结果与校验

| 项目 | 数值 |
|---|---|
| 总记录 | 539（432 在册 + 107 已下线） |
| 频道 | 118（107 台两出口都在册，11 台仅香港） |
| 在册线路 | 香港 369 / 大陆 371（与 v6 完全一致） |
| 两出口同时在册 | 308；香港独有 61；大陆独有 63 |
| 单出口剔除 | 香港 6 / 大陆 84 |
| 其中疑似只是连通性问题、建议复测 | 香港 4 / 大陆 27 |
| 该出口完全未测 | 香港 56 / 大陆 54 |
| 内容判断 | 已判定 375（其中 248 中置信、**127 低置信待复核**）/ 待判定 57 |
| 实测观测总数 | 1021 条（468 条源有观测） |
| 已下线原因分布 | 语种不符 32、静态/彩条 13、死链 10、错台 7、无视频 1、原因待补 44 |

**校验**：`export` 出来的香港 369 条与大陆 371 条，与 v6 两份文件逐行比对（台标 URL 做百分号解码后比较）**完全一致，顺序也一致**。所以这次迁移是纯结构性的，没有偷偷改动任何一条线路的取舍。

那 127 条"低置信"的来源是早期批量轮：当时判了 `ok`，但三帧灰度差 < 3（几乎同一张画面）。可能是静帧/循环，也可能是分片太短导致三帧取到同一时刻。它们都在 `content.confidence: "low"` 里挂着，随时可以挑出来重抓——这正是"判断可以反复、结论逐步稳定"的用法。

---

## 7. 以后每一轮怎么迭代（命令级别）

```bash
# 1) 看现状
python3 iptv_catalog.py status --catalog IPTV源目录.json

# 2) 列出待办（哪个出口没测 / 内容没判 / 剔除但疑似只是抖动）
python3 iptv_catalog.py todo --catalog IPTV源目录.json --egress cn --kind connectivity
python3 iptv_catalog.py todo --catalog IPTV源目录.json --egress cn --kind content

# 3) 抓帧（Mac 香港出口 / 云主机大陆出口），结果写回 obs —— 下一版脚本会支持 update 子命令
# 4) 导出并校验
python3 iptv_catalog.py export --catalog IPTV源目录.json --egress hk --out 香港.m3u
python3 iptv_catalog.py export --catalog IPTV源目录.json --egress cn --out 大陆.m3u
python3 iptv_catalog.py verify --ref 香港可用IPTV源-全量-v6.m3u --gen 香港.m3u
```

新增一个源 = 往 `sources[]` 追加一条（给 `channel`、`rank` 留空即可），下一轮抓帧自然补齐 `obs` 与 `content`。
下线一个源 = 把 `state` 改 `retired` 并写 `drop`；**不要删记录**。
某个出口拿不到 = 只写 `tests[出口].excluded`，别的出口不动。

---

## 8. 已知缺口（需要你知道，不是我藏着）

1. **大陆侧观测丢了大半**。云主机 `/tmp` 被清空过两次，`cap_cnmiss`（24 条）、`cap_audit_cn`（51 条）、`cap_v5chk`（4 条）都随目录消失了，只剩 `cap_star2cn`（6 条）已回填。所以现在 `tests.cn` 里的观测远少于香港。**这恰恰是这套 JSON 存在的理由**：观测一旦写进 JSON，就不再依赖某台机器的临时目录。
2. **127 条低置信内容判断**待重抓（见第 6 节）。
3. **时延 / 下载速率 / 自动重排还没做**。`obs` 里已经能放字段，但抓帧脚本目前不测速；"多源每天按时延+速度+可靠性重排"仍是未实现项。
4. `content_overrides` / `disputes[]` 结构已设计，尚未写入实际数据（当前冲突用 `notes` 文字表达）。

---

## 9. 我建议的下一步（你点头我就做）

1. **用这批待办做一次大陆侧复测**：27 条"疑似只是抖动"的剔除 + 54 条未测，在云主机上跑一轮，把 `tests.cn.obs` 补厚，看有没有像 BBC Earth 那样的误杀可以恢复。
2. **重抓 127 条低置信**，把 `confidence` 从 low 提到 medium，顺便把静帧/循环的彻底剔掉。
3. **加 `update` 与 `measure` 两个子命令**：抓帧结果直接回写 JSON（含 ttfb、平均码率），并支持按出口重排 `rank`。
4. 之后每发一版，只改 JSON，m3u 与两份 report 都由脚本产出（report 退化成"本次变更摘要"，不再是独立真相）。

---

## 10. 政策层（2027-01-02 追加，catalog_version 4）

从这版开始，两条口径不再写在说明文档里靠人记，而是作为字段存进 `meta.policies`，任何脚本、任何版本都读同一处。

### 10.1 语种口径：按整台判，不按单条节目判

```json
"language_allow": ["zh", "yue", "en"],
"language_rule": "按整台判：整台音频语种非中文/粤语/英语 → 排除（code=wrong_language）；仅个别节目为外语内容 → 保留"
```

- **排除**：外语配音版（如 `*_hun` 匈牙利语版）、外语原生台。判定写 `tests[egress].excluded=true` + `code=wrong_language`，并写 `reason_text`；记录不删除，随时可 `exclude --undo` 或重新 `restore`。
- **保留**：频道本身是中文/粤语/英语台，只是这一档节目是外语（外语广告、外语纪录片、外语颁奖礼）。这类只在 `content.note` 记画面内容，不改判定。
- 一个频道是否还有别的语种版本，用**同主机、同频道路径对照**判断（例：`bbce_hun` 与 `test_bbc_eartch_hevc` 并列 → 前者是匈牙利语版，后者是英文原声版），这样剔除某条语种版本时不会连累同频道的其他线路。

### 10.2 地点口径：只到城市

```json
"location_policy": "地点只记到城市级（香港 / 大陆），不记录运营商、ASN、公网 IP、具体接入点或\"家\"等更细信息"
```

- `meta.egresses` 只保留 `name`（香港 / 大陆）、`probe`（本机 / 云主机）、`city`（北京）。
- 禁止写入：运营商名、ASN、公网 IP、接入点、住址级信息，以及任何住宅接入类字样（「家」字开头的出口描述）。
- 频道名与节目描述里的"家"（国家地理、家居购物广告等）不属于地理信息，保留。
- 这份 JSON 是要长期流传的核心资产，脱敏写在源头，导出的 m3u 与所有说明文档自然都干净。
