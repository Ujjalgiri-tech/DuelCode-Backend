"""Linked Lists module - original questions. Lists are given as node-value arrays
(1 node per element); cycle detection gets explicit next pointers."""
from _common import q

M = "Linked Lists"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int, t[1:1+n]))

def reverse_list(inp):
    a=_a(inp); a.reverse(); return " ".join(map(str,a))
def list_length(inp): return len(_a(inp))
def list_sum(inp): return sum(_a(inp))
def middle_element(inp):
    a=_a(inp); return a[len(a)//2]
def nth_from_end(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1]); a=list(map(int, t[2:2+n])); return a[n-k]
def kth_element(inp): return list(map(int, inp.split()[2:]))[int(inp.split()[1])-1]
def search_value(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int, t[1:1+n])); x=int(t[1+n]); return "YES" if x in a else "NO"

def remove_duplicates_sorted(inp):
    a=_a(inp); out=[]
    for x in a:
        if not out or out[-1]!=x: out.append(x)
    return " ".join(map(str,out))

def remove_value(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int, t[1:1+n])); x=int(t[1+n]); a=[v for v in a if v!=x]; return " ".join(map(str,a))

def merge_two_sorted(inp):
    t=inp.split(); i=0; n1=int(t[i]); i+=1; a=list(map(int,t[i:i+n1])); i+=n1; n2=int(t[i]); i+=1; b=list(map(int,t[i:i+n2])); out=[]; p=q2=0
    while p<n1 and q2<n2:
        if a[p]<=b[q2]: out.append(a[p]); p+=1
        else: out.append(b[q2]); q2+=1
    out+=a[p:]; out+=b[q2:]; return " ".join(map(str,out))

def is_palindrome_list(inp):
    a=_a(inp); return "YES" if a==a[::-1] else "NO"

def rotate_list(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1])%n; a=list(map(int,t[2:2+n])); a=a[n-k:]+a[:n-k]; return " ".join(map(str,a))

def swap_pairs(inp):
    a=_a(inp)
    for i in range(0,len(a)-1,2): a[i],a[i+1]=a[i+1],a[i]
    return " ".join(map(str,a))

def remove_nth_from_end(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1]); a=list(map(int,t[2:2+n])); del a[n-k]; return " ".join(map(str,a))

def insert_at_position(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); pos=int(t[1+n]); val=int(t[2+n]); a.insert(pos, val); return " ".join(map(str,a))

def delete_at_position(inp):
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); pos=int(t[1+n]); del a[pos]; return " ".join(map(str,a))

def reverse_k_group(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1]); a=list(map(int,t[2:2+n])); out=[]
    for i in range(0,n,k):
        chunk=a[i:i+k]
        if len(chunk)==k: chunk.reverse()
        out+=chunk
    return " ".join(map(str,out))

def detect_cycle(inp):
    t=list(map(int, inp.split())); n=t[0]; nxt=t[1+n:1+2*n]
    # iterative cycle detection
    seen=set(); node=0 if n>0 else -1
    # find start node = node 0
    i=0
    while i!=-1 and i not in seen:
        seen.add(i); i=nxt[i] if 0<=i<len(nxt) else -1
    return "YES" if i!=-1 else "NO"

def intersection_two_lists(inp):
    t=inp.split(); i=0; n1=int(t[i]); i+=1; a=set(map(int,t[i:i+n1])); i+=n1; n2=int(t[i]); i+=1; b=set(map(int,t[i:i+n2])); out=sorted(a&b); return " ".join(map(str,out))

def move_to_front_max(inp):
    # move the first occurrence of maximum to front
    a=_a(inp)
    if not a: return ""
    mx=max(a); a.remove(mx); return " ".join(map(str,[mx]+a))


