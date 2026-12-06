"""Greedy Algorithms module - original questions."""
from _common import q
M="Greedy Algorithms"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def activity_selection(inp):
    # pairs (start,end); max non-overlapping
    t=list(map(int,inp.split())); n=t[0]; acts=[(t[1+2*i],t[2+2*i]) for i in range(n)]; acts.sort(key=lambda x:(x[1],x[0])); count=0; last=-1
    for s,e in acts:
        if s>=last: count+=1; last=e
    return count

def min_meeting_rooms(inp):
    t=list(map(int,inp.split())); n=t[0]; iv=[(t[1+2*i],t[2+2*i]) for i in range(n)]; ev=[]
    for s,e in iv: ev.append((s,1)); ev.append((e,-1))
    ev.sort(key=lambda x:(x[0],x[1])); cur=best=0
    for _,d in ev: cur+=d; best=max(best,cur)
    return best

def min_platforms(inp):
    return min_meeting_rooms(inp)

def fractional_knapsack(inp):
    t=list(map(int,inp.split())); n=t[0]; W=t[1]; items=sorted([(t[2+2*i],t[3+2*i]) for i in range(n)],key=lambda x:x[1]/x[0] if x[0]>0 else 0,reverse=True); cap=W; val=0.0
    for w,v in items:
        if cap<=0: break
        take=min(w,cap); val+=take*(v/w if w>0 else 0); cap-=take
    return round(val,2)

def min_coins_greedy(inp):
    t=list(map(int,inp.split())); n=t[0]; amount=t[1]; coins=sorted(t[2:2+n],reverse=True); used=0
    for c in coins:
        used+=amount//c; amount%=c
    return used if amount==0 else -1

def assign_mice_holes(inp):
    t=list(map(int,inp.split())); n=t[0]; mice=sorted(t[1:1+n]); holes=sorted(t[1+n:1+2*n]); return max(abs(m-h) for m,h in zip(mice,holes))

def min_arrows(inp):
    t=list(map(int,inp.split())); n=t[0]; balloons=sorted([(t[1+2*i],t[2+2*i]) for i in range(n)],key=lambda x:x[1]); arrows=0; last=None
    for s,e in balloons:
        if last is None or s>last: arrows+=1; last=e
    return arrows

def merge_intervals_count(inp):
    t=list(map(int,inp.split())); n=t[0]; iv=sorted([(t[1+2*i],t[2+2*i]) for i in range(n)]); merged=0; cur_end=None
    for s,e in iv:
        if cur_end is None or s>cur_end: merged+=1; cur_end=e
        else: cur_end=max(cur_end,e)
    return merged

def reorganize_string(inp):
    s=inp.split("\n")[0].rstrip("\r"); from collections import Counter
    c=Counter(s); 
    if max(c.values()) > (len(s)+1)//2: return "NO"
    return "YES"

def min_deletions_balance(inp):
    s=inp.split("\n")[0].rstrip("\r"); from collections import Counter; c=Counter(s); mx=max(c.values()); return len(s)-mx

def jump_game(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); reach=0
    for i in range(n):
        if i>reach: return "NO"
        reach=max(reach,i+a[i])
    return "YES"

def jump_game_min(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); reach=0; end=0; jumps=0
    for i in range(n-1):
        reach=max(reach,i+a[i])
        if i==end: jumps+=1; end=reach
    return jumps


def gas_station_start(inp):
    t=list(map(int,inp.split())); n=t[0]; gas=t[1:1+n]; cost=t[1+n:1+2*n]; total=0; tank=0; start=0
    for i in range(n):
        total+=gas[i]-cost[i]; tank+=gas[i]-cost[i]
        if tank<0: start=i+1; tank=0
    return start if total>=0 else -1

def min_refuel_stops(inp):
    # target, startFuel, stations...(position fuel); greedy with max-heap
    t=list(map(int,inp.split())); target=t[0]; start=t[1]; n=t[2]; stations=[(t[3+2*i],t[4+2*i]) for i in range(n)]; stations.sort()
    import heapq; heap=[]; i=0; fuel=start; stops=0; pos=0
    while fuel<target:
        while i<n and stations[i][0]<=fuel:
            heapq.heappush(heap,-stations[i][1]); i+=1
        if not heap: return -1
        fuel+=-heapq.heappop(heap); stops+=1
    return stops

