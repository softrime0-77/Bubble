#!/usr/bin/env python3
"""Swift tr(...) 의 언어 인자를 선언 순서(zh, hi, es, fr, ar, de, pt, ru, ja, th, vi, id, tw)로 다시 맞춤.
Swift는 기본값 있는 이름 인자의 순서가 다르면 컴파일이 안 됨. l10n.py apply 뒤에 실행:
  python3 tools/i18n/swift_order.py ios/Bubble
"""
import re,sys,pathlib
ORDER=["zh","hi","es","fr","ar","de","pt","ru","ja","th","vi","id","tw"]
def skip_str(s,i):
    # s[i]=='"'; returns index after closing quote; handles \( ) interpolation recursively
    if s.startswith('"""',i):
        return s.index('"""',i+3)+3
    i+=1
    while True:
        c=s[i]
        if c=='\\':
            if s[i+1]=='(':
                j=skip_balanced(s,i+2,')'); i=j; continue
            i+=2; continue
        if c=='"': return i+1
        i+=1
def skip_balanced(s,i,close):
    # i after opening bracket; return index after matching close
    d=1
    while True:
        c=s[i]
        if c=='"': i=skip_str(s,i); continue
        if c in '([{': d+=1
        elif c in ')]}':
            d-=1
            if d==0: return i+1
        i+=1
def split_args(s,i):
    # i after '('; returns list of (start,end) arg spans, and close index
    spans=[]; start=i; d=0
    while True:
        c=s[i]
        if c=='"': i=skip_str(s,i); continue
        if c in '([{': d+=1
        elif c in ')]}':
            if d==0:
                spans.append((start,i)); return spans,i
            d-=1
        elif c==',' and d==0:
            spans.append((start,i)); start=i+1
        i+=1
total=0
for f in sorted(pathlib.Path(sys.argv[1]).glob('*.swift')):
    s=f.read_text(encoding='utf-8'); edits=[]
    for m in re.finditer(r'(?<![A-Za-z0-9_.])tr\(',s):
        if s[m.start()-5:m.start()]=='func ': continue
        spans,close=split_args(s,m.end())
        args=[s[a:b] for a,b in spans]
        named=[]
        for k,a in enumerate(args):
            mm=re.match(r'\s*([a-z]{2})\s*:',a)
            if mm and mm.group(1) in ORDER: named.append((k,mm.group(1)))
        if not named: continue
        names=[n for _,n in named]
        want=sorted(names,key=ORDER.index)
        if names==want: continue
        if len(set(names))!=len(names): print('DUP',f,s.count('\n',0,m.start())+1); continue
        idx=[k for k,_ in named]
        assert idx==list(range(idx[0],idx[0]+len(idx))), (f, s.count('\n',0,m.start())+1)
        body={n:args[k].strip() for k,n in named}
        first_ws=re.match(r'\s*',args[idx[0]]).group(0)
        new=[first_ws+body[want[0]]]+[' '+body[n] for n in want[1:]]
        # keep trailing whitespace of last arg
        tail=re.search(r'\s*$',args[idx[-1]]).group(0)
        new[-1]=new[-1]+tail
        edits.append((spans[idx[0]][0],spans[idx[-1]][1],','.join(new)))
    for a,b,t in sorted(edits,reverse=True): s=s[:a]+t+s[b:]
    if edits: f.write_text(s,encoding='utf-8'); print(f.name,len(edits)); total+=len(edits)
print('total',total)
