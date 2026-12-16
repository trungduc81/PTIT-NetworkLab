"""Fixed RMI Byte and RMI Data examples for sections 3.1 and 3.2."""

import base64
import math
import statistics
from collections import Counter
from itertools import combinations, groupby


def signed(data):
    """Use Java byte values for JSON, including bytes with the top bit set."""
    return list(memoryview(data).cast("b"))


def raw(values):
    return bytes(x & 255 for x in values)


def run_lengths(values):
    result = []
    for value, run in groupby(values):
        result.extend((value, len(list(run))))
    return result


def frequency(values, choose):
    counts = Counter(values)
    # Counter preserves insertion order, so a tie goes to the first byte seen.
    value = choose(counts, key=counts.get)
    return [value, counts[value]]


# Each row ends with a rank, starting at one. Keep duplicates when ranking.
RANKS = [
    [3, 1, 5, 12, 2, 11, 3],
    [0, 1],
    [-128, 1],
    [6, 3, 1],
    [3, 6, 2],
    [-8, -5, -1, 2],
    [0, -128, 127, 3],
    [127, -128, 0, -1, 1, 2],
    [2, 2, 2, 2],
    [2, 8, 8, 3, 2],
    [1, 1, 5, 4, 3, 4],
    [9, -1, 0, 9, -1, 3],
    [5, 4, 3, 2, 1, 5],
    [-4, -3, -2, -1, 0, 4],
    [-10, 10, 0, 100, -100, 1],
    [12, 24, 18, 36, 48, 60, 4],
    [9, 4, -7, 8, -2, 3, 0, 6],
    [3, 2, 1, 9, 4, 6, 5, 8, 7, 7],
    [-128, 127, 127, -128, -127, 0, 126, 5],
    [*range(-50, 51), 51],
]


def byte_cases(add):
    texts = [
        "Hello",
        "A",
        "PT",
        "PTI",
        "PTIT",
        "PTITPTIT",
        "PTIT12345",
        "abc",
        "1234567890",
        " ",
        "A B C",
        "0123!?",
        "xyz",
        "aA0",
        "AZaz",
        "RMI-2024",
        "A\tB\nC",
        "~",
        "[][]!!",
        "A" * 32,
    ]
    ascii_rows = [list(s.encode("ascii")) for s in texts]
    add(
        "3.1",
        1,
        "Nhận byte[] ASCII. XOR từng byte với khóa PTIT lặp tuần hoàn, gửi byte[].",
        ascii_rows,
        lambda a: [b ^ b"PTIT"[i % 4] for i, b in enumerate(a)],
    )
    add(
        "3.1",
        2,
        "Caesar trên byte[] ASCII. Cộng độ dài mảng vào từng byte, kể cả dấu cách. Hello dịch 5 thành Mjqqt.",
        ascii_rows,
        lambda a: [b + len(a) for b in a],
    )

    rows = [
        [0],
        [-1],
        [-128],
        [127],
        [0, 0],
        [4, 4, 4, 4],
        [9, 7, 3, 1],
        [2, 0, -2, 6],
        [3, 2, 1],
        [3, 2, 1, 3],
        [4, 4, 6, 6],
        [9, 1, 1, 9],
        [-1, 0, -1, 0, -1],
        [2, 4, 6, 2, 4, 7],
        [-128, 127, -128, 0, 0, -1, -1],
        [7, 7, 1, 1, 1, 8, 2, 2, 2, 8],
        [-7] * 127,
        list(range(8, -9, -1)),
        [5, 4] * 10 + [5, 5, 5, 7, 7, 2, 2],
    ]
    add(
        "3.1",
        3,
        "Nén RLE. Trả byte[] gồm các cặp giá trị và độ dài đoạn liên tiếp theo thứ tự xuất hiện.",
        [[10] * 3 + [20] * 2 + [30] * 4] + rows,
        run_lengths,
    )

    binary = [
        b"\x00",
        b"\xff",
        b"\x80",
        b"\x01\x02",
        b"\x00\x00\x00",
        b"\x00\x01\xfe\xff",
        b"\xff\xfb\x80\x7f",
        b"Java",
        b"#",
        b"RMI!",
        b"AB",
        b"PTIT",
        b"\t\r\n",
        b"\x00ABC\x00",
        "Hà Nội".encode(),
        bytes(range(16)),
        bytes(range(128, 144)),
        bytes(range(240, 256)),
        b"\x07\x08\x0f\x10\x3f\x40",
    ]
    add(
        "3.1",
        4,
        "Giải mã byte[] chứa Base64 chuẩn. Gửi byte[] dữ liệu gốc.",
        [list(base64.b64encode(b)) for b in [b"Hello World"] + binary],
        lambda a: signed(base64.b64decode(bytes(a))),
    )
    add(
        "3.1",
        5,
        "Biểu diễn mỗi byte không dấu bằng hai chữ số hex thường. Nối liền rồi gửi byte[] ASCII.",
        [signed(b) for b in [b"Hello"] + binary],
        lambda a: list(raw(a).hex().encode("ascii")),
    )
    add(
        "3.1",
        6,
        "Biểu diễn mỗi byte không dấu bằng ba chữ số bát phân. Nối liền rồi gửi byte[] ASCII.",
        [signed(b) for b in [b"Hel"] + binary],
        lambda a: list("".join(f"{b:03o}" for b in raw(a)).encode("ascii")),
    )
    add(
        "3.1",
        7,
        "Byte cuối là K. Sắp giảm các byte còn lại theo giá trị có dấu, giữ trùng. Trả byte[] gồm giá trị thứ K từ 1 và K.",
        RANKS,
        lambda a: [sorted(a[:-1])[-a[-1]], a[-1]],
    )
    add(
        "3.1",
        8,
        "Trả byte[] chẵn trước, lẻ sau. Giữ thứ tự ban đầu trong mỗi nhóm.",
        [[1, 2, 3, 4, 5]] + rows,
        lambda a: sorted(a, key=lambda b: b % 2),
    )
    for n, sample, choice, word in [
        (9, [1, 2, 3, 2, 1], min, "ít"),
        (10, [1, 2, 3, 2, 1, 2], max, "nhiều"),
    ]:
        add(
            "3.1",
            n,
            f"Trả byte[] gồm giá trị xuất hiện {word} nhất và tần suất. Nếu hòa, chọn giá trị xuất hiện trước.",
            [sample] + rows,
            lambda a, fn=choice: frequency(a, fn),
        )


