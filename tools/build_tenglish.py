"""Build main_te_zz.combined (Telugu written in English letters) from:
 - Dakshina dataset (Google, CC BY-SA 4.0): romanized sentences + native/roman lexicon
 - a hand-written list of everyday chat phrases (SEED)
Unigrams get f in 20..254 (log scale of count); bigrams get f 100..255 (log scale per previous word; the dictionary uses the 0..255 scale for bigrams too).
Usage: put the Dakshina te files (dk_te.*.tsv) next to this script, then
  python build_tenglish.py && java -jar dicttool_aosp.jar makedict -s main_te_zz.combined -d main_te_zz.dict
and copy main_te_zz.dict to app/src/main/assets/dicts/."""
import re, math, time, collections

W_SENT, W_LEX, W_SEED = 3, 1, 30
import os
BIG_LO, BIG_HI = int(os.environ.get("BIG_LO", 100)), int(os.environ.get("BIG_HI", 255))
tok = re.compile(r"[a-z]+")
uni = collections.Counter()
big = collections.defaultdict(collections.Counter)

def ok(w):
    return 2 <= len(w) <= 30 or w in ("a", "e", "i", "o", "u")

def feed(text, weight):
    # bigrams never cross punctuation
    for seg in re.split(r"[.,!?;:()\"\u2026\n]+", text):
        # "AnanthaKrishnasharmatho" -> "Anantha Krishnasharmatho"; then lowercase
        seg = re.sub(r"(?<=[a-z])(?=[A-Z])", " ", seg).lower()
        words = [w for w in tok.findall(seg)]
        prev = None
        for w in words:
            if not ok(w):
                prev = None
                continue
            uni[w] += weight
            if prev: big[prev][w] += weight
            prev = w

# 1) romanized sentences (column 2 of the rejoined file)
for line in open("dk_te.romanized.rejoined.tsv", encoding="utf8"):
    p = line.rstrip("\n").split("\t")
    if len(p) >= 2: feed(p[1], W_SENT)

# 2) lexicon: native \t roman \t number of annotators who wrote it
for f in ("train", "dev", "test"):
    for line in open(f"dk_te.translit.sampled.{f}.tsv", encoding="utf8"):
        p = line.rstrip("\n").split("\t")
        if len(p) >= 3 and p[1].isascii():
            w = p[1].lower()
            if tok.fullmatch(w) and ok(w):
                uni[w] += W_LEX * int(p[2])

# 3) everyday chat phrases
SEED = open("seed_tenglish.txt", encoding="utf8").read().splitlines()
for line in SEED:
    line = line.strip()
    if line and not line.startswith("#") and len(line.split()) <= 4:
        feed(line, W_SEED)

top = max(uni.values())
def f_uni(c): return 20 + round(234 * math.log(1 + c) / math.log(1 + top))

out = [f"dictionary=main:te_zz,locale=te_ZZ,description=Telugu in English letters (data: Dakshina dataset CC BY-SA 4.0 + CtrlKee phrases),date={int(time.time())},version=1"]
for w, c in uni.most_common():
    out.append(f" word={w},f={f_uni(c)},flags=,originalFreq={f_uni(c)}")
    nxt = [(n, k) for n, k in big.get(w, collections.Counter()).most_common(8) if k >= 2 * W_SENT]  # seen at least twice
    if nxt:
        m = nxt[0][1]
        for n, k in nxt:
            out.append(f"  bigram={n},f={BIG_LO + round((BIG_HI - BIG_LO) * math.log(1 + k) / math.log(1 + m))}")
open("main_te_zz.combined", "w", encoding="utf8", newline="\n").write("\n".join(out) + "\n")
print(len(uni), "words;", sum(len(v) for v in big.values()), "bigram pairs before pruning; top:", uni.most_common(8))
