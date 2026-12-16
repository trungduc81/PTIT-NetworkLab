"""Text payloads for the two UDP sections on PDF pages 20–27.

The transport layer adds and verifies the request ID for each attempt.
"""

from collections import Counter
from math import isqrt
from random import Random
from string import ascii_letters, ascii_lowercase, ascii_uppercase


def csv(values):
    return ",".join(map(str, values))


def missing(payload):
    limit, raw = payload.split(";")
    present = set(map(int, raw.split(",")))
    return csv(value for value in range(1, int(limit) + 1) if value not in present)


def reassemble(payload):
    chunks = {}
    for pair in payload.split(","):
        word, position = pair.split(":")
        chunks[int(position)] = word
    return "".join(chunks[i] for i in range(1, len(chunks) + 1))


def scrambled_inputs():
    rng = Random(2102)
    inputs = [
        "veM3xgA1g:4,IPFfgEanY:5,aWXISzDwe:2,PHupvPc:3,PR3gH8ahN:6,UEEKHLIt:7,M6dpWTE:1",
        "PTIT:1",
        "Lab:2,Net:1",
        "abc:1,xyz:2",
        "Aa:3,Aa:1,aA:2",
        "0:4,1:3,2:2,3:1",
    ]
    for count in range(3, 17):
        parts = []
        for index in range(1, count + 1):
            word = "".join(rng.choices(ascii_letters + "0123456789", k=index % 7 + 1))
            parts.append(f"{word}:{index}")
        rng.shuffle(parts)
        inputs.append(csv(parts))
    return inputs


def fifty_numbers():
    rng = Random(2105)
    samples = [
        list(range(1, 51)),
        list(range(50, 0, -1)),
        list(range(-50, 0)),
        [0] * 50,
        [-7, 7] * 25,
        [0] * 48 + [1, -1],
        [-2147483648, 2147483647] + list(range(-24, 24)),
        list(range(24)) + [1000, -1000] + list(range(24)),
    ]
    for size in (3, 10, 100, 10000):
        samples.append(rng.choices(range(-size, size + 1), k=50))
        samples.append(rng.choices(range(size + 1), k=50))
        samples.append(rng.choices(range(-size, 1), k=50))
    return [csv(values) for values in samples]


def extremes(payload):
    values = list(map(int, payload.split(",")))
    return f"{max(values)},{min(values)}"


def second_extremes(payload):
    distinct = sorted(set(map(int, payload.split(","))))
    return f"{distinct[-2]},{distinct[1]}"


def caesar(payload):
    text, shift = payload.split(";")
    step = int(shift) % 26
    rotated = "".join(
        alphabet[step:] + alphabet[:step]
        for alphabet in (ascii_lowercase, ascii_uppercase)
    )
    return text.translate(str.maketrans(ascii_letters, rotated))


def first_primes(payload):
    primes = []
    candidate = 2
    while len(primes) < int(payload):
        if all(candidate % d for d in range(2, isqrt(candidate) + 1)):
            primes.append(candidate)
        candidate += 1
    return csv(primes)


def window_maxima(payload):
    n, k, raw = payload.split(";")
    values = list(map(int, raw.split(",")))
    width = int(k)
    return csv(max(values[i : i + width]) for i in range(int(n) - width + 1))


def large_pairs():
    # Keep the worked example even though b has just nine digits.
    pairs = [
        (9876543210, 123456789),
        (10**9, 10**9),
        (10**9, 10**9 + 1),
        (10**10 - 1, 10**10 - 2),
        (2**63 - 1, 2**63),
        (10**20, 10**20 - 1),
        (10**40 - 1, 10**40 - 1),
        (10**100, 10**9),
    ]
    rng = Random(2110)
    for digits in [10, 11, 16, 18, 19, 20, 25, 35, 50, 75, 100, 150]:
        low = 10 ** (digits - 1)
        pairs.append((rng.randrange(low, low * 10), rng.randrange(low, low * 10)))
    return [f"{left};{right}" for left, right in pairs]


def sum_difference(payload):
    left, right = map(int, payload.split(";"))
    return f"{left + right};{left - right}"