def primes(n):
    return [
        p for p in range(2, n + 1) if all(p % d for d in range(2, math.isqrt(p) + 1))
    ]


def factors(n):
    result = []
    divisor = 2
    while divisor * divisor <= n:
        while n % divisor == 0:
            result.append(divisor)
            n //= divisor
        divisor += 1
    if n > 1:
        result.append(n)
    return result


def csv(a):
    return ", ".join(map(str, a))


def parse_rank(text):
    values, k = text.split(";")
    return list(map(int, values.split(","))), int(k)


def kth(text):
    values, k = parse_rank(text)
    return sorted(values)[-k]


def subsets(text):
    values, k = parse_rank(text)
    return str([list(group) for group in combinations(values, k)])


def stats(text):
    variance = statistics.pvariance(map(float, text.split(",")))
    return f"{variance:.2f} : {math.sqrt(variance):.2f}"


def triples(n):
    result = []
    for a, b in combinations(range(1, n), 2):
        squared = a * a + b * b
        c = math.isqrt(squared)
        if c <= n and c * c == squared:
            result.append([a, b, c])
    return result


def change(amount):
    coins = []
    for value in (10, 5, 2, 1):
        count, amount = divmod(amount, value)
        coins.extend([value] * count)
    return f"{len(coins)}; " + ",".join(map(str, coins))


def next_permutation(text):
    values = list(map(int, text.split(",")))
    for i in range(len(values) - 2, -1, -1):
        if values[i] < values[i + 1]:
            j = len(values) - 1
            while values[j] <= values[i]:
                j -= 1
            values[i], values[j] = values[j], values[i]
            return csv(values[: i + 1] + values[i + 1 :][::-1])
    return csv(values[::-1])


