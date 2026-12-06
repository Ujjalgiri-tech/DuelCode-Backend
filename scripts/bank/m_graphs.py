"""Graphs module - original questions. Graphs as edge lists; vertices 0..n-1."""
from _common import q
from collections import deque
M="Graphs"

def parse(inp, directed=False):
    t=list(map(int,inp.split())); n=t[0]; m=t[1]; adj=[[] for _ in range(n)]; edges=[]; i=2
    for _ in range(m):
        u=t[i]; v=t[i+1]; w=t[i+2] if len(t)>i+2 and False else None; i+=2
        edges.append((u,v)); adj[u].append(v)
        if not directed: adj[v].append(u)
    return n,m,adj,edges

def count_edges(inp): t=inp.split(); return int(t[1])
def count_vertices(inp): return int(inp.split()[0])

def degree_of(inp):
    t=list(map(int,inp.split())); n=t[0]; m=t[1]; x=t[-1]; deg=0; i=2
    for _ in range(m):
        u=t[i]; v=t[i+1]; i+=2
        if u==x: deg+=1
        if v==x: deg+=1
    return deg

def connected_components(inp):
    n,m,adj,edges=parse(inp); seen=[False]*n; comp=0
    for s in range(n):
        if seen[s]: continue
        comp+=1; st=[s]; seen[s]=True
        while st:
            u=st.pop()
            for v in adj[u]:
                if not seen[v]: seen[v]=True; st.append(v)
    return comp

def is_connected(inp):
    n,m,adj,edges=parse(inp)
    if n==0: return "YES"
    seen=[False]*n; st=[0]; seen[0]=True
    while st:
        u=st.pop()
        for v in adj[u]:
            if not seen[v]: seen[v]=True; st.append(v)
    return "YES" if all(seen) else "NO"

def bfs_order(inp):
    t=list(map(int,inp.split())); n=t[0]; m=t[1]; src=t[2]; adj=[[] for _ in range(n)]; i=3
    for _ in range(m):
        u=t[i]; v=t[i+1]; i+=2; adj[u].append(v); adj[v].append(u)
    for a in adj: a.sort()
    seen=[False]*n; out=[]; dq=deque([src]); seen[src]=True
    while dq:
        u=dq.popleft(); out.append(u)
        for v in adj[u]:
            if not seen[v]: seen[v]=True; dq.append(v)
    return " ".join(map(str,out))

def dfs_order(inp):
    t=list(map(int,inp.split())); n=t[0]; m=t[1]; src=t[2]; adj=[[] for _ in range(n)]; i=3
    for _ in range(m):
        u=t[i]; v=t[i+1]; i+=2; adj[u].append(v); adj[v].append(u)
    for a in adj: a.sort(reverse=True)
    seen=[False]*n; out=[]; st=[src]; seen[src]=True
    # recursive-style DFS smallest-first
    def dfs(u):
        out.append(u)
        for v in sorted(adj[u]):
            if not seen[v]: seen[v]=True; dfs(v)
    seen[src]=True; dfs(src)
    return " ".join(map(str,out))

def shortest_path_unweighted(inp):
    t=list(map(int,inp.split())); n=t[0]; m=t[1]; src=t[2]; dst=t[3]; adj=[[] for _ in range(n)]; i=4
    for _ in range(m):
        u=t[i]; v=t[i+1]; i+=2; adj[u].append(v); adj[v].append(u)
    dist=[-1]*n; dist[src]=0; dq=deque([src])
    while dq:
        u=dq.popleft()
        for v in adj[u]:
            if dist[v]==-1: dist[v]=dist[u]+1; dq.append(v)
    return dist[dst]

def is_bipartite(inp):
    n,m,adj,edges=parse(inp); color=[-1]*n
    for s in range(n):
        if color[s]!=-1: continue
        color[s]=0; dq=deque([s])
        while dq:
            u=dq.popleft()
            for v in adj[u]:
                if color[v]==-1: color[v]=color[u]^1; dq.append(v)
                elif color[v]==color[u]: return "NO"
    return "YES"

def has_cycle_undirected(inp):
    n,m,adj,edges=parse(inp); seen=[False]*n
    def dfs(u,p):
        seen[u]=True
        for v in adj[u]:
            if not seen[v]:
                if dfs(v,u): return True
            elif v!=p: return True
        return False
    for s in range(n):
        if not seen[s] and dfs(s,-1): return "YES"
    return "NO"

