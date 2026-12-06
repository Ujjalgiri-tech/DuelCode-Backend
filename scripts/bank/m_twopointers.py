"""Two Pointers module - original questions."""
from _common import q
M="Two Pointers"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def pair_sum_sorted(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); lo=0; hi=n-1
    while lo<hi:
        s=a[lo]+a[hi]
        if s==x: return f"{lo+1} {hi+1}"
        if s<x: lo+=1
        else: hi-=1
    return "-1 -1"

def count_pairs_sum(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); x=int(t[1+n]); lo=0; hi=n-1; cnt=0
    while lo<hi:
        s=a[lo]+a[hi]
        if s==x:
            if a[lo]==a[hi]:
                k=hi-lo+1; cnt+=k*(k-1)//2; break
            lv=a[lo]; rv=a[hi]; lc=0; rc=0
            while lo<=hi and a[lo]==lv: lc+=1; lo+=1
            while hi>=lo and a[hi]==rv: rc+=1; hi-=1
            cnt+=lc*rc
        elif s<x: lo+=1
        else: hi-=1
    return cnt

def remove_duplicates_sorted(inp):
    a=_a(inp); out=[]
    for x in a:
        if not out or out[-1]!=x: out.append(x)
    return " ".join(map(str,out))

def move_zeros(inp):
    a=_a(inp); nz=[x for x in a if x!=0]; return " ".join(map(str,nz+[0]*(len(a)-len(nz))))

def reverse_inplace(inp):
    a=_a(inp); a.reverse(); return " ".join(map(str,a))

def reverse_vowels(inp):
    s=list(inp.split("\n")[0].rstrip("\r")); v=set("aeiouAEIOU"); idx=[i for i,c in enumerate(s) if c in v]; lo=0; hi=len(idx)-1
    while lo<hi:
        i,j=idx[lo],idx[hi]; s[i],s[j]=s[j],s[i]; lo+=1; hi-=1
    return "".join(s)

def squares_sorted(inp):
    a=sorted(_a(inp)); return " ".join(map(str,sorted(x*x for x in a)))

def container_max_water(inp):
    a=_a(inp); lo=0; hi=len(a)-1; best=0
    while lo<hi:
        best=max(best,min(a[lo],a[hi])*(hi-lo))
        if a[lo]<a[hi]: lo+=1
        else: hi-=1
    return best

def triplet_sum_zero_count(inp):
    a=sorted(_a(inp)); n=len(a); cnt=0
    for i in range(n-2):
        l=i+1; r=n-1
        while l<r:
            s=a[i]+a[l]+a[r]
            if s==0:
                if a[l]==a[r]:
                    k=r-l+1; cnt+=k*(k-1)//2; break
                lv=a[l]; rv=a[r]; lc=0; rc=0
                while l<=r and a[l]==lv: lc+=1; l+=1
                while r>=l and a[r]==rv: rc+=1; r-=1
                cnt+=lc*rc
            elif s<0: l+=1
            else: r-=1
    return cnt

def triplet_closest(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); target=int(t[1+n]); best=None
    for i in range(n-2):
        l=i+1; r=n-1
        while l<r:
            s=a[i]+a[l]+a[r]
            if best is None or abs(s-target)<abs(best-target): best=s
            if s<target: l+=1
            elif s>target: r-=1
            else: return s
    return best

def merge_sorted_inplace(inp):
    t=inp.split(); i=0; n1=int(t[i]); i+=1; a=list(map(int,t[i:i+n1])); i+=n1; n2=int(t[i]); i+=1; b=list(map(int,t[i:i+n2])); return " ".join(map(str,sorted(a+b)))

def reverse_words_tp(inp): return " ".join(inp.split()[::-1])
def distinct_total(inp):
    t=inp.split(); n=int(t[0]); return len(set(map(int,t[1:1+n])))
def two_sum_less_k(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); K=int(t[1+n]); lo=0; hi=n-1; best=-1
    while lo<hi:
        s=a[lo]+a[hi]
        if s<K: best=max(best,s); lo+=1
        else: hi-=1
    return best
def min_pair_diff(inp):
    t=inp.split(); n=int(t[0]); a=sorted(map(int,t[1:1+n])); return min(a[i+1]-a[i] for i in range(n-1))
