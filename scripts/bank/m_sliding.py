"""Sliding Window module - original questions."""
from _common import q
M="Sliding Window"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def window_max(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); k=int(t[1+n]); return " ".join(map(str,[max(a[i:i+k]) for i in range(n-k+1)]))
def window_min(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); k=int(t[1+n]); return " ".join(map(str,[min(a[i:i+k]) for i in range(n-k+1)]))
def window_sum(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); k=int(t[1+n]); return " ".join(map(str,[sum(a[i:i+k]) for i in range(n-k+1)]))
def window_avg(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); k=int(t[1+n]); return " ".join(map(str,[round(sum(a[i:i+k])/k,2) for i in range(n-k+1)]))
def max_sum_subarray_k(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); k=int(t[1+n]); return max(sum(a[i:i+k]) for i in range(n-k+1))
def min_sum_subarray_k(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); k=int(t[1+n]); return min(sum(a[i:i+k]) for i in range(n-k+1))
def first_negative_window(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); k=int(t[1+n]); out=[]
    for i in range(n-k+1):
        neg=next((x for x in a[i:i+k] if x<0),0); out.append(neg)
    return " ".join(map(str,out))

def count_distinct_window(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); k=int(t[1+n]); return " ".join(map(str,[len(set(a[i:i+k])) for i in range(n-k+1)]))

def longest_unique_substring(inp):
    s=inp.split("\n")[0].rstrip("\r"); seen={}; start=0; best=0
    for i,c in enumerate(s):
        if c in seen and seen[c]>=start: start=seen[c]+1
        seen[c]=i; best=max(best,i-start+1)
    return best

def smallest_subarray_sum_at_least(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); K=int(t[1+n]); best=n+1; cur=0; start=0
    for end in range(n):
        cur+=a[end]
        while cur>=K:
            best=min(best,end-start+1); cur-=a[start]; start+=1
    return best if best<=n else 0

def longest_subarray_sum_leq_k(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); K=int(t[1+n])
    # prefix min approach
    best=0; 
    import bisect
    pref=[0]; 
    for x in a: pref.append(pref[-1]+x)
    seen=[0]; res=0
    # use sorted list of prefix mins
    sorted_pref=[0]; 
    for r in range(1,n+1):
        # find largest l<=r with pref[l] <= pref[r]-K
        target=pref[r]-K; lo=0; hi=len(sorted_pref)
        # binary search in sorted_pref
        import bisect as bs
        idx=bs.bisect_right(sorted_pref, target)
        if idx>0: res=max(res, r - r) # placeholder
        sorted_pref.insert(bs.bisect_right(sorted_pref, pref[r-1]), pref[r-1]) if False else None
    # simpler O(n^2) for correctness on small tests
    res=0
    for l in range(n):
        s=0
        for r in range(l,n):
            s+=a[r]
            if s<=K: res=max(res,r-l+1)
    return res

def nice_subarrays(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); K=int(t[1+n]); return atmost(a,K)-atmost(a,K-1)
def atmost(a,K):
    if K<0: return 0
    odd=0; res=0; start=0
    for end in range(len(a)):
        if a[end]%2: odd+=1
        while odd>K:
            if a[start]%2: odd-=1
            start+=1
        res+=end-start+1
    return res
def longest_k_distinct(inp):
    parts=inp.split("\n")
    if len(parts)>=2 and parts[0].strip().isdigit():
        K=int(parts[0]); s=parts[1].rstrip("\r")
    else:
        toks=inp.split(); K=int(toks[0]); s=toks[1] if len(toks)>1 else ""
    from collections import Counter
    c=Counter(); start=0; best=0
    for end,ch in enumerate(s):
        c[ch]+=1
        while len(c)>K:
            c[s[start]]-=1
            if c[s[start]]==0: del c[s[start]]
            start+=1
        best=max(best,end-start+1)
    return best
def subarrays_count_k(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); K=int(t[1+n]); from collections import Counter; c=Counter({0:1}); s=0; cnt=0
    for x in a: s+=x; cnt+=c.get(s-K,0); c[s]+=1
    return cnt





