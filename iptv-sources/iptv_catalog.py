#!/usr/bin/env python3
"""
IPTV 源目录（catalog）：单一 JSON 作为唯一事实源，按出口导出 m3u。

核心约定
  · 一条 URL = 一条记录，永不删除；下线只把 state 置 retired / 出口置 excluded 并写理由。
  · 内容判断（有没有画面、分辨率、疑似哪个台）挂在记录上，与出口无关；同一出口多次判断不一致时进 disputes。
  · 每个出口各存一组观测（obs），可多轮追加，不覆盖历史。
  · m3u 是构建产物：export 时由 catalog 生成，不手改。

用法
  python3 iptv_catalog.py migrate --hk HK.m3u --cn CN.m3u --out catalog.json --reports *.report.json [--caps '/tmp/cap_*']
  python3 iptv_catalog.py export  --catalog catalog.json --egress hk --out HK.m3u
  python3 iptv_catalog.py verify  --catalog catalog.json --egress hk --ref HK.m3u
  python3 iptv_catalog.py status  --catalog catalog.json
  python3 iptv_catalog.py todo    --catalog catalog.json --egress cn --kind connectivity|content
"""
import argparse, glob, hashlib, json, os, re, sys
from datetime import datetime, timezone, timedelta
from urllib.parse import unquote

TZ = timezone(timedelta(hours=8))
NOW = lambda: datetime.now(TZ).strftime('%Y-%m-%dT%H:%M:%S+08:00')
TODAY = lambda: datetime.now(TZ).strftime('%Y-%m-%d')

CN_CAP_DIRS = {'cap_cnmiss', 'cap_star2cn', 'cap_v5chk', 'cap_audit_cn', 'cap_org', 'cap_cn',
               'cap_v7cn'}


def cap_egress(dirname):
    return 'cn' if dirname in CN_CAP_DIRS else 'hk'


REASON_CODES = {
    'dead': '连不通 / 取不到分片',
    'no_video': '无视频轨，或只有伴音/彩条',
    'static': '静态画面（停机页 / 静帧循环 / 预告板）',
    'wrong_channel': '错台（画面不是标注的频道）',
    'wrong_language': '语种不符（非中文 / 粤语 / 英语）',
    'empty': '频道整体无可用源',
    'weak': '可用但质量差，被更稳线路替代',
    'unknown': '原因待补',
}


def sid(url):
    return 's_' + hashlib.sha1(url.strip().encode('utf-8')).hexdigest()[:12]


def parse_m3u(path):
    ents, cur = [], None
    for line in open(path, encoding='utf-8'):
        line = line.rstrip('\n')
        if line.startswith('#EXTINF'):
            def g(k):
                m = re.search(k + r'="([^"]*)"', line)
                return m.group(1) if m else ''
            cur = {'name': line.rsplit(',', 1)[-1].strip(), 'group': g('group-title'),
                   'tvg_id': g('tvg-id'), 'logo': g('tvg-logo')}
        elif line.startswith('http') and cur:
            cur['url'] = line.strip()
            ents.append(cur)
            cur = None
    return ents


def guess_reason_code(t):
    t = t or ''
    if any(k in t for k in ('错台', '台标为', '实为', '不是该台')):
        return 'wrong_channel'
    if any(k in t for k in ('俄语', '法语', '西语', '西班牙语', '阿语', '阿拉伯', '土耳其语',
                            '匈牙利', '意大利语', '泰卢固', '冰岛', '芬兰')):
        return 'wrong_language'
    if any(k in t for k in ('静态', '彩条', '停机', '静帧', '预告板', '循环', '全绿')):
        return 'static'
    if any(k in t for k in ('无画面', '无台标', '黑屏', '无视频', '只有伴音', '广播伴音')):
        return 'no_video'
    if any(k in t for k in ('死链', '不通', '失败', '取不到', '0 字节', '空分片')):
        return 'dead'
    return 'unknown'


# ---------- 迁移 ----------

def collect_caps(patterns):
    """URL → [观测]，来自各抓帧目录的 cap.json。"""
    ev = {}
    for p in patterns:
        for f in sorted(glob.glob(os.path.join(p, 'cap.json'))):
            try:
                d = json.load(open(f, encoding='utf-8'))
            except Exception:
                continue
            src = os.path.basename(os.path.dirname(f))
            for r in d.get('results', []):
                u = (r.get('url') or '').strip()
                if not u:
                    continue
                ev.setdefault(u, []).append({
                    'at': TODAY(), 'src': src, 'ok': bool(r.get('ok')),
                    'note': (r.get('note') or '')[:80],
                    'mae': r.get('mae'), 'w': r.get('w'), 'h': r.get('h')})
    return ev


