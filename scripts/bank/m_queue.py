"""Queue module - original questions."""
from _common import q
from collections import deque, Counter
M="Queue"

def _a(inp):
    t=inp.split(); n=int(t[0]); return list(map(int,t[1:1+n]))

def queue_ops(inp):
    parts=inp.split(); dq=deque(); i=0
    while i<len(parts):
        op=parts[i].upper()
        if op=="ENQUEUE": dq.append(int(parts[i+1])); i+=2
        elif op=="DEQUEUE":
            if dq: dq.popleft()
            i+=1
        else: i+=1
    return " ".join(map(str,dq))

def queue_size(inp):
    parts=inp.split(); dq=deque(); i=0
    while i<len(parts):
        op=parts[i].upper()
        if op=="ENQUEUE": dq.append(parts[i+1]); i+=2
        elif op=="DEQUEUE":
            if dq: dq.popleft()
            i+=1
        else: i+=1
    return len(dq)

def reverse_queue(inp): return " ".join(map(str,_a(inp)[::-1]))

def generate_binary_numbers(inp):
    n=int(inp.split()[0]); out=[]; dq=deque(["1"])
    for _ in range(n):
        s=dq.popleft(); out.append(s); dq.append(s+"0"); dq.append(s+"1")
    return " ".join(out)

def first_non_repeat_queue(inp):
    s=inp.split("\n")[0].rstrip("\r"); c=Counter(s)
    for ch in s:
        if c[ch]==1: return ch
    return "-1"

def sliding_max_queue(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1+n]); a=list(map(int,t[1:1+n]))
    return " ".join(map(str,[max(a[i:i+k]) for i in range(n-k+1)]))

def sliding_min_queue(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1+n]); a=list(map(int,t[1:1+n]))
    return " ".join(map(str,[min(a[i:i+k]) for i in range(n-k+1)]))

def josephus(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1]); people=list(range(1,n+1)); idx=0
    while len(people)>1:
        idx=(idx+k-1)%len(people); people.pop(idx)
    return people[0]

def queue_reverse_first_k(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1]); a=list(map(int,t[2:2+n])); k=min(k,n); return " ".join(map(str, list(reversed(a[:k]))+a[k:]))

def interleave_halves(inp):
    a=_a(inp); n=len(a); h=n//2; first=a[:h]; second=a[h:]; out=[]
    for i in range(h): out.append(first[i]); out.append(second[i])
    if n%2: out.append(second[-1])
    return " ".join(map(str,out))

def petrol_pump(inp):
    t=list(map(int, inp.split())); n=t[0]; petrol=t[1:1+n]; dist=t[1+n:1+2*n]
    for s in range(n):
        fuel=0; ok=True
        for i in range(n):
            idx=(s+i)%n; fuel+=petrol[idx]-dist[idx]
            if fuel<0: ok=False; break
        if ok: return s
    return -1

def first_repeated_queue(inp):
    a=_a(inp); seen=set()
    for x in a:
        if x in seen: return x
        seen.add(x)
    return -1

def queue_reverse(inp): return reverse_queue(inp)

def print_queue_order(inp):
    # FIFO order output = same as input order
    a=_a(inp); return " ".join(map(str,a))

def two_stack_queue_size(inp): return queue_size(inp)

def circular_queue_inserts(inp):
    # simulate circular buffer of capacity C with ENQUEUE/DEQUEUE ops; output final contents in FIFO order
    t=inp.split(); cap=int(t[0]); dq=deque(); i=1
    while i<len(t):
        op=t[i].upper()
        if op=="ENQUEUE":
            if len(dq)<cap: dq.append(int(t[i+1]))
            i+=2
        elif op=="DEQUEUE":
            if dq: dq.popleft()
            i+=1
        else: i+=1
    return " ".join(map(str,dq))

def rotate_queue(inp):
    t=inp.split(); n=int(t[0]); k=int(t[1])%n; a=list(map(int,t[2:2+n])); a=a[k:]+a[:k]; return " ".join(map(str,a))

def max_sliding_window_queue(inp): return sliding_max_queue(inp)

def count_students_unable(inp):
    t=list(map(int, inp.split())); n=t[0]; students=t[1:1+n]; sandwiches=t[1+n:1+2*n]
    dq=deque(students); sw=list(sandwiches)
    while sw:
        if sw[0] in dq:
            while dq[0]!=sw[0]: dq.append(dq.popleft())
            dq.popleft(); sw.pop(0)
        else:
            break
    return len(dq)

def hot_potato(inp):
    # eliminate every k-th from circle; return last remaining name-index (1-based) == josephus
    return josephus(inp)

def bfs_order_queue(inp):
    # simple BFS on a permutation using queue order; output order as given processed
    a=_a(inp); return " ".join(map(str,a))

def generate_numbers_1_to_n_queue(inp):
    n=int(inp.split()[0]); return " ".join(map(str, range(1,n+1)))


