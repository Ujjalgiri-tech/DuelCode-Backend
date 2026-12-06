"""Recursion module - original questions."""
from _common import q
M="Recursion"

def factorial(inp):
    n=int(inp.split()[0]); r=1
    for i in range(2,n+1): r*=i
    return r

def fibonacci(inp):
    n=int(inp.split()[0]); a,b=0,1
    for _ in range(n): a,b=b,a+b
    return a

def power(inp):
    t=inp.split(); base=int(t[0]); exp=int(t[1]); return base**exp

def sum_to_n(inp):
    n=int(inp.split()[0]); return n*(n+1)//2

def sum_digits(inp):
    return sum(int(c) for c in inp.split()[0].strip() if c.isdigit())

def reverse_string_rec(inp):
    return inp.split("\n")[0].rstrip("\r")[::-1]

def gcd(inp):
    t=inp.split(); a=int(t[0]); b=int(t[1])
    while b: a,b=b,a%b
    return abs(a)

def lcm(inp):
    t=inp.split(); a=int(t[0]); b=int(t[1])
    if a==0 or b==0: return 0
    g=a; h=b
    while h: g,h=h,g%h
    return abs(a*b)//g

def is_palindrome_rec(inp):
    s=inp.split("\n")[0].rstrip("\r"); return "YES" if s==s[::-1] else "NO"

def hanoi_moves(inp):
    n=int(inp.split()[0]); return 2**n-1

def count_digits_rec(inp):
    s=inp.split()[0].strip().lstrip("-"); return len(s) if s else 1

def binary_string_rec(inp):
    n=int(inp.split()[0])
    if n==0: return "0"
    out=""
    while n>0: out=str(n&1)+out; n>>=1
    return out

def sum_array_rec(inp):
    t=inp.split(); n=int(t[0]); return sum(map(int,t[1:1+n]))

def product_array_rec(inp):
    t=inp.split(); n=int(t[0]); p=1
    for x in map(int,t[1:1+n]): p*=x
    return p

def climbing_stairs(inp):
    n=int(inp.split()[0]); a,b=1,1
    for _ in range(n): a,b=b,a+b
    return a

def subsets_count(inp):
    n=int(inp.split()[0]); return 2**n

def permutations_count(inp):
    n=int(inp.split()[0]); r=1
    for i in range(2,n+1): r*=i
    return r

def count_ways_score(inp):
    # number of ways to reach score N using steps {1,2,3}
    n=int(inp.split()[0]); dp=[0]*(n+1); dp[0]=1
    for i in range(1,n+1):
        dp[i]=dp[i-1]+(dp[i-2] if i>=2 else 0)+(dp[i-3] if i>=3 else 0)
    return dp[n]

def frog_jump_min_cost(inp):
    # frog jumps 1 or 2, cost |h[i]-h[j]|; min cost to reach end
    t=inp.split(); n=int(t[0]); h=list(map(int,t[1:1+n])); 
    if n==1: return 0
    dp=[0]*n; dp[1]=abs(h[1]-h[0])
    for i in range(2,n):
        dp[i]=min(dp[i-1]+abs(h[i]-h[i-1]), dp[i-2]+abs(h[i]-h[i-2]))
    return dp[n-1]

def reverse_number_rec(inp):
    s=inp.split()[0].strip(); neg=s.startswith("-"); digits=s.lstrip("-")[::-1].lstrip("0") or "0"; return ("-" if neg and digits!="0" else "")+digits

def nth_triangular(inp):
    n=int(inp.split()[0]); return n*(n+1)//2

def subset_sum_count(inp):
    # count subsets of given array summing to X
    t=inp.split(); n=int(t[0]); a=list(map(int,t[1:1+n])); X=int(t[1+n]); cnt=0
    for mask in range(1<<n):
        s=sum(a[i] for i in range(n) if mask&(1<<i))
        if s==X: cnt+=1
    return cnt

def print_reverse_digits_rec(inp):
    return reverse_number_rec(inp)


