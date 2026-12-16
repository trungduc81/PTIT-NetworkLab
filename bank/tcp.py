"""TCP Data Stream (1.2) and TCP Character Stream (1.3)."""

import math
import random
import re
import statistics
import string
from collections import Counter


def caesar(pair):
    text, offset = pair
    # The example for this version explicitly maps A to D for s = 3.
    replacements = {}
    for alphabet in (string.ascii_lowercase, string.ascii_uppercase):
        k = offset % 26
        replacements.update(zip(alphabet, alphabet[k:] + alphabet[:k]))
    return text.translate(str.maketrans(replacements))


def lis(csv):
    values = list(map(int, csv.split(",")))
    paths = []
    for current in values:
        candidates = (path for path in paths if path[-1] < current)
        # max keeps the first path when lengths tie, also for the final element.
        paths.append(max(candidates, key=len, default=[]) + [current])
    best = max(paths, key=len)
    return [",".join(map(str, best)), len(best)]


def rotate(pair):
    k, csv = pair
    items = csv.split(",")
    k %= len(items)
    return ",".join(items[-k:] + items[:-k])


def data_stream(add, rng):
    def data(q, incoming, outgoing, title, examples, solve, **kwargs):
        add(
            "1.2",
            q,
            title,
            examples,
            solve,
            dataIn=incoming,
            dataOut=outgoing,
            **kwargs,
        )

    pairs = [
        [13, 7],
        [0, 0],
        [0, -5],
        [7, 0],
        [1, -1],
        [-3, -4],
        [7, 7],
        [46340, 46340],
        [-32768, 65535],
        [2147483647, 0],
        [-2147483648, 1],
    ]
    pairs += [[rng.randint(-1000, 1000), rng.randint(-1000, 1000)] for _ in range(9)]
    data(
        1,
        "int int",
        "int int",
        "Nhận hai int. Gửi hai int theo thứ tự tổng rồi tích.",
        pairs,
        lambda ab: [sum(ab), math.prod(ab)],
    )

    positives = [
        [12, 18],
        [1, 1],
        [17, 17],
        [1, 99],
        [99, 1],
        [2, 64],
        [108, 27],
        [121, 77],
        [221, 323],
        [48, 180],
        [13, 31],
        [2048, 512],
        [999, 1000],
        [12345, 54321],
        [46340, 46340],
        [32768, 65535],
        [987, 610],
        [45, 105],
        [100000, 10000],
        [40, 60],
    ]
    data(
        2,
        "int int",
        "int int int int",
        "Nhận hai int dương. Gửi bốn int lần lượt là ƯCLN, BCNN, tổng, tích.",
        positives,
        lambda ab: [math.gcd(*ab), math.lcm(*ab), sum(ab), math.prod(ab)],
    )

    bases = [
        0,
        1,
        2,
        7,
        8,
        10,
        15,
        16,
        31,
        64,
        127,
        128,
        256,
        1023,
        4095,
        65535,
        65536,
        0xABCDEF,
        2147483647,
    ]
    data(
        3,
        "int",
        "UTF",
        "Nhận int không âm. Gửi một UTF dạng nhị phân;thập lục phân, dùng A–F in hoa.",
        [15226] + bases,
        lambda n: f"{n:b};{n:X}",
    )

    shifts = [
        ["A", 3],
        ["XyZ", 3],
        ["Hello, World!", 13],
        ["aBcD", 0],
        ["XyZa", 26],
        ["A-Z a-z", 27],
        ["zZyY", 53],
        ["42?", 15],
        ["Ptit 2024", 25],
        ["Caesar Cipher", 5],
        ["AbC 123 xYz", 52],
        ["mnoPQR", 1],
        ["RMI.TCP", 11],
        ["Testing: Aaa!", 12],
        ["x", 4],
        ["Qq", 19],
        ["bAcK", 24],
        ["Az By Cx", 2],
        ["abcdefghijklmnopqrstuvwxyz", 17],
        ["ABCDEFGHIJKLMNOPQRSTUVWXYZ", 20],
    ]
    data(
        4,
        "UTF int",
        "UTF",
        "Nhận UTF rồi int s. Theo ví dụ A → D khi s = 3, dịch vòng tiến s trên A–Z và a–z, giữ ký tự khác. Gửi UTF.",
        shifts,
        caesar,
    )

    numbers = [
        [2, 9, 3, 6, 8],
        [42],
        [0],
        [0, 0, 0],
        [7, 7, 7, 7],
        [-1, 1],
        [0, 1],
        [-10, 0, 10],
        [-6, -5, -4],
        [1, 1, 2],
        [3, 4, 9, 11],
        list(range(15)),
    ]
    numbers += [[rng.randint(-6, 6) for _ in range(n)] for n in range(4, 20, 2)]
    data(
        5,
        "ints",
        "int float float",
        "Nhận int n rồi n int. Gửi tổng (int), trung bình và phương sai tổng thể chia n (hai float).",
        numbers,
        lambda xs: [sum(xs), statistics.mean(xs), statistics.pvariance(xs)],
        epsilon=1e-5,
    )

    rolls = [
        [1, 6, 2, 2, 4, 3, 5, 4],
        [1],
        [6],
        [3] * 7,
        [1, 2, 3, 4, 5, 6],
        [1, 6] * 4,
        [2, 3, 4],
        [6, 6, 5, 4, 5, 6, 5],
    ]
    rolls += [[rng.randint(1, 6) for _ in range(n)] for n in range(7, 43, 3)]
    data(
        6,
        "ints",
        "float float float float float float",
        "Nhận int n rồi n int là các mặt xúc xắc. Gửi sáu float bằng tần suất tương đối lần lượt của mặt 1 đến 6.",
        rolls,
        lambda xs: [xs.count(face) / len(xs) for face in range(1, 7)],
        epsilon=1e-5,
    )

    data(
        7,
        "int",
        "UTF",
        "Nhận int không âm. Gửi UTF biểu diễn nhị phân.",
        [45] + bases,
        lambda n: f"{n:b}",
    )
    data(
        8,
        "int",
        "UTF UTF",
        "Nhận int không âm. Gửi hai UTF lần lượt là bát phân và thập lục phân, dùng A–F in hoa.",
        [255] + bases,
        lambda n: [f"{n:o}", f"{n:X}"],
    )

    sequences = [
        "1,3,2,5,4,7,6",
        "7",
        "5,5,5",
        "5,4,3,2,1",
        "1,2,3,4,5",
        "-4,-3,-2,-1,0",
        "1,1,2,2,3,3",
        "1,2,0,3,4",
        "3,4,-1,0,6,2,3",
        "10,9,2,5,3,7,101,18",
        "8,1,2,9,3,4",
        "-1,-4,0,3,-3,4",
        "2,3,1,2,3,4",
        "100,5,8,6,9,10",
        "10,20,3,40",
        "0,6,2,7,4,8,9",
        "2,1,0,8",
        "3,1,4,1,5,9,2,6,5,3,5",
        "5,6,7,0,1,2,3",
        "-100,1,0,3,6,100,4,7,9",
    ]
    data(
        9,
        "UTF",
        "UTF int",
        "Nhận UTF chứa CSV số nguyên. Gửi UTF dãy con tăng nghiêm ngặt dài nhất (có thể bỏ phần tử, CSV), rồi int độ dài. Hòa thì ưu tiên chỉ số nhỏ hơn từ cuối dãy về đầu.",
        sequences,
        lis,
    )

    rotations = [
        [3, "1,2,3,4,5"],
        [0, "-3,0,5"],
        [1, "42"],
        [5, "7,8,9,10,11"],
        [2, "4,4,5"],
        [11, "0,1,2"],
        [1000000, "5,6,7,8,9,10"],
        [1, "1,2"],
        [7, "2,2,2,2"],
        [4, "-100,0,-5,2,5,1"],
    ]
    rotations += [
        [k, ",".join(str(rng.randint(-20, 20)) for _ in range(k + 3))]
        for k in range(1, 11)
    ]
    data(
        10,
        "int UTF",
        "UTF",
        "Nhận int k rồi UTF chứa CSV số nguyên. Xoay phải k bước, gửi CSV bằng UTF.",
        rotations,
        rotate,
    )