def has_cycle_directed(inp):
    n,m,adj,edges=parse(inp,directed=True); state=[0]*n
    def dfs(u):
        state[u]=1
        for v in adj[u]:
            if state[v]==1: return True
            if state[v]==0 and dfs(v): return True
        state[u]=2; return False
    for s in range(n):
        if state[s]==0 and dfs(s): return "YES"
    return "NO"

def indegrees(inp):
    n,m,adj,edges=parse(inp,directed=True); deg=[0]*n
    for u,v in edges: deg[v]+=1
    return " ".join(map(str,deg))

def outdegrees(inp):
    n,m,adj,edges=parse(inp,directed=True); deg=[0]*n
    for u,v in edges: deg[u]+=1
    return " ".join(map(str,deg))

def topo_sort(inp):
    n,m,adj,edges=parse(inp,directed=True); indeg=[0]*n
    for u,v in edges: indeg[v]+=1
    import heapq; heap=[i for i in range(n) if indeg[i]==0]; heapq.heapify(heap); out=[]
    while heap:
        u=heapq.heappop(heap); out.append(u)
        for v in adj[u]:
            indeg[v]-=1
            if indeg[v]==0: heapq.heappush(heap,v)
    return " ".join(map(str,out)) if len(out)==n else "-1"

def is_tree(inp):
    n,m,adj,edges=parse(inp)
    if m!=n-1: return "NO"
    return is_connected(inp)

def reachable(inp):
    t=list(map(int,inp.split())); n=t[0]; m=t[1]; src=t[2]; dst=t[3]; adj=[[] for _ in range(n)]; i=4
    for _ in range(m):
        u=t[i]; v=t[i+1]; i+=2; adj[u].append(v); adj[v].append(u)
    seen=[False]*n; st=[src]; seen[src]=True
    while st:
        u=st.pop()
        for v in adj[u]:
            if not seen[v]: seen[v]=True; st.append(v)
    return "YES" if seen[dst] else "NO"

def num_islands(inp):
    parts=inp.split("\n"); rows=int(parts[0].split()[0]); cols=int(parts[0].split()[1]); grid=[list(parts[1+r].split()) for r in range(rows)]; count=0
    def flood(r,c):
        if r<0 or r>=rows or c<0 or c>=cols or grid[r][c]!='1': return
        grid[r][c]='0'; flood(r+1,c); flood(r-1,c); flood(r,c+1); flood(r,c-1)
    for r in range(rows):
        for c in range(cols):
            if grid[r][c]=='1': count+=1; flood(r,c)
    return count

def dijkstra(inp):
    t=list(map(int,inp.split())); n=t[0]; m=t[1]; src=t[2]; adj=[[] for _ in range(n)]; i=3
    for _ in range(m):
        u=t[i]; v=t[i+1]; w=t[i+2]; i+=3; adj[u].append((v,w)); adj[v].append((u,w))
    import heapq; INF=float('inf'); dist=[INF]*n; dist[src]=0; h=[(0,src)]
    while h:
        d,u=heapq.heappop(h)
        if d>dist[u]: continue
        for v,w in adj[u]:
            if dist[u]+w<dist[v]: dist[v]=dist[u]+w; heapq.heappush(h,(dist[v],v))
    return " ".join(map(str,[d if d!=INF else -1 for d in dist]))

def max_edges_in_undirected(inp):
    n=int(inp.split()[0]); return n*(n-1)//2

def count_self_loops(inp):
    t=list(map(int,inp.split())); n=t[0]; m=t[1]; c=0; i=2
    for _ in range(m):
        if t[i]==t[i+1]: c+=1
        i+=2
    return c


