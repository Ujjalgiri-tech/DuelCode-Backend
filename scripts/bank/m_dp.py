"""Dynamic Programming module - original questions."""
from _common import q
M="Dynamic Programming"

def fib(inp):
    n=int(inp.split()[0]); a,b=0,1
    for _ in range(n): a,b=b,a+b
    return a

def climbing(inp):
    n=int(inp.split()[0]); a,b=1,1
    for _ in range(n): a,b=b,a+b
    return a

def climbing3(inp):
    n=int(inp.split()[0]); dp=[0]*(n+1); dp[0]=1
    for i in range(1,n+1): dp[i]=dp[i-1]+(dp[i-2] if i>=2 else 0)+(dp[i-3] if i>=3 else 0)
    return dp[n]

def house_robber(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); 
    incl=excl=0
    for x in a: incl,excl=excl+x,max(incl,excl)
    return max(incl,excl)

def house_robber_circle(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n]))
    if n==1: return a[0]
    def rob(arr):
        incl=excl=0
        for x in arr: incl,excl=excl+x,max(incl,excl)
        return max(incl,excl)
    return max(rob(a[:-1]),rob(a[1:]))

def knapsack01(inp):
    t=list(map(int,inp.split())); n=t[0]; W=t[1]; w=t[2:2+n]; val=t[2+n:2+2*n]; dp=[0]*(W+1)
    for i in range(n):
        for cap in range(W,w[i]-1,-1): dp[cap]=max(dp[cap],dp[cap-w[i]]+val[i])
    return dp[W]

def coin_change_ways(inp):
    t=list(map(int,inp.split())); n=t[0]; amount=t[1]; coins=t[2:2+n]; dp=[0]*(amount+1); dp[0]=1
    for c in coins:
        for x in range(c,amount+1): dp[x]+=dp[x-c]
    return dp[amount]

def coin_change_min(inp):
    t=list(map(int,inp.split())); n=t[0]; amount=t[1]; coins=t[2:2+n]; INF=float('inf'); dp=[INF]*(amount+1); dp[0]=0
    for x in range(1,amount+1):
        for c in coins:
            if c<=x and dp[x-c]+1<dp[x]: dp[x]=dp[x-c]+1
    return dp[amount] if dp[amount]!=INF else -1

def lis(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); 
    if n==0: return 0
    dp=[1]*n
    for i in range(n):
        for j in range(i):
            if a[j]<a[i] and dp[j]+1>dp[i]: dp[i]=dp[j]+1
    return max(dp)

def lcs(inp):
    parts=inp.split("\n"); a=parts[0].rstrip("\r"); b=parts[1].rstrip("\r") if len(parts)>1 else ""; m=len(a); n=len(b); dp=[[0]*(n+1) for _ in range(m+1)]
    for i in range(1,m+1):
        for j in range(1,n+1):
            dp[i][j]=dp[i-1][j-1]+1 if a[i-1]==b[j-1] else max(dp[i-1][j],dp[i][j-1])
    return dp[m][n]

def edit_distance(inp):
    parts=inp.split("\n"); a=parts[0].rstrip("\r"); b=parts[1].rstrip("\r") if len(parts)>1 else ""; m=len(a); n=len(b); dp=[[0]*(n+1) for _ in range(m+1)]
    for i in range(m+1): dp[i][0]=i
    for j in range(n+1): dp[0][j]=j
    for i in range(1,m+1):
        for j in range(1,n+1):
            if a[i-1]==b[j-1]: dp[i][j]=dp[i-1][j-1]
            else: dp[i][j]=1+min(dp[i-1][j],dp[i][j-1],dp[i-1][j-1])
    return dp[m][n]

def min_path_sum_grid(inp):
    parts=inp.split("\n"); r,c=map(int,parts[0].split()); grid=[list(map(int,parts[1+i].split())) for i in range(r)]; INF=float('inf'); dp=[[INF]*c for _ in range(r)]; dp[0][0]=grid[0][0]
    for i in range(r):
        for j in range(c):
            if i==0 and j==0: continue
            up=dp[i-1][j] if i>0 else INF; left=dp[i][j-1] if j>0 else INF; dp[i][j]=grid[i][j]+min(up,left)
    return dp[r-1][c-1]