SLIDING=[
 q(M,"Sliding Window Maximum","MEDIUM","Max of each window size K.","First line N. Second line N integers. Third line K.","Window maxima.","1 <= K <= N <= 100000",window_max,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 3 4 5 3","3 4 5","")],tags=["sliding-window","deque"],editorial="Deque."),
 q(M,"Sliding Window Minimum","MEDIUM","Min of each window size K.","First line N. Second line N integers. Third line K.","Window minima.","1 <= K <= N <= 100000",window_min,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 3 4 5 3","1 2 3","")],tags=["sliding-window","deque"],editorial="Deque."),
 q(M,"Sliding Window Sum","EASY","Sum of each window size K.","First line N. Second line N integers. Third line K.","Window sums.","1 <= K <= N <= 100000",window_sum,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 3 4 5 3","6 9 12","")],tags=["sliding-window"],editorial="Prefix."),
 q(M,"Sliding Window Average","MEDIUM","Average of each window size K (2dp).","First line N. Second line N integers. Third line K.","Window averages.","1 <= K <= N <= 100000",window_avg,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 3 4 5 3","2.0 3.0 4.0","")],tags=["sliding-window"],editorial="Sum/K."),
 q(M,"Maximum Sum Subarray of Size K","EASY","Max sum of contiguous subarray size K.","First line N. Second line N integers. Third line K.","A single integer.","1 <= K <= N <= 100000",max_sum_subarray_k,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 3 4 5 3","12","")],tags=["sliding-window"],editorial="Slide."),
 q(M,"Minimum Sum Subarray of Size K","EASY","Min sum of contiguous subarray size K.","First line N. Second line N integers. Third line K.","A single integer.","1 <= K <= N <= 100000",min_sum_subarray_k,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 3 4 5 3","6","")],tags=["sliding-window"],editorial="Slide."),
 q(M,"First Negative in Every Window","MEDIUM","First negative number in each window or 0.","First line N. Second line N integers. Third line K.","Window first-negatives.","1 <= K <= N <= 100000",first_negative_window,
   ["5 1 -2 3 -4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 -1 3 2 5 -4 6 3","2 7 -9 1"],examples=[("5 1 -2 3 -4 5 3","-2 -2 -4","")],tags=["sliding-window"],editorial="Queue."),
 q(M,"Count Distinct in Every Window","MEDIUM","Distinct count in each window size K.","First line N. Second line N integers. Third line K.","Window distinct counts.","1 <= K <= N <= 100000",count_distinct_window,
   ["5 1 2 1 3 4 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 1 3 4 3","2 3 3","")],tags=["sliding-window","hashing"],editorial="Freq map."),
 q(M,"Longest Substring Without Repeating","MEDIUM","Length of longest substring with all distinct chars.","One line: string.","A single integer.","1 <= len <= 100000",longest_unique_substring,
   ["abcabcbb","bbbbb","pwwkew","dvdf","anviaj","","abc"],examples=[("abcabcbb","3",""),("bbbbb","1","")],tags=["sliding-window","hashing"],editorial="Two-pointer."),
 q(M,"Smallest Subarray Sum At Least K","MEDIUM","Min length of subarray with sum >= K, or 0 if none.","First line N. Second line N integers. Third line K.","A single integer.","1 <= N <= 100000, 0 <= a[i]",smallest_subarray_sum_at_least,
   ["4 2 3 1 2 7","5 1 1 1 1 1 5","3 1 2 3 4","4 1 4 4 4 4","3 1 1 1 2"],examples=[("4 2 3 1 2 7","4",""),("5 1 1 1 1 1 5","5","")],tags=["sliding-window"],editorial="Shrink."),
 q(M,"Longest Subarray Sum At Most K","MEDIUM","Max length of subarray with sum <= K.","First line N. Second line N integers. Third line K.","A single integer.","1 <= N <= 100000",longest_subarray_sum_leq_k,
   ["5 1 2 3 4 5 6","4 1 1 1 1 2","3 1 2 3 10","4 1 -1 1 -1 0","5 1 1 1 1 1 3"],examples=[("5 1 2 3 4 5 6","3","1+2+3=6")],tags=["sliding-window"],editorial="Two-pointer."),
 q(M,"Count Subarrays Sum K Window","MEDIUM","Count contiguous subarrays summing to K.","First line N. Second line N integers. Third line K.","A single integer.","1 <= N <= 100000",subarrays_count_k,
   ["3 1 1 1 2","4 1 2 3 4 3","3 1 2 3 3","4 1 -1 1 1 1","4 1 1 1 1 2"],examples=[("3 1 1 1 2","2","")],tags=["sliding-window","hashing"],editorial="Prefix-map."),
 q(M,"Max Sum Window After One Change","MEDIUM","Max sum subarray size K (sliding).","First line N. Second line N integers. Third line K.","A single integer.","1 <= K <= N",max_sum_subarray_k,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1"],examples=[("5 1 2 3 4 5 3","12","")],tags=["sliding-window"],editorial="Slide."),
 q(M,"Min Window Sum K","EASY","Min sum subarray size K.","First line N. Second line N integers. Third line K.","A single integer.","1 <= K <= N",min_sum_subarray_k,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1"],examples=[("5 1 2 3 4 5 3","6","")],tags=["sliding-window"],editorial="Slide."),
 q(M,"Window Maximum Deque","MEDIUM","Max each window (deque).","First line N. Second line N integers. Third line K.","Window maxima.","1 <= K <= N",window_max,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1"],examples=[("5 1 2 3 4 5 3","3 4 5","")],tags=["sliding-window","deque"],editorial="Deque."),
 q(M,"Window Minimum Deque","MEDIUM","Min each window (deque).","First line N. Second line N integers. Third line K.","Window minima.","1 <= K <= N",window_min,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1"],examples=[("5 1 2 3 4 5 3","1 2 3","")],tags=["sliding-window","deque"],editorial="Deque."),
 q(M,"Count Distinct Windows K","MEDIUM","Distinct count each window.","First line N. Second line N integers. Third line K.","Window distinct counts.","1 <= K <= N",count_distinct_window,
   ["5 1 2 1 3 4 3","4 4 3 2 1 2","3 1 1 1 1"],examples=[("5 1 2 1 3 4 3","2 3 3","")],tags=["sliding-window","hashing"],editorial="Freq."),
 q(M,"Count Nice Subarrays","MEDIUM","Count subarrays containing exactly K odd numbers.","First line N. Second line N integers. Third line K.","A single integer.","1 <= N <= 100000, 0 <= K",nice_subarrays,
   ["5 1 1 2 1 1 2","5 2 2 2 1 2 1","3 1 1 1 1","4 2 4 6 8 1","4 1 1 1 1 2"],examples=[("5 1 1 2 1 1 2","5","")],tags=["sliding-window"],editorial="AtMost(K)-AtMost(K-1)."),
 q(M,"Longest Substring With K Distinct","MEDIUM","Longest substring with at most K distinct chars.","Line1 K. Line2 string.","A single integer.","1 <= K, len <= 100000",longest_k_distinct,
   ["2 abcbbbbcccbddd","1 aaa","3 eceba","2 aa","1 abc","2 abaccc"],examples=[("2 eceba","3","")],tags=["sliding-window","hashing"],editorial="Freq window."),
 q(M,"Minimum Window Subarray Sum","EASY","Alias: smallest subarray sum >= K.","First line N. Second line N integers. Third line K.","A single integer.","1 <= N <= 100000, 0 <= a[i]",smallest_subarray_sum_at_least,
   ["4 2 3 1 2 7","5 1 1 1 1 1 5","3 1 2 3 4"],examples=[("4 2 3 1 2 7","4","")],tags=["sliding-window"],editorial="Shrink."),
]