def can_place_flowers(inp):
    t=list(map(int,inp.split())); n=t[0]; flowerbed=t[1:1+n]; k=t[1+n]; count=0
    for i in range(n):
        if flowerbed[i]==0 and (i==0 or flowerbed[i-1]==0) and (i==n-1 or flowerbed[i+1]==0):
            flowerbed[i]=1; count+=1
    return "YES" if count>=k else "NO"

def lemonade_change(inp):
    t=list(map(int,inp.split())); n=t[0]; bills=t[1:1+n]; five=ten=0
    for b in bills:
        if b==5: five+=1
        elif b==10:
            if five<1: return "NO"
            five-=1; ten+=1
        else:
            if ten>=1 and five>=1: ten-=1; five-=1
            elif five>=3: five-=3
            else: return "NO"
    return "YES"

def partition_labels(inp):
    s=inp.split("\n")[0].rstrip("\r"); last={c:i for i,c in enumerate(s)}; out=[]; start=end=0
    for i,c in enumerate(s):
        end=max(end,last[c])
        if i==end: out.append(end-start+1); start=i+1
    return " ".join(map(str,out))

def min_boats(inp):
    t=list(map(int,inp.split())); n=t[0]; people=sorted(t[1:1+n]); limit=t[1+n]; lo=0; hi=n-1; boats=0
    while lo<=hi:
        if people[lo]+people[hi]<=limit: lo+=1
        hi-=1; boats+=1
    return boats

def task_scheduler_idle(inp):
    # tasks + n cooldown; min intervals. n = last token.
    toks=inp.split(); n=int(toks[-1]); tasks=toks[:-1]; from collections import Counter; c=Counter(tasks); mx=max(c.values()); num_max=sum(1 for v in c.values() if v==mx); return max(len(tasks),(mx-1)*(n+1)+num_max)

def min_cost_connect_cables(inp):
    # min cost to connect all with pairing smallest (always connect two shortest)
    a=_a(inp); import heapq; heapq.heapify(a); cost=0
    while len(a)>1:
        x=heapq.heappop(a); y=heapq.heappop(a); cost+=x+y; heapq.heappush(a,x+y)
    return cost

def max_profit_one_transaction(inp):
    t=inp.split(); n=int(t[0]); prices=list(map(int,t[1:1+n])); minp=float('inf'); best=0
    for p in prices: minp=min(minp,p); best=max(best,p-minp)
    return best

def max_profit_multi(inp):
    t=inp.split(); n=int(t[0]); prices=list(map(int,t[1:1+n])); profit=0
    for i in range(1,len(prices)):
        if prices[i]>prices[i-1]: profit+=prices[i]-prices[i-1]
    return profit