def data_cases(add):
    add(
        "3.2",
        1,
        "Nhận Integer N. Trả List<Integer> các số nguyên tố từ 2 đến N theo thứ tự tăng.",
        [10, 1, 2, 3, 4, 5, 9, 11, 19, 25, 29, 31, 49, 50, 97, 100, 121, 200, 257, 997],
        primes,
    )
    ranks = RANKS[:-2] + [
        [-2147483648, 2147483647, 2147483646, -99999, 3],
        [*range(-1000, 1000, 20), 50],
    ]
    add(
        "3.2",
        2,
        "Nhận String dạng 3, 1, 5, 12, 2, 11; 3. Trả Integer lớn thứ K từ 1, tính cả phần tử trùng.",
        [f"{csv(a[:-1])}; {a[-1]}" for a in ranks],
        kth,
    )
    add(
        "3.2",
        3,
        "Nhận Integer N. Trả List<Integer> thừa số nguyên tố tăng dần, giữ trùng. N bằng 1 cho danh sách rỗng.",
        [
            84,
            1,
            2,
            4,
            9,
            12,
            29,
            64,
            91,
            625,
            1024,
            2310,
            9999,
            65537,
            99991,
            999983,
            1000000,
            123456789,
            1073741824,
            2147483646,
        ],
        factors,
    )
    sets = [
        ([1, 2, 3, 4], 2),
        ([0], 1),
        ([-1, 1], 1),
        ([3, 5], 2),
        ([-10, -3, -1], 2),
        ([1, 2, 3], 3),
        ([-5, 0, 5], 1),
        ([5, 9, 11], 2),
        ([-3, -1, 0, 2], 3),
        ([2, 4, 6, 8], 4),
        ([10, 20, 30, 40, 50], 2),
        *[(range(1, 7), k) for k in range(1, 7)],
        (range(-3, 4), 4),
        (range(2, 18, 2), 6),
        (range(10), 3),
    ]
    add(
        "3.2",
        4,
        "Nhận String dạng 1, 2, 3, 4; 2. Gửi String các tổ hợp K phần tử theo thứ tự từ điển số, định dạng như List<List<Integer>>.toString().",
        [f"{csv(a)}; {k}" for a, k in sets],
        subsets,
    )
    samples = [
        [2, 4, 4, 4, 5, 5, 7, 9],
        [0],
        [1.25],
        [4, 4, 4],
        [1, 3],
        [-1, 0, 1],
        [1, 2, 3, 4],
        [10, 10.1, 10.2],
        [0.1, 0.2, 0.4],
        [-0.25, 0.25],
        [-1.2, -3.4, 2.8, 5.6],
        [1.25, 1.35, 2.25],
        [10, -10, 10, -10],
        [1000, 1, 1, 1, 1],
        [0.01, 0.02, 0.05],
        [0.123, 4.567, 8.901],
        [2, 3, 5, 7, 11, 13, 17],
        range(20),
        range(-30, 31, 3),
        range(1000, 1011),
    ]
    add(
        "3.2",
        5,
        "Nhận String CSV số thực. Trả String phương sai tổng thể và độ lệch chuẩn dạng 4.00 : 2.00, làm tròn từng kết quả đến hai chữ số thập phân.",
        [csv(map(float, a)) for a in samples],
        stats,
    )
    add(
        "3.2",
        6,
        "Nhận Integer N. Trả List<Integer> các số chính phương dương nhỏ hơn N theo thứ tự tăng.",
        [20, 1, 2, 3, 4, 5, 8, 9, 10, 16, 17, 25, 26, 49, 50, 99, 100, 101, 1000, 1025],
        lambda n: [x * x for x in range(1, math.isqrt(n - 1) + 1)],
    )
    ranges = [
        [50, 150],
        [1, 2],
        [1, 10],
        [9, 10],
        [10, 11],
        [11, 12],
        [12, 22],
        [21, 23],
        [70, 99],
        [99, 101],
        [100, 102],
        [101, 111],
        [121, 122],
        [150, 251],
        [980, 1010],
        [1000, 2000],
        [2002, 2222],
        [9990, 10010],
        [12321, 12450],
        [1000000, 1001002],
    ]
    add(
        "3.2",
        7,
        "Nhận int[] gồm N và K. Trả List<Integer> các số đối xứng thập phân thỏa N ≤ số < K theo thứ tự tăng.",
        ranges,
        lambda pair: [x for x in range(*pair) if str(x) == str(x)[::-1]],
    )
    add(
        "3.2",
        8,
        "Nhận Integer N. Trả List<List<Integer>> tất cả bộ ba Pythagore 0 < a < b < c ≤ N theo thứ tự a rồi b tăng. Bản luyện tính cả bội như (6, 8, 10) mà ví dụ trong đề bỏ qua.",
        [20, 1, 4, 5, 9, 10, 12, 13, 15, 16, 17, 24, 25, 26, 29, 30, 40, 50, 65, 100],
        triples,
    )
    add(
        "3.2",
        9,
        "Nhận Integer số tiền. Đổi ít xu nhất với mệnh giá 1, 2, 5, 10. Trả String gồm số xu rồi danh sách giảm dần dạng 4; 10,5,2,1.",
        [18, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 14, 15, 19, 20, 25, 47, 99, 128],
        change,
    )
    permutations = [
        [1, 2, 3],
        [3, 2, 1],
        [0],
        [3, 3],
        [1, 2],
        [2, 1],
        [1, 1, 2],
        [1, 2, 1],
        [2, 1, 1],
        [1, 3, 2],
        [2, 3, 1],
        [1, 3, 3, 2],
        [2, 4, 3, 1],
        [-1, 0, -2, -3],
        [2, 10, 1],
        [11, 3, 2, 10],
        [0, 0, -1, 0, 0],
        [1, 5, 4, 3, 2],
        [6, 5, 4, 3, 2, 1],
        [4, 6, 8, 5, 3, 1],
    ]
    add(
        "3.2",
        10,
        "Nhận String CSV số nguyên. Gửi String hoán vị kế tiếp theo thứ tự từ điển số, từ cuối quay về đầu. Nối bằng dấu phẩy và một khoảng trắng.",
        [csv(a) for a in permutations],
        next_permutation,
    )


def generate(add):
    byte_cases(add)
    data_cases(add)
