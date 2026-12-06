#!/usr/bin/env python3
"""번역 문구 모으기 / 넣기 도구 (안드로이드 tr(...) · iOS tr(...) · Strings.swift).

  python3 tools/i18n/l10n.py extract           → tools/i18n/missing.json (아직 th/vi/id 번역이 없는 영어 문장)
  python3 tools/i18n/l10n.py apply             → tools/i18n/new_langs.json 번역을 코드에 넣음
  python3 tools/i18n/l10n.py extract hi        → 힌디어만 (표: tools/i18n/hi.json)
  python3 tools/i18n/l10n.py apply hi

번역 표(new_langs.json)는 영어 문장이 키, 값 자리는 {0}, {1}… (영어 문장에 나온 순서).
"""
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
NEW = ["th", "vi", "id"]
TABLE = ROOT / "tools/i18n/new_langs.json"
# iOS tr(...)의 이름 붙은 인자 순서 (Swift는 이 순서대로만 넘길 수 있음)
ORDER = ["zh", "hi", "es", "fr", "ar", "de", "pt", "ru", "ja", "th", "vi", "id", "tw"]
if len(sys.argv) > 2:
    NEW = sys.argv[2].split(",")
    TABLE = ROOT / f"tools/i18n/{'_'.join(NEW)}.json"


# ---------- Kotlin ----------
def kt_string(s, i):
    """s[i]=='"'. returns (parts, end) parts=[('t',text)|('e',exprsrc)]"""
    if s.startswith('"""', i):
        return None, i
    i += 1
    parts, buf = [], []
    while i < len(s):
        c = s[i]
        if c == '"':
            if buf:
                parts.append(("t", "".join(buf)))
            return parts, i + 1
        if c == "\\":
            n = s[i + 1]
            if n == "u":
                buf.append(chr(int(s[i + 2:i + 6], 16)))
                i += 6
                continue
            buf.append({"n": "\n", "t": "\t", "r": "\r", "$": "$", '"': '"', "\\": "\\", "'": "'"}.get(n, n))
            i += 2
            continue
        if c == "$" and i + 1 < len(s) and (s[i + 1] == "{" or s[i + 1].isalpha() or s[i + 1] == "_"):
            if buf:
                parts.append(("t", "".join(buf)))
                buf = []
            if s[i + 1] == "{":
                depth, j = 1, i + 2
                while depth:
                    if s[j] == "{":
                        depth += 1
                    elif s[j] == "}":
                        depth -= 1
                    elif s[j] == '"':
                        _, j = kt_string(s, j)
                        continue
                    j += 1
                parts.append(("e", "${" + s[i + 2:j - 1] + "}"))
                i = j
            else:
                m = re.match(r"[A-Za-z_][A-Za-z0-9_]*", s[i + 1:])
                parts.append(("e", "${" + m.group(0) + "}"))
                i += 1 + len(m.group(0))
            continue
        if c == "\n":
            return None, i
        buf.append(c)
        i += 1
    return None, i


def kt_escape(t):
    return t.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("\t", "\\t").replace("$", "\\$")


# ---------- Swift ----------
def sw_string(s, i):
    if s.startswith('"""', i):
        return None, i
    i += 1
    parts, buf = [], []
    while i < len(s):
        c = s[i]
        if c == '"':
            if buf:
                parts.append(("t", "".join(buf)))
            return parts, i + 1
        if c == "\\":
            n = s[i + 1]
            if n == "(":
                if buf:
                    parts.append(("t", "".join(buf)))
                    buf = []
                depth, j = 1, i + 2
                while depth:
                    if s[j] == "(":
                        depth += 1
                    elif s[j] == ")":
                        depth -= 1
                    elif s[j] == '"':
                        _, j = sw_string(s, j)
                        continue
                    j += 1
                parts.append(("e", s[i:j]))
                i = j
                continue
            if n == "u":
                m = re.match(r"\\u\{([0-9a-fA-F]+)\}", s[i:])
                buf.append(chr(int(m.group(1), 16)))
                i += m.end()
                continue
            buf.append({"n": "\n", "t": "\t", "r": "\r", '"': '"', "\\": "\\", "'": "'", "0": "\0"}.get(n, n))
            i += 2
            continue
        if c == "\n":
            return None, i
        buf.append(c)
        i += 1
    return None, i