GREEDY=[
 q(M,"Activity Selection","MEDIUM","Max number of non-overlapping activities.","First line N, then N pairs 'start end'.","A single integer.","1 <= N <= 100000",activity_selection,
   ["3 1 3 2 4 3 5","4 1 2 3 4 0 6 5 7 8 9","1 0 1","3 0 1 1 2 2 3","2 1 5 2 3"],examples=[("3 1 3 2 4 3 5","2","")],tags=["greedy"],editorial="Sort by end."),
 q(M,"Minimum Meeting Rooms","MEDIUM","Minimum rooms so no two meetings overlap.","First line N, then N pairs 'start end'.","A single integer.","1 <= N <= 100000",min_meeting_rooms,
   ["2 0 30 15 20","2 7 10 2 4","3 0 10 10 20 20 30","3 1 5 5 10 1 10","1 0 1"],examples=[("2 0 30 15 20","2",""),("2 7 10 2 4","1","")],tags=["greedy"],editorial="Sweep."),
 q(M,"Minimum Platforms for Trains","MEDIUM","Minimum platforms given arrival/departure pairs.","First line N, then N pairs 'arrive depart'.","A single integer.","1 <= N <= 100000",min_platforms,
   ["2 0 30 15 20","2 7 10 2 4","3 0 10 10 20 20 30","3 1 5 5 10 1 10","1 0 1"],examples=[("2 0 30 15 20","2","")],tags=["greedy"],editorial="Sweep."),
 q(M,"Fractional Knapsack","MEDIUM","Max value within capacity; items divisible.","First line N W. Then N pairs 'weight value'.","A number (2 dp).","1 <= N <= 100000, 1 <= W",fractional_knapsack,
   ["3 50 10 60 20 100 30 120","2 50 10 60 20 100","1 10 5 50","3 10 1 10 2 10 3 10"],examples=[("3 50 10 60 20 100 30 120","240.0","")],tags=["greedy"],editorial="Value/weight."),
 q(M,"Minimum Coins Greedy","MEDIUM","Min coins (canonical coin system) for amount.","First line N amount. Line2 coins.","A single integer.","1 <= N <= 100, 0 <= amount",min_coins_greedy,
   ["4 11 1 2 5 10","3 30 1 5 10","3 6 1 3 4","1 0 1","4 41 1 5 10 25"],examples=[("4 11 1 2 5 10","2","10+1"),("1 0 1","0","")],tags=["greedy","coins"],editorial="Largest first."),
 q(M,"Assign Mice to Holes","MEDIUM","Minimize max distance matching mice to holes.","Line1 N. Line2 mice. Line3 holes.","A single integer.","1 <= N <= 100000",assign_mice_holes,
   ["3 -4 -5 0 4 5 4","2 1 4 1 5","1 0 10","3 1 2 3 1 2 3"],examples=[("3 -4 -5 0 4 5 4","9","")],tags=["greedy"],editorial="Sort both."),
 q(M,"Minimum Arrows to Burst Balloons","MEDIUM","Min arrows to burst all balloons.","First line N, then N pairs 'x1 x2'.","A single integer.","1 <= N <= 100000",min_arrows,
   ["4 10 16 2 8 1 6 7 12","2 1 2 3 4","3 1 2 2 3 3 4","1 0 1","4 1 6 2 8 7 12 10 16"],examples=[("4 10 16 2 8 1 6 7 12","2","")],tags=["greedy"],editorial="Sort by end."),
 q(M,"Merge Overlapping Intervals Count","MEDIUM","Count disjoint merged intervals.","First line N, then N pairs 'start end'.","A single integer.","1 <= N <= 100000",merge_intervals_count,
   ["3 1 3 2 6 8 10","2 1 4 4 5","3 1 4 2 5 7 8","1 0 1","4 1 3 3 4 5 7 6 8"],examples=[("3 1 3 2 6 8 10","2","")],tags=["greedy"],editorial="Merge."),
 q(M,"Reorganize String Check","MEDIUM","Output YES if string can be rearranged so no two adjacent equal.","One line: string.","YES or NO.","1 <= len <= 100000",reorganize_string,
   ["aab","aaab","aabb","aaa","abc","aa","aba"],examples=[("aab","YES",""),("aaab","NO","")],tags=["greedy","strings"],editorial="Max frequency."),
 q(M,"Minimum Deletions to Balance String","EASY","Min deletions so no char repeats (max freq-1 strategy)... output len - maxfreq.","One line: string.","A single integer.","1 <= len <= 100000",min_deletions_balance,
   ["aab","aaab","aabb","aaa","abc","abcabc"],examples=[("aab","1",""),("abc","2","")],tags=["greedy","strings"],editorial="len-maxfreq."),
 q(M,"Jump Game Reachable","MEDIUM","Output YES if you can reach last index; a[i]=max jump length.","First line N, then N integers.","YES or NO.","1 <= N <= 100000",jump_game,
   ["5 2 3 1 1 4","5 3 2 1 0 4","4 0 1 2 3","1 0","3 2 0 0","4 1 1 1 1"],examples=[("5 2 3 1 1 4","YES",""),("5 3 2 1 0 4","NO","")],tags=["greedy"],editorial="Track reach."),
 q(M,"Jump Game Minimum Jumps","MEDIUM","Min number of jumps to reach last index.","First line N, then N integers.","A single integer.","1 <= N <= 100000",jump_game_min,
   ["5 2 3 1 1 4","5 3 2 1 0 4","4 0 1 2 3","1 0","3 2 0 0","4 1 1 1 1"],examples=[("5 2 3 1 1 4","2",""),("1 0","0","")],tags=["greedy"],editorial="Greedy farthest."),
 q(M,"Gas Station Start","MEDIUM","Circular route; find start to complete tour or -1.","Line1 N. Line2 gas. Line3 cost.","A single integer.","1 <= N <= 100000",gas_station_start,
   ["5 1 2 3 4 5 3 4 5 1 2","3 2 3 4 3 4 3","1 1 1 1","4 4 6 7 4 6 5 3 5","3 1 2 3 3 2 1"],examples=[("4 4 6 7 4 6 5 3 5","1","")],tags=["greedy"],editorial="Tank scan."),
 q(M,"Minimum Refueling Stops","HARD","Car starts with startFuel; stations (pos,fuel); target distance; min stops.","Line1 'target startFuel'. Line2 N. Then N pairs.","A single integer.","0 <= N <= 100000",min_refuel_stops,
   ["100 10 4 10 60 20 30 30 10 60 50","100 1 1 50 50","100 50 0","1000 83 5 13 21 26 100 43 100 92 500 99"],examples=[("100 10 4 10 60 20 30 30 10 60 50","2",""),("100 50 0","-1","")],tags=["greedy"],editorial="Max-heap."),
 q(M,"Can Place Flowers","EASY","Flowerbed 0/1; can plant K flowers with no adjacency; output YES/NO.","First line N. Second line N integers. Third line K.","YES or NO.","1 <= N <= 100000",can_place_flowers,
   ["5 1 0 0 0 1 1","5 1 0 0 0 1 2","3 0 0 0 2","1 0 1 1","4 0 0 0 0 2"],examples=[("5 1 0 0 0 1 1","YES",""),("5 1 0 0 0 1 2","NO","")],tags=["greedy"],editorial="Scan."),
 q(M,"Lemonade Change","EASY","Bills 5/10/20; can give change to all? output YES/NO.","First line N, then N integers.","YES or NO.","1 <= N <= 100000",lemonade_change,
   ["5 5 5 5 10 20","2 5 10","3 5 10 20","3 10 5 5","4 5 5 10 10","5 5 5 10 20 5"],examples=[("5 5 5 5 10 20","YES",""),("1 10","NO","")],tags=["greedy"],editorial="Track 5/10."),
 q(M,"Partition Labels","MEDIUM","Partition string so each char appears in at most one part; output sizes.","One line: string.","Part sizes.","1 <= len <= 100000",partition_labels,
   ["ababcbacadefegdehijhklij","abc","aaa","abac","caedbde"],examples=[("ababcbacadefegdehijhklij","9 7 8","")],tags=["greedy","strings"],editorial="Last occurrence."),
 q(M,"Minimum Boats to Rescue","MEDIUM","Pair weights <= limit; min boats (2 per boat max).","First line N. Second line weights. Third line limit.","A single integer.","1 <= N <= 100000",min_boats,
   ["4 1 2 3 4 3","4 3 5 3 4 5","1 1 2","2 2 2 2","3 1 1 3 3"],examples=[("4 1 2 3 4 3","3","")],tags=["greedy","two-pointers"],editorial="Two pointers."),
 q(M,"Task Scheduler Minimum Intervals","HARD","Tasks + cooldown n; min intervals.","Line1 tasks(space sep). Line2 n.","A single integer.","1 <= len <= 100000, 0 <= n",task_scheduler_idle,
   ["A A A B B B 2","A A A B B B 0","A A B B 2","A B C D 1","A A A A 2"],examples=[("A A A B B B 2","8",""),("A A A B B B 0","6","")],tags=["greedy"],editorial="Max freq."),
 q(M,"Minimum Cost Connect Cables","MEDIUM","Min total cost to connect all into one; cost=sum of joined.","First line N, then N integers.","A single integer.","1 <= N <= 100000",min_cost_connect_cables,
   ["3 1 2 3","4 4 3 2 6","1 5","4 1 1 1 1","3 2 2 2"],examples=[("3 1 2 3","9","..."),("1 5","0","")],tags=["greedy","heap"],editorial="Huffman."),
 q(M,"Max Profit One Transaction","EASY","Max profit one buy/sell (buy before sell).","First line N, then N integers.","A single integer.","1 <= N <= 100000",max_profit_one_transaction,
   ["6 7 1 5 3 6 4","5 7 6 4 3 1","1 5","4 1 2 3 4","3 3 3 3"],examples=[("6 7 1 5 3 6 4","5","buy1 sell6"),("5 7 6 4 3 1","0","")],tags=["greedy"],editorial="Track min."),
 q(M,"Max Profit Unlimited Transactions","MEDIUM","Max profit with unlimited transactions.","First line N, then N integers.","A single integer.","1 <= N <= 100000",max_profit_multi,
   ["6 7 1 5 3 6 4","5 1 2 3 4 5","5 7 6 4 3 1","1 5","3 3 3 3","4 1 3 1 3"],examples=[("6 7 1 5 3 6 4","7",""),("5 1 2 3 4 5","4","")],tags=["greedy"],editorial="Sum rises."),
]









