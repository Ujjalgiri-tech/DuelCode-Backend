"""Strings module - original questions."""
from _common import q

M = "Strings"
VOWELS = set("aeiouAEIOU")

def first_line(inp): return inp.split("\n")[0].rstrip("\r")
def _s(inp): return inp.split("\n")[0].rstrip("\r")

def count_vowels(inp): return sum(1 for c in _s(inp) if c in VOWELS)
def count_consonants(inp):
    s=_s(inp); return sum(1 for c in s if c.isalpha() and c not in VOWELS)
def reverse_str(inp): return _s(inp)[::-1]
def is_palindrome(inp):
    s=_s(inp); return "YES" if s==s[::-1] else "NO"
def str_len(inp): return len(_s(inp))
def count_upper(inp): return sum(1 for c in _s(inp) if c.isupper())
def count_lower(inp): return sum(1 for c in _s(inp) if c.islower())
def count_digits(inp): return sum(1 for c in _s(inp) if c.isdigit())

def first_non_repeating(inp):
    s=_s(inp)
    from collections import Counter
    c=Counter(s)
    for ch in s:
        if c[ch]==1: return ch
    return "-1"

def most_frequent_char(inp):
    s=_s(inp)
    from collections import Counter
    c=Counter(s); m=max(c.values()); return min(k for k,v in c.items() if v==m)

def count_words(inp): return len(_s(inp).split())
def reverse_words(inp): return " ".join(_s(inp).split()[::-1])
def reverse_each_word(inp): return " ".join(w[::-1] for w in _s(inp).split())

def remove_duplicate_chars(inp):
    s=_s(inp); seen=set(); out=[]
    for ch in s:
        if ch not in seen: seen.add(ch); out.append(ch)
    return "".join(out)

def count_substring(inp):
    parts=inp.split("\n"); hay=parts[0].rstrip("\r"); needle=parts[1].rstrip("\r") if len(parts)>1 else ""
    if needle=="" : return len(hay)+1
    cnt=0; i=hay.find(needle)
    while i!=-1: cnt+=1; i=hay.find(needle, i+1)
    return cnt

def toggle_case(inp): return _s(inp).swapcase()
def longest_word(inp):
    ws=_s(inp).split(); return max(ws, key=len) if ws else ""

def is_anagram(inp):
    parts=inp.split("\n"); a=parts[0].strip().lower(); b=(parts[1].strip().lower() if len(parts)>1 else "")
    return "YES" if sorted(a)==sorted(b) else "NO"

def has_prefix(inp):
    parts=inp.split("\n"); s=parts[0].rstrip("\r"); p=parts[1].rstrip("\r") if len(parts)>1 else ""
    return "YES" if s.startswith(p) else "NO"

def has_suffix(inp):
    parts=inp.split("\n"); s=parts[0].rstrip("\r"); p=parts[1].rstrip("\r") if len(parts)>1 else ""
    return "YES" if s.endswith(p) else "NO"

def count_palindrome_words(inp):
    ws=_s(inp).split(); return sum(1 for w in ws if w.lower()==w.lower()[::-1])


