"""Binary Trees module - original questions. Trees given as level-order arrays; -1 = null."""
from _common import q
M="Binary Trees"

class N:
    __slots__=("v","l","r")
    def __init__(self,v): self.v=v; self.l=None; self.r=None

def build(arr):
    if not arr or arr[0]==-1: return None
    root=N(arr[0]); q=[root]; i=1
    while q and i<len(arr):
        node=q.pop(0)
        if i<len(arr):
            if arr[i]!=-1: node.l=N(arr[i]); q.append(node.l)
            i+=1
        if i<len(arr):
            if arr[i]!=-1: node.r=N(arr[i]); q.append(node.r)
            i+=1
    return root

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def tree_size(inp):
    r=build(_a(inp)); 
    def f(n): return 0 if not n else 1+f(n.l)+f(n.r)
    return f(r)

def tree_height(inp):
    r=build(_a(inp))
    def f(n): return 0 if not n else 1+max(f(n.l),f(n.r))
    return f(r)

def preorder(inp):
    r=build(_a(inp)); out=[]
    def f(n):
        if not n: return
        out.append(n.v); f(n.l); f(n.r)
    f(r); return " ".join(map(str,out))

def inorder(inp):
    r=build(_a(inp)); out=[]
    def f(n):
        if not n: return
        f(n.l); out.append(n.v); f(n.r)
    f(r); return " ".join(map(str,out))

def postorder(inp):
    r=build(_a(inp)); out=[]
    def f(n):
        if not n: return
        f(n.l); f(n.r); out.append(n.v)
    f(r); return " ".join(map(str,out))

def level_order(inp):
    r=build(_a(inp))
    if not r: return ""
    out=[]; qq=[r]
    while qq:
        n=qq.pop(0); out.append(n.v)
        if n.l: qq.append(n.l)
        if n.r: qq.append(n.r)
    return " ".join(map(str,out))

def count_leaves(inp):
    r=build(_a(inp))
    def f(n):
        if not n: return 0
        if not n.l and not n.r: return 1
        return f(n.l)+f(n.r)
    return f(r)

def max_element(inp):
    r=build(_a(inp)); vals=[]
    def f(n):
        if not n: return
        vals.append(n.v); f(n.l); f(n.r)
    f(r); return max(vals) if vals else -1

def sum_tree(inp):
    r=build(_a(inp))
    def f(n): return 0 if not n else n.v+f(n.l)+f(n.r)
    return f(r)

def diameter(inp):
    r=build(_a(inp)); best=[0]
    def h(n):
        if not n: return 0
        l=h(n.l); rr=h(n.r); best[0]=max(best[0],l+rr); return 1+max(l,rr)
    h(r); return best[0]

def is_bst(inp):
    r=build(_a(inp))
    def ok(n,lo,hi):
        if not n: return True
        if not (lo<n.v<hi): return False
        return ok(n.l,lo,n.v) and ok(n.r,n.v,hi)
    return "YES" if ok(r,float('-inf'),float('inf')) else "NO"

def is_balanced(inp):
    r=build(_a(inp)); bal=[True]
    def h(n):
        if not n: return 0
        l=h(n.l); rr=h(n.r)
        if abs(l-rr)>1: bal[0]=False
        return 1+max(l,rr)
    h(r); return "YES" if bal[0] else "NO"

def is_symmetric(inp):
    r=build(_a(inp))
    def m(a,b):
        if not a and not b: return True
        if not a or not b: return False
        return a.v==b.v and m(a.l,b.r) and m(a.r,b.l)
    return "YES" if (r and m(r.l,r.r) or not r) else "NO"

def left_view(inp):
    r=build(_a(inp)); out=[]
    if not r: return ""
    qq=[r]
    while qq:
        nxt=[]; out.append(qq[0].v)
        for n in qq:
            if n.l: nxt.append(n.l)
            if n.r: nxt.append(n.r)
        qq=nxt
    return " ".join(map(str,out))

def right_view(inp):
    r=build(_a(inp)); out=[]
    if not r: return ""
    qq=[r]
    while qq:
        nxt=[]; out.append(qq[-1].v)
        for n in qq:
            if n.l: nxt.append(n.l)
            if n.r: nxt.append(n.r)
        qq=nxt
    return " ".join(map(str,out))

def invert_tree(inp):
    r=build(_a(inp))
    def f(n):
        if not n: return
        n.l,n.r=n.r,n.l; f(n.l); f(n.r)
    f(r); 
    out=[]; qq=[r] if r else []
    # level order with nulls trimmed
    while qq:
        n=qq.pop(0); out.append(n.v)
        if n.l: qq.append(n.l)
        if n.r: qq.append(n.r)
    return " ".join(map(str,out))

def count_full_nodes(inp):
    r=build(_a(inp))
    def f(n):
        if not n: return 0
        c=1 if (n.l and n.r) else 0; return c+f(n.l)+f(n.r)
    return f(r)

