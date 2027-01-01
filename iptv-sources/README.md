# IPTV 源库与多地区质检工具（`iptv-sources`）

本目录沉淀了 IPTV 直播源的**跨地区规则、自动化质检脚本、分地区源库与逐台调研报告**，用于持续维护本仓库 App 的内置源（如 [hk_iptv.m3u](../tv/src/main/assets/hk_iptv.m3u)）。

## 目录结构

```text
iptv-sources/
├── README.md                     # 本说明文档
├── policy.json                   # 跨地区共享策略：分组顺序、台名/tvg_id 规范、语种规则、黑/白名单
├── scripts/
│   ├── check_sources.py          # 质检探测 + MPEG-TS 视频轨校验 + 重排 + M3U 生成/同步
│   └── tidy_sources.py           # 按 policy.json 执行命名规范、去重、URL 清洗与语种过滤
└── regions/
    └── hk/                       # 香港地区（未来新增地区如 cn-bj / sg / us-west 同构扩展）
        ├── sources.json          # 该地区唯一数据源（含历史成功率、时延、码率、死源保留待复测）
        ├── playlist-multi.m3u    # 多源 M3U（干净台名，mytv-android 自动合并为多线路）
        ├── playlist-best.m3u     # 单源最优 M3U（每台仅留第 1 路，兼容其他播放器）
        └── report.md             # 香港出口逐台调研与踩坑记录
```

## 常用操作

### 1. 在当前网络出口重新质检香港源，并同步到 App 内置源
```bash
python3 iptv-sources/scripts/check_sources.py --region hk --sync-asset
```

### 2. 只做预检不写文件 / 只测单个分组
```bash
python3 iptv-sources/scripts/check_sources.py --region hk --dry-run
python3 iptv-sources/scripts/check_sources.py --region hk --only 香港
```

### 3. 调整 `policy.json` 或手工增删 `sources.json` 后重排并同步 M3U（不发网络请求）
```bash
python3 iptv-sources/scripts/tidy_sources.py --region hk --sync-asset
```

### 4. 新增一个地区（例如北京 `cn-bj` 或美国 `us-west`）
```bash
# 从 hk 克隆频道模板（清空香港出口的历史测速，保留候选池）
python3 iptv-sources/scripts/check_sources.py \
  --init-region cn-bj \
  --name "北京" \
  --from-region hk \
  --isp-note "北京宽带出口（无 VPN）"

# 在目标地区网络下执行实测
python3 iptv-sources/scripts/check_sources.py --region cn-bj
```

## 关键设计与已规避的坑

1. **按地区隔离实测结果**：不同地区/宽带对 CDN 的可达性与时延差异极大（例如香港家宽直连大陆运营商内网 `tsfile` 几乎全灭，但可直连 `gitv`、`cztv`、`jdshipin` 与 BBC/Discovery 官方流）。所有测速、可用状态和输出 M3U 均归档在 `regions/<region>/` 下。
2. **自动拦截纯音频广播流（防黑屏有声）**：`check_sources.py` 在探测分片时会解析前 256 KB 的 **MPEG-TS PAT/PMT 视频轨**与 **AAC ADTS/ID3 音频头**，并结合 `policy.json` 的黑名单自动剔除误入的广播流（如 `satellitepull.cnr.cn` 央广电台、`ls.qingting.fm` 蜻蜓 FM）。
3. **防 CDN 限流误杀**：首轮并发严格限制为 4；失败条目间隔 2 秒串行补测一次才判失效，防止高并发触发源站限流。
4. **滞回防抖与死源保留**：新第一名与原主源分差 `< 8` 时保持旧主源不变；失效源标记 `ok: false` 留在 `sources.json` 中供后续复测复活。
5. **与 App 内置运行态评分协同**：静态质检负责给出各地区高质量初始候选池与顺序；App 安装后会在电视端后台零落盘持续观测真实播放时延、吞吐与卡顿，动态优化排序并自动隔离失效线路。
6. **隐私规范**：源库与报告中**禁止记录个人公网出口 IP 或本机绝对路径**。
