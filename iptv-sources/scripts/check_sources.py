#!/usr/bin/env python3
"""Multi-region IPTV source quality scanner & playlist generator.

仅依赖 Python 3 标准库 + curl，无需额外 pip 包。

核心特性：
1. 按地区隔离源库与扫描结论（iptv-sources/regions/<region>/sources.json），
   互不污染，方便后续扩展不同地区（如 hk、cn-bj、us-west 等）。
2. 首轮 4 并发探测 + 失败条目串行慢补测（间隔 2s），避免 CDN 限流误判死源。
3. 内置纯 Python MPEG-TS PAT/PMT 视频轨检测 + ADTS/ID3 音频检测 + 黑名单过滤，
   自动拦截伪装成电视频道的纯音频广播流（如 cnr.cn / qingting.fm）。
4. 输出与 mytv-android 完全兼容的多源 M3U（#EXTM3U x-tvg-url 头部、干净台名自动合并多线路）
   和单源最优 M3U；支持 --sync-asset 直接同步到 App 内置 assets。

常用命令：
  python3 iptv-sources/scripts/check_sources.py --region hk --sync-asset
  python3 iptv-sources/scripts/check_sources.py --region hk --dry-run
  python3 iptv-sources/scripts/check_sources.py --region hk --only 香港
  python3 iptv-sources/scripts/check_sources.py --region hk --regen-only --sync-asset
  python3 iptv-sources/scripts/check_sources.py --init-region cn-bj --name "北京" --from-region hk
"""

import argparse
import concurrent.futures
import copy
import json
import os
import subprocess
import sys
import time
import urllib.parse

SCRIPTS_DIR = os.path.dirname(os.path.abspath(__file__))
IPTV_ROOT = os.path.dirname(SCRIPTS_DIR)
REPO_ROOT = os.path.dirname(IPTV_ROOT)
POLICY_PATH = os.path.join(IPTV_ROOT, "policy.json")
REGIONS_DIR = os.path.join(IPTV_ROOT, "regions")

ATTEMPTS = 2
SEG_BYTES = 262144  # 256 KB 足以覆盖 MPEG-TS PAT/PMT 并测准瞬时吞吐
TIMEOUT = 12
MIN_KBPS = 350
WINDOW = 7
SWITCH_MARGIN = 8
UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"

VIDEO_STREAM_TYPES = {
    0x01,  # MPEG-1 video
    0x02,  # MPEG-2 video
    0x10,  # MPEG-4 Part 2 video
    0x1B,  # H.264 / AVC
    0x24,  # H.265 / HEVC
    0x42,  # AVS video
    0xD2,  # AVS2 video
}
AUDIO_STREAM_TYPES = {
    0x03,  # MPEG-1 audio
    0x04,  # MPEG-2 audio
    0x0F,  # AAC ADTS
    0x11,  # AAC LATM
    0x81,  # AC-3
    0x87,  # E-AC-3
}


def load_policy():
    with open(POLICY_PATH, encoding="utf-8") as f:
        return json.load(f)


def region_dir(region_id):
    return os.path.join(REGIONS_DIR, region_id)


def sanitize_url(url):
    u = (url or "").strip()
    u = u.replace("&amp%3B", "&").replace("&amp;", "&")
    if ";http" in u:
        u = u.split(";http", 1)[0].strip()
    return u


def is_blocked_url(url, policy):
    lower = url.lower()
    return any(sub.lower() in lower for sub in policy.get("blocked_url_substrings", []))


