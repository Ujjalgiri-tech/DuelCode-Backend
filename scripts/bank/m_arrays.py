"""Arrays module - original questions."""
from _common import q

M = "Arrays"
L = ["C", "CPP", "JAVA", "PYTHON", "JAVASCRIPT"]


def _a(inp):
    t = inp.split()
    n = int(t[0]); return list(map(int, t[1:1 + n]))


def sum_all(inp): return sum(_a(inp))
def maximum(inp): return max(_a(inp))
def minimum(inp): return min(_a(inp))

def second_largest(inp):
    a = sorted(set(_a(inp)), reverse=True)
    return a[1] if len(a) >= 2 else -1

def count_even(inp): return sum(1 for x in _a(inp) if x % 2 == 0)
def count_odd(inp): return sum(1 for x in _a(inp) if x % 2 != 0)
def sum_even_idx(inp): return sum(_a(inp)[::2])
def sum_odd_idx(inp): return sum(_a(inp)[1::2])

def reverse_arr(inp):
    a = _a(inp); a.reverse(); return " ".join(map(str, a))

def prefix_sums(inp):
    a = _a(inp); out=[]; s=0
    for x in a: s+=x; out.append(s)
    return " ".join(map(str, out))

def suffix_sums(inp):
    a = _a(inp); out=[0]*len(a); s=0
    for i in range(len(a)-1,-1,-1): s+=a[i]; out[i]=s
    return " ".join(map(str, out))

def range_queries(inp):
    t = list(map(int, inp.split())); n=t[0]; a=t[1:1+n]; qn=t[1+n]; idx=1+n+1; out=[]
    pref=[0]*(n+1)
    for i in range(n): pref[i+1]=pref[i]+a[i]
    for _ in range(qn):
        l=t[idx]; r=t[idx+1]; idx+=2; out.append(pref[r+1]-pref[l])
    return " ".join(map(str, out))

def missing_number(inp):
    t=list(map(int, inp.split())); n=t[0]; a=t[1:]; total=n*(n+1)//2; return total-sum(a)

def find_duplicate(inp):
    a=_a(inp); seen=set()
    for x in a:
        if x in seen: return x
        seen.add(x)
    return -1

def majority(inp):
    a=_a(inp); n=len(a); best=-1; cnt=0
    for x in a:
        if cnt==0: best=x; cnt=1
        elif x==best: cnt+=1
        else: cnt-=1
    return best if a.count(best) > n//2 else -1

def kadane(inp):
    a=_a(inp); best=a[0]; cur=a[0]
    for x in a[1:]:
        cur=max(x, cur+x); best=max(best, cur)
    return best

def rotate_right(inp):
    t=list(map(int, inp.split())); n=t[0]; k=t[1]%n; a=t[2:2+n]; a=a[n-k:]+a[:n-k]; return " ".join(map(str,a))

def move_zeros(inp):
    a=_a(inp); nz=[x for x in a if x!=0]; z=[0]*(len(a)-len(nz)); return " ".join(map(str, nz+z))

def peak_index(inp):
    a=_a(inp); n=len(a)
    for i in range(n):
        left = a[i-1] if i>0 else float('-inf'); right = a[i+1] if i<n-1 else float('-inf')
        if a[i]>=left and a[i]>=right: return i
    return 0

def distinct_count(inp): return len(set(_a(inp)))

def longest_equal(inp):
    # longest run of equal adjacent elements
    a=_a(inp); best=1; cur=1
    for i in range(1,len(a)):
        if a[i]==a[i-1]: cur+=1; best=max(best,cur)
        else: cur=1
    return best

def element_freq_max(inp):
    # value that occurs most often; ties -> smallest value
    a=_a(inp); from collections import Counter
    c=Counter(a); m=max(c.values()); return min(k for k,v in c.items() if v==m)