def generate_data(add):
    add(
        "2.1",
        1,
        "Nhận n;CSV với 1 ≤ n < 100 và các số khác nhau thuộc 1..n. "
        "Gửi các số thiếu tăng dần, cách nhau bằng dấu phẩy. Nếu đủ, gửi phần dữ liệu rỗng.",
        [
            "10;2,3,5,6,9",
            "1;1",
            "2;1",
            "2;2",
            "3;2",
            "4;1,4",
            "5;2,3,4",
            "6;1,3,5",
            "7;2,4,6",
            "8;1,2,3,4,6,7,8",
            "9;9",
            "10;1",
            "11;3,4,5,6",
            "12;1,2,4,8",
            "15;2,3,5,7,11,13",
            "20;" + csv(range(1, 21)),
            "31;" + csv(range(2, 32)),
            "50;" + csv(range(1, 50)),
            "98;1,98",
            "99;" + csv(range(3, 100, 3)),
        ],
        missing,
    )
    add(
        "2.1",
        2,
        "Nhận các cặp đoạn:vị_trí cách nhau bằng dấu phẩy. "
        "Ghép liền các đoạn theo vị trí số tăng từ 1.",
        scrambled_inputs(),
        reassemble,
    )
    add(
        "2.1",
        3,
        "Nhận số nguyên không âm dạng chuỗi thập phân. Gửi tổng các chữ số ở dạng thập phân.",
        [
            "12345678901234567890",
            "0",
            "1",
            "9",
            "10",
            "99",
            "101",
            "10001",
            "987654321",
            "2147483647",
            "2147483648",
            "9223372036854775807",
            "9223372036854775808",
            "18446744073709551616",
            "9" * 30,
            "1" + "0" * 50,
            "101" * 20,
            "1234567890" * 10,
            "5" * 256,
            "9" * 512,
        ],
        lambda text: str(sum(map(int, text))),
    )
    add(
        "2.1",
        4,
        "Nhận n;CSV với 1 ≤ n < 100 và các số thuộc 1..n có thể lặp. "
        "Gửi CSV các số thiếu tăng dần. Nếu đủ, gửi phần dữ liệu rỗng.",
        [
            "10;2,3,5,6,5",
            "1;1",
            "2;1,1",
            "2;2,2",
            "3;3,1,2",
            "3;2,2,2",
            "4;1,4,1,4",
            "5;4,4,1",
            "6;6,5,4,4,2,1",
            "7;3,2,1,3,2,1",
            "8;2,4,2,6,4,8",
            "9;9,9,9,9",
            "10;3,7,5,3,1,3,5,7,9,7",
            "11;11",
            "12;5,1,12,3,5",
            "20;1,20,10,1,10,20",
            "35;7,7,7,35",
            "50;" + csv([50, 1] * 25),
            "98;" + csv(range(98, 0, -1)),
            "99;" + csv([49] * 99),
        ],
        missing,
    )
    samples = fifty_numbers()
    add(
        "2.1",
        5,
        "Nhận 50 số nguyên cách nhau bằng dấu phẩy. Gửi max,min.",
        samples,
        extremes,
    )
    add(
        "2.1",
        6,
        "Nhận strEncode;s. Theo ví dụ A → D khi s = 3, dịch tiến s bước vòng quanh "
        "A–Z và a–z, giữ ký tự khác. Gửi chuỗi kết quả.",
        [
            "A;3",
            "Z;1",
            "azAZ;1",
            "XYZ;3",
            "abc;0",
            "Shift;26",
            "ABCxyz;27",
            "Hello World;13",
            "Abc-123!;7",
            "ROT13;13",
            "zyx;25",
            "PTIT;5",
            "AaBbCc;2",
            "mno;14",
            "UDP data;11",
            "1234;4",
            "abc XYZ;52",
            "lab;53",
            "alphabet;19",
            ascii_letters + ";9",
        ],
        caesar,
    )
    add(
        "2.1",
        7,
        "Nhận 50 số nguyên CSV. Xét các giá trị phân biệt. "
        "Gửi số lớn thứ hai rồi số nhỏ thứ hai, cách nhau bằng dấu phẩy.",
        [sample for sample in samples if len(set(sample.split(","))) >= 2]
        + [csv([1, 2, 3, 2, 1] * 10)],
        second_extremes,
    )
    add(
        "2.1",
        8,
        "Nhận 1 ≤ n < 100. Gửi n số nguyên tố đầu tiên từ 2, cách nhau bằng dấu phẩy.",
        "5 1 2 3 4 6 7 8 9 10 11 12 15 20 25 30 50 75 98 99".split(),
        first_primes,
    )
    add(
        "2.1",
        9,
        "Nhận n;k;CSV gồm n số nguyên, 1 ≤ k < n. Gửi CSV các giá trị lớn nhất "
        "của từng cửa sổ liên tiếp dài k, trượt mỗi lần một vị trí từ trái sang phải.",
        [
            "5;3;1,5,2,3,4",
            "2;1;0,1",
            "2;1;-1,-2",
            "3;2;5,5,5",
            "3;2;9,0,8",
            "4;2;1,2,3,4",
            "4;3;4,3,2,1",
            "5;1;0,-5,9,0,9",
            "5;4;8,1,2,3,10",
            "6;2;0,-1,2,-3,4,-5",
            "6;3;-6,-4,-9,-4,-3,-2",
            "6;4;5,1,2,5,0,0",
            "7;3;1,2,3,4,3,2,1",
            "8;3;1,3,-1,-3,5,3,6,7",
            "8;7;9,1,2,3,4,5,6,8",
            "9;4;0,1,0,2,0,1,0,2,0",
            "10;5;9,9,9,5,5,5,1,1,1,0",
            "20;10;" + csv(range(-10, 10)),
            "50;11;" + csv(range(50, 0, -1)),
            "99;17;" + csv((i * 31) % 47 - 23 for i in range(99)),
        ],
        window_maxima,
    )
    add(
        "2.1",
        10,
        "Nhận a;b là hai số nguyên lớn dạng thập phân. Gửi tổng;hiệu với hiệu bằng a − b. "
        "Ca đầu giữ b có 9 chữ số theo ví dụ, các ca khác dùng ít nhất 10 chữ số mỗi số.",
        large_pairs(),
        sum_difference,
    )


