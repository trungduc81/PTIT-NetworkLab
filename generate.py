"""Regenerate fixed local fixtures. Python 3.10+."""

import base64
import json
import math
import random
import re
import statistics
from collections import Counter
from functools import cmp_to_key
from pathlib import Path
from urllib.parse import quote

import bank

records = {}
rng = random.Random(2208)
index = []


def save(code, protocol, title, examples, solve, **meta):
    assert code not in records, code
    tests = [dict(input=value, expected=solve(value)) for value in examples]
    assert len(tests) >= 10 and len(set(str(t["input"]) for t in tests)) == len(
        tests
    ), code
    record = dict(code=code, protocol=protocol, task=title, tests=tests)
    if meta:
        record["meta"] = meta
    records[code] = record
    Path(f"cases/{code}.json").write_text(
        json.dumps(record, indent=2, ensure_ascii=False), encoding="utf8"
    )
    description = bank.markdown(title)
    index.append(
        f"| [{code}](cases/{code}.json) | {protocol} | {len(tests)} | {description} |"
    )


def csv(values):
    return ",".join(map(str, values))


def integers(s):
    return list(map(int, s.split(",")))


def nearest(s):
    a = sorted(integers(s))
    x, y = min(zip(a, a[1:]), key=lambda pair: (pair[1] - pair[0], -pair[1]))
    return csv([y - x, x, y])


def second(s):
    a = integers(s)
    value = sorted(set(a))[-2]
    return csv([value, a.index(value)])


def longest_unique(text):
    last_seen = {}
    start = 0
    best = ""
    for end, char in enumerate(text):
        start = max(start, last_seen.get(char, -1) + 1)
        last_seen[char] = end
        if end - start + 1 > len(best):
            best = text[start : end + 1]
    return f"{best};{len(best)}"


def collatz(text):
    n = int(text)
    sequence = [n]
    while n != 1:
        n = n // 2 if n % 2 == 0 else 3 * n + 1
        sequence.append(n)
    return f"{' '.join(map(str, sequence))}; {len(sequence)}"


def parity_groups(text):
    values = sorted(integers(text))
    even = [n for n in values if n % 2 == 0]
    odd = [n for n in values if n % 2 != 0]
    return f"{even};{odd}"


def longest_increasing_run(text):
    values = integers(text)
    best = length = 1
    for left, right in zip(values, values[1:]):
        length = length + 1 if left < right else 1
        best = max(best, length)
    return str(best)


