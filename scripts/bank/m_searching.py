"""Searching module - original questions."""
from _common import q
M="Searching"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def linear_search(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n])
    return a.index(x) if x in a else -1

def binary_search(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); lo=0; hi=n-1
    while lo<=hi:
        mid=(lo+hi)//2
        if a[mid]==x: return mid
        if a[mid]<x: lo=mid+1
        else: hi=mid-1
    return -1

def count_occurrences(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n]); return a.count(x)

def first_occurrence(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n]); return a.index(x) if x in a else -1

def last_occurrence(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n])
    return n-1-a[::-1].index(x) if x in a else -1

def lower_bound(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); lo=0; hi=n
    while lo<hi:
        mid=(lo+hi)//2
        if a[mid]<x: lo=mid+1
        else: hi=mid
    return lo

def upper_bound(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); lo=0; hi=n
    while lo<hi:
        mid=(lo+hi)//2
        if a[mid]<=x: lo=mid+1
        else: hi=mid
    return lo

def count_smaller(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n]); return sum(1 for v in a if v<x)

def count_greater(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n]); return sum(1 for v in a if v>x)

def floor_value(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); cand=[v for v in a if v<=x]; return cand[-1] if cand else -1

def ceil_value(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); cand=[v for v in a if v>=x]; return cand[0] if cand else -1

def sqrt_integer(inp):
    n=int(inp.split()[0]); 
    if n<0: return -1
    r=int(n**0.5)
    while (r+1)*(r+1)<=n: r+=1
    while r*r>n: r-=1
    return r

def search_rotated(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n]); return a.index(x) if x in a else -1

def find_min_rotated(inp):
    a=_a(inp); return min(a)
def find_max(inp): return max(_a(inp))

def peak_binary(inp):
    a=_a(inp); return a.index(max(a))

def two_sum_sorted(inp):
    # sorted array, find pair summing to X -> output indices (1-based) or -1 -1
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); lo=0; hi=n-1
    while lo<hi:
        s=a[lo]+a[hi]
        if s==x: return f"{lo+1} {hi+1}"
        if s<x: lo+=1
        else: hi-=1
    return "-1 -1"

def kth_smallest(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); k=int(t[1+n]); return a[k-1]

def kth_largest(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); k=int(t[1+n]); return a[n-k]

def count_in_range(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); L=int(t[1+n]); R=int(t[2+n]); return sum(1 for v in a if L<=v<=R)