def collect_reports(paths):
    """→ (per_side_drops: {side:{url:(ver,why)}}, retired: [ {name,url,why,ver,side} ])"""
    per_side, seen = {'hk': {}, 'cn': {}}, []
    def vnum(v):
        return int(re.sub(r'\D', '', v) or 0)
    for f in paths:
        try:
            d = json.load(open(f, encoding='utf-8'))
        except Exception:
            continue
        base = os.path.basename(f)
        m = re.search(r'-(v\d)\.report', base)
        ver = m.group(1) if m else 'v?'
        side = 'hk' if '香港' in base else 'cn'
        for key, default_why in (('dropped', None), ('dead', '抓帧三轮均失败（判定死链）')):
            for item in d.get(key, []) or []:
                if isinstance(item, (list, tuple)):
                    name, url = item[0], item[1] if len(item) > 1 else ''
                    why = item[2] if len(item) > 2 else (default_why or '')
                elif isinstance(item, dict):
                    name = item.get('name') or item.get('channel') or ''
                    url = item.get('url') or ''
                    why = item.get('why') or item.get('reason') or item.get('evidence') or (default_why or '')
                else:
                    continue
                url = (url or '').strip()
                if not url:
                    continue
                old = per_side[side].get(url)
                if not old or vnum(ver) >= vnum(old[0]):
                    per_side[side][url] = (ver, why, name)
        for item in d.get('moved', []) or []:
            if isinstance(item, dict) and item.get('url'):
                seen.append(item)
    drops = {s: {u: v for u, v in per_side[s].items()} for s in per_side}
    return drops, seen


def recount(cat):
    """重算频道活源、频道状态与 meta.stats（migrate / retire 共用）。"""
    live = {}
    for s in cat['sources']:
        if s['state'] == 'active' and s['channel']:
            for eg in ('hk', 'cn'):
                t = s['tests'].get(eg) or {}
                if t.get('result') == 'ok' and not t.get('excluded'):
                    live.setdefault(s['channel'], set()).add(eg)
    for c in cat['channels']:
        c['egress_live'] = sorted(live.get(c['name'], []))
        c['state'] = 'active' if c['egress_live'] else 'empty'
    S = cat['sources']
    def cnt(f):
        return sum(1 for x in S if f(x))
    def ok(eg):
        return cnt(lambda x: x['state'] == 'active' and x['tests'][eg]['result'] == 'ok'
                   and not x['tests'][eg]['excluded'])
    st = cat['meta']['stats']
    st.update({
        'channels': len(cat['channels']),
        'channels_live': sum(1 for c in cat['channels'] if c['egress_live']),
        'sources': len(S),
        'active': cnt(lambda x: x['state'] == 'active'),
        'retired': cnt(lambda x: x['state'] == 'retired'),
        'content_known': cnt(lambda x: x['content'] and x['state'] == 'active'),
        'hk_ok': ok('hk'), 'cn_ok': ok('cn'),
        'hk_excluded': cnt(lambda x: x['tests']['hk']['excluded']),
        'cn_excluded': cnt(lambda x: x['tests']['cn']['excluded']),
        'hk_untested': cnt(lambda x: x['state'] == 'active' and x['tests']['hk']['result'] == 'unknown'),
        'cn_untested': cnt(lambda x: x['state'] == 'active' and x['tests']['cn']['result'] == 'unknown'),
        'hk_candidate': cnt(lambda x: x['state'] == 'active' and x['tests']['hk']['result'] == 'candidate'),
        'cn_candidate': cnt(lambda x: x['state'] == 'active' and x['tests']['cn']['result'] == 'candidate'),
    })
    return cat