STRINGS = [
 q(M,"Count Vowels in String","EASY","Given a string, output the number of vowels (a,e,i,o,u; case-insensitive).","One line: the string.","A single integer.","1 <= len <= 100000",count_vowels,
   ["hello","AEIOU","xyz","aBcDe","",],examples=[("hello","2",""),("AEIOU","5","")],tags=["strings"],editorial="Scan for vowels."),
 q(M,"Count Consonants in String","EASY","Given a string, output the number of consonants (letters that are not vowels).","One line: the string.","A single integer.","1 <= len <= 100000",count_consonants,
   ["hello","AEIOU","xyz123","bcd",],examples=[("hello","3",""),("AEIOU","0","")],tags=["strings"],editorial="Alpha and not vowel."),
 q(M,"Reverse a String","EASY","Given a string, output it reversed.","One line: the string.","The reversed string.","1 <= len <= 100000",reverse_str,
   ["abc","hello","a","racecar","ab cd",],examples=[("abc","cba",""),("hello","olleh","")],tags=["strings","two-pointers"],editorial="Reverse in place."),
 q(M,"Check Palindrome String","EASY","Given a string, output YES if it reads the same forwards and backwards, else NO.","One line: the string.","YES or NO.","1 <= len <= 100000",is_palindrome,
   ["racecar","hello","abba","a","ab","abcba",],examples=[("racecar","YES",""),("hello","NO","")],tags=["strings"],editorial="Compare with reverse."),
 q(M,"String Length","EASY","Given a string, output its length.","One line: the string.","A single integer.","1 <= len <= 100000",str_len,
   ["abc","hello world","a","",],examples=[("abc","3",""),("hello","5","")],tags=["strings"],editorial="Count characters."),
 q(M,"Count Uppercase Letters","EASY","Given a string, output the number of uppercase letters.","One line: the string.","A single integer.","1 <= len <= 100000",count_upper,
   ["HeLLo","ABC","abc","AbC123",],examples=[("HeLLo","3",""),("abc","0","")],tags=["strings"],editorial="Scan."),
 q(M,"Count Lowercase Letters","EASY","Given a string, output the number of lowercase letters.","One line: the string.","A single integer.","1 <= len <= 100000",count_lower,
   ["HeLLo","ABC","abc","AbC123",],examples=[("HeLLo","2",""),("ABC","0","")],tags=["strings"],editorial="Scan."),
 q(M,"Count Digits in String","EASY","Given a string, output the number of digit characters.","One line: the string.","A single integer.","1 <= len <= 100000",count_digits,
   ["a1b2c3","12345","abc","a1 2b3",],examples=[("a1b2c3","3",""),("abc","0","")],tags=["strings"],editorial="Scan digits."),
 q(M,"First Non-Repeating Character","MEDIUM","Given a string, output the first character that occurs exactly once, or -1 if none.","One line: the string.","A character or -1.","1 <= len <= 100000",first_non_repeating,
   ["leetcode","aabb","abcabc","zz","a",],examples=[("leetcode","l",""),("aabb","-1","")],tags=["strings","hashing"],editorial="Frequency then first scan."),
 q(M,"Most Frequent Character","MEDIUM","Given a string, output the character occurring most often; break ties by smallest character.","One line: the string.","A character.","1 <= len <= 100000",most_frequent_char,
   ["aabbbc","hello","abcabc","zz",],examples=[("aabbbc","b",""),("abcabc","a","tie -> smallest")],tags=["strings","hashing"],editorial="Counter."),
 q(M,"Count Words in Sentence","EASY","Given a sentence, output the number of whitespace-separated words.","One line: the sentence.","A single integer.","1 <= len <= 100000",count_words,
   ["hello world","  hello   world  ","one","a b c d e",],examples=[("hello world","2",""),("a b c","3","")],tags=["strings"],editorial="Split."),
 q(M,"Reverse Word Order","MEDIUM","Given a sentence, output the words in reverse order, single-space separated.","One line: the sentence.","Words reversed.","1 <= len <= 100000",reverse_words,
   ["the quick brown fox","hello world","a","x y z",],examples=[("the quick brown fox","fox brown quick the","")],tags=["strings"],editorial="Split + reverse."),
 q(M,"Reverse Each Word","MEDIUM","Given a sentence, reverse the characters of each word but keep word order.","One line: the sentence.","Transformed sentence.","1 <= len <= 100000",reverse_each_word,
   ["abc def","hello world","a b c",],examples=[("abc def","cba fed","")],tags=["strings"],editorial="Per-word reverse."),
 q(M,"Remove Duplicate Characters","MEDIUM","Given a string, output it with duplicate characters removed, keeping first occurrences.","One line: the string.","Filtered string.","1 <= len <= 100000",remove_duplicate_chars,
   ["aabbcc","hello","abcabc","aaa","a1a1",],examples=[("aabbcc","abc",""),("hello","helo","")],tags=["strings"],editorial="Seen set."),
 q(M,"Count Substring Occurrences","MEDIUM","Given a haystack line and a needle line, output how many (possibly overlapping) times needle occurs in haystack.","Line1: haystack. Line2: needle.","A single integer.","1 <= len <= 100000",count_substring,
   ["aaaa\naa","abcabc\nabc","hello\nl","abc\nz","banana\nana",],examples=[("aaaa\naa","3","overlapping"),("abcabc\nabc","2","")],tags=["strings"],editorial="Sliding find."),
 q(M,"Toggle Case","EASY","Given a string, swap case of every letter.","One line: the string.","Case-swapped string.","1 <= len <= 100000",toggle_case,
   ["aBc","HELLO","hello world","AbC123",],examples=[("aBc","AbC",""),("HELLO","hello","")],tags=["strings"],editorial="Swap."),
 q(M,"Longest Word in Sentence","EASY","Given a sentence, output the longest word; ties -> first.","One line: the sentence.","A word.","1 <= len <= 100000",longest_word,
   ["the quick brown fox","a bb ccc","hello world",],examples=[("the quick brown fox","quick","4 letters")],tags=["strings"],editorial="Track max length."),
 q(M,"Check Anagram Strings","MEDIUM","Given two strings (case-insensitive), output YES if they are anagrams.","Line1: string A. Line2: string B.","YES or NO.","1 <= len <= 100000",is_anagram,
   ["listen\nsilent","hello\nworld","aabb\nbbaa","abc\nab",],examples=[("listen\nsilent","YES",""),("hello\nworld","NO","")],tags=["strings","hashing"],editorial="Sorted equality."),
 q(M,"Check String Prefix","EASY","Given a string and a prefix, output YES if the string starts with the prefix.","Line1: string. Line2: prefix.","YES or NO.","1 <= len <= 100000",has_prefix,
   ["hello\nhe","hello\nlo","abc\n","abc\nabcd",],examples=[("hello\nhe","YES",""),("hello\nlo","NO","")],tags=["strings"],editorial="startsWith."),
 q(M,"Check String Suffix","EASY","Given a string and a suffix, output YES if the string ends with the suffix.","Line1: string. Line2: suffix.","YES or NO.","1 <= len <= 100000",has_suffix,
   ["hello\nlo","hello\nhe","abc\n","abc\nzabc",],examples=[("hello\nlo","YES",""),("hello\nhe","NO","")],tags=["strings"],editorial="endsWith."),
 q(M,"Count Palindrome Words","MEDIUM","Given a sentence, output how many words are palindromes (case-insensitive).","One line: the sentence.","A single integer.","1 <= len <= 100000",count_palindrome_words,
   ["madam hello radar","no palindromes here","level a b level","racecar car",],examples=[("madam hello radar","2","")],tags=["strings"],editorial="Per-word check."),
]