def count_half_nodes(inp):
    r=build(_a(inp))
    def f(n):
        if not n: return 0
        c=1 if bool(n.l)!=bool(n.r) else 0; return c+f(n.l)+f(n.r)
    return f(r)

def min_depth(inp):
    r=build(_a(inp))
    if not r: return 0
    qq=[(r,0)]
    while qq:
        n,d=qq.pop(0)
        if not n.l and not n.r: return d
        if n.l: qq.append((n.l,d+1))
        if n.r: qq.append((n.r,d+1))
    return 0

def sum_root_to_leaf(inp):
    # concatenated root->leaf path values (digit concatenation) summed over leaves
    r=build(_a(inp)); total=[0]
    def f(n,acc):
        if not n: return
        cur=acc + str(n.v)
        if not n.l and not n.r: total[0]+=int(cur); return
        f(n.l,cur); f(n.r,cur)
    f(r,""); return total[0]

def max_path_sum(inp):
    r=build(_a(inp)); best=[float('-inf')]
    def h(n):
        if not n: return 0
        l=max(0,h(n.l)); rr=max(0,h(n.r)); best[0]=max(best[0],n.v+l+rr); return n.v+max(l,rr)
    h(r); return best[0] if r else 0

def print_kth_level(inp):
    # extra last token K
    t=inp.split(); n=int(t[0]); arr=list(map(int,t[1:1+n])); K=int(t[1+n]); r=build(arr); out=[]
    def f(node,d):
        if not node: return
        if d==K: out.append(node.v); return
        f(node.l,d+1); f(node.r,d+1)
    f(r,0); return " ".join(map(str,out))

def lca_bst(inp):
    # BST + last two tokens p q
    t=inp.split(); n=int(t[0]); arr=list(map(int,t[1:1+n])); p=int(t[1+n]); qq=int(t[2+n]); r=build(arr)
    cur=r
    while cur:
        if p<cur.v and qq<cur.v: cur=cur.l
        elif p>cur.v and qq>cur.v: cur=cur.r
        else: return cur.v
    return -1


