"""Sorting module - original questions."""
from _common import q
M="Sorting"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def sort_asc(inp): return " ".join(map(str,sorted(_a(inp))))
def sort_desc(inp): return " ".join(map(str,sorted(_a(inp),reverse=True)))
def count_sorted_check(inp):
    a=_a(inp); return "YES" if all(a[i]<=a[i+1] for i in range(len(a)-1)) else "NO"

def sort_strings(inp):
    # read k strings on following lines
    parts=inp.split("\n"); k=int(parts[0]); strs=[s.strip() for s in parts[1:1+k]]; return " ".join(sorted(strs))

def sort_by_length(inp):
    parts=inp.split("\n"); k=int(parts[0]); strs=[s.strip() for s in parts[1:1+k]]; return " ".join(sorted(strs,key=lambda s:(len(s),s)))

def counting_sort_digits(inp):
    a=_a(inp); c=[0]*10
    for x in a:
        if 0<=x<=9: c[x]+=1
    out=[]
    for d in range(10): out+=[str(d)]*c[d]
    return " ".join(out)

def merge_sorted(inp):
    t=inp.split(); i=0; n1=int(t[i]); i+=1; a=list(map(int,t[i:i+n1])); i+=n1; n2=int(t[i]); i+=1; b=list(map(int,t[i:i+n2])); return " ".join(map(str,sorted(a+b)))

def freq_sort(inp):
    # sort by frequency ascending; ties by value ascending
    a=_a(inp); from collections import Counter; c=Counter(a); return " ".join(map(str,sorted(a,key=lambda x:(c[x],x))))

def sort_squares(inp):
    a=_a(inp); return " ".join(map(str,sorted(v*v for v in a)))
def sort_abs(inp):
    a=_a(inp); return " ".join(map(str,sorted(a,key=abs)))
def inversions_count(inp):
    a=_a(inp); n=len(a); inv=0
    for i in range(n):
        for j in range(i+1,n):
            if a[i]>a[j]: inv+=1
    return inv

def min_swaps_to_sort(inp):
    a=_a(inp); n=len(a); pos={v:i for i,v in enumerate(a)}; sorted_a=sorted(a); visited=[False]*n; swaps=0
    for i in range(n):
        if visited[i] or sorted_a[i]==a[i]: continue
        cycle=0; j=i
        while not visited[j]:
            visited[j]=True; j=pos[sorted_a[j]]; cycle+=1
        if cycle>0: swaps+=cycle-1
    return swaps

def sort_digits_in_number(inp):
    s=str(int(inp.split()[0])); return "".join(sorted(s))

def non_decreasing_min_moves(inp):
    # min total increments to make non-decreasing (greedy); ignore decrements version
    a=_a(inp); moves=0
    for i in range(1,len(a)):
        if a[i]<a[i-1]: moves+=a[i-1]-a[i]; a[i]=a[i-1]
    return moves

def sort_0_1(inp):
    a=_a(inp); return " ".join(map(str,sorted(a)))

def sort_0_1_2(inp):
    a=_a(inp); return " ".join(map(str,sorted(a)))

def rank_transform(inp):
    a=_a(inp); order={v:i+1 for i,v in enumerate(sorted(set(a)))}; return " ".join(map(str,[order[x] for x in a]))

def closest_to_x_sorted(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); k=int(t[2+n]); a=sorted(a,key=lambda v:(abs(v-x),v)); return " ".join(map(str,sorted(a[:k])))

def sort_strings_numeric(inp):
    parts=inp.split("\n"); k=int(parts[0]); strs=[s.strip() for s in parts[1:1+k]]; return " ".join(sorted(strs,key=lambda s:int(s)))