def retire(args):
    cat = json.load(open(args.catalog, encoding='utf-8'))
    urls = list(args.url or [])
    for f in (args.from_file or []):
        urls += [l.strip() for l in open(f, encoding='utf-8') if l.strip()
                 and not l.startswith('#')]
    idx = {x['url']: x for x in cat['sources']}
    miss, done = [], 0
    for u in urls:
        s = idx.get(u) or idx.get(u.rstrip('/')) or idx.get(u + '/')
        if not s:
            miss.append(u); continue
        s['state'] = 'retired'
        s['drop'] = {'at': TODAY(), 'by': args.by, 'reason_code': args.code,
                     'reason_text': args.reason, 'evidence': (args.evidence or ''),
                     'recheck_after_days': int(args.recheck),
                     'restore_rule': '任一出口复测可播且台别/语种复核通过即可 restore'}
        s['history'].append({'ts': TODAY(), 'action': 'retire',
                             'detail': args.reason[:100]})
        if s.get('content'):
            s['content']['verdict'] = None
            s['content']['verdict_note'] = '画面与标注频道不符：' + args.reason[:120]
            s['content']['confidence'] = 'high'
        done += 1
    recount(cat)
    cat['meta']['catalog_version'] = args.version
    cat['meta']['updated_at'] = NOW()
    json.dump(cat, open(args.catalog, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    print('已下线 %d 条；未匹配 %d 条' % (done, len(miss)))
    for m in miss:
        print('  未匹配:', m[:90])
    m2 = cat['meta']['stats']
    print('现况：频道 %d（有活源 %d）源 %d active %d retired %d'
          % (m2['channels'], m2['channels_live'], m2['sources'], m2['active'], m2['retired']))


def apply_content(cat, content_map, egress, src, idx=None):
    idx = idx or {x['url']: x for x in cat['sources']}
    cm = json.load(open(content_map, encoding='utf-8'))
    n = 0
    for u, v in cm.items():
        s = idx.get(u) or idx.get(u.rstrip('/')) or idx.get(u + '/')
        if not s:
            print('  内容判断未匹配:', u[:80]); continue
        c = s.get('content') or {}
        c.update({'verdict': v.get('verdict'), 'verdict_note': v.get('verdict_note', ''),
                  'has_video': v.get('has_video', True),
                  'static': v.get('static', False), 'at': TODAY(), 'egress': egress,
                  'evidence': 'cap:%s' % src, 'mae': v.get('mae'),
                  'confidence': v.get('confidence', 'medium'),
                  'note': v.get('note', ''), 'lang': v.get('lang')})
        s['content'] = c
        n += 1
    print('  内容判断写入 %d 条' % n)


def ingest(cat, cap_path, egress, src, content_map=None, version=None, quiet=False):
    """把一份 cap.json 的观测写回 catalog（只追加 obs，不擅自改判定）。"""
    d = json.load(open(cap_path, encoding='utf-8'))
    idx = {x['url']: x for x in cat['sources']}
    stat = {'ok': 0, 'fail': 0, 'miss': 0, 'new_ok': 0, 'restore_cand': []}
    for it in d['items']:
        s = idx.get(it['url'])
        if not s:
            stat['miss'] += 1
            continue
        eg = s['tests'][egress]
        obs = {'at': TODAY(), 'src': src, 'ok': bool(it['ok']), 'note': it['note'][:120],
               'mae': it.get('mae'), 'w': it.get('w'), 'h': it.get('h'),
               'pl_ms': it.get('pl_ms'), 'kbps': it.get('kbps'), 'dur': it.get('dur')}
        if it.get('nframe') is not None:
            obs['nframe'] = it['nframe']
        eg['obs'].append(obs)
        eg['last'] = TODAY()
        eg['last_obs'] = {'at': TODAY(), 'ok': obs['ok'], 'note': obs['note'],
                          'src': src, 'mae': obs['mae'], 'kbps': obs['kbps'],
                          'pl_ms': obs['pl_ms']}
        if obs['ok']:
            stat['ok'] += 1
        else:
            stat['fail'] += 1
        # 只在该出口从未被测过时才据此定判；已有判定一律不动（观测不改判定）
        if eg['result'] == 'unknown':
            eg['result'] = 'ok' if obs['ok'] else 'fail'
            eg['trust'] = 'tested'
            if obs['ok']:
                stat['new_ok'] += 1
        elif eg['excluded'] and obs['ok']:
            stat['restore_cand'].append(s['url'])
            eg['recheck'] = True
    if content_map:
        cm = json.load(open(content_map, encoding='utf-8'))
        for u, v in cm.items():
            s = idx.get(u) or idx.get(u.rstrip('/'))
            if not s:
                continue
            c = s.get('content') or {}
            c.update({'verdict': v.get('verdict'), 'has_video': v.get('has_video', True),
                      'static': v.get('static', False), 'at': TODAY(), 'egress': egress,
                      'evidence': 'cap:%s' % src, 'mae': v.get('mae'),
                      'confidence': v.get('confidence', 'medium'),
                      'note': v.get('note', ''), 'lang': v.get('lang')})
            s['content'] = c
    recount(cat)
    if version:
        cat['meta']['catalog_version'] = str(version)
    cat['meta']['updated_at'] = NOW()
    if not quiet:
        print('%s ← %s：观测 %d 条（ok %d / fail %d / 未匹配 %d），首次定判 ok %d 条'
              % (egress, src, stat['ok'] + stat['fail'], stat['ok'], stat['fail'],
                 stat['miss'], stat['new_ok']))
        if stat['restore_cand']:
            print('  ↓ 该出口曾被剔除、这次实测可播，可考虑 restore：')
            for u in stat['restore_cand']:
                print('    ', u[:100])
    return stat


def update(args):
    cat = json.load(open(args.catalog, encoding='utf-8'))
    total = {'restore_cand': []}
    if not args.cap and args.content:
        apply_content(cat, args.content, args.egress, args.src or 'manual')
        recount(cat)
        json.dump(cat, open(args.catalog, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
        return
    for cap in args.cap:
        src = args.src or os.path.basename(os.path.dirname(os.path.abspath(cap)))
        st = ingest(cat, cap, args.egress, src, args.content, args.version)
        total['restore_cand'] += st['restore_cand']
    json.dump(cat, open(args.catalog, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    m = cat['meta']['stats']
    print('现况：频道 %d（有活源 %d）源 %d active %d retired %d | HK ok %d / CN ok %d'
          % (m['channels'], m['channels_live'], m['sources'], m['active'], m['retired'],
             m['hk_ok'], m['cn_ok']))


def measure(args):
    """跑 cap7 抓帧测速，再把结果写回 catalog。"""
    import subprocess, tempfile
    cat = json.load(open(args.catalog, encoding='utf-8'))
    idx = {x['url']: x for x in cat['sources']}
    urls = list(args.url or [])
    for f in (args.from_file or []):
        urls += [l.strip() for l in open(f, encoding='utf-8')
                 if l.strip() and not l.startswith('#')]
    if args.m3u:
        urls += [e['url'] for e in parse_m3u(args.m3u)]
    urls = list(dict.fromkeys(urls))
    if not urls:
        print('没有待测 URL'); return
    lines = ['#EXTM3U']
    for u in urls:
        s = idx.get(u) or {}
        nm = s.get('channel') or '未归属'
        lines += ['#EXTINF:-1 group-title="%s",%s' % (nm, nm), u]
    tmp = tempfile.mktemp(suffix='.m3u')
    open(tmp, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
    env = dict(os.environ, FF=args.ff, WORK=args.work, T_PL=args.t_pl,
               T_SEG=args.t_seg, T_FF=args.t_ff)
    capdir = args.out_dir
    cmd = [sys.executable, args.capture, tmp, capdir, str(args.workers)]
    print('跑抓帧：%d 条 → %s' % (len(urls), capdir), flush=True)
    subprocess.run(cmd, env=env, check=False)
    capf = os.path.join(capdir, 'cap.json')
    if not os.path.exists(capf):
        print('抓帧未产出 cap.json'); return
    st = ingest(cat, capf, args.egress, args.src or os.path.basename(capdir.rstrip('/')),
                args.content, args.version)
    json.dump(cat, open(args.catalog, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    m = cat['meta']['stats']
    print('现况：频道 %d（有活源 %d）源 %d active %d retired %d | HK ok %d / CN ok %d'
          % (m['channels'], m['channels_live'], m['sources'], m['active'], m['retired'],
             m['hk_ok'], m['cn_ok']))


def exclude(args):
    """单个出口剔除/恢复（不动整条记录，也不动别的出口）。"""
    cat = json.load(open(args.catalog, encoding='utf-8'))
    urls = list(args.url or [])
    for f in (args.from_file or []):
        urls += [l.strip() for l in open(f, encoding='utf-8')
                 if l.strip() and not l.startswith('#')]
    idx = {x['url']: x for x in cat['sources']}
    n = 0
    for u in urls:
        s = idx.get(u) or idx.get(u.rstrip('/')) or idx.get(u + '/')
        if not s:
            print('  未匹配:', u[:90]); continue
        t = s['tests'][args.egress]
        if args.undo:
            t['excluded'] = False
            t['exclude_reason'] = ''
            t['exclude_code'] = None
            t['recheck'] = False
            act = 'include'
        else:
            t['excluded'] = True
            t['exclude_reason'] = args.reason or ''
            t['exclude_code'] = args.code
            t['recheck'] = True
            act = 'exclude'
        s['history'].append({'ts': TODAY(), 'action': '%s:%s' % (act, args.egress),
                             'detail': (args.reason or '')[:100]})
        n += 1
    recount(cat)
    if args.version:
        cat['meta']['catalog_version'] = str(args.version)
    cat['meta']['updated_at'] = NOW()
    json.dump(cat, open(args.catalog, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    m = cat['meta']['stats']
    print('%s 出口%s %d 条；现况 HK ok %d / CN ok %d'
          % (args.egress.upper(), '恢复' if args.undo else '剔除', n, m['hk_ok'], m['cn_ok']))


def restore(args):
    cat = json.load(open(args.catalog, encoding='utf-8'))
    urls = list(args.url or [])
    for f in (args.from_file or []):
        urls += [l.strip() for l in open(f, encoding='utf-8')
                 if l.strip() and not l.startswith('#')]
    idx = {x['url']: x for x in cat['sources']}
    n = 0
    for u in urls:
        s = idx.get(u) or idx.get(u.rstrip('/')) or idx.get(u + '/')
        if not s:
            print('  未匹配:', u[:90]); continue
        s['state'] = 'active'
        s['drop'] = None
        s['history'].append({'ts': TODAY(), 'action': 'restore',
                             'detail': args.reason[:100]})
        for eg in ('hk', 'cn'):
            s['tests'][eg]['excluded'] = False
            s['tests'][eg]['exclude_reason'] = ''
            s['tests'][eg]['exclude_code'] = None
            s['tests'][eg]['recheck'] = False
            lo = s['tests'][eg].get('last_obs') or {}
            if lo.get('ok') and s['tests'][eg].get('result') != 'ok':
                s['tests'][eg]['result'] = 'ok'
                s['tests'][eg]['trust'] = 'tested'
                s['tests'][eg]['note'] = '复测通过后恢复（%s）' % (lo.get('at') or TODAY())
        n += 1
    recount(cat)
    if args.version:
        cat['meta']['catalog_version'] = str(args.version)
    cat['meta']['updated_at'] = NOW()
    json.dump(cat, open(args.catalog, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    m = cat['meta']['stats']
    print('已恢复 %d 条；现况 源 %d active %d retired %d | HK ok %d / CN ok %d'
          % (n, m['sources'], m['active'], m['retired'], m['hk_ok'], m['cn_ok']))


def migrate(args):
    hk, cn = parse_m3u(args.hk), parse_m3u(args.cn)

    channels, order = {}, []

    def ensure_ch(e):
        k = e['name']
        if k not in channels:
            channels[k] = {'id': e['tvg_id'] or k, 'name': k, 'group': e['group'],
                           'logo': unquote(e['logo']), 'state': 'active', 'note': ''}
            order.append(k)
        return channels[k]

    sources, rank = {}, {'hk': {}, 'cn': {}}

    def put(e, eg, i):
        u = e['url']
        s = sources.get(u)
        if s is None:
            s = sources[u] = {
                'id': sid(u), 'url': u, 'channel': e['name'], 'channel_label': '',
                'tests': {s: {'result': 'unknown', 'last': None, 'trust': 'none',
                              'excluded': False, 'exclude_reason': '',
                              'exclude_code': None, 'recheck': False, 'obs': []}
                          for s in ('hk', 'cn')},
                'content': None, 'state': 'active', 'drop': None,
                'rank': {'hk': None, 'cn': None},
                'tags': [], 'notes': [], 'history': []}
        s['tests'][eg] = {'result': 'ok', 'last': TODAY(), 'trust': 'inherited',
                          'excluded': False, 'exclude_reason': '',
                          'exclude_code': None, 'recheck': False,
                          'note': '由 %s 清单继承，未单独复测' % eg, 'obs': []}
        s['rank'][eg] = i
        rank[eg][u] = i

    seq = {'hk': [], 'cn': []}
    for i, e in enumerate(hk, 1):
        ensure_ch(e); put(e, 'hk', i)
        if e['name'] not in seq['hk']:
            seq['hk'].append(e['name'])
    for i, e in enumerate(cn, 1):
        ensure_ch(e); put(e, 'cn', i)
        if e['name'] not in seq['cn']:
            seq['cn'].append(e['name'])

    # 历史删除 / 剔除记录
    drops, moved = collect_reports(args.reports or [])
    for side in ('hk', 'cn'):
        for u, (ver, why, name) in drops[side].items():
            s = sources.get(u)
            if s:
                alive = (s['tests'][side]['result'] == 'ok')
                if alive:
                    s['history'].append({'ts': TODAY(), 'action': 'restore',
                                         'detail': '%s/%s 曾剔除（%s），后续版本恢复'
                                                   % (ver, side, (why or '')[:60])})
                else:
                    code = guess_reason_code(why)
                    s['tests'][side].update({'result': 'fail', 'excluded': True,
                                             'exclude_reason': '%s/%s：%s' % (ver, side, why or ''),
                                             'exclude_code': code,
                                             'recheck': code in ('dead', 'unknown'),
                                             'note': (why or '')[:120],
                                             'trust': 'inherited', 'last': TODAY()})
            else:
                sources[u] = {
                    'id': sid(u), 'url': u, 'channel': None, 'channel_label': name,
                    'tests': {x: {'result': 'unknown', 'last': None, 'trust': 'none',
                                  'excluded': False, 'exclude_reason': '',
                                  'exclude_code': None, 'recheck': False,
                                  'obs': []} for x in ('hk', 'cn')},
                    'content': None, 'state': 'retired',
                    'drop': {'at': TODAY(), 'by': '%s/%s' % (ver, side),
                             'reason_code': guess_reason_code(why),
                             'reason_text': (why or '')[:200],
                             'recheck_after_days': 14,
                             'restore_rule': '任一出口复测可播即可 restore'},
                    'rank': {'hk': None, 'cn': None}, 'tags': ['历史删除'],
                    'notes': [], 'history': [{'ts': TODAY(), 'action': 'drop',
                                              'detail': '自 %s/%s 迁移' % (ver, side)}]}
    for item in moved:
        u = item.get('url')
        if u in sources and sources[u]['channel'] and item.get('to'):
            sources[u]['channel'] = item['to']
            sources[u]['history'].append({'ts': TODAY(), 'action': 'reassign',
                                          'detail': '改挂：%s → %s（%s）'
                                                    % (item.get('frm', '?'), item['to'],
                                                       (item.get('why') or '')[:60])})

    # 抓帧证据
    ev = collect_caps(args.caps or [])
    for u, obs in ev.items():
        s = sources.get(u)
        if not s:
            continue
        for o in obs:
            s['tests'][cap_egress(o['src'])]['obs'].append(o)
        # 以香港证据为主（本机是香港出口），大陆证据单独目录
        hkobs = [o for o in obs if cap_egress(o['src']) == 'hk']
        cnobs = [o for o in obs if cap_egress(o['src']) == 'cn']
        for eg, group in (('hk', hkobs), ('cn', cnobs)):
            if not group:
                continue
            last = group[-1]
            t = s['tests'][eg]
            t['last_obs'] = {'at': last['at'], 'ok': last['ok'],
                             'note': last['note'], 'src': last['src'],
                             'mae': last['mae']}
        best = next((o for o in reversed(obs) if o['ok'] and o.get('w')), None)
        if best and not s['content']:
            s['content'] = {
                'verdict': (s['channel'] or None) if s['state'] == 'active' else None,
                'verdict_note': ('' if s['state'] == 'active' else
                                 '画面与标注频道不符：' + ((s['drop'] or {}).get('reason_text') or '')[:120]),
                'has_video': True, 'width': best['w'], 'height': best['h'],
                'fps': None, 'codec': None, 'lang': None,
                'static': (best['mae'] is not None and best['mae'] < 3),
                'at': best['at'], 'egress': 'hk' if best in hkobs else 'cn',
                'evidence': 'cap:%s' % best['src'], 'mae': best['mae'],
                'confidence': 'low' if (best['mae'] is not None and best['mae'] < 3) else 'medium',
                'note': '抓帧抽三帧判定（宽度为抽帧缩放后尺寸，非源分辨率）'}

    # 定案：把清单归属 + 剔除 + 观测合成一个可导出的 result
    for s in sources.values():
        for eg in ('hk', 'cn'):
            t = s['tests'][eg]
            obs = t.get('obs') or []
            if t['excluded']:
                t['result'] = 'fail'
                continue
            if s['state'] != 'active':                 # 已下线：只记录观测，不再参与导出
                t['result'] = ('ok' if (t.get('last_obs') or {}).get('ok')
                               else ('fail' if obs else 'n/a'))
                continue
            if t['result'] == 'ok':                      # 在册：清单是基准，观测只作抖动证据
                if t.get('last_obs') and not t['last_obs']['ok']:
                    s['notes'].append('%s 最近一次实测失败（%s：%s），清单仍在册，待复测'
                                      % (eg.upper(), t['last_obs']['src'],
                                         (t['last_obs']['note'] or '')[:50]))
                continue
            if obs:
                t['result'] = 'candidate' if any(o['ok'] for o in obs) else 'fail'
                t['trust'] = 'verified'
                t['last'] = t['last_obs']['at'] if t.get('last_obs') else TODAY()
                if t['result'] == 'candidate':
                    s['notes'].append('%s 抓帧成功（%s），但该出口清单未收录，可评估补入'
                                      % (eg.upper(), (t.get('last_obs') or {}).get('src', '-')))
            else:
                t['result'] = 'unknown'

    # 频道顺序
    ch_list = []
    for i, k in enumerate(order, 1):
        c = channels[k]
        c['order'] = i
        c['order_hk'] = seq['hk'].index(k) + 1 if k in seq['hk'] else None
        c['order_cn'] = seq['cn'].index(k) + 1 if k in seq['cn'] else None
        ch_list.append(c)

    src_list = sorted(sources.values(), key=lambda s: (s['rank']['hk'] or 10 ** 7,
                                                       s['rank']['cn'] or 10 ** 7, s['id']))
    def cnt(f):
        return sum(1 for s in src_list if f(s))
    catalog = {
        'meta': {
            'schema_version': '1.0',
            'catalog_version': args.version,
            'updated_at': NOW(),
            'egresses': {
                'hk': {'name': '香港', 'probe': '本机 / curl + ffmpeg 抽帧'},
                'cn': {'name': '大陆', 'city': '北京', 'probe': '云主机 / curl + ffmpeg 抽帧'}},
            'policies': {
                'content_ttl_days': 30,
                'connectivity_ttl_days': 3,
                'language_allow': ['zh', 'yue', 'en'],
                'language_rule': '按整台判：整台音频语种非中文/粤语/英语 → 排除（code=wrong_language）；仅个别节目为外语 → 保留',
                'location_policy': '地点只记到城市级（香港 / 大陆），不记录运营商、ASN、公网 IP、接入点或住宅类字样',
                'export_rule': 'state=active 且 tests[egress].result=ok 且未 excluded',
                'delete_rule': '不删记录：频道整体下线 → state=retired；单出口剔除 → tests[eg].excluded'},
            'stats': {},
        },
        'channels': ch_list,
        'sources': src_list,
    }
    recount(catalog)
    json.dump(catalog, open(args.out, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    st = catalog['meta']['stats']
    print('写入 %s' % args.out)
    print('  频道 %d（有活源 %d）  源 %d：active %d / retired %d  内容已判定 %d'
          % (st['channels'], st['channels_live'], st['sources'], st['active'],
             st['retired'], st['content_known']))
    print('  出口 HK ok %d / 剔除 %d / 未测 %d / 候选 %d'
          % (st['hk_ok'], st['hk_excluded'], st['hk_untested'], st['hk_candidate']))
    print('  出口 CN ok %d / 剔除 %d / 未测 %d / 候选 %d'
          % (st['cn_ok'], st['cn_excluded'], st['cn_untested'], st['cn_candidate']))


# ---------- 导出 ----------

def export(args):
    cat = json.load(open(args.catalog, encoding='utf-8'))
    eg = args.egress
    by_ch = {}
    for s in cat['sources']:
        if s['state'] != 'active' or not s['channel']:
            continue
        t = s['tests'].get(eg) or {}
        if t.get('excluded'):
            continue
        if t.get('result') != 'ok' and not (args.include_untested and t.get('result') == 'unknown'):
            continue
        by_ch.setdefault(s['channel'], []).append(s)
    lines = ['#EXTM3U x-tvg-url="https://cdn.jsdelivr.net/gh/fanmingming/live@main/e.xml"']
    empty, n = [], 0
    for c in sorted(cat['channels'], key=lambda c: (c.get('order_' + eg) or 10 ** 6,
                                                    c.get('order') or 10 ** 6)):
        lst = by_ch.get(c['name']) or []
        if not lst:
            empty.append(c['name'])
            continue
        lst.sort(key=lambda s: (s['rank'].get(eg) or 10 ** 7, s['id']))
        for s in lst:
            attr = ' tvg-id="%s" tvg-name="%s"' % (c['id'], c['name'])
            if c.get('logo'):
                attr += ' tvg-logo="%s"' % c['logo']
            attr += ' group-title="%s"' % c['group']
            lines.append('#EXTINF:-1%s,%s' % (attr, c['name']))
            lines.append(s['url'])
            n += 1
    open(args.out, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
    print('%s: %d 台 / %d 条' % (args.out, len(by_ch), n))
    if empty:
        print('  %s 出口无活源的频道 %d 个：%s' % (eg.upper(), len(empty), '、'.join(empty)))


def verify(args):
    def ents(p):
        out, cur = [], None
        for line in open(p, encoding='utf-8'):
            line = line.rstrip('\n')
            if line.startswith('#EXTINF'):
                def g(k):
                    m = re.search(k + r'="([^"]*)"', line)
                    return unquote(m.group(1)) if m else ''
                cur = (line.rsplit(',', 1)[-1].strip(), g('group-title'), g('tvg-logo'),
                       g('tvg-id'))
            elif line.startswith('http') and cur:
                out.append(cur + (line.strip(),)); cur = None
        return out
    A, B = ents(args.ref), ents(args.gen)
    print('参考 %d 条 / 生成 %d 条' % (len(A), len(B)))
    if A == B:
        print('逐行一致（台标 URL 已做百分号解码后比较）✔'); return
    sa, sb = set(A), set(B)
    for x in list(sa - sb)[:8]:
        print('  -', x[0], x[3][:80])
    for x in list(sb - sa)[:8]:
        print('  +', x[0], x[3][:80])
    da = [x[3] for x in A]; db = [x[3] for x in B]
    print('  集合差异 %d/%d，顺序%s' % (len(sa - sb), len(sb - sa), '一致' if da == db else '不同'))


# ---------- 状态 / 待办 ----------

def status(args):
    cat = json.load(open(args.catalog, encoding='utf-8'))
    m = cat['meta']; st = m['stats']
    print('catalog %s  %s' % (m['catalog_version'], m['updated_at']))
    print('  频道 %d（有活源 %d）  源 %d  active %d / retired %d'
          % (st['channels'], st['channels_live'], st['sources'], st['active'], st['retired']))
    print('  HK: ok %d  剔除 %d  未测 %d  候选 %d'
          % (st['hk_ok'], st['hk_excluded'], st['hk_untested'], st['hk_candidate']))
    print('  CN: ok %d  剔除 %d  未测 %d  候选 %d'
          % (st['cn_ok'], st['cn_excluded'], st['cn_untested'], st['cn_candidate']))
    print('  内容已判定 %d / 待判定 %d' % (st['content_known'], st['active'] - st['content_known']))
    from collections import Counter
    for eg in ('hk', 'cn'):
        rk = [s for s in cat['sources'] if s['tests'][eg].get('recheck')]
        if rk:
            print('  %s 单出口剔除中「疑似仅连通性问题、建议复测」%d 条' % (eg.upper(), len(rk)))
    c = Counter((s['drop'] or {}).get('reason_code') for s in cat['sources'] if s['state'] == 'retired')
    print('  已下线 %d 条，原因：%s' % (st['retired'], dict(c)))
    conf = [s for s in cat['sources'] if any('冲突' in n for n in s['notes'])]
    if conf:
        print('  待裁决冲突 %d 条' % len(conf))
        for s in conf[:10]:
            print('   !', s['channel'] or s.get('channel_label'), s['url'][:70])


def todo(args):
    cat = json.load(open(args.catalog, encoding='utf-8'))
    act = [s for s in cat['sources'] if s['state'] == 'active']
    if args.kind == 'content':
        items = [s for s in act if not s.get('content')]
    else:
        eg = args.egress
        items = [s for s in act
                 if (not s['tests'][eg]['excluded']
                     and (s['tests'][eg]['result'] == 'unknown'
                          or s['tests'][eg]['trust'] != 'verified'))
                 or s['tests'][eg].get('recheck')]
    print('# %s 待办 %d 条（出口 %s）' % (args.kind.upper(), len(items), args.egress))
    for s in items:
        print('%s\t%s\t%s' % (s['channel'] or s.get('channel_label') or '-', s['id'], s['url']))


def main():
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(dest='cmd', required=True)
    m = sub.add_parser('migrate')
    m.add_argument('--hk', required=True); m.add_argument('--cn', required=True)
    m.add_argument('--out', required=True)
    m.add_argument('--reports', nargs='*', default=[])
    m.add_argument('--caps', nargs='*', default=[])
    m.add_argument('--version', default='1')
    e = sub.add_parser('export')
    e.add_argument('--catalog', required=True); e.add_argument('--egress', required=True,
                                                               choices=['hk', 'cn'])
    e.add_argument('--out', required=True); e.add_argument('--include-untested', action='store_true')
    v = sub.add_parser('verify')
    v.add_argument('--ref', required=True); v.add_argument('--gen', required=True)
    r = sub.add_parser('retire')
    r.add_argument('--catalog', required=True)
    r.add_argument('--url', nargs='*', default=[])
    r.add_argument('--from-file', nargs='*', default=[])
    r.add_argument('--code', default='wrong_language')
    r.add_argument('--reason', required=True)
    r.add_argument('--evidence', default='')
    r.add_argument('--by', default='manual')
    r.add_argument('--recheck', default='14')
    r.add_argument('--version', default=None)
    u = sub.add_parser('update')
    u.add_argument('--catalog', required=True)
    u.add_argument('--cap', nargs='+', default=[])
    u.add_argument('--egress', required=True, choices=['hk', 'cn'])
    u.add_argument('--src', default=None)
    u.add_argument('--content', default=None)
    u.add_argument('--version', default=None)
    ms = sub.add_parser('measure')
    ms.add_argument('--catalog', required=True)
    ms.add_argument('--egress', required=True, choices=['hk', 'cn'])
    ms.add_argument('--url', nargs='*', default=[])
    ms.add_argument('--from-file', nargs='*', default=[])
    ms.add_argument('--m3u', default=None)
    ms.add_argument('--out-dir', required=True)
    ms.add_argument('--capture', default='./cap7.py')
    ms.add_argument('--ff', default='ffmpeg')
    ms.add_argument('--work', default='/tmp/frames7')
    ms.add_argument('--workers', default='6')
    ms.add_argument('--t-pl', default='16'); ms.add_argument('--t-seg', default='18')
    ms.add_argument('--t-ff', default='70')
    ms.add_argument('--src', default=None)
    ms.add_argument('--content', default=None)
    ms.add_argument('--version', default=None)
    ex = sub.add_parser('exclude')
    ex.add_argument('--catalog', required=True)
    ex.add_argument('--egress', required=True, choices=['hk', 'cn'])
    ex.add_argument('--url', nargs='*', default=[])
    ex.add_argument('--from-file', nargs='*', default=[])
    ex.add_argument('--code', default='wrong_language')
    ex.add_argument('--reason', default='')
    ex.add_argument('--undo', action='store_true')
    ex.add_argument('--version', default=None)
    rs = sub.add_parser('restore')
    rs.add_argument('--catalog', required=True)
    rs.add_argument('--url', nargs='*', default=[])
    rs.add_argument('--from-file', nargs='*', default=[])
    rs.add_argument('--reason', required=True)
    rs.add_argument('--version', default=None)
    s = sub.add_parser('status'); s.add_argument('--catalog', required=True)
    t = sub.add_parser('todo')
    t.add_argument('--catalog', required=True)
    t.add_argument('--egress', default='cn', choices=['hk', 'cn'])
    t.add_argument('--kind', default='connectivity', choices=['content', 'connectivity'])
    args = ap.parse_args()
    {'migrate': migrate, 'export': export, 'verify': verify, 'retire': retire,
     'update': update, 'measure': measure, 'restore': restore, 'exclude': exclude,
     'status': status, 'todo': todo}[args.cmd](args)


if __name__ == '__main__':
    main()