GRAPHS=[
 q(M,"Count Graph Edges","EASY","Output number of edges.","First line 'n m', then m edges 'u v'.","A single integer.","1 <= n <= 100000, 0 <= m <= 100000",count_edges,
   ["3 2 0 1 1 2","2 1 0 1","4 0","4 4 0 1 1 2 2 3 3 0"],examples=[("3 2 0 1 1 2","2","")],tags=["graphs"],editorial="m."),
 q(M,"Count Graph Vertices","EASY","Output number of vertices.","First line 'n m', then m edges.","A single integer.","1 <= n <= 100000",count_vertices,
   ["3 2 0 1 1 2","2 1 0 1","4 0","4 4 0 1 1 2 2 3 3 0"],examples=[("3 2 0 1 1 2","3","")],tags=["graphs"],editorial="n."),
 q(M,"Degree of Vertex","EASY","Output degree of vertex X (undirected).","First line 'n m', then m edges, then X.","A single integer.","1 <= n <= 100000",degree_of,
   ["3 2 0 1 1 2 1","4 4 0 1 1 2 2 3 3 0 0","2 1 0 1 1","3 0 5 0"],examples=[("3 2 0 1 1 2 1","2","")],tags=["graphs"],editorial="Count incident."),
 q(M,"Connected Components Count","MEDIUM","Output number of connected components.","First line 'n m', then m edges.","A single integer.","1 <= n <= 100000",connected_components,
   ["4 2 0 1 2 3","3 0","4 4 0 1 1 2 2 3 3 0","5 2 0 1 2 3","1 0"],examples=[("4 2 0 1 2 3","2",""),("3 0","3","")],tags=["graphs","dfs"],editorial="Flood fill."),
 q(M,"Check Graph Connected","MEDIUM","Output YES if undirected graph is connected.","First line 'n m', then m edges.","YES or NO.","1 <= n <= 100000",is_connected,
   ["3 2 0 1 1 2","4 2 0 1 2 3","4 4 0 1 1 2 2 3 3 0","1 0","2 0"],examples=[("3 2 0 1 1 2","YES",""),("4 2 0 1 2 3","NO","")],tags=["graphs"],editorial="One component."),
 q(M,"BFS Traversal Order","MEDIUM","Output BFS order from source; neighbors ascending.","First line 'n m src', then m edges.","Visit order.","1 <= n <= 100000",bfs_order,
   ["4 3 0 0 1 1 2 2 3","3 2 0 0 1 1 2","5 4 0 0 1 0 2 1 3 2 4","1 0 0"],examples=[("4 3 0 0 1 1 2 2 3","0 1 2 3","")],tags=["graphs","bfs"],editorial="Queue."),
 q(M,"DFS Traversal Order","MEDIUM","Output DFS preorder from source; neighbors ascending.","First line 'n m src', then m edges.","Visit order.","1 <= n <= 100000",dfs_order,
   ["4 3 0 0 1 1 2 2 3","3 2 0 0 1 1 2","5 4 0 0 1 0 2 1 3 2 4","1 0 0"],examples=[("4 3 0 0 1 1 2 2 3","0 1 2 3","")],tags=["graphs","dfs"],editorial="Recursion."),
 q(M,"Shortest Path Unweighted","MEDIUM","Output shortest edge count src->dst or -1.","First line 'n m src dst', then m edges.","A single integer.","1 <= n <= 100000",shortest_path_unweighted,
   ["4 4 0 3 0 1 1 2 2 3 0 3","3 2 0 2 0 1 1 2","2 0 0 1","4 3 0 3 0 1 1 2 2 3"],examples=[("4 4 0 3 0 1 1 2 2 3 0 3","1","direct"),("4 3 0 3 0 1 1 2 2 3","3","")],tags=["graphs","bfs"],editorial="BFS."),
 q(M,"Check Bipartite Graph","MEDIUM","Output YES if graph is bipartite.","First line 'n m', then m edges.","YES or NO.","1 <= n <= 100000",is_bipartite,
   ["4 4 0 1 1 2 2 3 3 0","3 3 0 1 1 2 2 0","2 1 0 1","3 0"],examples=[("4 4 0 1 1 2 2 3 3 0","YES",""),("3 3 0 1 1 2 2 0","NO","")],tags=["graphs"],editorial="2-color."),
 q(M,"Cycle Detection Undirected","MEDIUM","Output YES if undirected graph has a cycle.","First line 'n m', then m edges.","YES or NO.","1 <= n <= 100000",has_cycle_undirected,
   ["3 3 0 1 1 2 2 0","3 2 0 1 1 2","4 4 0 1 1 2 2 3 3 0","2 0","3 1 0 1","4 2 0 1 2 3"],examples=[("3 3 0 1 1 2 2 0","YES",""),("3 2 0 1 1 2","NO","")],tags=["graphs"],editorial="DFS."),
 q(M,"Cycle Detection Directed","MEDIUM","Output YES if directed graph has a cycle.","First line 'n m', then m edges 'u v'.","YES or NO.","1 <= n <= 100000",has_cycle_directed,
   ["3 3 0 1 1 2 2 0","3 2 0 1 1 2","2 1 0 1","4 3 0 1 1 2 2 3","3 1 0 1","4 2 0 1 1 2"],examples=[("3 3 0 1 1 2 2 0","YES",""),("3 2 0 1 1 2","NO","")],tags=["graphs","topological-sort"],editorial="DFS colors."),
 q(M,"Indegree of Each Vertex","EASY","Output indegree list for directed graph.","First line 'n m', then m edges 'u v'.","n integers.","1 <= n <= 100000",indegrees,
   ["3 2 0 1 1 2","4 3 0 1 1 2 2 3","2 1 0 1","3 0"],examples=[("3 2 0 1 1 2","0 1 1","")],tags=["graphs"],editorial="Count."),
 q(M,"Outdegree of Each Vertex","EASY","Output outdegree list for directed graph.","First line 'n m', then m edges 'u v'.","n integers.","1 <= n <= 100000",outdegrees,
   ["3 2 0 1 1 2","4 3 0 1 1 2 2 3","2 1 0 1","3 0"],examples=[("3 2 0 1 1 2","1 1 0","")],tags=["graphs"],editorial="Count."),
 q(M,"Topological Sort","MEDIUM","Output lexicographic topological order, or -1 if cyclic.","First line 'n m', then m edges 'u v'.","n integers or -1.","1 <= n <= 100000",topo_sort,
   ["4 3 0 1 1 2 2 3","3 3 0 1 1 2 2 0","2 1 0 1","4 2 0 1 2 3","3 0"],examples=[("4 3 0 1 1 2 2 3","0 1 2 3",""),("3 3 0 1 1 2 2 0","-1","")],tags=["graphs","topological-sort"],editorial="Kahn."),
 q(M,"Check Tree","MEDIUM","Output YES if undirected graph is a tree (connected + n-1 edges).","First line 'n m', then m edges.","YES or NO.","1 <= n <= 100000",is_tree,
   ["3 2 0 1 1 2","3 3 0 1 1 2 2 0","4 2 0 1 2 3","1 0","2 1 0 1"],examples=[("3 2 0 1 1 2","YES",""),("3 3 0 1 1 2 2 0","NO","")],tags=["graphs","trees"],editorial="Edges + connected."),
 q(M,"Node Reachability","MEDIUM","Output YES if dst reachable from src.","First line 'n m src dst', then m edges.","YES or NO.","1 <= n <= 100000",reachable,
   ["4 3 0 3 0 1 1 2 2 3","4 2 0 3 0 1 2 3","2 0 0 1","3 1 0 2 0 1"],examples=[("4 3 0 3 0 1 1 2 2 3","YES",""),("4 2 0 3 0 1 2 3","NO","")],tags=["graphs","dfs"],editorial="DFS/BFS."),
 q(M,"Count Islands in Grid","MEDIUM","Given a grid of 0/1, count connected 1-regions (4-directional).","First line 'rows cols', then grid rows.","A single integer.","1 <= rows,cols <= 1000",num_islands,
   ["4 5\n1 1 0 0 0\n1 1 0 0 0\n0 0 1 0 0\n0 0 0 1 1","3 3\n1 0 1\n0 1 0\n1 0 1","1 1\n1","2 2\n0 0\n0 0"],examples=[("4 5\n1 1 0 0 0\n1 1 0 0 0\n0 0 1 0 0\n0 0 0 1 1","3","")],tags=["graphs","dfs","matrix"],editorial="Flood fill."),
 q(M,"Shortest Path Weighted (Dijkstra)","MEDIUM","Weighted undirected; output shortest distances from src (-1 unreachable).","First line 'n m src', then m edges 'u v w'.","n integers.","1 <= n <= 100000, 0 <= w",dijkstra,
   ["4 4 0 0 1 1 1 2 2 2 3 1 3 4 3 4","3 3 0 0 1 5 1 2 1 0 2 10","2 0 0","3 1 0 0 1 7"],examples=[("4 4 0 0 1 1 1 2 2 2 3 1 3 4 3 4","0 1 2 3","")],tags=["graphs","dijkstra"],editorial="Priority queue."),
 q(M,"Maximum Edges Simple Graph","EASY","Output max edges in a simple undirected graph with N vertices.","One integer N.","A single integer.","1 <= N <= 100000",max_edges_in_undirected,
   ["1","2","3","4","5","100"],examples=[("3","3",""),("4","6","")],tags=["graphs","math"],editorial="N choose 2."),
 q(M,"Count Self Loops","EASY","Output number of self-loop edges (u==v).","First line 'n m', then m edges 'u v'.","A single integer.","1 <= n <= 100000",count_self_loops,
   ["3 2 0 0 1 2","3 3 0 1 1 1 2 2","2 1 0 1","4 4 0 0 1 1 2 2 3 3"],examples=[("3 2 0 0 1 2","1","")],tags=["graphs"],editorial="Count u==v."),
]