def unique_paths(inp):
    t=inp.split(); r=int(t[0]); c=int(t[1]); dp=[[0]*c for _ in range(r)]
    for i in range(r):
        for j in range(c):
            if i==0 or j==0: dp[i][j]=1
            else: dp[i][j]=dp[i-1][j]+dp[i][j-1]
    return dp[r-1][c-1]

def unique_paths_obstacles(inp):
    parts=inp.split("\n"); r,c=map(int,parts[0].split()); grid=[list(map(int,parts[1+i].split())) for i in range(r)]; dp=[[0]*c for _ in range(r)]
    dp[0][0]=1 if grid[0][0]==0 else 0
    for i in range(r):
        for j in range(c):
            if grid[i][j]==1: dp[i][j]=0; continue
            if i==0 and j==0: continue
            dp[i][j]=(dp[i-1][j] if i>0 else 0)+(dp[i][j-1] if j>0 else 0)
    return dp[r-1][c-1]

def max_sum_subarray_dp(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); best=a[0]; cur=a[0]
    for x in a[1:]: cur=max(x,cur+x); best=max(best,cur)
    return best

def max_product_subarray(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); mx=mn=ans=a[0]
    for x in a[1:]:
        if x<0: mx,mn=mn,mx
        mx=max(x,mx*x); mn=min(x,mn*x); ans=max(ans,mx)
    return ans

def palindrome_partitions_min(inp):
    s=inp.split("\n")[0].rstrip("\r"); n=len(s); INF=float('inf'); dp=[INF]*(n+1); dp[0]=0
    def pal(l,r):
        while l<r:
            if s[l]!=s[r]: return False
            l+=1; r-=1
        return True
    for i in range(1,n+1):
        if pal(0,i-1): dp[i]=0; continue
        for j in range(1,i):
            if pal(j,i-1) and dp[j]+1<dp[i]: dp[i]=dp[j]+1
    return dp[n]

def matrix_chain(inp):
    t=list(map(int,inp.split())); n=t[0]; d=t[1:1+n+1]; INF=float('inf'); dp=[[0]*(n+1) for _ in range(n+1)]
    for length in range(2,n+1):
        for i in range(1,n-length+2):
            j=i+length-1; dp[i][j]=INF
            for k in range(i,j):
                cost=dp[i][k]+dp[k+1][j]+d[i-1]*d[k]*d[j]
                if cost<dp[i][j]: dp[i][j]=cost
    return dp[1][n]

def decode_ways(inp):
    s=inp.split("\n")[0].rstrip("\r")
    if not s: return 0
    n=len(s); dp=[0]*(n+1); dp[0]=1; dp[1]=0 if s[0]=='0' else 1
    for i in range(2,n+1):
        one=int(s[i-1]); two=int(s[i-2:i])
        if 1<=one<=9: dp[i]+=dp[i-1]
        if 10<=two<=26: dp[i]+=dp[i-2]
    return dp[n]

def subset_sum_dp(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); X=int(t[1+n]); dp=set([0])
    for x in a: dp|={s+x for s in list(dp)}
    return "YES" if X in dp else "NO"