def sw_escape(t):
    return t.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("\t", "\\t")


def skip_ws(s, i):
    while i < len(s):
        if s[i].isspace():
            i += 1
        elif s.startswith("//", i):
            i = s.index("\n", i)
        else:
            break
    return i


def parse_call(s, i, swift):
    """i = '(' 다음. [(name, parts, (start,end))], 닫는 괄호 위치. 문자열 인자만 지원"""
    strf = sw_string if swift else kt_string
    args = []
    while True:
        i = skip_ws(s, i)
        if s[i] == ")":
            return args, i
        name, name_at = None, i
        m = re.match(r"([a-z]{2})\s*:\s*" if swift else r"([a-z]{2})\s*=\s*", s[i:])
        if m:
            name = m.group(1)
            i += m.end()
        start = i
        parts = []
        while True:
            i = skip_ws(s, i)
            if s[i] != '"':
                return None, i
            p, i = strf(s, i)
            if p is None:
                return None, i
            parts += p
            j = skip_ws(s, i)
            if s[j] == "+":
                i = j + 1
                continue
            break
        args.append((name, parts, (start, i), name_at))
        i = skip_ws(s, i)
        if s[i] == ",":
            i += 1
        elif s[i] != ")":
            return None, i


def norm(parts):
    """('t'/'e') parts → '{0}' 템플릿과 식 목록"""
    out, exprs = [], []
    for k, v in parts:
        if k == "t":
            out.append(v.replace("{", "{{").replace("}", "}}"))
        else:
            out.append("{%d}" % len(exprs))
            exprs.append(v)
    return "".join(out), exprs


def render(tpl, exprs, escape):
    out, i = [], 0
    while i < len(tpl):
        if tpl.startswith("{{", i):
            out.append(escape("{")); i += 2; continue
        if tpl.startswith("}}", i):
            out.append(escape("}")); i += 2; continue
        m = re.match(r"\{(\d+)\}", tpl[i:])
        if m:
            out.append(exprs[int(m.group(1))]); i += m.end(); continue
        # 글자 모으기
        j = i
        while j < len(tpl) and not tpl.startswith("{", j) and not tpl.startswith("}}", j):
            j += 1
        if j == i:
            j = i + 1
        out.append(escape(tpl[i:j])); i = j
    return "".join(out)


def calls():
    """모든 tr 호출: (file, swift, args, close)"""
    files = [(f, False) for f in sorted((ROOT / "app/src/main/java").rglob("*.kt"))]
    files += [(f, True) for f in sorted((ROOT / "ios").rglob("*.swift")) if f.name not in ("Strings.swift", "Templates.swift")]
    for f, swift in files:
        s = f.read_text(encoding="utf-8")
        for m in re.finditer(r"(?<![A-Za-z0-9_.])tr\(", s):
            args, close = parse_call(s, m.end(), swift)
            yield f, swift, s, m.start(), args, close


def extract():
    need, bad = {}, []
    for f, swift, s, at, args, close in calls():
        if not args or len(args) < 2 or args[0][0] or args[1][0]:
            line = s.count("\n", 0, at) + 1
            if not s[at - 4:at].endswith("fun ") and "func tr(" not in s[at - 5:at + 3]:
                bad.append(f"{f.relative_to(ROOT)}:{line}")
            continue
        names = {a[0] for a in args}
        if all(n in names for n in NEW):
            continue
        tpl, _ = norm(args[1][1])
        ko, _ = norm(args[0][1])
        need.setdefault(tpl, ko)
    # Strings.swift
    for key, row in strings_rows():
        if not all(n in row for n in NEW) and "en" in row:
            need.setdefault(row["en"].replace("{", "{{").replace("}", "}}"), key)
    have = json.loads(TABLE.read_text()) if TABLE.exists() else {}
    missing = {en: ko for en, ko in need.items() if en not in have}
    (ROOT / "tools/i18n/missing.json").write_text(json.dumps(missing, ensure_ascii=False, indent=1))
    print(f"need {len(need)} · translated {len(need) - len(missing)} · missing {len(missing)} · non-literal {len(bad)}")
    for b in bad:
        print("  skip", b)