def detect_media_tracks(data):
    """检测分片头部是否包含视频轨。返回 ('video' | 'audio_only' | 'unknown', detail_list)."""
    if not data or len(data) < 16:
        return "unknown", []

    # 裸 AAC ADTS 或 ID3 音频流
    if data[0] == 0xFF and (data[1] & 0xF0) == 0xF0:
        return "audio_only", ["RAW-AAC-ADTS"]
    if data[:3] == b"ID3":
        return "audio_only", ["ID3-AUDIO"]

    # fMP4 / ISO-BMFF（HLS CMAF）
    if len(data) >= 12 and data[4:8] in (b"ftyp", b"styp", b"moof", b"moov"):
        if any(tag in data for tag in (b"avc1", b"hev1", b"hvc1", b"vp09", b"av01", b"vide")):
            return "video", ["fMP4-video"]
        if any(tag in data for tag in (b"mp4a", b"soun", b"ec-3", b"ac-3")):
            return "audio_only", ["fMP4-audio"]
        return "unknown", ["fMP4"]

    # MPEG-TS PAT/PMT 解析
    pmt_pids = set()
    stypes = set()
    idx = data.find(b"\x47")
    limit = len(data)
    while idx != -1 and idx + 188 <= limit:
        if data[idx] != 0x47:
            idx = data.find(b"\x47", idx + 1)
            continue
        pkt = data[idx : idx + 188]
        pusi = (pkt[1] >> 6) & 1
        pid = ((pkt[1] & 0x1F) << 8) | pkt[2]
        afc = (pkt[3] >> 4) & 3
        pos = 4
        if afc in (2, 3):
            pos += 1 + pkt[4]
        if pusi and pos < 188:
            ptr = pkt[pos]
            pos += 1 + ptr
            if pid == 0 and pos + 8 < 188 and pkt[pos] == 0x00:
                sec_len = ((pkt[pos + 1] & 0x0F) << 8) | pkt[pos + 2]
                end = min(188, pos + 3 + sec_len - 4)
                p = pos + 8
                while p + 4 <= end:
                    prog = (pkt[p] << 8) | pkt[p + 1]
                    mpid = ((pkt[p + 2] & 0x1F) << 8) | pkt[p + 3]
                    if prog != 0:
                        pmt_pids.add(mpid)
                    p += 4
            elif pid in pmt_pids and pos + 12 < 188 and pkt[pos] == 0x02:
                sec_len = ((pkt[pos + 1] & 0x0F) << 8) | pkt[pos + 2]
                prog_info_len = ((pkt[pos + 10] & 0x0F) << 8) | pkt[pos + 11]
                end = min(188, pos + 3 + sec_len - 4)
                p = pos + 12 + prog_info_len
                while p + 5 <= end:
                    stypes.add(pkt[p])
                    es_info_len = ((pkt[p + 3] & 0x0F) << 8) | pkt[p + 4]
                    p += 5 + es_info_len
        idx += 188

    if not stypes:
        return "unknown", []
    has_video = any(t in VIDEO_STREAM_TYPES for t in stypes)
    has_audio = any(t in AUDIO_STREAM_TYPES for t in stypes)
    labels = sorted(f"0x{t:02x}" for t in stypes)
    if has_video:
        return "video", labels
    if has_audio:
        return "audio_only", labels
    return "unknown", labels


def grab_text(url, timeout=TIMEOUT):
    p = subprocess.run(
        ["curl", "-s", "-L", "--max-time", str(timeout), "-A", UA, "-w", "\n__FINAL_URL__:%{url_effective}", url],
        capture_output=True,
    )
    raw = p.stdout.decode("utf-8", "ignore")
    marker = "\n__FINAL_URL__:"
    if marker in raw:
        body, final_url = raw.rsplit(marker, 1)
        return body, final_url.strip() or url
    return raw, url


def pick_best_variant(master_body, base_url):
    """Master playlist 里优先选高码率视频流（跳过仅含 AUDIO 的变体）。"""
    lines = [l.strip() for l in master_body.splitlines() if l.strip()]
    best_bw = -1
    best_url = None
    i = 0
    while i < len(lines):
        if lines[i].startswith("#EXT-X-STREAM-INF"):
            info = lines[i]
            bw = 0
            for part in info.split(","):
                if "BANDWIDTH=" in part:
                    try:
                        bw = int(part.split("BANDWIDTH=", 1)[1].strip().strip('"'))
                    except ValueError:
                        bw = 0
            # 查找下一条非注释行
            j = i + 1
            while j < len(lines) and lines[j].startswith("#"):
                j += 1
            if j < len(lines):
                cand = urllib.parse.urljoin(base_url, lines[j])
                if bw > best_bw:
                    best_bw = bw
                    best_url = cand
            i = j + 1
        else:
            i += 1
    return best_url