DP=[
 q(M,"Fibonacci DP","EASY","Output Nth Fibonacci (F0=0,F1=1).","One integer N.","A single integer.","0 <= N <= 100000",fib,
   ["0","1","5","10","2","7"],examples=[("5","5",""),("0","0","")],tags=["dp"],editorial="DP."),
 q(M,"Climbing Stairs DP","EASY","Ways to climb N stairs with 1/2 steps.","One integer N.","A single integer.","0 <= N <= 100000",climbing,
   ["1","2","3","5","10","0"],examples=[("3","3",""),("2","2","")],tags=["dp"],editorial="DP."),
 q(M,"Climbing Stairs 3 Steps","MEDIUM","Ways to climb N stairs with 1/2/3 steps.","One integer N.","A single integer.","0 <= N <= 100000",climbing3,
   ["1","3","4","5","10","0"],examples=[("4","7",""),("3","4","")],tags=["dp"],editorial="3-state DP."),
 q(M,"House Robber","MEDIUM","Max sum of non-adjacent elements.","First line N, then N integers.","A single integer.","1 <= N <= 100000, 0 <= a[i]",house_robber,
   ["4 1 2 3 1","5 2 7 9 3 1","1 5","3 2 1 1","4 0 0 0 0","3 5 5 5"],examples=[("4 1 2 3 1","4","1+3"),("5 2 7 9 3 1","12","7+3+1... ->12")],tags=["dp"],editorial="Incl/excl."),
 q(M,"House Robber Circular","HARD","Houses in a circle; no two adjacent; output max.","First line N, then N integers.","A single integer.","1 <= N <= 100000, 0 <= a[i]",house_robber_circle,
   ["3 2 3 2","4 1 2 3 1","1 5","3 1 2 3","4 1 2 3 4"],examples=[("3 2 3 2","3",""),("4 1 2 3 1","4","")],tags=["dp"],editorial="Two runs."),
 q(M,"0/1 Knapsack","MEDIUM","Max value within capacity; each item once.","First line N W. Line2 weights. Line3 values.","A single integer.","1 <= N <= 1000, 1 <= W <= 10000",knapsack01,
   ["3 5 2 3 4 4 5 6","2 3 1 2 3 4","4 7 1 3 4 5 2 2 4 1 3","1 1 1 5","3 4 2 3 4 5 5 6"],examples=[("3 5 2 3 4 4 5 6","9","")],tags=["dp","knapsack"],editorial="1D DP."),
 q(M,"Coin Change Ways","MEDIUM","Number of ways to make amount with given coins (unlimited).","First line N amount. Line2 coins.","A single integer.","1 <= N <= 100, 0 <= amount <= 10000",coin_change_ways,
   ["3 4 1 2 3","1 5 2","2 10 5 2","3 0 1 2 3","4 11 1 5 6 9"],examples=[("3 4 1 2 3","4","")],tags=["dp","coins"],editorial="Unbounded knapsack."),
 q(M,"Coin Change Minimum Coins","MEDIUM","Minimum coins to make amount, or -1.","First line N amount. Line2 coins.","A single integer.","1 <= N <= 100, 0 <= amount <= 10000",coin_change_min,
   ["3 11 1 2 5","1 5 2","2 10 5 2","3 0 1 2 3","2 3 2 1"],examples=[("3 11 1 2 5","3","5+5+1"),("1 5 2","-1","")],tags=["dp","coins"],editorial="DP min."),
 q(M,"Longest Increasing Subsequence","MEDIUM","Output length of LIS.","First line N, then N integers.","A single integer.","1 <= N <= 100000",lis,
   ["6 10 9 2 5 3 7","5 1 2 3 4 5","5 5 4 3 2 1","3 1 1 1","1 5","4 3 1 2 4"],examples=[("6 10 9 2 5 3 7","3","...")],tags=["dp","lis"],editorial="Patience/O(n log n)."),
 q(M,"Longest Common Subsequence","MEDIUM","Output LCS length of two strings.","Line1 string A. Line2 string B.","A single integer.","1 <= len <= 5000",lcs,
   ["abcde\nace","abc\nabc","abc\ndef","aaa\naa","abcbdab\nbdcaba"],examples=[("abcde\nace","3",""),("abc\ndef","0","")],tags=["dp","strings"],editorial="2D DP."),
 q(M,"Edit Distance","MEDIUM","Minimum insert/delete/replace operations.","Line1 string A. Line2 string B.","A single integer.","1 <= len <= 5000",edit_distance,
   ["horse\nros","intention\nexecution","abc\nabc","a\n","kitten\nsitting","\nabc"],examples=[("horse\nros","3",""),("kitten\nsitting","3","")],tags=["dp","strings"],editorial="2D DP."),
 q(M,"Minimum Path Sum Grid","MEDIUM","Min sum top-left->bottom-right moving right/down.","First line 'r c', then grid.","A single integer.","1 <= r,c <= 1000",min_path_sum_grid,
   ["3 3\n1 3 1\n1 5 1\n4 2 1","2 2\n1 2\n3 4","1 1\n5","3 3\n1 2 3\n4 5 6\n7 8 9"],examples=[("3 3\n1 3 1\n1 5 1\n4 2 1","7","")],tags=["dp","matrix"],editorial="2D DP."),
 q(M,"Unique Paths Grid","MEDIUM","Ways from top-left to bottom-right moving right/down.","One line: r c.","A single integer.","1 <= r,c <= 1000",unique_paths,
   ["3 3","2 2","1 1","3 7","3 2","4 4"],examples=[("3 3","6",""),("2 2","2","")],tags=["dp","combinatorics"],editorial="DP."),
 q(M,"Unique Paths With Obstacles","MEDIUM","Unique paths avoiding obstacles (1=blocked).","First line 'r c', then grid.","A single integer.","1 <= r,c <= 1000",unique_paths_obstacles,
   ["3 3\n0 0 0\n0 1 0\n0 0 0","2 2\n0 1\n0 0","1 1\n0","3 3\n0 0 0\n1 1 1\n0 0 0"],examples=[("3 3\n0 0 0\n0 1 0\n0 0 0","2","")],tags=["dp","matrix"],editorial="DP."),
 q(M,"Maximum Subarray Sum DP","EASY","Max contiguous subarray sum.","First line N, then N integers.","A single integer.","1 <= N <= 100000",max_sum_subarray_dp,
   ["3 -1 2 -3","5 -2 1 -3 4 -1","3 1 2 3","4 -1 -1 -1 -1","1 5","6 2 -1 2 3 4 -5"],examples=[("3 -1 2 -3","2",""),("3 1 2 3","6","")],tags=["dp","kadane"],editorial="Kadane."),
 q(M,"Maximum Product Subarray","MEDIUM","Max product of contiguous subarray.","First line N, then N integers.","A single integer.","1 <= N <= 100000",max_product_subarray,
   ["3 2 3 -2","4 -2 0 -1 3","3 -1 -2 -3","4 1 2 3 4","3 -2 3 -4"],examples=[("3 2 3 -2","6","")],tags=["dp"],editorial="Track min/max."),
 q(M,"Minimum Palindrome Partitions","HARD","Min cuts to partition string into palindromes.","One line: string.","A single integer.","1 <= len <= 100000",palindrome_partitions_min,
   ["aab","a","abc","aaaa","ababbbabbaba","noon"],examples=[("aab","1","aa|b"),("a","0","")],tags=["dp","strings"],editorial="DP + palindrome."),
 q(M,"Subset Sum YES/NO","MEDIUM","Output YES if a subset sums to X.","First line N. Second line N integers. Third line X.","YES or NO.","1 <= N <= 1000, 0 <= X <= 100000",subset_sum_dp,
   ["3 4 1 2 3","4 9 2 3 5 1","3 7 1 2 4","1 1 1 0","3 0 1 2 3"],examples=[("3 4 1 2 3","YES","1+3"),("3 7 1 2 4","NO","")],tags=["dp","subset"],editorial="Set DP."),
 q(M,"Decode Ways","MEDIUM","Count ways to decode digit string (1=A..26=Z; 0 invalid).","One line: digit string.","A single integer.","1 <= len <= 100000",decode_ways,
   ["12","226","0","10","101","111","27"],examples=[("12","2","A,B|L"),("226","3","")],tags=["dp","strings"],editorial="DP."),
 q(M,"Matrix Chain Minimum Multiplications","HARD","Given dimensions list d[0..N], output min scalar multiplications to multiply N matrices.","First line N. Second line N+1 integers.","A single integer.","1 <= N <= 500",matrix_chain,
   ["1 10 10","2 10 20 30","3 10 30 5 60","3 40 20 30 10","4 5 10 3 12 5","1 1 1"],examples=[("1 10 10","0",""),("2 10 20 30","6000","")],tags=["dp"],editorial="Interval DP."),
]