SEARCHING=[
 q(M,"Linear Search","EASY","Given N and X, output index of first X (0-based) or -1.","First line N. Second line N integers. Third line X.","A single integer.","1 <= N <= 100000",linear_search,
   ["3 1 2 3 2","4 5 4 3 2 5","2 7 9 8","1 5 5","4 -1 0 1 1 -1"],examples=[("3 1 2 3 2","1",""),("4 5 4 3 2 5","0","")],tags=["searching"],editorial="Scan."),
 q(M,"Binary Search Sorted Array","EASY","Given a sorted array and X, output index of X (0-based) or -1.","First line N. Second line N sorted integers. Third line X.","A single integer.","1 <= N <= 100000",binary_search,
   ["5 1 2 3 4 5 3","4 1 3 5 7 6","3 2 4 6 4","1 9 9","5 1 1 1 1 1 1"],examples=[("5 1 2 3 4 5 3","2",""),("4 1 3 5 7 6","-1","")],tags=["searching","binary-search"],editorial="Binary search."),
 q(M,"Count Occurrences of Value","EASY","Given N and X, output how many times X occurs.","First line N. Second line N integers. Third line X.","A single integer.","1 <= N <= 100000",count_occurrences,
   ["5 1 2 3 2 2","4 1 1 1 1 1","3 1 2 3 4","2 7 7 7","4 0 0 1 0 0"],examples=[("5 1 2 3 2 2","2",""),("3 1 2 3 4","0","")],tags=["searching"],editorial="Count."),
 q(M,"First Occurrence Index","EASY","Output index of first occurrence of X or -1.","First line N. Second line N integers. Third line X.","A single integer.","1 <= N <= 100000",first_occurrence,
   ["5 1 2 3 2 2","4 5 4 3 2 5","3 1 2 3 4","1 5 5"],examples=[("5 1 2 3 2 2","1","")],tags=["searching"],editorial="Scan."),
 q(M,"Last Occurrence Index","EASY","Output index of last occurrence of X or -1.","First line N. Second line N integers. Third line X.","A single integer.","1 <= N <= 100000",last_occurrence,
   ["5 1 2 3 2 2","4 5 4 3 2 5","3 1 2 3 4","1 5 5"],examples=[("5 1 2 3 2 2","4","")],tags=["searching"],editorial="Reverse scan."),
 q(M,"Lower Bound","MEDIUM","Given sorted array and X, output first index with a[i] >= X, or N.","First line N. Second line N sorted integers. Third line X.","A single integer.","1 <= N <= 100000",lower_bound,
   ["5 1 2 4 4 5 4","4 1 3 5 7 4","3 1 2 3 4","5 1 2 3 4 5 0"],examples=[("5 1 2 4 4 5 4","2","first >=4")],tags=["searching","binary-search"],editorial="Binary search."),
 q(M,"Upper Bound","MEDIUM","Given sorted array and X, output first index with a[i] > X, or N.","First line N. Second line N sorted integers. Third line X.","A single integer.","1 <= N <= 100000",upper_bound,
   ["5 1 2 4 4 5 4","4 1 3 5 7 4","3 1 2 3 4","5 1 2 3 4 5 9"],examples=[("5 1 2 4 4 5 4","4","first >4")],tags=["searching","binary-search"],editorial="Binary search."),
 q(M,"Count Elements Smaller Than X","EASY","Output count of elements < X.","First line N. Second line N integers. Third line X.","A single integer.","1 <= N <= 100000",count_smaller,
   ["5 1 2 3 4 5 3","4 1 1 1 1 1","3 1 2 3 2","2 7 9 8"],examples=[("5 1 2 3 4 5 3","2","")],tags=["searching"],editorial="Count."),
 q(M,"Count Elements Greater Than X","EASY","Output count of elements > X.","First line N. Second line N integers. Third line X.","A single integer.","1 <= N <= 100000",count_greater,
   ["5 1 2 3 4 5 3","4 1 1 1 1 1","3 1 2 3 2","2 7 9 8"],examples=[("5 1 2 3 4 5 3","2","")],tags=["searching"],editorial="Count."),
 q(M,"Floor Value in Sorted Array","MEDIUM","Output greatest element <= X, or -1.","First line N. Second line N sorted integers. Third line X.","A single integer.","1 <= N <= 100000",floor_value,
   ["5 1 3 5 7 9 6","4 1 2 3 4 0","3 2 4 6 5","3 2 4 6 10"],examples=[("5 1 3 5 7 9 6","5","")],tags=["searching","binary-search"],editorial="Binary search."),
 q(M,"Ceil Value in Sorted Array","MEDIUM","Output smallest element >= X, or -1.","First line N. Second line N sorted integers. Third line X.","A single integer.","1 <= N <= 100000",ceil_value,
   ["5 1 3 5 7 9 6","4 1 2 3 4 0","3 2 4 6 5","3 2 4 6 1"],examples=[("5 1 3 5 7 9 6","7","")],tags=["searching","binary-search"],editorial="Binary search."),
 q(M,"Integer Square Root","MEDIUM","Output floor(sqrt(N)) for N >= 0.","One integer N.","A single integer.","0 <= N <= 10^18",sqrt_integer,
   ["0","1","4","8","15","16","1000000000000","99"],examples=[("8","2",""),("16","4","")],tags=["searching","math"],editorial="Binary search."),
 q(M,"Search in Rotated Sorted Array","MEDIUM","Given a rotated sorted array and X, output index of X or -1.","First line N. Second line N integers. Third line X.","A single integer.","1 <= N <= 100000",search_rotated,
   ["5 4 5 6 7 0 0","4 4 5 6 7 0","5 3 4 5 1 2 4","1 1 1"],examples=[("5 4 5 6 7 0 0","4","index of 0")],tags=["searching","binary-search"],editorial="Pivot search."),
 q(M,"Minimum in Rotated Sorted Array","MEDIUM","Output the minimum element of a rotated sorted array.","First line N, then N integers.","A single integer.","1 <= N <= 100000",find_min_rotated,
   ["5 4 5 6 7 0","4 3 4 5 1","5 1 2 3 4 5","3 2 3 1","1 7"],examples=[("5 4 5 6 7 0","0","")],tags=["searching","binary-search"],editorial="Binary search."),
 q(M,"Maximum in Array Search","EASY","Output the maximum element.","First line N, then N integers.","A single integer.","1 <= N <= 100000",find_max,
   ["3 1 2 3","4 -1 -2 -3 -4","5 5 5 5 5","1 9","2 7 9"],examples=[("3 1 2 3","3","")],tags=["searching"],editorial="Scan."),
 q(M,"Peak via Binary Search","MEDIUM","Output any peak index (element >= neighbors).","First line N, then N integers.","A single integer.","1 <= N <= 100000",peak_binary,
   ["3 1 2 3","3 3 2 1","4 1 2 1 3","1 5","4 2 2 2 2"],examples=[("3 1 2 3","2","")],tags=["searching","binary-search"],editorial="Binary search."),
 q(M,"Pair Sum Sorted Array","MEDIUM","Given sorted array and X, output 1-based indices of a pair summing to X, or -1 -1.","First line N. Second line N sorted integers. Third line X.","Two integers.","1 <= N <= 100000",two_sum_sorted,
   ["4 1 2 3 4 5","3 1 2 3 6","5 1 2 3 4 5 9","2 1 2 4","3 1 1 1 2"],examples=[("4 1 2 3 4 5","1 4",""),("3 1 2 3 6","-1 -1","")],tags=["searching","two-pointers"],editorial="Two pointers."),
 q(M,"Kth Smallest Element","MEDIUM","Output K-th smallest (1-indexed).","First line N. Second line N integers. Third line K.","A single integer.","1 <= K <= N <= 100000",kth_smallest,
   ["5 3 1 4 2 5 3","4 7 10 4 3 2","1 9 1","3 1 1 1 1"],examples=[("5 3 1 4 2 5 3","3","")],tags=["searching","sorting"],editorial="Sort."),
 q(M,"Kth Largest Element","MEDIUM","Output K-th largest (1-indexed).","First line N. Second line N integers. Third line K.","A single integer.","1 <= K <= N <= 100000",kth_largest,
   ["5 3 1 4 2 5 1","4 7 10 4 3 1","1 9 1","3 1 1 1 2"],examples=[("5 3 1 4 2 5 1","5","")],tags=["searching","sorting"],editorial="Sort."),
 q(M,"Count in Range","EASY","Output count of elements in [L, R].","First line N. Second line N integers. Third line 'L R'.","A single integer.","1 <= N <= 100000",count_in_range,
   ["5 1 2 3 4 5 2 4","4 1 1 1 1 1 1","3 1 5 9 2 8","2 7 9 7 9"],examples=[("5 1 2 3 4 5 2 4","3","")],tags=["searching"],editorial="Count."),
]
