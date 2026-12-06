"""Stack module - original questions."""
from _common import q
M="Stack"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def stack_ops(inp):
    # ops separated by space; PUSH x / POP ; output final stack bottom->top
    parts=inp.split(); stack=[]; i=0
    while i<len(parts):
        op=parts[i].upper()
        if op=="PUSH": stack.append(int(parts[i+1])); i+=2
        elif op=="POP":
            if stack: stack.pop()
            i+=1
        else: i+=1
    return " ".join(map(str,stack))

def valid_parens(inp):
    s=inp.split("\n")[0].strip(); st=[]
    for c in s:
        if c=="(" : st.append(c)
        elif c==")":
            if not st: return "NO"
            st.pop()
    return "YES" if not st else "NO"

def balanced_brackets(inp):
    s=inp.split("\n")[0].strip(); match={')':'(',']':'[','}':'{'}; st=[]
    for c in s:
        if c in "([{": st.append(c)
        elif c in ")]}":
            if not st or st[-1]!=match[c]: return "NO"
            st.pop()
    return "YES" if not st else "NO"

def eval_postfix(inp):
    toks=inp.split(); st=[]
    for t in toks:
        if t in "+-*/":
            b=st.pop(); a=st.pop()
            if t=='+': st.append(a+b)
            elif t=='-': st.append(a-b)
            elif t=='*': st.append(a*b)
            else: st.append(int(a/b))
        else: st.append(int(t))
    return st[-1]

def eval_prefix(inp):
    toks=inp.split(); st=[]
    for t in reversed(toks):
        if t in "+-*/":
            a=st.pop(); b=st.pop()
            if t=='+': st.append(a+b)
            elif t=='-': st.append(a-b)
            elif t=='*': st.append(a*b)
            else: st.append(int(a/b))
        else: st.append(int(t))
    return st[-1]

def next_greater(inp):
    a=_a(inp); n=len(a); out=[-1]*n; st=[]
    for i in range(n-1,-1,-1):
        while st and st[-1]<=a[i]: st.pop()
        out[i]=st[-1] if st else -1; st.append(a[i])
    return " ".join(map(str,out))

def next_smaller(inp):
    a=_a(inp); n=len(a); out=[-1]*n; st=[]
    for i in range(n-1,-1,-1):
        while st and st[-1]>=a[i]: st.pop()
        out[i]=st[-1] if st else -1; st.append(a[i])
    return " ".join(map(str,out))

def prev_greater(inp):
    a=_a(inp); n=len(a); out=[-1]*n; st=[]
    for i in range(n):
        while st and st[-1]<=a[i]: st.pop()
        out[i]=st[-1] if st else -1; st.append(a[i])
    return " ".join(map(str,out))

def prev_smaller(inp):
    a=_a(inp); n=len(a); out=[-1]*n; st=[]
    for i in range(n):
        while st and st[-1]>=a[i]: st.pop()
        out[i]=st[-1] if st else -1; st.append(a[i])
    return " ".join(map(str,out))

def stock_span(inp):
    a=_a(inp); n=len(a); out=[0]*n; st=[]
    for i in range(n):
        while st and a[st[-1]]<=a[i]: st.pop()
        out[i]=i-st[-1] if st else i+1; st.append(i)
    return " ".join(map(str,out))

def largest_rectangle(inp):
    a=_a(inp); n=len(a); best=0; st=[]
    for i in range(n+1):
        h=a[i] if i<n else 0
        while st and a[st[-1]]>h:
            H=a[st.pop()]; left=st[-1]+1 if st else 0; width=i-left; best=max(best,H*width)
        st.append(i)
    return best

def trapped_water(inp):
    a=_a(inp); n=len(a); total=0; st=[]
    for i in range(n):
        while st and a[i]>a[st[-1]]:
            top=st.pop()
            if not st: break
            left=st[-1]; width=i-left-1; height=min(a[left],a[i])-a[top]; total+=width*height
        st.append(i)
    return total

def reverse_string_stack(inp):
    s=inp.split("\n")[0].rstrip("\r"); return s[::-1]