def closest_to_zero(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); return min(a,key=lambda x:(abs(x),x))
def middle_element(inp):
    a=_a(inp); return a[len(a)//2]


def is_palindrome_two_pointer(inp):
    s=inp.split("\n")[0].rstrip("\r"); return "YES" if s==s[::-1] else "NO"

def remove_duplicates_unsorted_keep(inp):
    a=_a(inp); seen=set(); out=[]
    for x in a:
        if x not in seen: seen.add(x); out.append(x)
    return " ".join(map(str,out))

def shortest_unsorted_subarray(inp):
    a=_a(inp); s=sorted(a); lo=0; hi=len(a)-1
    while lo<=hi and a[lo]==s[lo]: lo+=1
    while hi>=lo and a[hi]==s[hi]: hi-=1
    return max(0,hi-lo+1)


TWO_POINTERS=[
 q(M,"Two Pointer Pair Sum Sorted","MEDIUM","Sorted array + X; output 1-based pair indices summing to X or '-1 -1'.","First line N. Second line N sorted integers. Third line X.","Two integers.","1 <= N <= 100000",pair_sum_sorted,
   ["4 1 2 3 4 5","3 1 2 3 6","5 1 2 3 4 5 9","2 1 2 4","3 1 1 1 2"],examples=[("4 1 2 3 4 5","1 4","")],tags=["two-pointers"],editorial="Opposite ends."),
 q(M,"Count Pairs Sum X Sorted","MEDIUM","Count unordered pairs summing to X in sorted array.","First line N. Second line N sorted integers. Third line X.","A single integer.","1 <= N <= 100000",count_pairs_sum,
   ["4 1 2 3 4 5","4 1 1 1 1 2","3 1 2 3 4","3 2 2 4 4","4 1 3 5 7 8"],examples=[("4 1 2 3 4 5","2","")],tags=["two-pointers"],editorial="Opposite ends."),
 q(M,"Remove Duplicates Sorted In-Place","EASY","Output sorted array with duplicates removed.","First line N, then N sorted integers.","Distinct sorted integers.","1 <= N <= 100000",remove_duplicates_sorted,
   ["3 1 1 2","5 1 1 2 3 3","4 1 2 3 4","4 5 5 5 5","1 7"],examples=[("3 1 1 2","1 2","")],tags=["two-pointers"],editorial="Write index."),
 q(M,"Move Zeros to End Two Pointers","EASY","Move zeros to end preserving order.","First line N, then N integers.","N integers.","1 <= N <= 100000",move_zeros,
   ["5 0 1 0 3 12","3 0 0 0","4 1 2 3 4","1 0","1 5","6 0 0 1 0 2 0"],examples=[("5 0 1 0 3 12","1 3 12 0 0","")],tags=["two-pointers"],editorial="Partition."),
 q(M,"Reverse Array Two Pointers","EASY","Output array reversed.","First line N, then N integers.","N integers.","1 <= N <= 100000",reverse_inplace,
   ["1 5","3 1 2 3","4 1 2 3 4","2 7 9"],examples=[("3 1 2 3","3 2 1","")],tags=["two-pointers"],editorial="Swap ends."),
 q(M,"Reverse Vowels in String","MEDIUM","Reverse only vowels in string.","One line: string.","Transformed string.","1 <= len <= 100000",reverse_vowels,
   ["hello","leetcode","aA","bcdf","aeiou","DuelCode"],examples=[("hello","holle",""),("leetcode","leotcede","")],tags=["two-pointers","strings"],editorial="Vowel ends."),
 q(M,"Sorted Squares","EASY","Output squares of sorted array, sorted ascending.","First line N, then N sorted integers.","Sorted squares.","1 <= N <= 100000",squares_sorted,
   ["3 -4 0 4","4 -2 1 3 0","3 -1 -1 -1","2 7 9","4 -4 -1 0 3"],examples=[("3 -4 0 4","0 16 16","")],tags=["two-pointers"],editorial="Merge halves."),
 q(M,"Container With Most Water","MEDIUM","Max water area between two lines.","First line N, then N integers.","A single integer.","1 <= N <= 100000, 0 <= h",container_max_water,
   ["4 1 8 6 2","4 3 9 3 3","9 1 8 6 2 5 4 8 3 7","2 1 1","3 1 2 1","4 4 3 2 1"],examples=[("4 1 8 6 2","6","")],tags=["two-pointers"],editorial="Greedy shrink."),
 q(M,"Count Zero-Sum Triplets Two Pointers","HARD","Count triples i<j<k summing to 0.","First line N, then N integers.","A single integer.","1 <= N <= 1000",triplet_sum_zero_count,
   ["4 -1 0 1 2","3 0 0 0","3 1 2 3","6 -1 0 1 2 -1 -4","4 -2 0 1 1"],examples=[("4 -1 0 1 2","1","")],tags=["two-pointers"],editorial="Sort + scan."),
 q(M,"Triplet Sum Closest","MEDIUM","Output 3-element sum closest to target.","First line N. Second line N integers. Third line target.","A single integer.","1 <= N <= 1000",triplet_closest,
   ["4 -1 2 1 -4 1","3 0 0 0 1","4 1 1 1 1 3","5 1 1 1 0 1 2","3 1 2 3 5"],examples=[("4 -1 2 1 -4 1","2","-1+2+1=2")],tags=["two-pointers"],editorial="Track best."),
 q(M,"Merge Two Sorted Arrays Two Pointers","EASY","Output merged sorted array.","Line1 n1+a. Line2 n2+b.","Merged sorted.","1 <= n1,n2 <= 100000",merge_sorted_inplace,
   ["2 1 3 2 2 4","1 1 3 2 2 4","3 1 2 3 0","1 5 1 10"],examples=[("2 1 3 2 2 4","1 2 3 4","")],tags=["two-pointers"],editorial="Merge."),
 q(M,"Middle Element Two Pointers","EASY","Output middle element (upper for even N).","First line N, then N integers.","A single integer.","1 <= N <= 100000",middle_element,
   ["1 5","3 1 2 3","4 1 2 3 4","5 1 2 3 4 5","2 7 9"],examples=[("3 1 2 3","2",""),("4 1 2 3 4","3","")],tags=["two-pointers"],editorial="Slow/fast."),
 q(M,"Palindrome Check Two Pointers","EASY","Output YES if string is palindrome.","One line: string.","YES or NO.","1 <= len <= 100000",is_palindrome_two_pointer,
   ["racecar","hello","abba","a","ab","abcba"],examples=[("racecar","YES",""),("hello","NO","")],tags=["two-pointers","strings"],editorial="Ends."),
 q(M,"Remove Duplicates Preserve Order","MEDIUM","Output first occurrences of each value in order.","First line N, then N integers.","Distinct in order.","1 <= N <= 100000",remove_duplicates_unsorted_keep,
   ["5 1 2 1 3 2","4 4 4 4","3 1 2 3","4 -1 0 -1 1"],examples=[("5 1 2 1 3 2","1 2 3","")],tags=["two-pointers","hashing"],editorial="Seen set."),
 q(M,"Shortest Unsorted Subarray","MEDIUM","Length of shortest subarray whose sorting sorts the whole array.","First line N, then N integers.","A single integer.","1 <= N <= 100000",shortest_unsorted_subarray,
   ["6 2 6 4 8 10 3","4 1 2 3 4","5 1 3 2 4 5","3 1 1 1","4 4 3 2 1"],examples=[("6 2 6 4 8 10 3","5",""),("4 1 2 3 4","0","")],tags=["two-pointers","sorting"],editorial="Boundary scan."),










 q(M,"Reverse Word Order Two Pointers","MEDIUM","Reverse order of words in a sentence.","One line: sentence.","Reversed words.","1 <= len <= 100000",reverse_words_tp,
   ["the quick brown fox","hello world","a","x y z"],examples=[("the quick brown fox","fox brown quick the","")],tags=["two-pointers","strings"],editorial="Token reverse."),
 q(M,"Distinct Count Two Pointers","EASY","Output number of distinct values.","First line N, then N integers.","A single integer.","1 <= N <= 100000",distinct_total,
   ["3 1 1 2","5 1 2 3 4 5","4 5 5 5 5","1 7"],examples=[("3 1 1 2","2","")],tags=["two-pointers","hashing"],editorial="Set."),
 q(M,"Two Sum Less Than K","MEDIUM","Max sum of a pair strictly less than K, or -1.","First line N. Second line N integers. Third line K.","A single integer.","1 <= N <= 100000",two_sum_less_k,
   ["4 34 23 1 24 75 355","3 1 2 3 4","4 10 20 30 40 15","2 1 2 5"],examples=[("4 34 23 1 24 75 355","58","23+24"),("3 1 2 3 3","-1","")],tags=["two-pointers","sorting"],editorial="Sort + scan."),
 q(M,"Minimum Pair Difference","MEDIUM","Minimum absolute difference between any two elements.","First line N, then N integers.","A single integer.","1 <= N <= 100000",min_pair_diff,
   ["4 3 8 15 17","4 1 5 3 19","3 1 1 1","2 7 9","5 1 4 9 2 5"],examples=[("4 3 8 15 17","2","15-13? adjacent diff"),("3 1 1 1","0","")],tags=["two-pointers","sorting"],editorial="Sort adjacent."),
 q(M,"Closest Number to Zero","EASY","Output value closest to 0; ties -> smaller.","First line N, then N integers.","A single integer.","1 <= N <= 100000",closest_to_zero,
   ["4 -3 1 2 -1","3 -5 5 -5","3 1 2 3","4 -1 -1 1 1","2 -4 3"],examples=[("4 -3 1 2 -1","-1","")],tags=["two-pointers"],editorial="Track."),
]







