"""Hashing module - original questions."""
from _common import q
from collections import Counter
M="Hashing"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def count_freq(inp):
    a=_a(inp); c=Counter(a); out=[]
    for k in sorted(c): out.append(f"{k}:{c[k]}")
    return " ".join(out)

def most_frequent(inp):
    a=_a(inp); c=Counter(a); m=max(c.values()); return min(k for k,v in c.items() if v==m)
def least_frequent(inp):
    a=_a(inp); c=Counter(a); m=min(c.values()); return min(k for k,v in c.items() if v==m)

def distinct_count(inp): return len(set(_a(inp)))
def has_duplicate(inp):
    a=_a(inp); return "YES" if len(set(a))<len(a) else "NO"
def first_duplicate(inp):
    a=_a(inp); seen=set()
    for x in a:
        if x in seen: return x
        seen.add(x)
    return -1

def two_sum_indices(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n]); seen={}
    for i,v in enumerate(a):
        if x-v in seen: return f"{seen[x-v]} {i}"
        seen[v]=i
    return "-1 -1"

def count_pairs_sum(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); x=int(t[1+n]); seen={}; cnt=0
    for v in a: cnt+=seen.get(x-v,0); seen[v]=seen.get(v,0)+1
    return cnt

def triplet_zero_count(inp):
    a=sorted(_a(inp)); n=len(a); cnt=0
    for i in range(n-2):
        l=i+1; r=n-1
        while l<r:
            s=a[i]+a[l]+a[r]
            if s==0:
                # count combos
                if a[l]==a[r]:
                    k=r-l+1; cnt+=k*(k-1)//2; break
                lv=a[l]; rv=a[r]; lc=0; rc=0
                while l<=r and a[l]==lv: lc+=1; l+=1
                while r>=l and a[r]==rv: rc+=1; r-=1
                cnt+=lc*rc
            elif s<0: l+=1
            else: r-=1
    return cnt

def anagram_groups_count(inp):
    parts=inp.split("\n")
    if len(parts)>=2 and parts[0].strip().isdigit():
        k=int(parts[0]); strs=[s.strip() for s in parts[1:1+k]]
    else:
        toks=inp.split(); k=int(toks[0]); strs=toks[1:1+k]
    groups=set()
    for s in strs: groups.add("".join(sorted(s)))
    return len(groups)

def intersection_count(inp):
    t=inp.split(); i=0; n1=int(t[i]); i+=1; a=set(map(int,t[i:i+n1])); i+=n1; n2=int(t[i]); i+=1; b=set(map(int,t[i:i+n2])); return len(a&b)

def union_count(inp):
    t=inp.split(); i=0; n1=int(t[i]); i+=1; a=set(map(int,t[i:i+n1])); i+=n1; n2=int(t[i]); i+=1; b=set(map(int,t[i:i+n2])); return len(a|b)

def symmetric_difference_count(inp):
    t=inp.split(); i=0; n1=int(t[i]); i+=1; a=set(map(int,t[i:i+n1])); i+=n1; n2=int(t[i]); i+=1; b=set(map(int,t[i:i+n2])); return len(a^b)

def subarray_sum_zero(inp):
    a=_a(inp); seen={0}; s=0
    for x in a:
        s+=x
        if s in seen: return "YES"
        seen.add(s)
    return "NO"

def count_subarrays_sum_k(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); K=int(t[1+n]); seen={0:1}; s=0; cnt=0
    for x in a: s+=x; cnt+=seen.get(s-K,0); seen[s]=seen.get(s,0)+1
    return cnt

def longest_subarray_sum_k(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); K=int(t[1+n]); first={0:-1}; s=0; best=0
    for i,x in enumerate(a):
        s+=x
        if s-K in first: best=max(best,i-first[s-K])
        if s not in first: first[s]=i
    return best

def frequency_of_frequency(inp):
    a=_a(inp); c=Counter(a); f=Counter(c.values()); out=[]
    for k in sorted(f): out.append(f"{k}:{f[k]}")
    return " ".join(out)

def check_anagram_strings(inp):
    parts=inp.split("\n"); a=parts[0].strip().lower(); b=(parts[1].strip().lower() if len(parts)>1 else ""); return "YES" if sorted(a)==sorted(b) else "NO"

def missing_and_duplicate(inp):
    # numbers 1..n with one missing & one duplicate; output "duplicate missing"
    t=inp.split(); n=int(t[0]); a=t[1:]; c=Counter(a); dup=-1; miss=-1
    for i in range(1,n+1):
        if c.get(str(i),0)==2: dup=i
        if c.get(str(i),0)==0: miss=i
    return f"{dup} {miss}"