# The first twelve inputs keep their original DB-Lab case numbers.
nums = ["1,3,9,19,33,20", "1,2", "8,6,4", "-5,-3,-9", "1,8,5,6,2"] + [
    csv(rng.sample(range(100), n)) for n in range(4, 11)
]
save(
    "MzVo8JlW",
    "TCP2206",
    "Dãy CSV. Trả số lớn thứ hai phân biệt và vị trí đầu tiên từ 0, dạng số,vị trí.",
    nums
    + [
        "100,99",
        "-1,0,-3,-2",
        "12,4,19,12,5",
        "7,7,4,3",
        "9,2,8,8,9",
        "2147483647,0,-2147483648",
        "-100,-200,-10,-20",
        csv(range(40)),
    ],
    second,
)
save(
    "C64967DD",
    "TCP806",
    "Cộng các số nguyên ngăn cách bằng dấu |. Gửi tổng ở dạng thập phân.",
    [
        "2|5|9|11",
        "0",
        "42",
        "-17",
        "1|2",
        "4|4|4|4",
        "0|0|0",
        "1|-1",
        "-5|-7|-9",
        "-30|2|0|50",
        "99|100|1000",
        "12|34|-56|78|-90",
        "1000000|-999999",
        "2147483646|1",
        "-2147483647|-1",
        "100|0|-100|0",
        "6|28|496|8128",
        "8|16|32|64|128|256",
        "|".join(map(str, range(1, 51))),
        "|".join(map(str, range(-25, 26))),
    ],
    lambda text: str(sum(int(value) for value in text.split("|"))),
)
save(
    "10048F28",
    "TCP806",
    "Chuỗi con liên tiếp dài nhất không lặp ký tự, phân biệt hoa thường. Chọn đoạn đầu tiên nếu hòa. Gửi chuỗi;độ dài.",
    [
        "abcabcbb",
        "a",
        "zzzzzz",
        "abcdef",
        "abba",
        "pwwkew",
        "dvdf",
        "tmmzuxt",
        "aAabB",
        "12345123456",
        "abccdefg",
        "abcdeaa",
        "a b a",
        "foo!bar?",
        "a0A0b1B",
        "xyzzxy",
        "abacadaeaf",
        "anviaj",
        "abcdefghijklmnopqrstuvwxyz",
        "a" * 80 + "bcdefghij",
    ],
    longest_unique,
)
save(
    "2B3A6510",
    "TCP806",
    "Dãy Collatz, 1 ≤ n < 400. Chẵn chia 2, lẻ nhân 3 cộng 1, dừng ở 1. Gửi các số cách nhau một khoảng trắng rồi dấu chấm phẩy, một khoảng trắng và số phần tử kể cả n và 1.",
    [
        str(n)
        for n in (
            7,
            1,
            2,
            3,
            4,
            5,
            6,
            8,
            9,
            16,
            19,
            27,
            31,
            64,
            97,
            128,
            256,
            327,
            398,
            399,
        )
    ],
    collatz,
)
save(
    "wGOKKH43",
    "TCP2206",
    "Dãy CSV. Trả khoảng cách nhỏ nhất và cặp tăng dần lớn nhất đạt nó, dạng d,x,y. Hai phần tử trùng nhau có khoảng cách 0.",
    nums
    + [
        "99,3",
        "4,4",
        "9,3,9,3,7",
        "-12,-3,-8,-7,-4",
        "0,-1,1",
        "7,1000,2,999,3",
        "-1000000,1000000",
        csv(range(100, 0, -5)),
    ],
    nearest,
)
save(
    "A63D9404",
    "TCP806",
    "Dãy CSV. Tách chẵn và lẻ, sắp tăng từng nhóm, giữ phần tử trùng. Gửi dạng [2, 4];[1, 3], nhóm rỗng là [].",
    [
        "2,15,4,3,6,8,10,7,1",
        "0",
        "1",
        "2",
        "8,4,6,2",
        "7,5,3,1",
        "1,2",
        "3,3,4,4,1,0",
        "0,0,0",
        "-5,-2,3,0,6,-1",
        "-11,-3,-8,-4",
        "-7,-7,-2,-2",
        "12,3,100,21,2,15",
        "1,2,3,4,5,6",
        "6,5,4,3,2,1",
        "2147483647,-2147483648,0",
        "20,10,5,11,15,22",
        "99,1,87,44,39,4,25",
        csv(range(-10, 11)),
        csv(range(50, 0, -1)),
    ],
    parity_groups,
)
save(
    "76B68B3B",
    "TCP806",
    "Dãy CSV. Gửi số phần tử của đoạn liên tiếp tăng nghiêm ngặt dài nhất.",
    [
        "5,10,20,25,4,3,2,1",
        "7",
        "1,2",
        "9,1",
        "2,2,2,2",
        "1,2,3,4,5",
        "5,4,3,2,1",
        "8,7,1,2,3,4",
        "9,1,2,3,0",
        "-8,-6,-3,-1",
        "5,6,1,2",
        "1,1,2,3,3",
        "4,5,4,5,4,5",
        "2,3,4,-2,-1,0,1",
        "0,1,2,2,1,0",
        "7,-3,-2,-1,0,1,-4",
        "-5,-4,-9,-7,-6",
        "2147483647,-2147483648,0,1",
        csv(range(50)),
        csv(range(50, 0, -1)),
    ],
    longest_increasing_run,
)
save(
    "0raOHJkT",
    "TCP2207",
    "Nhận hai int a,b. Gửi hai int tổng rồi tích.",
    [
        [1, 2],
        [0, 0],
        [-1, 1],
        [0, 8],
        [12, -3],
        [-5, -2],
        [46340, 46340],
        [1, 0],
        [7, 7],
        [1024, 4],
    ],
    lambda a: [sum(a), math.prod(a)],
)
texts = [
    "HelloWorld",
    "dbca1",
    "dgUOo ch2k22ldsOo",
    "123",
    "Z",
    "aAaA",
    "Ab Zz",
    "abcabc",
    "a1! a1!",
    "xyzXYZ",
    "0 0",
    "98765",
]