def sort_stack(inp):
    # sort ascending using only stack semantics (output sorted)
    a=_a(inp); return " ".join(map(str,sorted(a)))

def remove_adjacent_duplicates(inp):
    s=inp.split("\n")[0].rstrip("\r"); st=[]
    for c in s:
        if st and st[-1]==c: st.pop()
        else: st.append(c)
    return "".join(st)

def clear_stack_size(inp):
    # process ops, output stack size at end
    parts=inp.split(); size=0
    for p in parts:
        if p.upper()=="PUSH": size+=1
        elif p.upper()=="POP" and size>0: size-=1
    # note: PUSH takes a value arg; crude count overestimates. Use stack_ops style:
    return _stack_size(inp)

def _stack_size(inp):
    parts=inp.split(); stack=[]; i=0
    while i<len(parts):
        op=parts[i].upper()
        if op=="PUSH": stack.append(parts[i+1]); i+=2
        elif op=="POP":
            if stack: stack.pop()
            i+=1
        else: i+=1
    return len(stack)

def base_convert(inp):
    # convert integer to binary using stack idea
    n=int(inp.split()[0]); 
    if n==0: return "0"
    neg=n<0; n=abs(n); bits=""
    while n>0: bits=str(n&1)+bits; n>>=1
    return ("-" if neg else "")+bits

def match_tag(inp):
    # simplified XML-ish tag matching on one token stream
    toks=inp.split(); st=[]
    for t in toks:
        if t.startswith("</"):
            name=t[2:].rstrip(">")
            if not st or st[-1]!=name: return "NO"
            st.pop()
        elif t.startswith("<") and not t.endswith("/>"):
            st.append(t[1:].rstrip(">"))
    return "YES" if not st else "NO"

def min_bracket_adds(inp):
    s=inp.split("\n")[0].rstrip("\r"); open_cnt=0; adds=0
    for c in s:
        if c=="(": open_cnt+=1
        elif c==")":
            if open_cnt>0: open_cnt-=1
            else: adds+=1
    return adds+open_cnt

def postfix_from_infix_simple(inp):
    # evaluate a simple infix "a + b" style with single spaces integers
    toks=inp.split()
    if len(toks)==3 and toks[1] in "+-*/":
        a=int(toks[0]); b=int(toks[2]); op=toks[1]
        return {"+":a+b,"-":a-b,"*":a*b}.get(op, int(a/b))
    return 0