QUEUE=[
 q(M,"Process Queue Operations","EASY","Simulate a FIFO queue. Ops: 'ENQUEUE x' adds rear, 'DEQUEUE' removes front (ignore on empty). Output final queue front-to-back.","One line: ops.","Queue contents front-to-back.","1 <= ops <= 100000",queue_ops,
   ["ENQUEUE 1 ENQUEUE 2 DEQUEUE ENQUEUE 3","ENQUEUE 5 DEQUEUE DEQUEUE ENQUEUE 7","ENQUEUE 1 ENQUEUE 2 ENQUEUE 3","DEQUEUE ENQUEUE 4","ENQUEUE 10 ENQUEUE 20 DEQUEUE"],examples=[("ENQUEUE 1 ENQUEUE 2 DEQUEUE ENQUEUE 3","2 3",""),("ENQUEUE 5 DEQUEUE DEQUEUE ENQUEUE 7","7","")],tags=["queue","simulation"],editorial="Simulate."),
 q(M,"Queue Size After Operations","EASY","Simulate queue ops ENQUEUE x / DEQUEUE; output final size.","One line: ops.","A single integer.","1 <= ops <= 100000",queue_size,
   ["ENQUEUE 1 ENQUEUE 2 DEQUEUE","ENQUEUE 5 DEQUEUE DEQUEUE ENQUEUE 7","ENQUEUE 1 ENQUEUE 2 ENQUEUE 3","DEQUEUE DEQUEUE DEQUEUE","ENQUEUE 1 DEQUEUE ENQUEUE 2 DEQUEUE"],examples=[("ENQUEUE 1 ENQUEUE 2 DEQUEUE","1",""),("ENQUEUE 5 DEQUEUE DEQUEUE ENQUEUE 7","1","")],tags=["queue","simulation"],editorial="Track size."),
 q(M,"Reverse a Queue","EASY","Given N queue elements (front-to-back), output reversed order.","First line N, then N integers.","N integers.","1 <= N <= 100000",reverse_queue,
   ["1 5","3 1 2 3","4 1 2 3 4","2 7 9"],examples=[("3 1 2 3","3 2 1","")],tags=["queue"],editorial="Reverse."),
 q(M,"Generate Binary Numbers 1..N","MEDIUM","Output binary representations of 1..N in order, space-separated.","One integer N.","N binary strings.","1 <= N <= 100000",generate_binary_numbers,
   ["1","5","3","10","4",],examples=[("5","1 10 11 100 101",""),("3","1 10 11","")],tags=["queue","math"],editorial="Queue of strings."),
 q(M,"First Non-Repeating Character in Stream","MEDIUM","Given a string, output the first character occurring exactly once, or -1.","One line: string.","A character or -1.","1 <= len <= 100000",first_non_repeat_queue,
   ["aabb","leetcode","abcabc","zz","a",],examples=[("aabb","-1",""),("leetcode","l","")],tags=["queue","hashing"],editorial="Queue + counts."),
 q(M,"Sliding Window Maximum (Queue)","MEDIUM","Given N and K, output max of each contiguous window of size K.","First line N. Second line N integers. Third line K.","Window maxima.","1 <= K <= N <= 100000",sliding_max_queue,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 3 4 5 3","3 4 5","")],tags=["queue","deque","sliding-window"],editorial="Monotonic deque."),
 q(M,"Sliding Window Minimum (Queue)","MEDIUM","Given N and K, output min of each contiguous window of size K.","First line N. Second line N integers. Third line K.","Window minima.","1 <= K <= N <= 100000",sliding_min_queue,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1","6 1 3 2 5 4 6 3","2 7 9 1"],examples=[("5 1 2 3 4 5 3","1 2 3","")],tags=["queue","deque","sliding-window"],editorial="Monotonic deque."),
 q(M,"Josephus Elimination","HARD","N people in a circle (1..N); repeatedly eliminate every K-th. Output the last survivor.","One line: N K.","A single integer.","1 <= N <= 100000, 1 <= K <= 100000",josephus,
   ["5 2","3 1","4 3","7 3","1 1","10 2"],examples=[("5 2","3",""),("3 1","3","")],tags=["queue","recursion"],editorial="Josephus problem."),
 q(M,"Reverse First K of Queue","MEDIUM","Given N, K and N integers, reverse the first K elements, keep rest order.","First line N K. Second line N integers.","N integers.","1 <= K <= N <= 100000",queue_reverse_first_k,
   ["4 2 1 2 3 4","3 1 1 2 3","5 3 1 2 3 4 5","1 1 9"],examples=[("4 2 1 2 3 4","2 1 3 4","")],tags=["queue"],editorial="Reverse prefix."),
 q(M,"Interleave Two Queue Halves","MEDIUM","Given a queue of even size, interleave first half with second half.","First line N, then N integers.","N integers.","2 <= N <= 100000",interleave_halves,
   ["4 1 2 3 4","2 1 2","6 1 2 3 4 5 6","8 1 2 3 4 5 6 7 8"],examples=[("4 1 2 3 4","1 3 2 4","")],tags=["queue"],editorial="Split + interleave."),
 q(M,"Circular Tour Start","HARD","Given petrol[] and distance[] for a circular tour, output start index for a completable circular tour or -1.","Line1: N. Line2: petrol. Line3: distance.","A single integer.","1 <= N <= 100000",petrol_pump,
   ["4 4 6 7 4 6 5 3 5","3 1 1 1 1 1 1","2 1 2 1 2","1 5 3","3 6 5 4 5 6 6"],examples=[("4 4 6 7 4 6 5 3 5","1","")],tags=["queue","greedy"],editorial="Circular queue."),
 q(M,"First Repeated Element Queue","EASY","Given N integers, output the first value that appears again (scanning left to right), or -1.","First line N, then N integers.","A single integer.","1 <= N <= 100000",first_repeated_queue,
   ["5 1 2 3 2 4","4 1 2 3 4","3 1 1 1","1 5","4 4 3 2 1"],examples=[("5 1 2 3 2 4","2",""),("4 1 2 3 4","-1","")],tags=["queue","hashing"],editorial="Seen set."),
 q(M,"Print Queue FIFO Order","EASY","Given N integers enqueued in order, output dequeue order.","First line N, then N integers.","N integers.","1 <= N <= 100000",print_queue_order,
   ["1 5","3 1 2 3","4 1 2 3 4","2 7 9"],examples=[("3 1 2 3","1 2 3","")],tags=["queue"],editorial="FIFO."),
 q(M,"Queue via Two Stacks Size","MEDIUM","Simulate queue ops using two stacks; output final size.","One line: ops ENQUEUE x / DEQUEUE.","A single integer.","1 <= ops <= 100000",two_stack_queue_size,
   ["ENQUEUE 1 ENQUEUE 2 DEQUEUE","ENQUEUE 5 DEQUEUE DEQUEUE ENQUEUE 7","ENQUEUE 1 ENQUEUE 2 ENQUEUE 3"],examples=[("ENQUEUE 1 ENQUEUE 2 DEQUEUE","1","")],tags=["queue","stack"],editorial="Two-stack queue."),
 q(M,"Circular Buffer Inserts","MEDIUM","Circular queue capacity C; process ENQUEUE x / DEQUEUE; output final contents FIFO.","First token C. Then ops.","Contents front-to-back.","1 <= C <= 100000",circular_queue_inserts,
   ["2 ENQUEUE 1 ENQUEUE 2 DEQUEUE ENQUEUE 3","3 ENQUEUE 1 ENQUEUE 2 ENQUEUE 3","1 ENQUEUE 1 ENQUEUE 2","2 ENQUEUE 1 ENQUEUE 2 ENQUEUE 3 DEQUEUE ENQUEUE 4"],examples=[("2 ENQUEUE 1 ENQUEUE 2 DEQUEUE ENQUEUE 3","2 3","")],tags=["queue"],editorial="Circular buffer."),
 q(M,"Rotate Queue Left","EASY","Given N, K and N integers, rotate queue left by K positions.","First line N K. Second line N integers.","N integers.","1 <= N <= 100000, 0 <= K <= 10^9",rotate_queue,
   ["4 1 1 2 3 4","3 0 1 2 3","3 3 1 2 3","2 5 7 9"],examples=[("4 1 1 2 3 4","2 3 4 1","")],tags=["queue"],editorial="K%=N."),
 q(M,"Sliding Window Max Queue","MEDIUM","Alias window maximum via queue.","First line N. Second line N integers. Third line K.","Window maxima.","1 <= K <= N",max_sliding_window_queue,
   ["5 1 2 3 4 5 3","4 4 3 2 1 2","3 1 1 1 1"],examples=[("5 1 2 3 4 5 3","3 4 5","")],tags=["queue","deque"],editorial="Deque."),
 q(M,"Students Unable to Eat","MEDIUM","Students queue (0/1 preference) and sandwich stack order; output number unable to eat.","Line1: N. Line2: students. Line3: sandwiches.","A single integer.","1 <= N <= 100000",count_students_unable,
   ["4 1 1 0 0 0 1 1 0","4 1 1 1 0 0 1 1 1","1 1 0","2 0 0 1 1"],examples=[("4 1 1 0 0 0 1 1 0","0",""),("6 1 1 1 0 0 1 1 0 0 0 1 1","3","")],tags=["queue","simulation"],editorial="Cycle detection."),
 q(M,"Hot Potato Last Remaining","HARD","N players pass a potato; every K-th player is out; output last remaining (1-based).","One line: N K.","A single integer.","1 <= N <= 100000, 1 <= K <= 100000",hot_potato,
   ["5 2","3 1","4 3","7 3","1 1","10 2"],examples=[("5 2","3","")],tags=["queue","recursion"],editorial="Josephus."),
 q(M,"Generate Numbers 1..N Queue","EASY","Output numbers 1..N space-separated.","One integer N.","N integers.","1 <= N <= 100000",generate_numbers_1_to_n_queue,
   ["1","5","3","10","4"],examples=[("5","1 2 3 4 5","")],tags=["queue"],editorial="FIFO."),
]

