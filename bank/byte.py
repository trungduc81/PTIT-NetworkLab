"""TCP byte stream, continuation of the seven original fixtures in generate.py."""

from itertools import combinations
from math import isqrt


def prime_sum(values):
    def prime(n):
        return n >= 2 and all(n % i for i in range(2, isqrt(n) + 1))

    return str(sum(n for n in values if prime(n)))


def closest(values):
    total, count = sum(values), len(values)

    def distance(pair):
        # Compare using integers even when the mean is fractional.
        return abs(sum(pair) * count - total)

    a, b = min(combinations(sorted(values), 2), key=distance)
    return f"{a},{b}"


def multiple_of_three(values):
    first = {0: -1}
    best = start = end = -1
    remainder = 0
    for j, x in enumerate(values):
        remainder = (remainder + x) % 3
        i = first.setdefault(remainder, j)
        if j - i > max(best, 0):
            best, start, end = j - i, i + 1, j
    return f"{start},{end}"


def generate(add):
    def problem(number, title, samples, solve):
        add(
            "1.1", number, title, samples, lambda s: solve(list(map(int, s.split(","))))
        )

    problem(
        8,
        "Cộng các số nguyên tố trong dãy CSV, tính cả lần lặp. Gửi 0 nếu không có.",
        [
            "8,4,2,10,5,6,1,3",
            "2",
            "1",
            "0,1,4,9,16,25",
            "3,3,3,2,2",
            "-5,-3,-2,0,2,3",
            "97,89,83,79",
            "101,121,169,289,361",
            "4,6,8,10,12,14",
            "49,53,59,61,63",
            "997,999,1000,1009",
            "0,0,0",
            "11,12,13,14,15,16,17,18,19",
            "-7,-1,31,37,41,43,47",
            "104729,104730,104731",
            "222,313,101,202,2",
            "65537,65536,65535",
            "2147483647",
            "561,1105,1729,5",
            ",".join(map(str, range(-5, 101))),
        ],
        prime_sum,
    )
    problem(
        9,
        "Dãy CSV. Chọn hai vị trí khác nhau có tổng gần trung bình toàn dãy nhất. Gửi hai giá trị tăng dần dạng a,b. Nếu hòa lấy cặp nhỏ nhất theo thứ tự từ điển.",
        [
            "10,5,15,20,25,30,35",
            "9,1",
            "5,5,5,5",
            "0,0,3",
            "1,2,4,8",
            "9,2,3,1,10",
            "3,6,1,10,4",
            "-7,3,10,-1,4",
            "-9,-5,-2,-1",
            "2,2,8,4",
            "1,2,3,4,5,6",
            "7,2,10,6,34",
            "-2,-1,0,1,2",
            "0,2,3,7,8",
            "1,10,100,1000",
            "3,5,7,8,11,4",
            "4,9,13,20,11,31",
            "20,0,-20,-8,8",
            "1000000,2,33,902,100000",
            "1,3,10,0,4,29,7",
        ],
        closest,
    )
    problem(
        10,
        "Dãy CSV. Tìm đoạn liên tiếp dài nhất có tổng chia hết cho 3. Gửi chỉ số đầu,cuối từ 0, lấy đoạn đầu tiên nếu hòa. Không có đoạn nào thì gửi -1,-1.",
        [
            "1,5,3,8,6,2,7,4",
            "0",
            "1",
            "3",
            "1,1",
            "1,2",
            "2,2,2,2",
            "3,6,9,12",
            "5,3,9,1,4",
            "7,6,6,1,2,5",
            "0,1,1,0",
            "-3,5,4,9",
            "2,-1,4,0,5",
            "1,1,1,1,1",
            "-7,-2,-4,-3,0",
            "8,3,0,3,4,4",
            "2,3,3,2",
            "2,5,8,11,1,1",
            "1000000,11,22,33,44,55",
            ",".join(map(str, range(1, 99))),
        ],
        multiple_of_three,
    )