def caesar(pair):
    text, k = pair

    def shift(c):
        if not c.isalpha():
            return c
        start = 65 if c.isupper() else 97
        return chr(start + (ord(c) - start - k) % 26)

    return "".join(map(shift, text))


save(
    "zAMyZRi3",
    "TCP2207",
    "Nhận UTF rồi int s. Giải Caesar lùi s trên A-Z và a-z, giữ ký tự khác. Gửi UTF.",
    [[s, i + 1] for i, s in enumerate(texts)],
    caesar,
)
domains = [
    "abc.net, school.edu, lab.edu",
    "test.edu",
    "a.edu.vn, b.io",
    "X.edu, x.edu",
    "u.net, v.edu",
    "a.edu, b.vn",
    "a.edu, a.edu",
    "abc.edu.io, edu.edu",
    "z.edu, k.edu, w.edu",
    "me.com, new.edu, e.io",
]
save(
    "2Erk4uHa",
    "TCP2208",
    "Lọc đúng đuôi .edu, giữ thứ tự và trùng lặp, nối bằng dấu phẩy và một khoảng trắng. Gửi dòng rỗng nếu thiếu.",
    domains,
    lambda s: ", ".join(x for x in s.split(", ") if x.endswith(".edu")),
)
save(
    "4UMIQ5Ig",
    "TCP2208",
    "Liệt kê chữ và số lặp theo lần đầu, phân biệt hoa thường, dạng d:2,O:2, kể cả dấu phẩy cuối.",
    texts,
    lambda s: "".join(
        f"{c}:{n}," for c, n in Counter(s).items() if c.isalnum() and n > 1
    ),
)
names = [
    "nguyen van hai duong",
    "le an",
    "nguyen van tuan nam",
    "TRan tHi MAi",
    "do anh",
    "le thi my linh",
    "pham van an",
    "ngo tu",
    "tran anh dung",
    "vu minh",
]


def customer(x):
    words = x["name"].lower().split()
    m, d, y = x["dayOfBirth"].split("-")
    return dict(
        x,
        name=words[-1].upper() + ", " + " ".join(words[:-1]).title(),
        userName="".join(w[0] for w in words[:-1]) + words[-1],
        dayOfBirth=f"{d}/{m}/{y}",
    )


for code, proto in [("P7XKUXuh", "TCP"), ("pIcOvU0k", "UDP")]:
    people = [
        dict(
            id=i if proto == "TCP" else str(i),
            code=f"C{i}",
            name=name,
            dayOfBirth=f"{i:02}-{i + 1:02}-2000",
        )
        for i, name in enumerate(names, 1)
    ]
    save(
        code,
        proto + "2209",
        "Customer. Đổi tên sang TEN, Ho Dem, ngày mm-dd-yyyy sang dd/mm/yyyy và userName dạng nvhduong.",
        people,
        customer,
    )
save(
    "cMK9oPqs",
    "UDP2209",
    "Student. Viết hoa đầu mỗi từ, còn lại thường. Email dạng namnvt@ptit.edu.vn với nguyen van tuan nam.",
    [dict(id=str(i), name=n) for i, n in enumerate(names)],
    lambda x: dict(
        x,
        name=x["name"].title(),
        email=x["name"].split()[-1].lower()
        + "".join(w[0].lower() for w in x["name"].split()[:-1])
        + "@ptit.edu.vn",
    ),
)


def laptop(x):
    words = x["name"].split()
    words[0], words[-1] = words[-1], words[0]
    return dict(x, name=" ".join(words), quantity=int(str(x["quantity"])[::-1]))


save(
    "tvOzGEql",
    "TCP2209",
    "Laptop. Hoán đổi từ đầu và cuối của name, đảo chữ số quantity.",
    [
        dict(id=i, code=f"L{i}", name=f"T{i} thinkpad lenovo", quantity=q)
        for i, q in enumerate([1899, 1, 101, 45, 32, 501, 7, 98, 111, 1234])
    ],
    laptop,
)
save(
    "1rsBqGCK",
    "TCP2210",
    "Đảo chuỗi, gửi chuỗi đảo rồi dấu gạch đứng rồi Base64 UTF-8 của chuỗi đảo.",
    texts + ["Hà Nội"],
    lambda s: s[::-1] + "|" + base64.b64encode(s[::-1].encode()).decode(),
)
save(
    "wv0PF3ge",
    "TCP2210",
    "Sắp ký tự tăng dần ASCII.",
    texts,
    lambda s: "".join(sorted(s)),
)