LL = [
 q(M,"Reverse a Linked List","EASY","Given a linked list as N node values, output the values in reverse order.","First line N, then N integers.","N integers reversed.","1 <= N <= 100000",reverse_list,
   ["1 5","3 1 2 3","4 1 2 3 4","2 7 9","3 -1 0 1"],examples=[("3 1 2 3","3 2 1",""),("1 5","5","")],tags=["linked-list","two-pointers"],editorial="Reverse pointers / reversed output."),
 q(M,"Linked List Length","EASY","Given a linked list as N node values, output its length.","First line N, then N integers.","A single integer.","1 <= N <= 100000",list_length,
   ["1 5","3 1 2 3","4 1 2 3 4","2 7 9"],examples=[("3 1 2 3","3",""),("1 5","1","")],tags=["linked-list"],editorial="Count nodes."),
 q(M,"Sum of Linked List Values","EASY","Given a linked list as N node values, output the sum.","First line N, then N integers.","A single integer.","1 <= N <= 100000, |v| <= 10^9",list_sum,
   ["1 5","3 1 2 3","4 -1 2 -3 4","2 7 9"],examples=[("3 1 2 3","6",""),("1 5","5","")],tags=["linked-list","math"],editorial="Sum."),
 q(M,"Middle Element of Linked List","EASY","Given N node values, output the middle value; for even N output the (N/2+1)-th value (0-indexed N/2).","First line N, then N integers.","A single integer.","1 <= N <= 100000",middle_element,
   ["1 5","3 1 2 3","4 1 2 3 4","5 1 2 3 4 5","2 7 9"],examples=[("3 1 2 3","2",""),("4 1 2 3 4","3","even -> upper middle")],tags=["linked-list","two-pointers"],editorial="Slow/fast pointers."),
 q(M,"Nth Node From End","MEDIUM","Given N node values and K, output the K-th value from the end (K=1 is last).","First line N K. Second line N integers.","A single integer.","1 <= K <= N <= 100000",nth_from_end,
   ["3 1 1 2 3","4 2 1 2 3 4","5 3 5 4 3 2 1","1 1 9","2 2 7 9"],examples=[("3 1 1 2 3","3","last"),("4 2 1 2 3 4","3","2nd from end")],tags=["linked-list","two-pointers"],editorial="Two pointers K apart."),
 q(M,"Kth Node From Start","EASY","Given N node values and K, output the K-th value from the start (1-indexed).","First line N K. Second line N integers.","A single integer.","1 <= K <= N <= 100000",kth_element,
   ["3 1 1 2 3","4 2 1 2 3 4","5 3 5 4 3 2 1","1 1 9","2 2 7 9"],examples=[("3 1 1 2 3","1",""),("4 2 1 2 3 4","2","")],tags=["linked-list"],editorial="Walk K-1 steps."),
 q(M,"Search Value in Linked List","EASY","Given N node values and X, output YES if X is present.","First line N. Second line N integers. Third line X.","YES or NO.","1 <= N <= 100000",search_value,
   ["3 1 2 3 2","4 1 2 3 4 5","2 7 9 8","1 5 5","3 -1 0 1 1"],examples=[("3 1 2 3 2","YES",""),("4 1 2 3 4 5","NO","")],tags=["linked-list","searching"],editorial="Linear scan."),
 q(M,"Remove Duplicates from Sorted List","EASY","Given a sorted list, remove duplicate values.","First line N, then N sorted integers.","Distinct sorted values.","1 <= N <= 100000",remove_duplicates_sorted,
   ["3 1 1 2","5 1 1 2 3 3","4 1 2 3 4","4 5 5 5 5","1 7"],examples=[("3 1 1 2","1 2",""),("4 5 5 5 5","5","")],tags=["linked-list"],editorial="Skip equal neighbors."),
 q(M,"Remove All Occurrences of Value","MEDIUM","Given N values and X, remove every node equal to X.","First line N. Second line N integers. Third line X.","Remaining values.","1 <= N <= 100000",remove_value,
   ["3 1 2 3 2","4 1 1 1 1 1","3 2 3 4 3","1 5 5","4 0 1 0 1 0"],examples=[("3 1 2 3 2","1 3","remove 2"),("4 1 1 1 1 1","","remove 1")],tags=["linked-list"],editorial="Filter."),
 q(M,"Merge Two Sorted Lists","MEDIUM","Given two sorted lists, output one merged sorted list.","Line1: n1 + list1. Line2: n2 + list2.","Merged sorted list.","1 <= n1,n2 <= 100000",merge_two_sorted,
   ["2 1 3 2 2 4","1 1 3 2 2 4","3 1 2 3 0","1 5 1 10"],examples=[("2 1 3 2 2 4","1 2 3 4",""),("1 1 3 2 2 4","1 2 2 4","")],tags=["linked-list","merge"],editorial="Two-pointer merge."),
 q(M,"Palindrome Linked List","MEDIUM","Given N node values, output YES if the list reads the same forward and backward.","First line N, then N integers.","YES or NO.","1 <= N <= 100000",is_palindrome_list,
   ["3 1 2 1","4 1 2 2 1","4 1 2 3 4","1 5","2 1 2"],examples=[("3 1 2 1","YES",""),("4 1 2 3 4","NO","")],tags=["linked-list","two-pointers"],editorial="Reverse second half / compare."),
 q(M,"Rotate Linked List Right","MEDIUM","Given N values and K, rotate right by K positions.","First line N K. Second line N integers.","Rotated list.","1 <= N <= 100000, 0 <= K <= 10^9",rotate_list,
   ["3 1 1 2 3","5 2 1 2 3 4 5","4 0 1 2 3 4","3 3 1 2 3","2 5 7 9"],examples=[("3 1 1 2 3","3 1 2",""),("5 2 1 2 3 4 5","4 5 1 2 3","")],tags=["linked-list"],editorial="K%=N."),
 q(M,"Swap Nodes in Pairs","MEDIUM","Given a list, swap adjacent pairs (1st<->2nd, 3rd<->4th, ...).","First line N, then N integers.","Swapped list.","1 <= N <= 100000",swap_pairs,
   ["4 1 2 3 4","3 1 2 3","1 5","5 1 2 3 4 5","2 7 9"],examples=[("4 1 2 3 4","2 1 4 3",""),("3 1 2 3","2 1 3","")],tags=["linked-list"],editorial="Swap in pairs."),
 q(M,"Remove Nth Node From End","MEDIUM","Given N values and K, remove the K-th node from the end.","First line N K. Second line N integers.","Resulting list.","1 <= K <= N <= 100000",remove_nth_from_end,
   ["3 1 1 2 3","4 2 1 2 3 4","5 3 5 4 3 2 1","1 1 9","3 1 1 2 3"],examples=[("3 1 1 2 3","1 2","remove last"),("4 2 1 2 3 4","1 2 4","remove 2nd from end")],tags=["linked-list","two-pointers"],editorial="Locate then unlink."),
 q(M,"Insert Node at Position","EASY","Given N values, a position P (0-indexed) and value X, insert X at position P.","First line N. Second line N integers. Third line 'P X'.","Resulting list.","1 <= N <= 100000, 0 <= P <= N",insert_at_position,
   ["3 1 2 3 0 9","3 1 2 3 3 9","3 1 2 3 1 9","1 5 1 9","2 7 9 2 5"],examples=[("3 1 2 3 0 9","9 1 2 3",""),("3 1 2 3 3 9","1 2 3 9","")],tags=["linked-list"],editorial="Splice."),
 q(M,"Delete Node at Position","EASY","Given N values and position P (0-indexed), delete the node at P.","First line N. Second line N integers. Third line P.","Resulting list.","1 <= N <= 100000, 0 <= P < N",delete_at_position,
   ["3 1 2 3 0","3 1 2 3 2","4 1 2 3 4 1","1 5 0","3 7 8 9 1"],examples=[("3 1 2 3 0","2 3",""),("3 1 2 3 2","1 2","")],tags=["linked-list"],editorial="Unlink."),
 q(M,"Reverse Nodes in K-Group","HARD","Given N values and K, reverse every group of K consecutive nodes; leave the last partial group unchanged.","First line N K. Second line N integers.","Resulting list.","1 <= N <= 100000, 1 <= K <= N",reverse_k_group,
   ["5 2 1 2 3 4 5","4 3 1 2 3 4","4 1 1 2 3 4","3 1 1 2 3","5 5 1 2 3 4 5","6 2 1 2 3 4 5 6"],examples=[("5 2 1 2 3 4 5","2 1 4 3 5",""),("4 3 1 2 3 4","3 2 1 4","")],tags=["linked-list","recursion"],editorial="Reverse full groups."),
 q(M,"Detect Cycle in Linked List","MEDIUM","Given N values and N next-pointers (index of next node, -1 for end), output YES if there is a cycle.","Line1: N. Line2: N values. Line3: N next indices.","YES or NO.","1 <= N <= 100000",detect_cycle,
   ["3 1 2 3 1 2 0","3 1 2 3 -1 -1 -1","1 5 -1","4 1 2 3 4 1 2 3 -1","2 7 9 1 0"],examples=[("3 1 2 3 1 2 0","YES","cycle back to node0"),("3 1 2 3 -1 -1 -1","NO","")],tags=["linked-list","two-pointers"],editorial="Floyd's tortoise & hare."),
 q(M,"Intersection of Two Sorted Lists","MEDIUM","Given two lists, output their sorted intersection (common values, no duplicates).","Line1: n1 + list1. Line2: n2 + list2.","Sorted common values.","1 <= n1,n2 <= 100000",intersection_two_lists,
   ["3 1 2 3 3 2 3 4","2 1 2 2 3 4","1 5 1 5","3 1 1 1 1 1 1"],examples=[("3 1 2 3 3 2 3 4","2 3","")],tags=["linked-list","hashing"],editorial="Set intersection."),
 q(M,"Move Maximum to Front","MEDIUM","Given a list, move the first occurrence of the maximum value to the front, preserving other order.","First line N, then N integers.","Resulting list.","1 <= N <= 100000",move_to_front_max,
   ["4 1 3 2 3","3 1 2 3","1 5","4 9 1 9 2","5 -1 -2 -3 -4 -5"],examples=[("4 1 3 2 3","3 1 2 3","first max moved")],tags=["linked-list"],editorial="Find max then relink."),
]





