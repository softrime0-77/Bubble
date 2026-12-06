#!/usr/bin/env python3
"""간체(zh) 번역이 있는데 번체(tw)가 없는 곳에 tw를 만들어 넣음 (s2tw.py로 변환).

  python3 tools/i18n/add_tw.py            → tr(...) 호출(안드로이드 · iOS), Strings.swift, pick 목록
  python3 tools/i18n/add_tw.py refresh    → 이미 있는 tw도 zh에서 다시 만듦 (s2tw.py 규칙을 고친 뒤)
"""
REFRESH = False
import pathlib, re, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import l10n
from s2tw import s2tw


def conv(parts, escape):
    return "".join(escape(s2tw(v)) if k == "t" else v for k, v in parts)


def calls():
    edits, skipped = {}, []
    for f, swift, s, at, args, close in l10n.calls():
        line = s.count("\n", 0, at) + 1
        if not args:
            # 식이 섞인 호출: zh가 있으면 손으로
            if re.search(r"\bzh\s*[:=]", s[at:at + 3000].split("\n\n")[0]) and "func tr(" not in s[at - 5:at + 3] and not s[at - 4:at].endswith("fun "):
                skipped.append(f"{f.relative_to(l10n.ROOT)}:{line}")
            continue
        names = {a[0] for a in args}
        if "zh" not in names:
            continue
        zh = next(a for a in args if a[0] == "zh")
        body = conv(zh[1], l10n.sw_escape if swift else l10n.kt_escape)
        if "tw" in names:
            if REFRESH:
                a, b = next(x for x in args if x[0] == "tw")[2]
                if s[a:b] != f'"{body}"':
                    edits.setdefault(f, []).append((a, b, f'"{body}"'))
            continue
        add = f'tw: "{body}"' if swift else f'tw = "{body}"'
        last_end = args[-1][2][1]
        k = l10n.skip_ws(s, last_end)
        if s[k] == ",":
            ins, text = k + 1, " " + add + ","
        else:
            ins, text = last_end, ", " + add
        edits.setdefault(f, []).append((ins, ins, text))
    for f, es in edits.items():
        s = f.read_text(encoding="utf-8")
        for a, b, text in sorted(es, reverse=True):
            s = s[:a] + text + s[b:]
        f.write_text(s, encoding="utf-8")
    print(f"tr: {sum(len(v) for v in edits.values())} calls in {len(edits)} files")
    for x in skipped:
        print("  check by hand:", x)


def strings():
    lines = l10n.STR.read_text(encoding="utf-8").splitlines()
    rows = dict(l10n.strings_rows())
    n = 0
    for i, line in enumerate(lines):
        if line.startswith('    "'):
            p, _ = l10n.sw_string(line, 4)
            row = rows["".join(v for _, v in p)]
            if "zh" in row and "tw" not in row:
                line = line.rstrip()
                assert line.endswith("],")
                lines[i] = line[:-2] + f', "tw": "{l10n.sw_escape(s2tw(row["zh"]))}"],'
                n += 1
            elif REFRESH and "zh" in row and row["tw"] != s2tw(row["zh"]):
                new = re.sub(r'"tw": "(?:[^"\\]|\\.)*"', lambda m: f'"tw": "{l10n.sw_escape(s2tw(row["zh"]))}"', line)
                lines[i] = new
                n += 1
    l10n.STR.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Strings.swift: {n} rows")


def picks():
    """언어 순서 목록(ko, en, zh, … id)에 tw를 끝에 붙임. 안드로이드 Catalog/Ai의 others(zh부터 12개)도."""
    n = 0
    files = list((l10n.ROOT / "app/src/main/java").rglob("*.kt")) + list((l10n.ROOT / "ios/Bubble").glob("*.swift"))
    lit = r'"(?:[^"\\\n]|\\.)*"'
    for f in files:
        s = f.read_text(encoding="utf-8")
        def fix(m, first):
            nonlocal n
            items = re.findall(lit, m.group(2))
            zh = items[first][1:-1]
            n += 1
            return m.group(1) + m.group(2) + f', "{s2tw(zh)}"' + m.group(3)
        # 14개짜리 (ko부터): pick(listOf(...)) / pick([...]) / ["흙", "Dirt", ...]
        s2 = re.sub(r'(\[|listOf\()((?:\s*' + lit + r'\s*,){13}\s*' + lit + r')(\s*[\])])', lambda m: fix(m, 2), s)
        # 12개짜리 others (zh부터): listOf("钻石", ...) 뒤에 ko/en을 붙이는 목록
        if f.suffix == ".kt":
            s2 = re.sub(r'(->\s*listOf\()((?:\s*' + lit + r'\s*,){11}\s*' + lit + r')(\s*\))', lambda m: fix(m, 0), s2)
        if REFRESH:
            def again(m, first):
                nonlocal n
                items = re.findall(lit, m.group(2))
                want = f'"{s2tw(items[first][1:-1])}"'
                if items[-1] == want:
                    return m.group(0)
                n += 1
                body = m.group(2)
                k = body.rindex(items[-1])
                return m.group(1) + body[:k] + want + body[k + len(items[-1]):] + m.group(3)
            s2 = re.sub(r'(\[|listOf\()((?:\s*' + lit + r'\s*,){14}\s*' + lit + r')(\s*[\])])', lambda m: again(m, 2), s2)
            if f.suffix == ".kt":
                s2 = re.sub(r'(->\s*listOf\()((?:\s*' + lit + r'\s*,){12}\s*' + lit + r')(\s*\))', lambda m: again(m, 0), s2)
        if s2 != s:
            f.write_text(s2, encoding="utf-8")
    print(f"pick lists: {n}")


if __name__ == "__main__":
    REFRESH = sys.argv[1:] == ["refresh"]
    calls(); strings(); picks()