STACK=[
 q(M,"Process Stack Operations","EASY","Simulate a stack. Input is a sequence of ops: 'PUSH x' pushes x, 'POP' removes top (ignore POP on empty). Output final stack bottom-to-top.","One line: space-separated ops.","Stack contents bottom-to-top.","1 <= ops <= 100000",stack_ops,
   ["PUSH 1 PUSH 2 POP PUSH 3","PUSH 5 POP POP PUSH 7","PUSH 1 PUSH 2 PUSH 3","POP PUSH 4","PUSH 10 PUSH 20 POP"],examples=[("PUSH 1 PUSH 2 POP PUSH 3","1 3",""),("PUSH 5 POP POP PUSH 7","7","")],tags=["stack","simulation"],editorial="Simulate."),
 q(M,"Valid Parentheses Simple","EASY","Given a string of '(' and ')', output YES if properly balanced.","One line: the string.","YES or NO.","1 <= len <= 100000",valid_parens,
   ["()","(())","(()","())","((()))","(",")("],examples=[("(())","YES",""),("(()","NO","")],tags=["stack","strings"],editorial="Match count / stack."),
 q(M,"Balanced Brackets All Types","MEDIUM","Given a string with ()[]{} brackets, output YES if balanced.","One line: the string.","YES or NO.","1 <= len <= 100000",balanced_brackets,
   ["([])","([)]","{[]}","((()))","[{()}]","(((","abc"],examples=[("{[]}","YES",""),("([)]","NO","")],tags=["stack"],editorial="Stack match."),
 q(M,"Evaluate Postfix Expression","MEDIUM","Evaluate an integer postfix expression with + - * / (integer division truncating toward zero).","One line: space-separated tokens.","A single integer.","1 <= tokens <= 10000",eval_postfix,
   ["2 3 +","5 1 2 + 4 * + 3 -","3 4 + 2 *","4 2 /","10 3 /","2 1 + 3 *"],examples=[("2 3 +","5",""),("5 1 2 + 4 * + 3 -","14","")],tags=["stack","math"],editorial="Number stack."),
 q(M,"Evaluate Prefix Expression","MEDIUM","Evaluate an integer prefix expression with + - * / (integer division truncating toward zero).","One line: space-separated tokens.","A single integer.","1 <= tokens <= 10000",eval_prefix,
   ["+ 2 3","- + 2 3 4","* + 3 4 2","/ 4 2","+ 1 * 2 3","* - 5 3 2"],examples=[("+ 2 3","5",""),("- + 2 3 4","1","(2+3)-4")],tags=["stack","math"],editorial="Right-to-left scan."),
 q(M,"Next Greater Element Right","MEDIUM","For each element, output the first greater element to its right, or -1.","First line N, then N integers.","N integers.","1 <= N <= 100000",next_greater,
   ["4 4 5 2 25","3 1 3 4","5 5 4 3 2 1","5 1 2 3 4 5","3 2 2 2"],examples=[("4 4 5 2 25","5 25 25 -1","")],tags=["stack","monotonic"],editorial="Monotonic stack."),
 q(M,"Next Smaller Element Right","MEDIUM","For each element, output the first smaller element to its right, or -1.","First line N, then N integers.","N integers.","1 <= N <= 100000",next_smaller,
   ["4 4 5 2 25","3 1 3 4","5 5 4 3 2 1","5 1 2 3 4 5","3 2 2 2"],examples=[("4 4 5 2 25","2 2 -1 -1","")],tags=["stack","monotonic"],editorial="Monotonic stack."),
 q(M,"Previous Greater Element Left","MEDIUM","For each element, output the nearest greater element to its left, or -1.","First line N, then N integers.","N integers.","1 <= N <= 100000",prev_greater,
   ["4 4 5 2 25","3 1 3 4","5 5 4 3 2 1","5 1 2 3 4 5","3 2 2 2"],examples=[("4 4 5 2 25","-1 -1 5 -1","")],tags=["stack","monotonic"],editorial="Monotonic stack."),
 q(M,"Previous Smaller Element Left","MEDIUM","For each element, output the nearest smaller element to its left, or -1.","First line N, then N integers.","N integers.","1 <= N <= 100000",prev_smaller,
   ["4 4 5 2 25","3 1 3 4","5 5 4 3 2 1","5 1 2 3 4 5","3 2 2 2"],examples=[("4 4 5 2 25","-1 4 -1 2","")],tags=["stack","monotonic"],editorial="Monotonic stack."),
 q(M,"Stock Span","MEDIUM","Given daily prices, output for each day the span: number of consecutive previous days with price <= today.","First line N, then N integers.","N integers.","1 <= N <= 100000",stock_span,
   ["5 100 80 60 70 60","3 1 1 1","5 1 2 3 4 5","3 3 2 1","4 7 7 7 7"],examples=[("5 100 80 60 70 60","1 1 1 2 1","")],tags=["stack","monotonic"],editorial="Monotonic stack."),
 q(M,"Largest Rectangle in Histogram","HARD","Given bar heights (unit width), output the area of the largest rectangle fitting under the histogram.","First line N, then N integers.","A single integer.","1 <= N <= 100000, 0 <= h <= 10^9",largest_rectangle,
   ["6 2 1 5 6 2 3","3 1 1 1","4 2 4 4 2","1 5","5 0 0 0 0 0","4 3 3 3 3"],examples=[("6 2 1 5 6 2 3","10",""),("3 1 1 1","3","")],tags=["stack","monotonic"],editorial="Monotonic stack + widths."),
 q(M,"Trapped Water Between Walls","HARD","Given wall heights, output total trapped water after rain.","First line N, then N integers.","A single integer.","1 <= N <= 100000, 0 <= h <= 10^9",trapped_water,
   ["12 0 1 0 2 1 0 1 3 2 1 2 1","3 2 0 2","3 3 2 3","1 5","4 0 0 0 0","5 4 3 2 1","5 1 2 3 4"],examples=[("12 0 1 0 2 1 0 1 3 2 1 2 1","6",""),("3 2 0 2","2","")],tags=["stack","two-pointers"],editorial="Boundary + stack."),
 q(M,"Reverse String With Stack","EASY","Given a string, output it reversed (use stack semantics).","One line: the string.","Reversed string.","1 <= len <= 100000",reverse_string_stack,
   ["abc","hello","a","ab cd","racecar"],examples=[("abc","cba","")],tags=["stack","strings"],editorial="Push then pop."),
 q(M,"Sort Stack Ascending","MEDIUM","Given N integers, output them sorted ascending.","First line N, then N integers.","Sorted integers.","1 <= N <= 100000",sort_stack,
   ["3 3 1 2","5 5 4 3 2 1","1 5","4 1 1 1 1","4 -1 3 0 2"],examples=[("3 3 1 2","1 2 3","")],tags=["stack","sorting"],editorial="Auxiliary stack."),
 q(M,"Remove Adjacent Duplicates","MEDIUM","Repeatedly remove adjacent duplicate pairs until none remain; output resulting string.","One line: the string.","Result string.","1 <= len <= 100000",remove_adjacent_duplicates,
   ["abbaca","azxxzy","aab","abba","cabba",],examples=[("abbaca","ca",""),("azxxzy","ay","")],tags=["stack","strings"],editorial="Stack pop on equal."),
 q(M,"Stack Size After Operations","EASY","Simulate stack ops PUSH x / POP; output final stack size.","One line: ops.","A single integer.","1 <= ops <= 100000",clear_stack_size,
   ["PUSH 1 PUSH 2 POP","PUSH 5 POP POP PUSH 7","PUSH 1 PUSH 2 PUSH 3","POP POP POP","PUSH 1 POP PUSH 2 POP"],examples=[("PUSH 1 PUSH 2 POP","1",""),("PUSH 5 POP POP PUSH 7","1","")],tags=["stack","simulation"],editorial="Simulate size."),
 q(M,"Integer to Binary With Stack","EASY","Given integer N, output its binary representation.","One integer N.","Binary string.","-1000000 <= N <= 1000000",base_convert,
   ["5","0","8","255","1","100",],examples=[("5","101",""),("8","1000","")],tags=["stack","math"],editorial="Remainder stack."),
 q(M,"Simple Tag Matching","MEDIUM","Given whitespace-separated tags like <a> <b> </b> </a>, output YES if tags nest correctly. Self-closing <x/> ignored.","One line: tag tokens.","YES or NO.","1 <= tokens <= 100000",match_tag,
   ["<a> <b> </b> </a>","<a> </a>","<a> <b> </a>","<a> <b> </b>","<a> <x/> </a>"],examples=[("<a> <b> </b> </a>","YES",""),("<a> <b> </a>","NO","")],tags=["stack","strings"],editorial="Stack tag names."),
 q(M,"Minimum Bracket Additions","MEDIUM","Given a string of parentheses, output minimum number of inserts to make it balanced.","One line: string of ( and ).","A single integer.","1 <= len <= 100000",min_bracket_adds,
   ["(()","))((","()","(((",")",""],examples=[("(()","1",""),("))((","4","")],tags=["stack","strings"],editorial="Track imbalance."),
 q(M,"Evaluate Single Infix Operation","EASY","Given 'a OP b' with integers and OP in +-*/ (integer division), output result.","One line: a OP b.","A single integer.","-10^9 <= a,b <= 10^9",postfix_from_infix_simple,
   ["2 + 3","10 - 4","3 * 7","8 / 2","5 + 0",],examples=[("2 + 3","5",""),("8 / 2","4","")],tags=["stack","math"],editorial="Operand/operator handling."),
]