TREES=[
 q(M,"Binary Tree Size","EASY","Output number of nodes. Tree given level-order; -1=null.","First line N, then N integers.","A single integer.","1 <= N <= 100000",tree_size,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1","4 1 1 1 1"],examples=[("3 1 2 3","3",""),("7 1 2 3 -1 -1 4 5","5","")],tags=["trees"],editorial="Recurse."),
 q(M,"Binary Tree Height","EASY","Output height (edges; empty=0).","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",tree_height,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1","4 1 1 1 1"],examples=[("3 1 2 3","2",""),("1 5","1","")],tags=["trees"],editorial="Recurse."),
 q(M,"Preorder Traversal","EASY","Output preorder traversal.","First line N, then N integers (-1=null).","Node values.","1 <= N <= 100000",preorder,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1"],examples=[("3 1 2 3","1 2 3",""),("7 1 2 3 -1 -1 4 5","1 2 3 4 5","")],tags=["trees"],editorial="Root,L,R."),
 q(M,"Inorder Traversal","EASY","Output inorder traversal.","First line N, then N integers (-1=null).","Node values.","1 <= N <= 100000",inorder,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1"],examples=[("3 1 2 3","2 1 3",""),("7 1 2 3 -1 -1 4 5","2 1 4 3 5","")],tags=["trees"],editorial="L,Root,R."),
 q(M,"Postorder Traversal","EASY","Output postorder traversal.","First line N, then N integers (-1=null).","Node values.","1 <= N <= 100000",postorder,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1"],examples=[("3 1 2 3","2 3 1",""),("7 1 2 3 -1 -1 4 5","2 4 5 3 1","")],tags=["trees"],editorial="L,R,Root."),
 q(M,"Level Order Traversal","EASY","Output level-order traversal.","First line N, then N integers (-1=null).","Node values.","1 <= N <= 100000",level_order,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1"],examples=[("3 1 2 3","1 2 3",""),("7 1 2 3 -1 -1 4 5","1 2 3 4 5","")],tags=["trees","bfs"],editorial="Queue."),
 q(M,"Count Leaf Nodes","EASY","Output number of leaf nodes.","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",count_leaves,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1","4 1 1 1 1"],examples=[("3 1 2 3","2",""),("7 1 2 3 -1 -1 4 5","3","")],tags=["trees"],editorial="No children."),
 q(M,"Maximum Element in Tree","EASY","Output maximum node value.","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",max_element,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1","4 1 9 1 1"],examples=[("3 1 2 3","3",""),("4 1 9 1 1","9","")],tags=["trees"],editorial="Scan."),
 q(M,"Sum of All Nodes","EASY","Output sum of node values.","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",sum_tree,
   ["1 5","3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 -1","4 -1 2 -3 4"],examples=[("3 1 2 3","6","")],tags=["trees"],editorial="Recurse."),
 q(M,"Tree Diameter","MEDIUM","Output diameter (longest path in edges).","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",diameter,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","1 5","3 1 -1 2","4 1 2 3 4","2 1 2"],examples=[("3 1 2 3","2",""),("7 1 2 3 -1 -1 4 5","3","")],tags=["trees"],editorial="Height combine."),
 q(M,"Check Binary Search Tree","MEDIUM","Output YES if valid BST.","First line N, then N integers (-1=null).","YES or NO.","1 <= N <= 100000",is_bst,
   ["3 2 1 3","3 1 2 3","7 4 2 5 1 3 6 7","3 2 2 3","1 5","5 5 3 7 2 4 6"],examples=[("3 2 1 3","YES",""),("3 1 2 3","NO","")],tags=["trees","bst"],editorial="Range check."),
 q(M,"Check Balanced Tree","MEDIUM","Output YES if height-balanced (|left-right|<=1).","First line N, then N integers (-1=null).","YES or NO.","1 <= N <= 100000",is_balanced,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","3 1 -1 2","1 5","4 1 2 -1 3","5 1 2 3 -1 -1 4"],examples=[("3 1 2 3","YES",""),("3 1 -1 2","YES","heights differ<=1")],tags=["trees"],editorial="Height check."),
 q(M,"Symmetric Tree","MEDIUM","Output YES if mirror symmetric.","First line N, then N integers (-1=null).","YES or NO.","1 <= N <= 100000",is_symmetric,
   ["3 1 2 2","3 1 2 3","7 1 2 2 3 -1 -1 3","1 5","3 1 2 -1"],examples=[("3 1 2 2","YES",""),("3 1 2 3","NO","")],tags=["trees"],editorial="Mirror check."),
 q(M,"Left View of Tree","MEDIUM","Output first node of each level.","First line N, then N integers (-1=null).","Node values.","1 <= N <= 100000",left_view,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","1 5","3 1 -1 2","4 1 2 3 4"],examples=[("3 1 2 3","1 2",""),("7 1 2 3 -1 -1 4 5","1 2 4","")],tags=["trees","bfs"],editorial="First per level."),
 q(M,"Right View of Tree","MEDIUM","Output last node of each level.","First line N, then N integers (-1=null).","Node values.","1 <= N <= 100000",right_view,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","1 5","3 1 -1 2","4 1 2 3 4"],examples=[("3 1 2 3","1 3",""),("7 1 2 3 -1 -1 4 5","1 3 5","")],tags=["trees","bfs"],editorial="Last per level."),
 q(M,"Invert Binary Tree","EASY","Mirror the tree; output level-order.","First line N, then N integers (-1=null).","Level-order values.","1 <= N <= 100000",invert_tree,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","1 5","3 1 -1 2","4 1 2 3 4"],examples=[("3 1 2 3","1 3 2",""),("7 1 2 3 -1 -1 4 5","1 3 2 5 4","")],tags=["trees"],editorial="Swap children."),
 q(M,"Count Full Nodes","EASY","Count nodes with both children.","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",count_full_nodes,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","1 5","3 1 -1 2","4 1 2 3 4"],examples=[("3 1 2 3","1",""),("7 1 2 3 -1 -1 4 5","2","")],tags=["trees"],editorial="Both children."),
 q(M,"Count Half Nodes","EASY","Count nodes with exactly one child.","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",count_half_nodes,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","1 5","3 1 -1 2","4 1 2 3 4"],examples=[("3 1 -1 2","1",""),("3 1 2 3","0","")],tags=["trees"],editorial="One child."),
 q(M,"Minimum Depth","MEDIUM","Output min edges root->leaf.","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",min_depth,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","1 5","3 1 -1 2","4 1 2 -1 3","5 1 2 3 -1 -1 4"],examples=[("3 1 2 3","1",""),("3 1 -1 2","1","")],tags=["trees","bfs"],editorial="BFS."),
 q(M,"Sum of Root-to-Leaf Numbers","MEDIUM","Sum over leaves of concatenated root->leaf path values.","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",sum_root_to_leaf,
   ["3 1 2 3","7 1 2 3 -1 -1 4 5","1 5","3 1 -1 2","4 1 2 3 4"],examples=[("3 1 2 3","25","12+13"),("1 5","5","")],tags=["trees"],editorial="Path sums."),
 q(M,"Binary Tree Maximum Path Sum","HARD","Output maximum path sum between any two nodes.","First line N, then N integers (-1=null).","A single integer.","1 <= N <= 100000",max_path_sum,
   ["3 1 2 3","7 -10 9 20 -1 -1 15 7","1 -3","4 1 2 3 4","3 2 1 3","5 5 4 8 11 -1 13","3 -1 -2 -3"],examples=[("3 1 2 3","6",""),("7 -10 9 20 -1 -1 15 7","42","")],tags=["trees"],editorial="Post-order."),
]