def http_answer(s):
    method, path, _ = s.split("\r\n")[0].split()
    return ";".join([method, path, s.split("Host: ")[1].split("\r")[0]])


save(
    "oyXg5cVh",
    "TCP2211",
    "Ghép 3 frame HTTP. Gửi METHOD;PATH;HOST, giữ query.",
    [
        f"{method} /item?q={i}&k=1 HTTP/1.1\r\nHost: lab{i}.example\r\n\r\n"
        for i, method in enumerate(["GET", "POST", "PUT"] * 4)
    ],
    http_answer,
)


def event_answer(s):
    data = json.loads(s)
    return "event={event};user={user};ok=".format(**data) + str(int(data["ok"]))


save(
    "SvjNDZXg",
    "TCP2211",
    "Ghép 2 frame JSON. Trả event=...;user=...;ok=1 hoặc 0.",
    [
        json.dumps(
            dict(user=f"U{i}", ok=bool(i % 2), event="join" if i % 3 else "leave")
        )
        for i in range(10)
    ],
    event_answer,
)


def missing(s):
    n, a = s.split(";")
    return csv(sorted(set(range(1, int(n) + 1)) - set(integers(a))))


save(
    "ORjmmeJj",
    "UDP2207",
    "Nhận n;CSV, gửi CSV các số thiếu trong 1..n tăng dần.",
    ["10;2,3,5,6,5"]
    + [f"{i};" + csv(rng.choices(range(1, i + 1), k=i - 1)) for i in range(2, 12)],
    missing,
)
save(
    "oiQighQU",
    "UDP2207",
    "Nhận 50 số CSV, trả max,min.",
    [csv(rng.choices(range(1000), k=50)) for i in range(10)],
    lambda s: csv([max(integers(s)), min(integers(s))]),
)


def most(s):
    c = Counter(s).most_common(1)[0][0]
    return c + ":" + "".join(f"{i}," for i, x in enumerate(s) if x == c)


save(
    "3HfA1xgS",
    "UDP2208",
    "Ký tự nhiều nhất và vị trí từ 0, dạng a:0,2, có dấu phẩy cuối.",
    [f"a{i}zaa{i}" for i in range(10)],
    most,
)
save(
    "tVeC6asf",
    "UDP2208",
    "Viết hoa ký tự đầu từng từ, còn lại viết thường.",
    names,
    str.title,
)
arrays = [
    [11, 12, 13, 20],
    [1],
    [2, 2],
    [3, 30, 34, 5, 9],
    [3, 8, 5, 10, 7],
    [1, 2, 3, 4, 5],
    [652, 139, 822, 95, 755, 70, 809, 165, 580, 514, 921, 995, 97, 988, 666, 654],
] + [rng.sample(range(1, 9999), i) for i in range(7, 13)]


def largest(a):
    def compare(x, y):
        return int(y + x) - int(x + y)

    return "".join(sorted(map(str, a), key=cmp_to_key(compare)))


def checksum(a):
    primes = sum(x >= 2 and all(x % k for k in range(2, math.isqrt(x) + 1)) for x in a)
    total = sum(i * x for i, x in enumerate(a, 1)) % 100000
    return f"primeCount={primes};checksum={total}"


save(
    "Lbt3ekHk",
    "DataService",
    "getData → submitDataString. Ghép thành số lớn nhất.",
    arrays,
    largest,
)
save("WM2niYqj", "DataService", "getData → submitDataInt. Tổng các số.", arrays, sum)
save(
    "Fmv2hEo0",
    "DataService",
    "getData → submitDataStringArray. Trả hai chuỗi EVEN=n và ODD=m.",
    arrays,
    lambda a: [f"EVEN={sum(x % 2 == 0 for x in a)}", f"ODD={sum(x % 2 for x in a)}"],
)
save(
    "ZKqdotNU",
    "DataService",
    "getData → submitDataString. primeCount=n;checksum=m với m là tổng tích số và vị trí từ 1 modulo 100000.",
    arrays,
    checksum,
)