def probe_segment(seg_url, check_video=True):
    """拉取单个分片前 SEG_BYTES 字节到内存，返回 (ok, ttfb_s, kbps, media_kind)."""
    marker = b"\n__CURL_STATS__:"
    p = subprocess.run(
        [
            "curl",
            "-s",
            "-L",
            "-r",
            f"0-{SEG_BYTES - 1}",
            "--max-time",
            str(TIMEOUT),
            "-A",
            UA,
            "-w",
            "\n__CURL_STATS__:%{size_download} %{time_total} %{time_starttransfer}",
            seg_url,
        ],
        capture_output=True,
    )
    out = p.stdout
    pos = out.rfind(marker)
    if pos == -1:
        return False, 0.0, 0.0, "unknown"
    payload = out[:pos]
    stats = out[pos + len(marker) :].decode("utf-8", "ignore").strip().split()
    if len(stats) != 3:
        return False, 0.0, 0.0, "unknown"
    size_dl, total_t, ttfb = float(stats[0]), float(stats[1]), float(stats[2])
    if total_t <= 0 or size_dl < 1024:
        return False, 0.0, 0.0, "unknown"
    kbps = size_dl * 8.0 / total_t / 1000.0
    media_kind = "unknown"
    if check_video:
        media_kind, _ = detect_media_tracks(payload)
    return True, ttfb, kbps, media_kind