def median(inp):
    a=sorted(_a(inp)); n=len(a)
    return a[n//2] if n%2 else (a[n//2-1]+a[n//2])//2

def sort_by_parity(inp):
    a=_a(inp); return " ".join(map(str,sorted(a,key=lambda x:(x%2!=0,x))))


SORTING=[
 q(M,"Sort Array Ascending","EASY","Given N integers, output sorted ascending.","First line N, then N integers.","Sorted integers.","1 <= N <= 100000",sort_asc,
   ["3 3 1 2","5 5 4 3 2 1","1 5","4 1 1 1 1","4 -1 3 0 2"],examples=[("3 3 1 2","1 2 3","")],tags=["sorting"],editorial="Any sort."),
 q(M,"Sort Array Descending","EASY","Given N integers, output sorted descending.","First line N, then N integers.","Sorted integers.","1 <= N <= 100000",sort_desc,
   ["3 3 1 2","5 5 4 3 2 1","1 5","4 1 1 1 1","4 -1 3 0 2"],examples=[("3 3 1 2","3 2 1","")],tags=["sorting"],editorial="Any sort."),
 q(M,"Check If Array Sorted","EASY","Output YES if non-decreasing sorted.","First line N, then N integers.","YES or NO.","1 <= N <= 100000",count_sorted_check,
   ["3 1 2 3","4 1 1 2 3","3 3 2 1","1 5","4 1 1 1 1"],examples=[("3 1 2 3","YES",""),("3 3 2 1","NO","")],tags=["sorting"],editorial="Scan."),
 q(M,"Sort Strings Lexicographic","EASY","Given K strings, output sorted lexicographically.","First line K, then K strings.","K strings.","1 <= K <= 100000",sort_strings,
   ["3\nbanana\napple\ncherry","2\nzz\naa","4\na\nab\nabc\nabcd","1\nx"],examples=[("3\nbanana\napple\ncherry","apple banana cherry","")],tags=["sorting","strings"],editorial="Sort."),
 q(M,"Sort Strings by Length","MEDIUM","Given K strings, sort by length then lexicographic.","First line K, then K strings.","K strings.","1 <= K <= 100000",sort_by_length,
   ["3\nbbb\na\ncc","2\nzz\na","4\na\nab\nabc\nabcd","3\nxx\ny\nz"],examples=[("3\\nbbb\\na\\ncc","a cc bbb","...")],tags=["sorting","strings"],editorial="Sort key."),
 q(M,"Counting Sort Digits","EASY","Given digits 0-9, output sorted.","First line N, then N digits.","Sorted digits.","1 <= N <= 100000",counting_sort_digits,
   ["5 3 1 4 0 9","4 9 8 7 6","3 0 0 0","2 1 1"],examples=[("5 3 1 4 0 9","0 1 3 4 9","")],tags=["sorting","counting-sort"],editorial="Counting sort."),
 q(M,"Merge Two Sorted Arrays","MEDIUM","Given two sorted arrays, output merged sorted.","Line1 n1+a. Line2 n2+b.","Merged sorted.","1 <= n1,n2 <= 100000",merge_sorted,
   ["2 1 3 2 2 4","1 1 3 2 2 4","3 1 2 3 0","1 5 1 10"],examples=[("2 1 3 2 2 4","1 2 3 4","")],tags=["sorting","merge"],editorial="Merge."),
 q(M,"Sort by Frequency","MEDIUM","Sort by frequency ascending; ties by value ascending.","First line N, then N integers.","Sorted integers.","1 <= N <= 100000",freq_sort,
   ["6 1 1 2 2 2 3","4 4 4 4 4","4 1 2 1 2","5 5 4 3 2 1"],examples=[("6 1 1 2 2 2 3","3 1 1 2 2 2","...")],tags=["sorting","hashing"],editorial="Frequency."),
 q(M,"Sort Squares","EASY","Output squares sorted ascending.","First line N, then N integers.","Sorted squares.","1 <= N <= 100000",sort_squares,
   ["3 -4 0 4","4 -2 1 3 0","3 -1 -1 -1","2 7 -9"],examples=[("3 -4 0 4","0 16 16","")],tags=["sorting"],editorial="Square then sort."),
 q(M,"Sort by Absolute Value","MEDIUM","Sort by |x| ascending; ties by value.","First line N, then N integers.","Sorted integers.","1 <= N <= 100000",sort_abs,
   ["4 -1 3 -2 0","4 -5 5 -3 3","3 -1 -1 -1","2 7 -9"],examples=[("4 -1 3 -2 0","0 -1 -2 3","...")],tags=["sorting"],editorial="Sort key."),
 q(M,"Count Inversions","HARD","Output number of pairs i<j with a[i]>a[j].","First line N, then N integers.","A single integer.","1 <= N <= 100000",inversions_count,
   ["3 3 1 2","4 4 3 2 1","3 1 2 3","5 5 4 3 2 1","1 5","4 2 2 2 2"],examples=[("3 3 1 2","2",""),("3 1 2 3","0","")],tags=["sorting","merge-sort"],editorial="Merge sort count."),
 q(M,"Minimum Swaps to Sort","MEDIUM","Output minimum swaps to sort ascending.","First line N, then N distinct integers.","A single integer.","1 <= N <= 100000",min_swaps_to_sort,
   ["4 4 3 2 1","3 1 2 3","4 2 4 5 1","3 3 1 2","5 5 4 3 2 1"],examples=[("4 4 3 2 1","2",""),("3 1 2 3","0","")],tags=["sorting","cycle"],editorial="Cycle decomposition."),
 q(M,"Sort Digits of Number","EASY","Output digits of N sorted ascending as a string.","One integer N.","Sorted digit string.","0 <= N <= 10^18",sort_digits_in_number,
   ["5321","100","999","102030","7"],examples=[("5321","1235",""),("100","001","...")],tags=["sorting","strings"],editorial="Sort chars."),
 q(M,"Minimum Moves to Non-Decreasing","MEDIUM","Min total increments to make array non-decreasing.","First line N, then N integers.","A single integer.","1 <= N <= 100000",non_decreasing_min_moves,
   ["3 1 1 1","4 3 2 1 0","3 1 2 3","4 1 1 1 1","3 2 1 0"],examples=[("3 1 1 1","0",""),("3 2 1 0","3","...")],tags=["sorting","greedy"],editorial="Greedy."),
 q(M,"Sort Binary Array","EASY","Given array of 0s and 1s, output sorted.","First line N, then N integers.","Sorted 0s then 1s.","1 <= N <= 100000",sort_0_1,
   ["4 1 0 1 0","3 1 1 1","3 0 0 0","2 1 0"],examples=[("4 1 0 1 0","0 0 1 1","")],tags=["sorting"],editorial="Partition."),
 q(M,"Sort Array of 0,1,2","MEDIUM","Given array of 0,1,2, output sorted.","First line N, then N integers.","Sorted integers.","1 <= N <= 100000",sort_0_1_2,
   ["5 0 1 2 1 0","3 2 2 2","4 0 1 2 0","6 2 2 1 1 0 0"],examples=[("5 0 1 2 1 0","0 0 1 1 2","")],tags=["sorting"],editorial="Dutch national flag."),
 q(M,"Rank Transform Array","MEDIUM","Replace each element by its 1-based rank in sorted distinct order.","First line N, then N integers.","N integers.","1 <= N <= 100000",rank_transform,
   ["4 40 10 20 30","4 100 100 50 50","3 1 2 3","5 5 4 3 2 1"],examples=[("4 40 10 20 30","4 1 2 3","")],tags=["sorting"],editorial="Coordinate compress."),
 q(M,"K Closest Numbers","MEDIUM","Output K numbers closest to X (ties by value), sorted.","First line N. Second line N integers. Third line 'X K'.","K integers.","1 <= K <= N <= 100000",closest_to_x_sorted,
   ["4 1 2 3 4 2 2","5 1 2 3 4 5 3 2","3 1 2 3 2 1","2 5 10 5 1"],examples=[("4 1 2 3 4 2 2","1 2","...")],tags=["sorting"],editorial="Sort by distance."),
 q(M,"Sort Numeric Strings","EASY","Given numeric strings, output sorted numerically.","First line K, then K numeric strings.","K strings.","1 <= K <= 100000",sort_strings_numeric,
   ["3\n10\n2\n30","2\n100\n20","3\n1\n10\n2","4\n5\n50\n500\n50"],examples=[("3\n10\n2\n30","2 10 30","")],tags=["sorting"],editorial="Numeric key."),
 q(M,"Find Median","MEDIUM","Output median (for even N, lower-of-two-middle average integer (a+b)//2).","First line N, then N integers.","A single integer.","1 <= N <= 100000",median,
   ["3 3 1 2","4 1 2 3 4","5 5 1 4 2 3","1 9","4 1 1 3 3"],examples=[("3 3 1 2","2",""),("4 1 2 3 4","2","(2+3)//2")],tags=["sorting"],editorial="Sort middle."),
 q(M,"Sort by Parity","EASY","Even numbers first (ascending) then odd (ascending).","First line N, then N integers.","Sorted integers.","1 <= N <= 100000",sort_by_parity,
   ["4 3 1 2 4","4 1 2 3 4","3 1 3 5","2 7 9 8"],examples=[("4 3 1 2 4","2 4 1 3","")],tags=["sorting"],editorial="Parity key."),
]