def rotate(a):
    k = a[0] % len(a)
    return a[-k:] + a[:-k]


save(
    "Pv5AaqHk",
    "CharacterService",
    "requestCharacter → submitCharacterCharArray. Xoay phải theo mã ASCII đầu tiên.",
    [list(map(ord, s)) for s in texts + ["abcd"]],
    rotate,
)
save(
    "dUNoDXVM",
    "CharacterService",
    "requestString → submitString. Đảo chuỗi.",
    texts,
    lambda s: s[::-1],
)


def group(words):
    groups = {}
    for word in sorted(words):
        groups.setdefault(sum(c in "aeiou" for c in word), []).append(word)
    return [", ".join(groups[k]) for k in sorted(groups)]


save(
    "qhw0yEFk",
    "CharacterService",
    "requestStringArray → submitCharacterStringArray. Bản luyện nhóm theo số nguyên âm aeiou tăng dần, từ trong nhóm tăng dần, nối bằng phẩy và khoảng trắng. Ví dụ gốc chưa nhất quán.",
    [
        rng.sample(
            "apple banana pear grape kiwi sky lab free rain java piano".split(), 5
        )
        for _ in range(10)
    ],
    group,
)


def mask(lines):
    return sorted(
        [
            re.sub(
                r"(email|phone|token)=\S+",
                lambda m: m[1] + "=[" + m[1].upper() + "]",
                line,
            )
            for line in lines
        ],
        key=lambda s: ["ERROR", "WARN", "INFO"].index(s.split()[0]),
    )


save(
    "wPKHTi1z",
    "CharacterService",
    "requestStringArray → submitStringArray. Thay giá trị email, phone, token bằng [EMAIL], [PHONE], [TOKEN]. Sắp ổn định ERROR, WARN, INFO.",
    [
        [
            f"{level} user=u{i} email=a@example.org phone=0123456789 token=abc"
            for level in rng.sample(["INFO", "ERROR", "WARN"], 3)
        ]
        for i in range(10)
    ],
    mask,
)
clients = [
    [
        dict(customerId=f"C{j}", location="HN", purchaseCount=n, totalSpent=value)
        for j, (n, value) in enumerate(
            [(6, 4000), (5, 5000), (4, 6000), (8, 4000), (7, 5001 + i), (5, 7000)]
        )
    ]
    for i in range(10)
]
save(
    "ocRCT9gm",
    "ObjectService",
    "requestListCustomer → submitListCustomer. Giữ nguyên thứ tự, totalSpent > 5000, purchaseCount >= 5.",
    clients,
    lambda a: [x for x in a if x["totalSpent"] > 5000 and x["purchaseCount"] >= 5],
)
save(
    "Gl4xX1Ng",
    "ObjectService",
    "requestListCustomer → submitListCustomer. totalSpent >= 4000, purchaseCount >= 6. Tổng chi giảm rồi mã tăng.",
    clients,
    lambda a: sorted(
        [x for x in a if x["totalSpent"] >= 4000 and x["purchaseCount"] >= 6],
        key=lambda x: (-x["totalSpent"], x["customerId"]),
    ),
)
save(
    "kKFbOkcs",
    "ObjectService",
    "requestListEmployeeY → submitListEmployeeY. Sắp ổn định theo startDate tăng dần (UTC).",
    [
        [
            dict(name=f"An{i}{j}", startDate=f"{year}-01-01T00:00:00Z")
            for j, year in enumerate([2022, 2010 + i, 2022, 2009])
        ]
        for i in range(10)
    ],
    lambda a: sorted(a, key=lambda x: x["startDate"]),
)
save(
    "dFxfPTjT",
    "ObjectService",
    "requestProductY → submitProductY. finalPrice = price × (1+taxRate/100) × (1-discount/100).",
    [
        dict(name="PC", price=p, taxRate=t, discount=d, finalPrice=0)
        for p, t, d in [
            (1000, 10, 5),
            (770, 16, 11),
            (10, 0, 0),
            (55, 0, 100),
            (80, 10, 0),
            (100, 0, 20),
            (99, 8, 12),
            (25, 7, 8),
            (500, 4, 5),
            (12, 3, 2),
        ]
    ],
    lambda x: dict(
        x, finalPrice=x["price"] * (1 + x["taxRate"] / 100) * (1 - x["discount"] / 100)
    ),
)
byte_inputs = [rng.sample([i, i, i, i + 1, i + 1, i + 2], 6) for i in range(10)]
for code, choose, title in [("37polvxC", min, "ít"), ("igPsveGX", max, "nhiều")]:

    def frequency(a, choose=choose):
        counts = Counter(a)
        value = choose(counts, key=counts.get)
        return [value, counts[value]]

    save(
        code,
        "RMIByteService",
        f"Trả byte[] gồm giá trị xuất hiện {title} nhất rồi tần suất.",
        byte_inputs,
        frequency,
    )