ARR = [
 q(M,"Sum of All Array Elements","EASY",
   "Given an array of N integers, output the sum of all its elements.","First line: N. Second line: N integers.","A single integer: the total sum.",
   "1 <= N <= 100000, |a[i]| <= 10^9", sum_all,
   ["1 5","3 1 2 3","4 -1 -2 -3 -4","5 10 10 10 10 10","2 1000000000 -1000000000","6 0 0 0 0 0 0"],
   examples=[("1 5","5","Only one element."),("3 1 2 3","6","1+2+3=6.")],tags=["arrays","math"],editorial="Sum in one pass."),
 q(M,"Maximum Element in Array","EASY",
   "Given an array of N integers, output the largest element.","First line N, then N integers.","A single integer: the maximum.",
   "1 <= N <= 100000, |a[i]| <= 10^9", maximum,
   ["1 7","3 1 2 3","4 -5 -1 -3 -2","5 5 5 5 5","3 -1000000000 0 1000000000","4 0 0 0 0"],
   examples=[("1 7","7",""),("3 1 2 3","3","3 is largest.")],tags=["arrays"],editorial="Track running max."),
 q(M,"Minimum Element in Array","EASY",
   "Given an array of N integers, output the smallest element.","First line N, then N integers.","A single integer: the minimum.",
   "1 <= N <= 100000, |a[i]| <= 10^9", minimum,
   ["1 7","3 1 2 3","4 -5 -1 -3 -2","5 5 5 5 5","3 -1000000000 0 1000000000","4 9 9 9 9"],
   examples=[("1 7","7",""),("3 1 2 3","1","")],tags=["arrays"],editorial="Track running min."),
 q(M,"Second Largest Distinct Element","MEDIUM",
   "Given an array of N integers, output the second largest distinct value. If there is no second distinct value, output -1.","First line N, then N integers.","A single integer.",
   "1 <= N <= 100000, |a[i]| <= 10^9", second_largest,
   ["1 5","3 3 3 3","4 1 2 3 4","5 10 10 9 8 8","2 -5 -5","4 -1 -2 -3 -4","6 7 7 7 6 5 5"],
   examples=[("4 1 2 3 4","3",""),("3 3 3 3","-1","No second distinct value.")],tags=["arrays","sorting"],editorial="Track top two distinct."),
 q(M,"Count Even Numbers in Array","EASY",
   "Given an array of N integers, output how many are even.","First line N, then N integers.","A single integer count.",
   "1 <= N <= 100000, |a[i]| <= 10^9", count_even,
   ["1 2","1 3","5 1 2 3 4 5","4 -2 -4 -6 -8","3 0 1 2","6 7 7 7 7 7 7"],
   examples=[("5 1 2 3 4 5","2",""),("3 2 4 6","3","")],tags=["arrays","parity"],editorial="Count x where x%2==0."),
 q(M,"Count Odd Numbers in Array","EASY",
   "Given an array of N integers, output how many are odd.","First line N, then N integers.","A single integer count.",
   "1 <= N <= 100000, |a[i]| <= 10^9", count_odd,
   ["1 2","1 3","5 1 2 3 4 5","4 -2 -4 -6 -8","3 0 1 2","6 7 7 7 7 7 7"],
   examples=[("5 1 2 3 4 5","3",""),("3 2 4 6","0","")],tags=["arrays","parity"],editorial="Count x where x%2!=0."),
 q(M,"Sum of Even-Indexed Elements","EASY",
   "Given an array (0-indexed) of N integers, output the sum of elements at even indices 0,2,4,....","First line N, then N integers.","A single integer.",
   "1 <= N <= 100000, |a[i]| <= 10^9", sum_even_idx,
   ["1 5","3 1 2 3","5 1 2 3 4 5","4 0 0 0 0","4 10 -10 10 -10","2 7 9"],
   examples=[("5 1 2 3 4 5","9","indices 0,2,4 -> 1+3+5"),("3 1 2 3","4","1+3")],tags=["arrays"],editorial="Sum a[0::2]."),
 q(M,"Sum of Odd-Indexed Elements","EASY",
   "Given an array (0-indexed) of N integers, output the sum of elements at odd indices 1,3,5,....","First line N, then N integers.","A single integer.",
   "1 <= N <= 100000, |a[i]| <= 10^9", sum_odd_idx,
   ["1 5","3 1 2 3","5 1 2 3 4 5","4 0 0 0 0","4 10 -10 10 -10","2 7 9"],
   examples=[("5 1 2 3 4 5","6","indices 1,3 -> 2+4"),("3 1 2 3","2","")],tags=["arrays"],editorial="Sum a[1::2]."),
 q(M,"Reverse an Array","EASY",
   "Given an array of N integers, output the array in reverse order.","First line N, then N integers.","N integers: reversed order.",
   "1 <= N <= 100000, |a[i]| <= 10^9", reverse_arr,
   ["1 5","3 1 2 3","5 1 2 3 4 5","4 0 0 0 0","4 10 -10 10 -10","2 7 9"],
   examples=[("3 1 2 3","3 2 1",""),("1 5","5","")],tags=["arrays","two-pointers"],editorial="Swap symmetric pairs."),
 q(M,"Prefix Sum Array","EASY",
   "Given an array of N integers, output its prefix-sum array p where p[i] = a[0]+...+a[i].","First line N, then N integers.","N integers: prefix sums.",
   "1 <= N <= 100000, |a[i]| <= 10^9", prefix_sums,
   ["1 5","3 1 2 3","4 1 -1 1 -1","3 5 5 5","4 0 0 0 0","5 -1 -2 -3 -4 -5"],
   examples=[("3 1 2 3","1 3 6",""),("1 5","5","")],tags=["arrays","prefix-sum"],editorial="Running total."),
 q(M,"Suffix Sum Array","MEDIUM",
   "Given an array of N integers, output its suffix-sum array s where s[i] = a[i]+...+a[N-1].","First line N, then N integers.","N integers: suffix sums.",
   "1 <= N <= 100000, |a[i]| <= 10^9", suffix_sums,
   ["1 5","3 1 2 3","4 1 -1 1 -1","3 5 5 5","4 0 0 0 0","5 -1 -2 -3 -4 -5"],
   examples=[("3 1 2 3","6 5 3",""),("1 5","5","")],tags=["arrays","suffix-sum"],editorial="Scan right to left."),
 q(M,"Range Sum Queries","MEDIUM",
   "Given an array and Q range-sum queries, answer each query sum(a[l..r]) inclusive.","First line N. Second line N integers. Third line Q. Then Q lines each 'l r'.","Q integers: answers in query order.",
   "1 <= N,Q <= 100000, 0 <= l <= r < N", range_queries,
   ["3 1 2 3 1 0 2","5 1 2 3 4 5 3 0 0 1 3 4 4","4 5 5 5 5 2 0 3 1 2","2 7 9 1 0 1","1 4 1 0 0"],
   examples=[("3 1 2 3 1 0 2","6","sum all=6"),("3 1 2 3 2 0 0 1 2","1 5","a[0]=1; a[1]+a[2]=5")],tags=["arrays","prefix-sum","queries"],editorial="Prefix sums answer in O(1)."),
 q(M,"Missing Number 1 to N","EASY",
   "Given N-1 distinct integers from 1..N, find the one missing number.","First line N, then N-1 integers.","A single integer: the missing number.",
   "2 <= N <= 100000", missing_number,
   ["2 1","3 1 3","4 2 3 4","5 1 2 3 5","3 1 2","5 5 4 3 2"],
   examples=[("3 1 3","2",""),("4 2 3 4","1","")],tags=["arrays","math"],editorial="N(N+1)/2 minus sum."),
 q(M,"Find the Duplicate Value","MEDIUM",
   "Given an array of N integers where exactly one value appears twice and others once, output the duplicated value. If none, output -1.","First line N, then N integers.","A single integer.",
   "1 <= N <= 100000, |a[i]| <= 10^9", find_duplicate,
   ["3 1 1 2","4 1 2 3 2","1 5","4 5 5 5 5","2 3 4","5 -1 -1 0 1 2"],
   examples=[("4 1 2 3 2","2",""),("1 5","-1","")],tags=["arrays","hashing"],editorial="Seen-set detection."),
 q(M,"Majority Element","MEDIUM",
   "Given an array of N integers, output the value occurring more than N/2 times, or -1 if none.","First line N, then N integers.","A single integer.",
   "1 <= N <= 100000, |a[i]| <= 10^9", majority,
   ["3 2 2 1","5 1 1 1 2 1","4 1 2 3 4","1 9","4 0 0 1 1","5 3 3 3 3 2"],
   examples=[("3 2 2 1","2",""),("4 1 2 3 4","-1","")],tags=["arrays","voting"],editorial="Boyer-Moore majority vote."),
 q(M,"Maximum Subarray Sum","MEDIUM",
   "Given an array of N integers, output the maximum sum over all contiguous non-empty subarrays.","First line N, then N integers.","A single integer.",
   "1 <= N <= 100000, |a[i]| <= 10^9", kadane,
   ["3 -1 -2 -3","5 -2 1 -3 4 -1","3 1 2 3","4 -1 -1 -1 -1","1 5","6 2 -1 2 3 4 -5"],
   examples=[("3 -1 2 -3","2","subarray [2]"),("3 1 2 3","6","whole array")],tags=["arrays","dp","kadane"],editorial="Kadane's algorithm."),
 q(M,"Rotate Array Right by K","MEDIUM",
   "Given an array of N integers and integer K, rotate the array right by K positions (K mod N).","First line N K. Second line N integers.","N integers: rotated array.",
   "1 <= N <= 100000, 0 <= K <= 10^9", rotate_right,
   ["3 1 1 2 3","5 2 1 2 3 4 5","4 0 1 2 3 4","3 3 1 2 3","2 5 7 9","4 7 1 1 1 1"],
   examples=[("3 1 1 2 3","3 1 2","rotate right by 1"),("5 2 1 2 3 4 5","4 5 1 2 3","")],tags=["arrays"],editorial="K%=N; slice."),
 q(M,"Move Zeros to End","EASY",
   "Given an array, move all zeros to the end while preserving the order of non-zero elements.","First line N, then N integers.","N integers.",
   "1 <= N <= 100000, |a[i]| <= 10^9", move_zeros,
   ["5 0 1 0 3 12","3 0 0 0","4 1 2 3 4","1 0","1 5","6 0 0 1 0 2 0"],
   examples=[("5 0 1 0 3 12","1 3 12 0 0",""),("3 0 0 0","0 0 0","")],tags=["arrays","two-pointers"],editorial="Stable partition."),
 q(M,"Peak Element Index","MEDIUM",
   "Given an array, output any index i such that a[i] >= its existing neighbors (array edges count as -inf).","First line N, then N integers.","A single integer index.",
   "1 <= N <= 100000, |a[i]| <= 10^9", peak_index,
   ["3 1 2 3","3 3 2 1","4 1 2 1 3","1 5","4 2 2 2 2","5 1 3 2 4 3"],
   examples=[("3 1 2 3","2","last element is a peak"),("3 3 2 1","0","")],tags=["arrays","binary-search"],editorial="Local scan / binary search."),
 q(M,"Count Distinct Elements","EASY",
   "Given an array of N integers, output the number of distinct values.","First line N, then N integers.","A single integer.",
   "1 <= N <= 100000, |a[i]| <= 10^9", distinct_count,
   ["3 1 1 2","5 1 2 3 4 5","4 5 5 5 5","1 7","4 -1 -1 0 1","6 0 0 1 1 2 2"],
   examples=[("3 1 1 2","2",""),("4 5 5 5 5","1","")],tags=["arrays","hashing"],editorial="Set size."),
]