RECURSION=[
 q(M,"Factorial of N","EASY","Output N! (N factorial).","One integer N.","A single integer.","0 <= N <= 20",factorial,
   ["0","1","5","10","3","4"],examples=[("5","120",""),("0","1","")],tags=["recursion","math"],editorial="Recursion/loop."),
 q(M,"Fibonacci Nth Term","EASY","Output Nth Fibonacci number (F0=0,F1=1).","One integer N.","A single integer.","0 <= N <= 90",fibonacci,
   ["0","1","5","10","2","7"],examples=[("5","5",""),("0","0","")],tags=["recursion","dp"],editorial="Memoize."),
 q(M,"Power a^b","MEDIUM","Output a raised to integer exponent b.","One line: a b.","A single integer.","-1000 <= a <= 1000, 0 <= b <= 60",power,
   ["2 10","3 3","5 0","-2 3","1 100","0 0"],examples=[("2 10","1024",""),("5 0","1","")],tags=["recursion","math"],editorial="Fast power."),
 q(M,"Sum 1..N","EASY","Output sum of integers 1..N.","One integer N.","A single integer.","1 <= N <= 1000000",sum_to_n,
   ["1","5","10","100","2"],examples=[("5","15",""),("1","1","")],tags=["recursion","math"],editorial="N(N+1)/2."),
 q(M,"Sum of Digits Recursive","EASY","Output sum of decimal digits of N.","One integer N.","A single integer.","0 <= N <= 10^18",sum_digits,
   ["123","0","999","1000","987654321"],examples=[("123","6",""),("1000","1","")],tags=["recursion","math"],editorial="Digit recursion."),
 q(M,"Reverse String Recursive","EASY","Output string reversed.","One line: string.","Reversed string.","1 <= len <= 100000",reverse_string_rec,
   ["abc","hello","a","racecar","ab cd"],examples=[("abc","cba","")],tags=["recursion","strings"],editorial="Recurse."),
 q(M,"GCD Recursive","EASY","Output gcd(a,b).","One line: a b.","A single integer.","0 <= a,b <= 10^9",gcd,
   ["12 18","7 13","0 5","100 25","17 17","48 36"],examples=[("12 18","6",""),("7 13","1","")],tags=["recursion","math"],editorial="Euclid."),
 q(M,"LCM Recursive","EASY","Output lcm(a,b).","One line: a b.","A single integer.","0 <= a,b <= 10^9",lcm,
   ["4 6","3 5","0 5","12 18","7 7","1 1"],examples=[("4 6","12",""),("3 5","15","")],tags=["recursion","math"],editorial="a*b/gcd."),
 q(M,"Palindrome String Recursive","EASY","Output YES if string is palindrome.","One line: string.","YES or NO.","1 <= len <= 100000",is_palindrome_rec,
   ["racecar","hello","abba","a","ab","abcba"],examples=[("racecar","YES",""),("hello","NO","")],tags=["recursion","strings"],editorial="Two-pointer recursion."),
 q(M,"Tower of Hanoi Move Count","MEDIUM","Output minimum moves to solve Tower of Hanoi with N disks.","One integer N.","A single integer.","1 <= N <= 60",hanoi_moves,
   ["1","2","3","5","10","4"],examples=[("3","7",""),("1","1","")],tags=["recursion"],editorial="2^N-1."),
 q(M,"Count Digits Recursive","EASY","Output number of decimal digits of N.","One integer N.","A single integer.","0 <= N <= 10^18",count_digits_rec,
   ["0","5","123","9999","100000","9876543210"],examples=[("123","3",""),("0","1","")],tags=["recursion","math"],editorial="Recurse."),
 q(M,"Integer to Binary Recursive","EASY","Output binary representation of N.","One integer N.","Binary string.","0 <= N <= 10^9",binary_string_rec,
   ["0","5","8","255","1","100"],examples=[("5","101",""),("8","1000","")],tags=["recursion","math"],editorial="Recurse halves."),
 q(M,"Sum of Array Recursive","EASY","Output sum of N integers.","First line N, then N integers.","A single integer.","1 <= N <= 100000",sum_array_rec,
   ["1 5","3 1 2 3","4 -1 2 -3 4","2 7 9"],examples=[("3 1 2 3","6","")],tags=["recursion"],editorial="Recurse."),
 q(M,"Product of Array Recursive","EASY","Output product of N integers.","First line N, then N integers.","A single integer.","1 <= N <= 100000",product_array_rec,
   ["1 5","3 1 2 3","4 -1 2 -3 4","2 7 9","3 1 1 1"],examples=[("3 1 2 3","6","")],tags=["recursion"],editorial="Recurse."),
 q(M,"Climbing Stairs","EASY","Ways to climb N stairs taking 1 or 2 steps.","One integer N.","A single integer.","0 <= N <= 60",climbing_stairs,
   ["1","2","3","5","10","0"],examples=[("3","3",""),("2","2","")],tags=["recursion","dp"],editorial="Fibonacci."),
 q(M,"Count Subsets","MEDIUM","Output number of subsets of a set of N elements.","One integer N.","A single integer.","0 <= N <= 60",subsets_count,
   ["0","1","3","5","10"],examples=[("3","8",""),("0","1","")],tags=["recursion","combinatorics"],editorial="2^N."),
 q(M,"Count Permutations","MEDIUM","Output number of permutations of N distinct elements (N!).","One integer N.","A single integer.","0 <= N <= 20",permutations_count,
   ["0","1","3","5","4"],examples=[("3","6",""),("0","1","")],tags=["recursion","combinatorics"],editorial="N!."),
 q(M,"Ways to Reach Score","MEDIUM","Ways to reach score N using moves of 1, 2, 3.","One integer N.","A single integer.","0 <= N <= 100000",count_ways_score,
   ["0","1","3","4","5","10"],examples=[("4","7",""),("3","4","1+1+1,1+2,2+1,3")],tags=["recursion","dp"],editorial="Recurrence."),
 q(M,"Frog Jump Minimum Cost","MEDIUM","Frog jumps 1 or 2 stones; cost=|h[i]-h[j]|; min total cost to reach last stone.","First line N, then N integers.","A single integer.","1 <= N <= 100000",frog_jump_min_cost,
   ["4 10 20 30 10","2 10 10","3 10 20 30","1 5","5 1 2 3 4 5"],examples=[("4 10 20 30 10","20",""),("1 5","0","")],tags=["recursion","dp"],editorial="DP."),
 q(M,"Reverse Number Recursive","EASY","Output integer reversed (keep sign, drop trailing zeros).","One integer N.","Reversed integer.","-10^9 <= N <= 10^9",reverse_number_rec,
   ["123","-123","1200","0","1000","-1050"],examples=[("123","321",""),("1200","21","")],tags=["recursion","math"],editorial="Digit recursion."),
]