def anagram_group_sizes(inp):
    parts=inp.split("\n")
    if len(parts)>=2 and parts[0].strip().isdigit():
        k=int(parts[0]); strs=[s.strip() for s in parts[1:1+k]]
    else:
        toks=inp.split(); k=int(toks[0]); strs=toks[1:1+k]
    groups=Counter("".join(sorted(s)) for s in strs); return " ".join(map(str,sorted(groups.values())))

def count_unique_pairs_xor(inp):
    a=_a(inp); n=len(a); cnt=0
    for i in range(n):
        for j in range(i+1,n): cnt+= (a[i]^a[j])%2==0 and 1 or 0
    # recompute correctly for parity: just count pairs with even xor
    cnt=sum(1 for i in range(n) for j in range(i+1,n) if (a[i]^a[j])%2==0); return cnt


HASHING=[
 q(M,"Frequency of Each Value","EASY","Output 'value:count' sorted by value.","First line N, then N integers.","Pairs.","1 <= N <= 100000",count_freq,
   ["5 1 2 1 3 2","3 1 1 1","4 -1 0 -1 1","1 5","3 3 2 1"],examples=[("5 1 2 1 3 2","1:2 2:2 3:1","")],tags=["hashing"],editorial="Counter."),
 q(M,"Most Frequent Value","EASY","Output most frequent value; ties -> smallest.","First line N, then N integers.","A single integer.","1 <= N <= 100000",most_frequent,
   ["5 1 1 2 2 3","4 4 4 4","3 1 2 3","4 2 2 1 1"],examples=[("5 1 1 2 2 3","1","")],tags=["hashing"],editorial="Counter."),
 q(M,"Least Frequent Value","EASY","Output least frequent value; ties -> smallest.","First line N, then N integers.","A single integer.","1 <= N <= 100000",least_frequent,
   ["5 1 1 2 2 3","4 4 4 4","3 1 2 3","4 2 2 1 1"],examples=[("5 1 1 2 2 3","3","")],tags=["hashing"],editorial="Counter."),
 q(M,"Count Distinct Values","EASY","Output number of distinct values.","First line N, then N integers.","A single integer.","1 <= N <= 100000",distinct_count,
   ["3 1 1 2","5 1 2 3 4 5","4 5 5 5 5","1 7","4 -1 -1 0 1"],examples=[("3 1 1 2","2","")],tags=["hashing"],editorial="Set."),
 q(M,"Check Duplicate Values","EASY","Output YES if any value repeats.","First line N, then N integers.","YES or NO.","1 <= N <= 100000",has_duplicate,
   ["3 1 1 2","4 1 2 3 4","3 5 5 5","1 7"],examples=[("3 1 1 2","YES",""),("4 1 2 3 4","NO","")],tags=["hashing"],editorial="Set size."),
 q(M,"First Duplicate Value","MEDIUM","Output first value seen twice scanning left->right, or -1.","First line N, then N integers.","A single integer.","1 <= N <= 100000",first_duplicate,
   ["5 1 2 3 2 4","4 1 2 3 4","3 5 5 5","1 7","4 4 3 2 1"],examples=[("5 1 2 3 2 4","2",""),("4 1 2 3 4","-1","")],tags=["hashing"],editorial="Seen set."),
 q(M,"Two Sum Indices Hash","MEDIUM","Output 0-based indices of two elements summing to X ('i j'), or '-1 -1'.","First line N. Second line N integers. Third line X.","Two integers.","1 <= N <= 100000",two_sum_indices,
   ["4 2 7 11 15 9","3 3 2 4 6","3 3 3 6","2 1 2 4","3 1 1 1 2"],examples=[("4 2 7 11 15 9","0 1",""),("3 3 2 4 6","1 2","")],tags=["hashing","two-pointers"],editorial="Complement map."),
 q(M,"Count Pairs Sum X","MEDIUM","Output number of unordered pairs summing to X.","First line N. Second line N integers. Third line X.","A single integer.","1 <= N <= 100000",count_pairs_sum,
   ["4 1 2 3 4 5","4 1 1 1 1 2","3 1 2 3 4","3 2 2 4 4","4 1 5 7 3 6"],examples=[("4 1 2 3 4 5","2","")],tags=["hashing"],editorial="Complement count."),
 q(M,"Count Zero-Sum Triplets","HARD","Output number of triples i<j<k with sum 0.","First line N, then N integers.","A single integer.","1 <= N <= 1000",triplet_zero_count,
   ["4 -1 0 1 2","5 -1 -1 2 0 1","3 0 0 0","3 1 2 3","6 -1 0 1 2 -1 -4","4 -2 0 1 1"],examples=[("4 -1 0 1 2","1",""),("5 -1 -1 2 0 1","3","")],tags=["hashing","two-pointers"],editorial="Sort + count."),
 q(M,"Anagram Groups Count","MEDIUM","Count distinct anagram groups among K strings.","First line K, then K strings.","A single integer.","1 <= K <= 100000",anagram_groups_count,
   ["3 eat tea tan","4 abc bca cab xyz","2 a b","3 listen silent enlist"],examples=[("3 eat tea tan","2","")],tags=["hashing","strings"],editorial="Sorted key."),
 q(M,"Set Intersection Count","EASY","Count common distinct elements.","Line1 n1+a. Line2 n2+b.","A single integer.","1 <= n1,n2 <= 100000",intersection_count,
   ["3 1 2 3 3 2 3 4","2 1 2 2 3 4","1 5 1 5","3 1 1 1 1 1 1"],examples=[("3 1 2 3 3 2 3 4","2","")],tags=["hashing","set"],editorial="Set."),
 q(M,"Set Union Count","EASY","Count distinct elements across two arrays.","Line1 n1+a. Line2 n2+b.","A single integer.","1 <= n1,n2 <= 100000",union_count,
   ["3 1 2 3 3 2 3 4","2 1 2 2 3 4","1 5 1 5","3 1 1 1 1 1 1"],examples=[("3 1 2 3 3 2 3 4","4","")],tags=["hashing","set"],editorial="Set."),
 q(M,"Symmetric Difference Count","MEDIUM","Count elements in exactly one of two sets.","Line1 n1+a. Line2 n2+b.","A single integer.","1 <= n1,n2 <= 100000",symmetric_difference_count,
   ["3 1 2 3 3 2 3 4","2 1 2 2 3 4","1 5 1 5","3 1 1 1 1 1 1"],examples=[("3 1 2 3 3 2 3 4","2","")],tags=["hashing","set"],editorial="XOR set."),
 q(M,"Subarray Sum Zero Check","MEDIUM","Output YES if a contiguous subarray sums to 0.","First line N, then N integers.","YES or NO.","1 <= N <= 100000",subarray_sum_zero,
   ["4 4 2 -2 1","3 1 2 3","4 1 -1 2 3","3 0 1 2","4 1 2 -3 4"],examples=[("4 4 2 -2 1","YES",""),("3 1 2 3","NO","")],tags=["hashing","prefix-sum"],editorial="Prefix-set."),
 q(M,"Count Subarrays Sum K","MEDIUM","Count contiguous subarrays summing to K.","First line N. Second line N integers. Third line K.","A single integer.","1 <= N <= 100000",count_subarrays_sum_k,
   ["3 1 1 1 2","4 1 2 3 4 3","3 1 2 3 3","4 1 -1 1 1 1","4 1 1 1 1 2"],examples=[("3 1 1 1 2","2","")],tags=["hashing","prefix-sum"],editorial="Prefix-map."),
 q(M,"Longest Subarray Sum K","MEDIUM","Length of longest contiguous subarray summing to K.","First line N. Second line N integers. Third line K.","A single integer.","1 <= N <= 100000",longest_subarray_sum_k,
   ["5 1 -1 5 -2 3 3","4 1 2 3 4 3","3 1 2 3 3","4 1 1 1 1 2","5 1 -1 1 -1 1 0"],examples=[("5 1 -1 5 -2 3 3","4","...")],tags=["hashing","prefix-sum"],editorial="First-occurrence map."),
 q(M,"Anagram Strings Check","EASY","Output YES if two strings are anagrams.","Line1 A. Line2 B.","YES or NO.","1 <= len <= 100000",check_anagram_strings,
   ["listen\nsilent","hello\nworld","aabb\nbbaa","abc\nab","",],examples=[("listen\nsilent","YES","")],tags=["hashing","strings"],editorial="Sorted/map."),
 q(M,"Missing and Duplicate","MEDIUM","Numbers 1..N with one missing + one duplicated; output 'duplicate missing'.","First line N, then N integers.","Two integers.","1 <= N <= 100000",missing_and_duplicate,
   ["3 1 1 3","4 1 2 2 4","4 1 2 3 3","5 1 2 3 4 4","4 4 3 2 1 2"],examples=[("3 1 1 3","1 2","")],tags=["hashing"],editorial="Count map."),
 q(M,"Count Pairs With Even XOR","MEDIUM","Count unordered pairs i<j with (a[i] XOR a[j]) even.","First line N, then N integers.","A single integer.","1 <= N <= 100000",count_unique_pairs_xor,
   ["3 1 2 3","4 1 3 5 7","4 2 4 6 8","2 1 2","3 1 1 1"],examples=[("3 1 2 3","1","")],tags=["hashing","math"],editorial="Parity pairing."),
 q(M,"Group Anagrams Output Sizes","MEDIUM","Output sizes of anagram groups among K strings, sorted.","First line K, then K strings.","Group sizes.","1 <= K <= 100000",anagram_group_sizes,
   ["4 eat tea tan ate","3 abc bca cxy","3 a a a","4 listen silent enlist lint"],examples=[("4 eat tea tan ate","1 3","...")],tags=["hashing","strings"],editorial="Group."),
]