def probe_url(url, policy, check_video=True):
    """返回 dict: {ok, ttfb, kbps, audio_only, reason}."""
    clean = sanitize_url(url)
    if is_blocked_url(clean, policy):
        return {"ok": False, "ttfb": 0.0, "kbps": 0.0, "audio_only": True, "reason": "blocked_domain"}

    body, final_url = grab_text(clean)
    if "#EXTM3U" not in body:
        return {"ok": False, "ttfb": 0.0, "kbps": 0.0, "audio_only": False, "reason": "not_m3u8"}

    base = final_url
    cur_body = body
    for _ in range(2):
        if "#EXT-X-STREAM-INF" in cur_body:
            nxt = pick_best_variant(cur_body, base)
            if not nxt:
                return {"ok": False, "ttfb": 0.0, "kbps": 0.0, "audio_only": False, "reason": "empty_master"}
            cur_body, base = grab_text(nxt)
            if "#EXTM3U" not in cur_body:
                return {"ok": False, "ttfb": 0.0, "kbps": 0.0, "audio_only": False, "reason": "variant_not_m3u8"}
        else:
            break

    segs = [l.strip() for l in cur_body.splitlines() if l.strip() and not l.startswith("#")]
    if not segs:
        return {"ok": False, "ttfb": 0.0, "kbps": 0.0, "audio_only": False, "reason": "no_segments"}

    ok_count = 0
    tts = []
    kps = []
    audio_only_hits = 0
    video_hits = 0

    for attempt in range(ATTEMPTS):
        pick = segs[len(segs) // 2] if len(segs) > 2 else segs[0]
        seg_url = urllib.parse.urljoin(base, pick)
        ok, ttfb, kbps, media_kind = probe_segment(seg_url, check_video=(check_video and attempt == 0))
        if ok:
            ok_count += 1
            tts.append(ttfb)
            kps.append(kbps)
            if media_kind == "audio_only":
                audio_only_hits += 1
            elif media_kind == "video":
                video_hits += 1

    if not ok_count:
        return {"ok": False, "ttfb": 0.0, "kbps": 0.0, "audio_only": False, "reason": "segment_failed"}
    if check_video and audio_only_hits > 0 and video_hits == 0:
        return {
            "ok": False,
            "ttfb": sum(tts) / len(tts),
            "kbps": sum(kps) / len(kps),
            "audio_only": True,
            "reason": "audio_only",
        }
    return {
        "ok": True,
        "ttfb": sum(tts) / len(tts),
        "kbps": sum(kps) / len(kps),
        "audio_only": False,
        "reason": "ok",
    }


def quality_score(rel, ttfb, kbps):
    r = max(0.0, min(1.0, rel))
    l = 1.0 - max(0.0, min(1.0, ttfb / 3.0))
    t = max(0.0, min(1.0, kbps / 4000.0))
    return round(100.0 * (0.45 * r + 0.30 * l + 0.25 * t), 1)


def sort_channels(channels, policy):
    group_order = policy.get("group_order", [])
    ch_orders = policy.get("channel_order", {})

    def key_fn(pair):
        idx, c = pair
        g = c.get("group", "其他")
        g_rank = group_order.index(g) if g in group_order else 99
        c_order = ch_orders.get(g)
        c_rank = c_order.index(c["name"]) if c_order and c["name"] in c_order else 1000 + idx
        return (g_rank, c_rank, idx)

    return [c for _, c in sorted(enumerate(channels), key=key_fn)]


def write_playlists(lib, region_id, policy, sync_asset=False):
    rdir = region_dir(region_id)
    multi_path = os.path.join(rdir, "playlist-multi.m3u")
    best_path = os.path.join(rdir, "playlist-best.m3u")

    epg = lib.get("epg_url") or policy.get("default_epg_url", "https://live.fanmingming.com/e.xml")
    region_name = lib.get("region", {}).get("name", region_id)
    chans = sort_channels(lib["channels"], policy)

    header_comment = f"# Region: {region_id} ({region_name}) | Generated: {lib.get('generated', '')} | Multi-line merged by channel name"
    multi_out = [f'#EXTM3U x-tvg-url="{epg}"', header_comment]
    best_out = [f'#EXTM3U x-tvg-url="{epg}"', header_comment]

    live_channels = 0
    live_urls = 0
    for c in chans:
        seen_urls = set()
        valid_sources = []
        for s in c.get("sources", []):
            if not s.get("ok") or s.get("audio_only"):
                continue
            u = sanitize_url(s["url"])
            if not u or is_blocked_url(u, policy) or u in seen_urls:
                continue
            seen_urls.add(u)
            valid_sources.append(u)
        if not valid_sources:
            continue
        live_channels += 1
        tvg_id = c.get("tvg_id", "")
        logo = c.get("logo", "")
        group = c.get("group", "其他")
        name = c["name"]
        extinf = f'#EXTINF:-1 tvg-id="{tvg_id}" tvg-logo="{logo}" group-title="{group}",{name}'
        for idx, u in enumerate(valid_sources):
            multi_out.append(extinf)
            multi_out.append(u)
            live_urls += 1
            if idx == 0:
                best_out.append(extinf)
                best_out.append(u)

    multi_text = "\n".join(multi_out) + "\n"
    best_text = "\n".join(best_out) + "\n"
    with open(multi_path, "w", encoding="utf-8", newline="\n") as f:
        f.write(multi_text)
    with open(best_path, "w", encoding="utf-8", newline="\n") as f:
        f.write(best_text)

    synced_target = None
    if sync_asset:
        rel_target = policy.get("region_asset_targets", {}).get(region_id)
        if rel_target:
            abs_target = os.path.join(REPO_ROOT, rel_target)
            os.makedirs(os.path.dirname(abs_target), exist_ok=True)
            with open(abs_target, "w", encoding="utf-8", newline="\n") as f:
                f.write(multi_text)
            synced_target = abs_target
    return live_channels, live_urls, synced_target


def init_region(region_id, region_name, from_region, isp_note):
    dst_dir = region_dir(region_id)
    dst_json = os.path.join(dst_dir, "sources.json")
    if os.path.exists(dst_json):
        raise SystemExit(f"地区 {region_id} 已存在：{dst_json}")
    os.makedirs(dst_dir, exist_ok=True)

    policy = load_policy()
    if from_region:
        src_json = os.path.join(region_dir(from_region), "sources.json")
        with open(src_json, encoding="utf-8") as f:
            base = json.load(f)
        channels = copy.deepcopy(base["channels"])
        for c in channels:
            c["primary"] = None
            c["source_count"] = 0
            for s in c["sources"]:
                s["score"] = 0.0
                s["reliability"] = 0.0
                s["ttfb_ms"] = 0
                s["bitrate_kbps"] = 0
                s["ok"] = False
                s["audio_only"] = False
                s["history"] = []
                s["last_check"] = ""
    else:
        channels = []

    lib = {
        "schema": "iptv-source-pool/2",
        "generated": time.strftime("%Y-%m-%dT%H:%M:%S%z"),
        "region": {
            "id": region_id,
            "name": region_name or region_id,
            "isp_note": isp_note or "",
        },
        "weights": {"reliability": 0.45, "latency": 0.30, "bitrate": 0.25},
        "ranking_formula": {
            "reliability": "成功次数/尝试次数（0~1）",
            "latency": "1 - clamp(首包秒数/3.0, 0, 1)",
            "bitrate": "clamp(kbps/4000, 0, 1)",
            "score": "100*(0.45*R + 0.30*L + 0.25*T)",
            "check_interval_hours": 24,
            "switch_rule": "分数差 <8 时保持当前源，避免频繁切台抖动",
        },
        "playback": {
            "user_agent": UA,
            "follow_redirects": True,
            "read_master_playlist_depth": 2,
        },
        "epg_url": policy.get("default_epg_url", "https://live.fanmingming.com/e.xml"),
        "channels": channels,
    }
    with open(dst_json, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lib, f, ensure_ascii=False, indent=1)
        f.write("\n")
    print(f"已初始化地区 [{region_id}] ({region_name})：{dst_json}（{len(channels)} 个频道模板）")


def run_region_check(region_id, args, policy):
    src_json = os.path.join(region_dir(region_id), "sources.json")
    if not os.path.exists(src_json):
        raise SystemExit(f"找不到地区源库：{src_json}")

    with open(src_json, encoding="utf-8") as f:
        lib = json.load(f)

    if args.regen_only:
        live_ch, live_u, synced = write_playlists(lib, region_id, policy, sync_asset=args.sync_asset)
        print(f"[{region_id}] 仅重新生成 M3U：{live_ch} 个可用频道 / {live_u} 条可用视频源")
        if synced:
            print(f"[{region_id}] 已同步至 App 内置源：{synced}")
        return

    jobs = []
    for c in lib["channels"]:
        if args.only and c.get("group") != args.only:
            continue
        for s in c.get("sources", []):
            s["url"] = sanitize_url(s["url"])
            jobs.append((c["name"], s))

    print(f"[{region_id}] 待检 {len(jobs)} 条源 / {len(lib['channels'])} 个台", flush=True)
    t0 = time.time()
    check_video = not args.no_video_check
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as ex:
        res = list(ex.map(lambda j: (j[0], j[1], probe_url(j[1]["url"], policy, check_video=check_video)), jobs))

    flaky = [
        (n, s)
        for n, s, r in res
        if not (r["ok"] and r["kbps"] >= MIN_KBPS) and not r["audio_only"] and r["reason"] != "blocked_domain"
    ]
    if flaky:
        print(f"[{region_id}] 首轮失败 {len(flaky)} 条，串行补测（间隔 2s 避开限流）…", flush=True)
        retry = {}
        for _, s in flaky:
            time.sleep(2)
            retry[s["url"]] = probe_url(s["url"], policy, check_video=check_video)
        res = [
            (n, s, retry.get(s["url"], r)) if (not (r["ok"] and r["kbps"] >= MIN_KBPS) and s["url"] in retry) else (n, s, r)
            for n, s, r in res
        ]
    print(f"[{region_id}] 探测完成，用时 {time.time() - t0:.0f}s", flush=True)

    now = time.strftime("%Y-%m-%d %H:%M:%S")
    dead, audio_only_list, zero_channels = [], [], []
    for name, s, r in res:
        hist = s.setdefault("history", [])
        ok_video = bool(r["ok"] and r["kbps"] >= MIN_KBPS and not r["audio_only"])
        hist.append(1 if ok_video else 0)
        s["history"] = hist[-WINDOW:]
        s["ok"] = ok_video
        s["audio_only"] = bool(r["audio_only"])
        s["last_check"] = now
        if ok_video:
            s["ttfb_ms"] = int(r["ttfb"] * 1000)
            s["bitrate_kbps"] = int(r["kbps"])
            rel = sum(s["history"]) / len(s["history"])
            s["reliability"] = round(rel, 2)
            s["score"] = quality_score(rel, r["ttfb"], r["kbps"])
        else:
            s["score"] = 0.0
            s["reliability"] = round(sum(s["history"]) / len(s["history"]), 2)
            if r["audio_only"]:
                audio_only_list.append((name, s["url"], r["reason"]))
            else:
                dead.append((name, s["url"], r["reason"]))

    for c in lib["channels"]:
        old_primary = c.get("primary")
        old_primary_score = next((s["score"] for s in c["sources"] if s["url"] == old_primary and s.get("ok")), None)
        c["sources"].sort(key=lambda s: (-s.get("score", 0.0), 0 if s.get("verified") else 1))
        live = [s for s in c["sources"] if s.get("ok") and not s.get("audio_only") and s.get("score", 0.0) > 0]
        if live and old_primary_score is not None and live[0]["url"] != old_primary:
            if live[0]["score"] - old_primary_score < SWITCH_MARGIN:
                # 滞回保护：分差 < SWITCH_MARGIN 保持旧主源在第一位
                idx = next((i for i, s in enumerate(c["sources"]) if s["url"] == old_primary), None)
                if idx is not None:
                    c["sources"].insert(0, c["sources"].pop(idx))
                    live = [s for s in c["sources"] if s.get("ok") and not s.get("audio_only") and s.get("score", 0.0) > 0]
        c["primary"] = live[0]["url"] if live else None
        c["source_count"] = len(live)
        if not c["primary"]:
            zero_channels.append(c["name"])

    lib["generated"] = time.strftime("%Y-%m-%dT%H:%M:%S%z")

    print(f"\n[{region_id}] 掉线源 {len(dead)} 条，纯音频/黑名单拦截 {len(audio_only_list)} 条")
    for n, u, why in audio_only_list:
        print(f"  [AUDIO/BLOCK] {n:<16s} ({why}) {u}")
    for n, u, why in dead[:20]:
        print(f"  [DEAD]        {n:<16s} ({why}) {u}")
    if len(dead) > 20:
        print(f"  ... 另有 {len(dead) - 20} 条掉线源")
    if zero_channels:
        print(f"\n[{region_id}] 全源失效频道（{len(zero_channels)}）：" + "、".join(zero_channels))

    probed_ok = sum(1 for _, s, _ in res if s.get("ok") and not s.get("audio_only"))
    live_total = sum(1 for c in lib["channels"] for s in c["sources"] if s.get("ok") and not s.get("audio_only"))
    multi_total = sum(1 for c in lib["channels"] if c.get("source_count", 0) >= 2)
    print(f"[{region_id}] 本次可用 {probed_ok}/{len(jobs)} 条（全库可用 {live_total} 条，多源台 {multi_total}/{len(lib['channels'])}）")

    if args.dry_run:
        print(f"[{region_id}] （--dry-run，未写文件）")
        return

    with open(src_json, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lib, f, ensure_ascii=False, indent=1)
        f.write("\n")
    live_ch, live_u, synced = write_playlists(lib, region_id, policy, sync_asset=args.sync_asset)
    print(f"[{region_id}] 已更新 sources.json / playlist-multi.m3u / playlist-best.m3u（{live_ch} 台 / {live_u} 路）")
    if synced:
        print(f"[{region_id}] 已同步至 App 内置源：{synced}")


def main():
    ap = argparse.ArgumentParser(description="Multi-region IPTV source quality scanner")
    ap.add_argument("--region", default="hk", help="地区 ID（默认 hk）")
    ap.add_argument("--all-regions", action="store_true", help="扫描 regions/ 下所有地区")
    ap.add_argument("--only", default=None, help="只测指定分组（如 央视 / 香港）")
    ap.add_argument("--dry-run", action="store_true", help="只输出报告，不修改文件")
    ap.add_argument("--regen-only", action="store_true", help="不发网络请求，直接按现有 sources.json 重新生成 M3U")
    ap.add_argument("--sync-asset", action="store_true", help="将多源 M3U 同步到 policy.json 对应的 App assets 文件")
    ap.add_argument("--no-video-check", action="store_true", help="跳过 MPEG-TS/fMP4 视频轨校验")
    ap.add_argument("--init-region", default=None, help="初始化一个新地区 ID（如 cn-bj / us-west）")
    ap.add_argument("--name", default=None, help="新地区中文名（配合 --init-region）")
    ap.add_argument("--from-region", default="hk", help="初始化新地区时复制哪个地区的频道模板（默认 hk）")
    ap.add_argument("--isp-note", default="", help="新地区网络出口备注（勿填个人公网 IP）")
    args = ap.parse_args()

    if args.init_region:
        init_region(args.init_region, args.name, args.from_region, args.isp_note)
        return

    policy = load_policy()
    if args.all_regions:
        regions = sorted(
            d for d in os.listdir(REGIONS_DIR) if os.path.isfile(os.path.join(REGIONS_DIR, d, "sources.json"))
        )
    else:
        regions = [args.region]

    for r in regions:
        run_region_check(r, args, policy)


if __name__ == "__main__":
    main()