STR = ROOT / "ios/Bubble/Strings.swift"


def strings_rows():
    s = STR.read_text(encoding="utf-8")
    for line in s.splitlines():
        if not line.startswith('    "'):
            continue
        p, i = sw_string(line, 4)
        key = "".join(v for _, v in p)
        rest = line[i:]
        row = {}
        j = rest.index("[") + 1
        while True:
            m = re.match(r'\s*"([a-z]{2})":\s*', rest[j:])
            if not m:
                break
            j += m.end()
            q, j = sw_string(rest, j)
            row[m.group(1)] = "".join(v for _, v in q)
            j = skip_ws(rest, j)
            if rest[j] == ",":
                j += 1
        yield key, row


def check(tpl, tr, where):
    a = sorted(re.findall(r"(?<!\{)\{\d+\}(?!\})", tpl))
    b = sorted(re.findall(r"(?<!\{)\{\d+\}(?!\})", tr))
    if a != b:
        raise SystemExit(f"placeholder mismatch {where}: {tpl!r} → {tr!r}")


def apply():
    table = json.loads(TABLE.read_text())
    edits = {}
    lost = set()
    for f, swift, s, at, args, close in calls():
        if not args or len(args) < 2 or args[0][0] or args[1][0]:
            continue
        names = {a[0] for a in args}
        tpl, exprs = norm(args[1][1])
        row = table.get(tpl)
        if not row:
            if not all(n in names for n in NEW):
                lost.add(tpl)
            continue
        add = []
        for n in NEW:
            if n in names or n not in row:
                continue
            check(tpl, row[n], f"{f.name}:{n}")
            body = render(row[n], exprs, sw_escape if swift else kt_escape)
            add.append(f'{n}: "{body}"' if swift else f'{n} = "{body}"')
        if not add:
            continue
        # Swift는 인자 순서가 정해져 있어서, 뒤에 와야 할 언어가 이미 있으면 그 앞에 넣기
        last_new = max(ORDER.index(n) for n in NEW)
        later = [a for a in args if swift and a[0] in ORDER and ORDER.index(a[0]) > last_new]
        if later:
            edits.setdefault(f, []).append((later[0][3], ", ".join(add) + ", "))
            continue
        # 마지막 인자 뒤에 넣기 (끝 쉼표가 있으면 그 뒤)
        last_end = args[-1][2][1]
        k = skip_ws(s, last_end)
        if s[k] == ",":
            ins, text = k + 1, " " + ", ".join(add) + ","
        else:
            ins, text = last_end, ", " + ", ".join(add)
        edits.setdefault(f, []).append((ins, text))
    for f, es in edits.items():
        s = f.read_text(encoding="utf-8")
        for ins, text in sorted(es, reverse=True):
            s = s[:ins] + text + s[ins:]
        f.write_text(s, encoding="utf-8")
    # Strings.swift
    lines = STR.read_text(encoding="utf-8").splitlines()
    out = []
    rows = dict(strings_rows())
    for line in lines:
        if line.startswith('    "'):
            p, _ = sw_string(line, 4)
            key = "".join(v for _, v in p)
            row = rows[key]
            en = row.get("en", "").replace("{", "{{").replace("}", "}}")
            t = table.get(en, {})
            extra = [f'"{n}": "{sw_escape(t[n].replace("{{", "{").replace("}}", "}"))}"' for n in NEW if n not in row and n in t]
            if extra:
                line = line.rstrip()
                assert line.endswith("],")
                line = line[:-2] + ", " + ", ".join(extra) + "],"
            elif not all(n in row for n in NEW):
                lost.add(en)
        out.append(line)
    STR.write_text("\n".join(out) + "\n", encoding="utf-8")
    print(f"edited {sum(len(v) for v in edits.values())} calls in {len(edits)} files · still missing {len(lost)}")


if __name__ == "__main__":
    {"extract": extract, "apply": apply}[sys.argv[1]]()
