#!/usr/bin/env python3
"""按 iptv-sources/policy.json 对指定地区源库执行命名规范化、tvg_id 补齐、语种策略、URL 清洗与去重。

用法：
  python3 iptv-sources/scripts/tidy_sources.py --region hk --sync-asset
"""

import argparse
import json
import os
from collections import Counter

from check_sources import (
    is_blocked_url,
    load_policy,
    region_dir,
    sanitize_url,
    sort_channels,
    write_playlists,
)


def tidy_region(region_id, sync_asset=False):
    policy = load_policy()
    src_json = os.path.join(region_dir(region_id), "sources.json")
    with open(src_json, encoding="utf-8") as f:
        lib = json.load(f)

    group_rename = policy.get("group_rename", {})
    ch_rename = policy.get("channel_rename", {})
    tvg_id_map = policy.get("tvg_id_map", {})
    drop_channels = set(policy.get("drop_channels", []))
    lang_by_group = policy.get("language_by_group", {})
    lang_by_channel = policy.get("language_by_channel", {})
    en_hosts = policy.get("trusted_english_hosts", [])

    # 脱敏：移除旧版源库可能残留的个人公网出口 IP 字段
    if "measured_from" in lib:
        mf = lib.pop("measured_from")
        lib.setdefault("region", {})
        lib["region"].setdefault("id", region_id)
        lib["region"].setdefault("name", mf.get("city", region_id))
        lib["region"].setdefault("isp_note", mf.get("note", ""))
    lib.get("region", {}).pop("isp_out_ip", None)
    lib["schema"] = "iptv-source-pool/2"

    kept = []
    removed_sources = []
    dropped_channels = []

    for c in lib.get("channels", []):
        grp = group_rename.get(c.get("group", "其他"), c.get("group", "其他"))
        name = ch_rename.get(c["name"], c["name"])
        if name in drop_channels:
            dropped_channels.append(name)
            continue

        c["group"] = grp
        c["name"] = name
        c["tvg_id"] = tvg_id_map.get(name, c.get("tvg_id", ""))
        c["language"] = lang_by_channel.get(name, lang_by_group.get(grp, c.get("language", "")))

        seen_urls = set()
        clean_sources = []
        for s in c.get("sources", []):
            u = sanitize_url(s.get("url", ""))
            if not u or u in seen_urls:
                continue
            if is_blocked_url(u, policy):
                removed_sources.append((name, u, "blocked_domain_or_audio_only"))
                continue
            if grp == "国际" and en_hosts and not any(h in u for h in en_hosts):
                removed_sources.append((name, u, "untrusted_intl_host"))
                continue
            seen_urls.add(u)
            s["url"] = u
            s.setdefault("audio_only", False)
            clean_sources.append(s)

        if not clean_sources:
            dropped_channels.append(f"{name} (无剩余视频源)")
            continue

        clean_sources.sort(key=lambda s: (-s.get("score", 0.0), 0 if s.get("verified") else 1))
        live = [s for s in clean_sources if s.get("ok") and not s.get("audio_only") and s.get("score", 0.0) > 0]
        c["sources"] = clean_sources
        c["primary"] = live[0]["url"] if live else None
        c["source_count"] = len(live)
        kept.append(c)

    lib["channels"] = sort_channels(kept, policy)
    names = [c["name"] for c in lib["channels"]]
    assert len(names) == len(set(names)), f"存在重名频道: {[n for n in names if names.count(n) > 1]}"

    with open(src_json, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lib, f, ensure_ascii=False, indent=1)
        f.write("\n")

    live_ch, live_u, synced = write_playlists(lib, region_id, policy, sync_asset=sync_asset)
    print(f"[{region_id}] 整理完成：{len(lib['channels'])} 个频道（可用 {live_ch} 台 / {live_u} 条视频源）")
    if dropped_channels:
        print(f"  移除频道：{', '.join(dropped_channels)}")
    if removed_sources:
        print(f"  过滤异常/广播/非白名单源 {len(removed_sources)} 条：")
        for n, u, why in removed_sources:
            print(f"    - {n}: ({why}) {u}")
    print("  分组分布：", dict(Counter(c["group"] for c in lib["channels"])))
    print("  语种分布：", dict(Counter(c.get("language", "") for c in lib["channels"])))
    if synced:
        print(f"  已同步至 App 内置源：{synced}")


def main():
    ap = argparse.ArgumentParser(description="Tidy IPTV source pool by shared policy")
    ap.add_argument("--region", default="hk", help="地区 ID（默认 hk）")
    ap.add_argument("--sync-asset", action="store_true", help="同步多源 M3U 到 App assets")
    args = ap.parse_args()
    tidy_region(args.region, sync_asset=args.sync_asset)


if __name__ == "__main__":
    main()