def mode_positions(text):
    character = Counter(text).most_common(1)[0][0]
    positions = [i for i, c in enumerate(text, 1) if c == character]
    return f"{character}:{csv(positions)},"


def binary_sum(text):
    return str(sum(int(value, 2) for value in text.split(",")))


def filter_text(payload):
    source, excluded = payload.split(";")
    blocked = set(excluded)
    return "".join(c for c in source if c not in blocked)


def unique_letters(text):
    return "".join(dict.fromkeys(c for c in text if c in ascii_letters))


def count_first(text):
    return "".join(f"{count}{c}" for c, count in Counter(text).items())


def count_ranked(text):
    counts = Counter(text)
    order = sorted(counts, key=lambda c: (-counts[c], c))
    return csv(f"{c}:{counts[c]}" for c in order)


def vowel_words(text):
    return csv(word for word in text.split() if set(word.lower()) <= set("aeiou"))


def generate_character(add):
    add(
        "2.2",
        1,
        "Tìm ký tự xuất hiện nhiều nhất, phân biệt hoa thường. Nếu hòa chọn ký tự gặp trước. "
        "Đánh số từ 1 và giữ dấu phẩy cuối như 8:4,9,",
        [
            "Qnc8d5x78aldSGWWmaAAjyg3",
            "z",
            "aaa",
            "bbaa",
            "aba",
            "123451",
            "aAaaA",
            "1ABa1bB",
            "zxy",
            "aabbccaa",
            "xyzXYZxyz",
            "bbcaaaa",
            "a1a2a3a4a",
            "abcABCc",
            "0A0a00",
            "XYZxxYyy",
            "pppQQQp",
            "hHhHhH",
            "networkprogramming",
            "X" * 20 + "y" * 21,
        ],
        mode_positions,
    )
    add(
        "2.2",
        2,
        "Nhận b1,b2 là hai số nhị phân không dấu. Gửi tổng ở dạng thập phân.",
        [
            "0100011111001101,1101000111110101",
            "0,0",
            "0,1",
            "1,1",
            "1,10",
            "11,1",
            "0000,0001",
            "001,010",
            "101,101",
            "1111,0001",
            "1000,1000",
            "11111111,1",
            "01010101,10101010",
            "10000000,00000000",
            "0100000000000000,0000000000000001",
            "1000000000000000,1000000000000000",
            "1111111111111111,1111111111111111",
            "1010101010101010,101010101010101",
            "1001100110011001,0110011001100110",
            "11111111111111111111,1",
        ],
        binary_sum,
    )
    add(
        "2.2",
        3,
        "Nhận str1;str2. Xóa mọi ký tự của str1 xuất hiện trong str2, phân biệt hoa thường. "
        "Gửi phần còn lại theo thứ tự cũ, có thể rỗng.",
        [
            "abcdef;bdf",
            "a;a",
            "a;b",
            "abcd;dcba",
            "aabbcc;bb",
            "abc;xyz",
            "AaaA;A",
            "Hello World;lo",
            "abcabc;ac",
            "mississippi;is",
            "foo;oooo",
            "A1B2C3;123",
            "one-two-three;-e",
            "network;wrk",
            "a b c;a b",
            "01230123;03",
            "AABBcc;aBC",
            "UDP socket;U DP",
            "hello!;!h",
            "bạn bè;ạè",
        ],
        filter_text,
    )
    add(
        "2.2",
        4,
        "Nhận chuỗi các từ cách nhau bằng một khoảng trắng. Gửi chuỗi đã viết hoa chữ "
        "đầu từng từ và viết thường phần còn lại.",
        [
            "nGUYEN vAN nAM",
            "a",
            "HELLO",
            "A B C",
            "du lieu",
            "java Socket",
            "tCp uDp",
            "tHIS is A TeST",
            "hA NOi",
            "abc def ghi",
            "an an AN",
            "Server Client",
            "x Y z",
            "bIeN dOi cHuOi",
            "lAp TrINh mAng",
            "foo BAR",
            "chuAn Hoa van Ban",
            "MỘT HAI BA",
            "hÀ nỘi",
            "đẶng tHỊ hỒng",
        ],
        lambda text: " ".join(word.capitalize() for word in text.split()),
    )
    add(
        "2.2",
        5,
        "Chỉ giữ chữ cái A–Z, a–z. Giữ lần xuất hiện đầu tiên của từng chữ theo thứ tự cũ, "
        "phân biệt hoa thường. Có thể gửi phần dữ liệu rỗng.",
        [
            "a1a!!BbB2",
            "x",
            "AaaAa",
            "abc",
            "9876",
            "$#@!",
            "a b c a",
            "TCP/UDP",
            "abBAab",
            "0Xx0Yy",
            "hello-world!",
            "Foo_foo",
            "1a2b3c4a5b",
            "Java 21",
            "x-x_y@y",
            "123abcABC123",
            "AaBbCc!",
            "a.a,b:b",
            "zzzz",
            ascii_letters * 2,
        ],
        unique_letters,
    )
    add(
        "2.2",
        6,
        "Đếm tổng số lần xuất hiện từng ký tự, phân biệt hoa thường. Theo thứ tự gặp lần đầu, "
        "ghép liền số lần rồi ký tự, ví dụ abba thành 2a2b.",
        [
            "WEaCyQuNDIgTnzRMWnYzQvPFxrznYjknKkblbhxjbkNpMGVVTWyUzxaoSICQwHwPLNK",
            "a",
            "aaaa",
            "aba",
            "abc",
            "abba",
            "aaAaa",
            "abcabc",
            "cabbac",
            "ZZxxaAZ",
            "HelloWorld",
            "banana",
            "mississippi",
            "zyxxyz",
            "tcpUDP",
            "xyzXYZz",
            "zzbbbccaaa",
            "b" * 10,
            "ab" * 15,
            ascii_letters,
        ],
        count_first,
    )
    add(
        "2.2",
        7,
        "Nhận chuỗi chữ thường a–z. Gửi các cặp ký_tự:số_lần cách nhau bằng dấu phẩy, "
        "xếp theo tần suất giảm dần, hòa thì chữ cái tăng dần. Bỏ dấu phẩy cuối.",
        [
            "hellooo",
            "z",
            "aaaa",
            "zyx",
            "ccbbaa",
            "ababa",
            "zzzzabbb",
            "abcabcxyz",
            "banana",
            "mississippi",
            "abracadabra",
            "xxzzzyyyy",
            "manyletters",
            "network",
            "computer",
            "protobuf",
            "a" * 12 + "b" * 2,
            "zzz" + "x" * 15,
            "dcba" * 10,
            ascii_lowercase[::-1],
        ],
        count_ranked,
    )
    add(
        "2.2",
        8,
        "Lọc các từ chỉ gồm nguyên âm a,e,i,o,u, bỏ qua hoa thường khi xét. Gửi CSV giữ "
        "nguyên chữ và thứ tự. Theo mô tả, ‘This is an example’ cho kết quả rỗng, khác ví dụ trong đề.",
        [
            "a cat oo",
            "This is an example",
            "ae io u",
            "i am here",
            "x y z",
            "ao eo oi",
            "O U A",
            "data io",
            "one two three",
            "ee e ee",
            "y ay ey",
            "u u u",
            "apple orange aeiou",
            "aEiOu AeI Ou",
            "a b e c i d o f u",
            "ai ao tu",
            "ea eae aea",
            "aaa xyz ooo",
            "UI Io UK",
            "aeiou uaioe uoeia",
        ],
        vowel_words,
    )
    add(
        "2.2",
        9,
        "Sắp các từ giảm dần theo String.compareTo của Java, phân biệt hoa thường. "
        "Gửi các từ cách nhau bằng dấu phẩy và giữ cả từ lặp.",
        [
            "The quick brown fox",
            "a b",
            "z a",
            "abc abc",
            "a aa aaa",
            "cat dog bird",
            "zoo fox ant",
            "All all ALL",
            "a Z A z",
            "blue red blue",
            "moon sun star",
            "Java java JAVa",
            "one two three four",
            "hello world",
            "net network networking",
            "b ba ab a",
            "aa aA Aa AA",
            "tin hoc mang",
            "zz xy x z",
            "a c b d e f",
        ],
        lambda text: csv(sorted(text.split(), reverse=True)),
    )


def generate(add):
    generate_data(add)
    generate_character(add)