save(
    "JFr02H6P",
    "RMICharacterService",
    "Mã hóa đường dẫn URI UTF-8.",
    texts + ["Hello World!", "Hà Nội?x#[]%/a+b"],
    lambda s: quote(s, safe="/-_.~!*'();:@&=+$,"),
)
save(
    "eNc1hymT",
    "RMICharacterService",
    "Đổi số hệ 10 dạng String sang La Mã.",
    list(map(str, [1, 4, 9, 40, 58, 90, 400, 900, 1994, 3999])),
    dict(
        zip(
            map(str, [1, 4, 9, 40, 58, 90, 400, 900, 1994, 3999]),
            "I IV IX XL LVIII XC CD CM MCMXCIV MMMCMXCIX".split(),
        )
    ).__getitem__,
)


def peaks(a):
    return [
        i + 1
        for i, x in enumerate(a)
        if (i == 0 or x > a[i - 1]) and (i == len(a) - 1 or x > a[i + 1])
    ]


save(
    "IfI5AxFX",
    "RMIDataService",
    "Nhận int[], trả List<Integer> vị trí từ 1 lớn hơn tất cả hàng xóm.",
    [a for a in arrays if len(a) > 1],
    peaks,
)


def stats(s):
    a = sorted(map(float, s.split(",")))
    return f"average={statistics.mean(a):.2f};stddev={statistics.pstdev(a):.2f};p95={a[math.ceil(0.95 * len(a)) - 1]:.2f}"


save(
    "xzeLQiKU",
    "RMIDataService",
    "CSV số thực. Trả average=25.00;stddev=11.18;p95=40.00 với độ lệch chuẩn tổng thể, p95 thứ ceil(0.95n) từ 1.",
    ["10.00,20.00,30.00,40.00"]
    + [csv([x / 4 for x in a]) for a in arrays]
    + [csv(range(21))],
    stats,
)
limits = dict(LOW=72, MEDIUM=24, HIGH=8, CRITICAL=2)


def sla(x):
    late = x["openedHoursAgo"] > limits[x["priority"]]
    severe = x["priority"] == "CRITICAL" or x["openedHoursAgo"] > 96
    return dict(
        x,
        breached=late,
        action=("ESCALATE_L2" if severe else "ESCALATE_L1") if late else "MONITOR",
    )


save(
    "iyQ5qBGI",
    "RMIObjectService",
    "TicketSla. Ngưỡng LOW 72, MEDIUM 24, HIGH 8, CRITICAL 2. Khi vượt gán breached, ESCALATE_L2 nếu CRITICAL hoặc trên 96h, còn lại ESCALATE_L1. Đúng hạn MONITOR.",
    [
        dict(ticketId=f"{p}{h}", priority=p, openedHoursAgo=h, breached=False)
        for p, k in limits.items()
        for h in (k, k + 1, 97)
    ],
    sla,
)
bank.generate(save, records)
Path("BAI-TAP.md").write_text(
    "# Danh mục bài luyện\n\n[Tra theo trang và số câu](NGAN-HANG.md) · [Cách chạy server](README.md)\n\n| Mã | Giao tiếp | Số ca | Yêu cầu |\n|---|---|---|---|\n"
    + "\n".join(sorted(index)),
    encoding="utf8",
)
print(len(index), "bài,", sum(len(r["tests"]) for r in records.values()), "testcase")
