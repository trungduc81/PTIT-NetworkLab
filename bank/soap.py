"""Ca luyện SOAP cho mục 4.1 và 4.2. Mỗi dòng ma trận là một mảng trong WSDL."""

from collections import Counter
from fractions import Fraction
from functools import cmp_to_key
from itertools import zip_longest


def kth(data):
    k, *values = data
    values.sort()
    return [values[-k], values[k - 1]]


def alternate(values):
    evens = [x for x in values if x % 2 == 0]
    odds = [x for x in values if x % 2 != 0]
    return [x for pair in zip_longest(evens, odds) for x in pair if x is not None]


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


def fraction(number):
    value = Fraction(str(number))
    return [value.numerator, value.denominator]


def divisors(number):
    n = int(number)
    values = [x for x in range(1, n + 1) if n % x == 0]
    return [len(values), *values]


def largest(values):
    def compare(a, b):
        return (a + b < b + a) - (a + b > b + a)

    return "".join(sorted(map(str, values), key=cmp_to_key(compare)))


def data_cases(add):
    # Dùng chung các dãy để có thể đối chiếu cách xử lý của từng bài.
    arrays = [
        [0],
        [-7],
        [1, 1, 1, 1],
        [-8, -2, -4],
        [11, 3, 5, 9],
        [2, 2, 1, 1, 2],
        [8, 1, 8, 1, 5, 5, 5],
        [0, -1, 0, -1, 7],
        [3, 4, 3, 2, 1, 0],
        [9, 6, 5, 4, 3, 2, 1],
        [2, 1],
        [1, 0],
        [-3, -4, -5, -2, 2, 3],
        [9, 1, 3, 4, 2, 5, 7],
        [4, 2, 9, 6, 0, 8],
        [1000000000, -1000000000, 9],
        [-2147483648, 2147483647],
        list(range(-16, 17)),
        [2, 5, 0, 3, 7, 1, 6, 8, 8] * 5,
    ]
    add(
        "4.1",
        1,
        "Tính tổng các số nguyên trong mảng, trả một int.",
        [[1, 2, 3, 4, 5], *arrays],
        sum,
        methods="getData submitDataInt",
    )
    ranks = [
        [3, 5, 1, 4, 2],
        [1, 0],
        [1, -5],
        [2, 2, 1],
        [1, -8, -3, -9],
        [3, 0, -2, 3],
        [2, 6, 6, 2, 9, 1],
        [2, 8, 8, 3, 3],
        [4, 3, 3, 3, 3],
        [2, -1, -9, 1, -5],
        [1, 0, 0, 5, 9],
        [5, 9, 8, 7, 6, 5],
        [4, 4, 1, 3, 6, 2, 5],
        [2, 0, -2147483648, 2147483647, 4],
        [3, 2, 0, 2, 6, -6, -4, 9],
        [2, 100, 3, 4, 6, 99],
        [7, *range(12)],
        [9, *range(9, 0, -1)],
        [16, *range(-15, 16)],
        [7, *([3, -2, 6, 1, 5] * 5)],
    ]
    add(
        "4.1",
        2,
        "Bỏ phần tử đầu K, gửi [lớn thứ K, nhỏ thứ K] của phần còn lại. "
        "Đếm từ 1, tính cả lần lặp.",
        ranks,
        kth,
        methods="getData submitDataIntArray",
    )
    add(
        "4.1",
        3,
        "Trả ma trận từng dòng [giá trị, tần suất] theo thứ tự xuất hiện đầu tiên.",
        [[1, 2, 2, 3, 3, 3], *arrays],
        lambda a: [[x, n] for x, n in Counter(a).items()],
        methods="getData submitDataIntMatrix",
    )
    add(
        "4.1",
        4,
        "Khử trùng lặp, giữ thứ tự xuất hiện đầu tiên.",
        [[1, 2, 2, 3, 4, 3, 5], *arrays],
        lambda a: list(dict.fromkeys(a)),
        methods="getData submitDataIntArray",
    )
    add(
        "4.1",
        5,
        "Xen kẽ chẵn rồi lẻ, giữ thứ tự trong mỗi nhóm. Nối phần dư vào cuối.",
        [[1, 2, 3, 4, 5, 6], *arrays],
        alternate,
        methods="getData submitDataIntArray",
    )
    numbers = [
        [0],
        [1],
        [0, 0, 0],
        [1, 2, 3, 4],
        [7, 8, 9],
        [15, 16, 17],
        [31, 32, 33],
        [63, 64, 65],
        [127, 128, 129],
        [255, 256, 257],
        [8, 10, 13, 10, 0],
        [1023, 1024, 1025],
        [4095, 4096],
        [65535, 65536, 65537],
        [2024, 2025, 2026],
        [2147483647, 0, 1],
        [42, 41, 40, 39, 38],
        list(range(20)),
        [1 << i for i in range(31)],
    ]
    add(
        "4.1",
        6,
        "Đổi từng số không âm sang chuỗi nhị phân, giữ thứ tự, bỏ các số 0 đầu.",
        [[10], *numbers],
        lambda a: [format(n, "b") for n in a],
        methods="getData submitDataStringArray",
    )
    composite = [
        [28],
        [2],
        [3, 5, 7, 11],
        [4, 9, 25, 49],
        [12, 24, 48],
        [13, 13, 26],
        [6, 30, 210, 2310],
        [64, 81, 125],
        [2, 4, 6, 8, 10],
        [121, 143, 169],
        [17, 51, 289],
        [97, 101, 103],
        [99, 100, 101],
        [360, 720],
        [512, 729],
        [1000, 1001],
        [1024, 2048, 4096],
        [9973, 9999],
        [59049, 65536],
        list(range(2, 22)),
    ]
    add(
        "4.1",
        7,
        "Phân tích từng số từ 2 trở lên. Mỗi dòng là các thừa số nguyên tố tăng dần, kể cả lần lặp.",
        composite,
        lambda a: [factors(n) for n in a],
        methods="getData submitDataIntMatrix",
    )
    add(
        "4.1",
        8,
        "Mỗi số không âm cho một dòng [chuỗi bát phân, chuỗi thập lục phân]. "
        "Dùng a–f thường, không thêm tiền tố.",
        [[64], *numbers],
        lambda a: [[format(n, "o"), format(n, "x")] for n in a],
        methods="getData submitDataStringMatrix",
    )
    add(
        "4.1",
        9,
        "Đổi double sang [tử, mẫu] tối giản theo giá trị thập phân, mẫu dương.",
        [
            0.75,
            0.0,
            1.0,
            2.0,
            -3.0,
            0.5,
            -0.125,
            0.1,
            0.2,
            0.01,
            0.001,
            0.0625,
            2.25,
            1.2,
            -3.375,
            12.34,
            0.333,
            3.14159,
            100.125,
            999.999,
        ],
        fraction,
        methods="getDataDouble submitDataIntArray",
    )
    add(
        "4.1",
        10,
        "Bỏ phần lẻ của double dương, trả số lượng ước dương rồi các ước tăng dần trong cùng mảng.",
        [
            12.0,
            1.0,
            1.999,
            2.99,
            3.01,
            4.5,
            7.7,
            9.01,
            16.0,
            20.25,
            25.99,
            31.1,
            48.125,
            64.9,
            81.35,
            97.5,
            100.05,
            360.999,
            1024.75,
            9999.9,
        ],
        divisors,
        methods="getDataDouble submitDataIntArray",
    )
    add(
        "4.1",
        11,
        "Xếp các số không âm để chuỗi ghép lớn nhất. Ghép đủ từng phần tử, kể cả mọi số 0.",
        [
            [3, 30, 34, 5, 9],
            [0],
            [12],
            [10, 2],
            [12, 121],
            [121, 1212, 12],
            [0, 0, 0],
            [5, 50, 500, 0],
            [91, 9, 90, 99],
            [8, 80, 808, 88],
            [123, 1234, 12345],
            [20, 21, 2, 22],
            [56, 565, 566],
            [2, 2, 2, 10],
            [7, 70, 707, 770],
            [11, 111, 1, 110],
            [10, 100, 1000, 1],
            [2147483647, 214748364, 21, 2],
            list(range(13)),
            list(range(21, 0, -1)),
        ],
        largest,
        methods="getData submitDataString",
    )