def longest_word(text):
    match = max(re.finditer(r"\S+", text), key=lambda m: len(m[0]))
    return [match[0], str(match.start())]


def separate(text):
    return [
        "".join(c for c in text if c.isalnum()),
        "".join(c for c in text if not c.isalnum()),
    ]


def repeated(text):
    counts = Counter(c for c in text if c.isalnum())
    return "".join(f"{c}:{count}," for c, count in counts.items() if count > 1)


def lengths(text):
    groups = [[], [], []]
    for word in text.split():
        groups[0 if len(word) < 4 else 1 if len(word) <= 7 else 2].append(word)
    return ",".join("[" + ", ".join(group) + "]" for group in groups)


def vowels(text):
    return ", ".join(
        word for word in text.split() if sum(c in "aeiou" for c in word.lower()) >= 2
    )


def character_stream(add, rng):
    def words(*examples):
        vocab = [
            "go",
            "a",
            "by",
            "so",
            "is",
            "ACE",
            "Cat",
            "up",
            "Apple",
            "Bee",
            "XYZ",
            "NETWORK",
            "String",
            "Stream",
            "socket",
            "Java",
            "apple",
            "java",
            "banana",
            "programming",
            "lab",
            "server",
            "alpha",
            "TCP",
            "Queue",
            "Loop",
            "client",
            "packet",
            "connection",
            "output",
            "buffer",
            "PTIT",
            "matrix",
            "JavaScript",
        ]
        return list(examples) + [
            " ".join(rng.choices(vocab, k=n)) for n in range(3, 23 - len(examples))
        ]

    def mixed(*examples):
        alphabet = "ABCdefXxyz01379$.!~#-_%@+ "
        return list(examples) + [
            "".join(rng.choices(alphabet, k=n)) for n in range(10, 30 - len(examples))
        ]

    domains = [
        "lab.edu, dept.net, A123.edu",
        "school.edu",
        "vn.net",
        "a.edu.vn, b.edu, c.io",
        "i.edu, i.edu, i.edu",
        "net.edu.com, university.edu",
        "mail.school.edu, x.edu, test.edu.net",
        "education.net, x.com, ptit.vn",
        "abc.edu, xyz.edu, z.edu",
    ]
    for n in range(3, 14):
        domains.append(
            ", ".join(
                f"Host{n}x{i}." + rng.choice(["edu", "net", "io", "vn", "edu", "com"])
                for i in range(n)
            )
        )
    add(
        "1.3",
        1,
        "Nhận danh sách tên miền. Lọc đúng đuôi .edu, giữ thứ tự và trùng lặp. Nối bằng dấu phẩy và một khoảng trắng, gửi dòng rỗng nếu thiếu.",
        domains,
        lambda s: ", ".join(x for x in s.split(", ") if x.endswith(".edu")),
    )

    add(
        "1.3",
        2,
        "Gửi hai dòng gồm từ dài nhất đầu tiên và vị trí bắt đầu tính từ 0 trong dòng gốc. Tách từ theo khoảng trắng.",
        words(
            "we write programs",
            "single",
            "  A  longer word",
            "red blue gray",
            "one  two  three  ",
            "PTIT is here",
            "a 12345 z",
            "I am I",
            "ab cd e fg",
            "test\tnewbie  end",
        ),
        longest_word,
        answerLines=2,
    )
    add(
        "1.3",
        3,
        "Gửi hai dòng lần lượt gồm chữ và số ASCII, rồi các ký tự khác (kể cả khoảng trắng). Giữ thứ tự, gửi cả dòng rỗng.",
        mixed(
            "Az1!3?",
            "OnlyLetters",
            "12345",
            "!!!###",
            "ab  c  9",
            "..a..b..",
            "a1_b2-c3",
            "x+Y=2",
            "9@8#7$6%5",
        ),
        separate,
        answerLines=2,
    )
    add(
        "1.3",
        4,
        "Chỉ giữ các chữ cái ASCII. Mỗi chữ lấy lần đầu, phân biệt hoa thường và giữ thứ tự.",
        mixed(
            "Hello, Hello!",
            "aaaaaa",
            "123$",
            "xXyYXx",
            "Z-A_Z",
            "No repeats",
            "ABabCDcd",
            "aa..221BB99",
            "PTIT 2024",
        ),
        lambda text: "".join(dict.fromkeys(c for c in text if c.isalpha())),
    )
    add(
        "1.3",
        5,
        "Liệt kê chữ và số lặp, phân biệt hoa thường, theo lần đầu xuất hiện. Gửi dạng a:2,X:3, có dấu phẩy cuối. Gửi dòng rỗng nếu thiếu.",
        mixed(
            "x1XXx 11",
            "abc123",
            "zzzz",
            "11001100",
            "!!!!  %%%",
            "aAABbbB",
            "9" * 12,
            "2a3a322",
            "abc cba",
        ),
        repeated,
    )

    pairs = [
        ["banana", "an"],
        ["ABab", "aB"],
        ["aaaa", "a"],
        ["abc", "xyz"],
        ["xy xy", " "],
        ["hello!", "!lo"],
        ["abcABC", "abc"],
        ["0012233", "023"],
        ["5678", "55888"],
        ["aaaBBBccc", "B"],
        ["a-b-c", "-"],
        ["PTIT", "TP"],
        ["red green", "red"],
        ["abcabc", "b"],
        ["Index 0", "0e "],
        ["q+q=2", "q+"],
        ["123", "321"],
        ["word", "WORD"],
        ["one TWO one", "nWe"],
        ["A.B.C", ".C"],
    ]
    add(
        "1.3",
        6,
        "Nhận hai dòng. Xóa khỏi dòng đầu mọi ký tự có trong dòng sau, phân biệt hoa thường. Gửi một dòng giữ nguyên thứ tự còn lại.",
        pairs,
        lambda pair: "".join(c for c in pair[0] if c not in pair[1]),
        inputLines=2,
    )
    add(
        "1.3",
        7,
        "Sắp từ tăng theo String.compareTo, phân biệt hoa thường. Nối bằng một khoảng trắng.",
        words(
            "zoo Cat apple Zoo cat",
            "small",
            "aa a ab a",
            "A b C d E",
            "z  one  Two",
            "2 10 20 1",
            "x x x",
            "PTIT ptit Ptit",
        ),
        lambda s: " ".join(sorted(s.split())),
    )
    add(
        "1.3",
        8,
        "Chia từ theo độ dài dưới 4, từ 4 đến 7, trên 7. Giữ thứ tự trong nhóm. Gửi dạng [a, is],[word],[practice], nhóm rỗng là [].",
        words(
            "abc abcd abcdefg abcdefgh",
            "a an the",
            "java book network",
            "application protocol",
            "x",
            "code code code",
            "big sockets internet LAN transfer",
            "network",
        ),
        lengths,
    )
    add(
        "1.3",
        9,
        "Đảo ký tự của từng từ, giữ thứ tự các từ. Giữa các từ có một khoảng trắng.",
        words(
            "java network lab",
            "a b c",
            "abc",
            "ab cd ef gh",
            "level noon civic",
            "Java! 1234 Ok.",
            "hello hello",
            "Lập trình mạng",
        ),
        lambda s: " ".join(word[::-1] for word in s.split()),
    )
    add(
        "1.3",
        10,
        "Lọc từ chứa ít nhất hai nguyên âm a e i o u, kể cả lặp, không phân biệt hoa thường. Giữ thứ tự, nối bằng phẩy và một khoảng trắng. Gửi dòng rỗng nếu thiếu.",
        words(
            "book at school",
            "try sky fly",
            "a e i o u",
            "queue",
            "AA bb Abc",
            "Apple apple Apple",
            "zoo Pool book",
            "one two three four five",
            "a1e",
            "ou",
        ),
        vowels,
    )


def generate(add):
    data_stream(add, random.Random(1200))
    character_stream(add, random.Random(1300))