def names(value):
    words = value.lower().replace("_", " ").split()
    pascal = "".join(word.capitalize() for word in words)
    return [pascal, pascal[0].lower() + pascal[1:], "_".join(words)]


def extremes(words, separator):
    return max(words, key=len) + separator + min(words, key=len)


def vowels(word):
    return sum(char in "aeiou" for char in word.lower())


def grouped(words):
    groups = {}
    for word in sorted(words):
        groups.setdefault(vowels(word), []).append(word)
    return [", ".join(groups[n]) for n in sorted(groups)]


def character_cases(add):
    letters = [
        "a",
        "aaaa",
        "zA",
        "abc",
        "zyxwv",
        "network",
        "aaabab",
        "javaSOAP",
        "zZbBaA",
        "XyXyX",
        "123Ab9",
        "Ptit",
        "udpTCP",
        "hello world",
        "a & b",
        "J6k5p4L3",
        "GgHhIi",
        "code",
        "thequickbrownfoxjumpsoverthelazydog",
    ]
    add(
        "4.2",
        1,
        "Sắp xếp tăng theo mã ký tự. Mảng char truyền bằng danh sách mã số.",
        [list(map(ord, s)) for s in ["dacb", *letters]],
        sorted,
        methods="requestCharacter submitCharacterCharArray",
    )
    add(
        "4.2",
        2,
        "Xoay phải mảng n mã ký tự đúng n lần. Bản luyện theo mô tả nên mảng giữ nguyên, "
        "ví dụ gốc không khớp.",
        [list(map(ord, s)) for s in ["abcd", *letters]],
        list,
        methods="requestCharacter submitCharacterCharArray",
    )
    add(
        "4.2",
        3,
        "Tách từ theo khoảng trắng hoặc gạch dưới, bỏ từ rỗng, đưa về chữ thường. "
        "Gửi [PascalCase, camelCase, snake_case].",
        [
            "hello world example",
            "one",
            "SINGLE",
            "a b c",
            "one_two_three",
            "ab_CD ef",
            "dash__line",
            "  hello  world ",
            "_web_service_",
            "API Request ID",
            "java  socket_client",
            "big_HTTP_server",
            "x_Y_z",
            "hello__ SOAP _client",
            "id value",
            "binary_tree",
            "new order_item",
            "TeStCaSe MIXED",
            "foo_bar BAZ",
            "read_write_and_count_words",
        ],
        names,
        methods="requestString submitCharacterStringArray",
    )
    add(
        "4.2",
        4,
        "Giữ các chữ cái Unicode theo đúng hoa thường, rồi đảo ngược. "
        "Gửi chuỗi rỗng nếu không có chữ.",
        [
            "hello@ world! 2024",
            "abc",
            "A",
            "012345",
            ".!?",
            "   ",
            "abcDEF123",
            "x-y_z",
            "1a2b3c4",
            "   A  B  C   ",
            "PTIT<>Lab",
            "x & y",
            "Áo dài 42",
            "Mạng máy tính!",
            "dữ_liệu",
            "Java 21.0.1",
            "one\ttwo",
            "XYZ: aBc",
            "a+b=c",
            "v1.0 [build#2] @server",
        ],
        lambda s: "".join(c for c in s if c.isalpha())[::-1],
        methods="requestString submitString",
    )
    add(
        "4.2",
        5,
        "Tách theo khoảng trắng, gửi từ dài nhất rồi từ ngắn nhất, ngăn bằng dấu chấm phẩy "
        "và một khoảng trắng. Lấy từ đầu tiên khi hòa.",
        [
            "this is a sample test",
            "one",
            "a b",
            "first word short",
            "long a long b",
            "x xy xyz",
            "abc de f",
            "  extra   spaces   here ",
            "UP Down Stop GO",
            "how do we do",
            "abc abc abc",
            "one  two three",
            " networking lab ",
            "z longest alphabet d",
            "one\ttwo\tthree",
            "Tiếng Việt học lập trình",
            "a longer long aa",
            "server server connection",
            "java code with SOAP",
            "a bb ccc dddd eeeee ffffff ggggggg",
        ],
        lambda s: extremes(s.split(), "; "),
        methods="requestString submitString",
    )
    groups = [
        ["a"],
        ["apple", "apple"],
        ["z", "b", "a"],
        ["hi", "by", "me", "us"],
        ["java", "SOAP", "RMI", "tcp", "UDP"],
        ["sky", "dry", "why", "myth"],
        ["bee", "tree", "free", "bee"],
        ["e", "aa", "iii", "oooo", "uuuuu"],
        ["eee", "ii", "a", "b"],
        ["longest", "tallest", "b", "a"],
        ["pie", "i", "pie"],
        ["abc", "bca", "cab", "bbb"],
        ["book", "array", "bit", "byte", "stream"],
        ["Alpha", "Echo", "ALPHA", "echo"],
        ["green", "red", "blue", "yellow", "cyan"],
        ["b", "b", "z", "a", "z"],
        ["apple", "a", "pineapple", "a"],
        ["AEIOU", "aeiou", "Y", "I", "u"],
        ["queue", "education", "sky", "sky", "code"],
    ]
    fruits = ["apple", "banana", "fig", "pineapple"]
    add(
        "4.2",
        6,
        "Từ mảng, gửi từ dài nhất rồi từ ngắn nhất, ngăn bằng dấu chấm phẩy "
        "không có khoảng trắng như ví dụ. Lấy từ đầu tiên khi hòa.",
        [fruits, *groups],
        lambda a: extremes(a, ";"),
        methods="requestStringArray submitString",
    )
    add(
        "4.2",
        7,
        "Sắp xếp theo độ dài tăng dần, giữ thứ tự khi bằng nhau.",
        [fruits, *groups],
        lambda a: sorted(a, key=len),
        methods="requestStringArray submitCharacterStringArray",
    )
    add(
        "4.2",
        8,
        "Nhóm theo số nguyên âm aeiou tăng dần, đếm cả chữ hoa. "
        "Trong nhóm sắp theo String.compareTo, nối bằng phẩy và một khoảng trắng. "
        "Ví dụ gốc đếm sai nguyên âm.",
        [["apple", "banana", "pear", "grape", "kiwi"], *groups],
        grouped,
        methods="requestStringArray submitCharacterStringArray",
    )
    add(
        "4.2",
        9,
        "Sắp xếp theo số nguyên âm aeiou tăng dần, đếm cả chữ hoa. "
        "Giữ thứ tự ban đầu khi bằng nhau.",
        [["apple", "kiwi", "banana", "pear"], *groups],
        lambda a: sorted(a, key=vowels),
        methods="requestStringArray submitCharacterStringArray",
    )


def generate(add):
    data_cases(add)
    character_cases(add)
