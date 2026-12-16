"""Generated inputs and solutions for RMI Character and RMI Object."""

import base64
import json
from collections import Counter
from datetime import date
from urllib.parse import quote


def caesar(text):
    def shift(c):
        if not c.isascii() or not c.isalpha():
            return c
        base = ord("A" if c.isupper() else "a")
        return chr(base + (ord(c) - base - len(text) % 7) % 26)

    return "".join(map(shift, text))


def vigenere(value):
    key, text = value.split(";", 1)
    return "".join(
        chr(65 + (ord(c) + ord(key[i % len(key)]) - 130) % 26)
        for i, c in enumerate(text)
    )


def xor_string(value):
    key, text = value.split(";", 1)
    return "".join(chr(ord(c) ^ ord(key[i % len(key)])) for i, c in enumerate(text))


def split_json(text):
    pairs = [f"{key}: {value}" for key, value in json.loads(text).items()]
    return ", ".join(pairs[::2]) + "; " + ", ".join(pairs[1::2])


def characters(add):
    add(
        "3.3",
        1,
        "Giải Caesar trên A–Z, a–z. Dịch lùi (độ dài chuỗi % 7), giữ các ký tự khác.",
        [
            "A",
            "ab",
            "AbC",
            "Hello",
            "ABCDEZ",
            "abcDEFg",
            "ABCDEFGH",
            "Az By Cx!",
            "abc !",
            "A1a",
            "XyZz",
            "zzzAAA",
            "Sgd Pthbj",
            "Link-2025",
            "Az-Z",
            "789",
            "UPPERCASE",
            "Mail@host.net",
            "Counting spaces  ",
            "Take me to the moon.",
        ],
        caesar,
    )
    add(
        "3.3",
        2,
        "Nhận KHÓA;VĂNBẢN (chữ A–Z). Mã hóa Vigenère với khóa lặp, A ứng với 0.",
        [
            "LEMON;ATTACKATDAWN",
            "A;Z",
            "Z;A",
            "CODE;ZYX",
            "KEY;HELLOWORLD",
            "RMI;ABCD",
            "AB;AAAAAA",
            "ZY;XYZ",
            "T;TEST",
            "Q;NETWORK",
            "XYZ;PPP",
            "RAIL;RAILROAD",
            "JAVA;PROGRAMMING",
            "AZ;ZZZZ",
            "TOOLONG;X",
            "B;ABCDEFGHIJKLMNOPQRSTUVWXYZ",
            "BY;AZAZA",
            "ABC;ABCABC",
            "MIC;SENDTHEMESSAGE",
            "LAB;SAMPLE",
        ],
        vigenere,
    )
    add(
        "3.3",
        3,
        "Nhận khóa;văn bản. XOR từng char với char của khóa lặp, gửi nguyên chuỗi kể cả ký tự điều khiển. Chấm theo phép XOR vì ví dụ trong sách khác mô tả.",
        [
            "K;ABC",
            "33;tiny",
            "abc;xyzxyz",
            "123;Python",
            "a;a",
            "a;AAA",
            "z;Z",
            "9;9876",
            "longkey;X",
            "q;message!",
            "Z0;Hello 42",
            "abc;ABC",
            "2024;0101",
            "word;word",
            "A; B ",
            "Q;The quick fox",
            "X;hello",
            "m;Miền Nam",
            "Aa0;SAMEsame",
            "!;/:?",
        ],
        xor_string,
    )
    texts = [
        "a",
        "ab",
        "abc",
        "abcd",
        "Hà Nội",
        "a/b?x=y&n=2",
        "a b",
        "a+b",
        "a%b",
        "  spaces  ",
        "P!@#$^&",
        "é",
        "café 123",
        "零",
        "hello! world?",
        "name=one;id=42",
        "[]{}",
        "ABC_01.log",
        "đường dẫn",
        "X" * 100,
    ]
    add(
        "3.3",
        4,
        "Mã hóa chuỗi UTF-8 bằng Base64 chuẩn, có đệm và không xuống dòng.",
        texts,
        lambda s: base64.b64encode(s.encode()).decode(),
    )
    add(
        "3.3",
        5,
        "Mã hóa URL theo UTF-8, chỉ giữ chữ và số ASCII cùng -._~. Khoảng trắng thành %20.",
        texts,
        lambda s: quote(s, safe=""),
    )

    # Known pairs avoid circular tests when practising both conversions.
    romans = {
        "I": "1",
        "III": "3",
        "IV": "4",
        "V": "5",
        "VIII": "8",
        "IX": "9",
        "XIV": "14",
        "XIX": "19",
        "XL": "40",
        "XLIV": "44",
        "LVIII": "58",
        "XC": "90",
        "XCIX": "99",
        "CD": "400",
        "CDXLIV": "444",
        "CM": "900",
        "MCMXCIV": "1994",
        "MMXXIV": "2024",
        "MMMDCCCLXXXVIII": "3888",
        "MMMCMXCIX": "3999",
    }
    add(
        "3.3",
        6,
        "Đổi số La Mã sang chuỗi số nguyên thập phân.",
        list(romans),
        romans.__getitem__,
    )
    add(
        "3.3",
        7,
        "Đổi chuỗi số nguyên thập phân từ 1 đến 3999 sang số La Mã chuẩn, viết hoa.",
        list(romans.values()),
        {v: k for k, v in romans.items()}.__getitem__,
    )

    counts = [
        "a",
        "ab",
        "ba",
        "AAA",
        "aaAA",
        "ABACA",
        "XYZZYX",
        "x y x",
        "ABab",
        "123211",
        "a! a!",
        "Tôi đi học",
        "RMI test",
        "Xin Chào",
        "D" * 12 + "E" * 10,
        "ABCAABCDE",
        "   ",
        "abc123ABC",
        "ZzZzZz__",
        "Mississippi",
    ]
    add(
        "3.3",
        8,
        'Đếm mọi ký tự kể cả khoảng trắng theo thứ tự gặp đầu tiên. Gửi JSON dạng {"a": 2, "b": 1}, phân biệt hoa thường.',
        counts,
        lambda s: json.dumps(Counter(s), ensure_ascii=False),
    )

    records = [
        {"name": "An", "age": 23, "city": "Ha Noi", "id": 1},
        {"b": 2, "a": 1},
        {"key": "sample", "value": "a b", "unit": "m"},
        {"country": "Việt Nam", "year": 2025, "score": -2, "delta": 4, "status": "ok"},
    ]
    for i in range(16):
        keys = ["z", "id", "count", "unitName", "r", "group", "grade", "price"]
        records.append(
            {
                key: (j - i if (i + j) % 2 else f"item {i + j}")
                for j, key in enumerate(keys[: 2 + i % 7])
            }
        )
    add(
        "3.3",
        9,
        "Nhận chuỗi JSON phẳng. Tách cặp theo chỉ số từ 0, nhóm chẵn trước lẻ sau, giữ thứ tự. Gửi dạng a: 1, c: 3; b: 2.",
        [json.dumps(record, ensure_ascii=False) for record in records],
        split_json,
    )

    add(
        "3.3",
        10,
        "Đếm mọi ký tự, phân biệt hoa thường. Ghép ký tự với tổng số lần xuất hiện theo thứ tự gặp lần đầu, ví dụ ABA thành A2B1.",
        counts,
        lambda s: "".join(f"{c}{n}" for c, n in Counter(s).items()),
    )


def initials(name):
    return "".join(word[0] for word in name.split()).upper()


def salary(employee):
    y = employee["experienceYears"]
    digits = sum(map(int, str(y)))
    divisors = sum(y % d == 0 for d in range(1, y + 1))
    return employee["baseSalary"] * (1 + (y + digits + divisors) / 100.0)


def student(s):
    words = s["name"].split()
    code = f"B{s['enrollmentYear'] % 100:02}{words[-1].upper()}_{initials(' '.join(words[:-1]))}"
    return dict(s, name=" ".join(w.capitalize() for w in words), code=code)


def event_code(e):
    count = e["expectedAttendance"]
    size = "L" if count >= 1000 else "M" if count >= 500 else "S"
    return (
        size
        + initials(e["eventName"])
        + date.fromisoformat(e["eventDate"]).strftime("%d%m")
    )


def ticket_code(t):
    name, day = t["eventName"], t["saleDate"]
    digits = sorted(set("0123456789") - set(day))
    return (name[0] + name[-1]).upper() + day[3:5] + day[:2] + digits[-1] + digits[0]


def objects(add):
    def task(number, cls, description, rows, solve, **metadata):
        inputs = [dict(id=str(i), **row) for i, row in enumerate(rows, 1)]
        add(
            "3.4",
            number,
            "RMI." + cls + ". " + description,
            inputs,
            solve,
            inputType="RMI." + cls,
            **metadata,
        )

    names = [
        "Mai Anh",
        "Lê Văn Bình",
        "Trần Ngọc Chi",
        "Ngô Hoàng Dũng",
        "Đỗ Xuân An",
        "Bui Hong Phuc",
        "Trinh Quoc Huy",
        "Dao Tuan Anh",
        "Ho Thi Lan",
        "Phan Van Nam",
        "Ly Thu",
        "Vu Kien",
        "Lam Huy Khang",
        "Ha My",
        "Cao Thi Minh Chau",
        "Đinh Minh Ánh",
        "Bach Nam",
        "Tran Le Bao Nhi",
        "Van Hai",
        "Le Anh Tu",
    ]
    years = [1, 2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 14, 16, 18, 20, 23, 25, 27, 30, 36]
    task(
        1,
        "Employee",
        "Đặt finalSalary = baseSalary × (1 + (y + tổng chữ số của y + số ước dương của y) / 100.0), y là experienceYears.",
        [
            {
                "name": name,
                "baseSalary": 900.0 + i * 125.25,
                "experienceYears": y,
                "finalSalary": 0.0,
            }
            for i, (name, y) in enumerate(zip(names, years))
        ],
        lambda r: dict(r, finalSalary=salary(r)),
        epsilon=1e-6,
    )

    authors = ["Anna Lane", "Ben Rice", "Cara Giles", "David Hall", "Ivy Jones"]
    titles = [
        "Clouds",
        "Open Sky",
        "Start Again",
        "Morning",
        "Road to the Lake",
        "Desert Sun",
        "River Walk",
        "Ancient Maps",
        "Moon",
        "City Streets",
        "Under the Oak",
        "Silent Hill",
        "Summer Rain",
        "The Old Orchard",
        "Winter",
        "Night and Day",
        "Across the Bay",
        "Lost Stars",
        "Paper",
        "Sky and Sea",
    ]
    published = [
        2000,
        2001,
        2012,
        1987,
        1999,
        1890,
        1755,
        2009,
        2010,
        2011,
        1975,
        1880,
        1954,
        1966,
        1955,
        1944,
        2020,
        1991,
        1995,
        2024,
    ]
    books = [
        {"author": authors[i % 5], "title": title, "yearPublished": published[i]}
        for i, title in enumerate(titles)
    ]
    pages = [
        1,
        9,
        10,
        15,
        88,
        99,
        100,
        101,
        120,
        201,
        258,
        301,
        360,
        387,
        404,
        459,
        520,
        680,
        999,
        1010,
    ]
    task(
        2,
        "Book",
        "Tạo code từ chữ đầu từng từ của author viết hoa, hai số cuối năm, độ dài title kể cả khoảng trắng và pageCount đệm 0 cho đủ ít nhất ba chữ số.",
        [dict(book, pageCount=n) for book, n in zip(books, pages)],
        lambda b: dict(
            b,
            code=f"{initials(b['author'])}{b['yearPublished'] % 100:02}{len(b['title'])}{b['pageCount']:03}",
        ),
    )
    genres = [
        "Fiction",
        "Fantasy",
        "History",
        "Science",
        "Biography",
        "Art",
        "Literature",
    ]
    task(
        3,
        "BookX",
        "Tạo code từ chữ đầu từng từ của author viết hoa (theo ví dụ), hai số cuối năm, độ dài genre và độ dài title kể cả khoảng trắng modulo 10.",
        [dict(book, genre=genres[i % len(genres)]) for i, book in enumerate(books)],
        lambda b: dict(
            b,
            code=f"{initials(b['author'])}{b['yearPublished'] % 100:02}{len(b['genre'])}{len(b['title']) % 10}",
        ),
    )

    task(
        4,
        "Student",
        "Chuẩn hóa name, chỉ viết hoa đầu mỗi từ theo mô tả. Tạo code ghép B, hai số cuối enrollmentYear, tên in hoa, dấu gạch dưới và chữ đầu họ đệm in hoa.",
        [
            {
                "name": [name.upper(), name.lower(), name.swapcase(), name][i % 4],
                "enrollmentYear": 2000 + i,
            }
            for i, name in enumerate(names)
        ],
        student,
    )
    events = [
        "Arts Fair",
        "Winter Games",
        "Tech Talk",
        "Open Day",
        "Annual Forum",
        "morning walk",
        "Spring Gala",
        "Summer Fest",
        "Coding Camp",
        "Movie Night",
        "Food Festival",
        "Data Conference",
        "Science Week",
        "Green Marathon",
        "Career Day",
        "Book Sale",
        "Sports Day",
        "Dance Show",
        "Robot Expo",
        "piano recital",
    ]
    dates = [
        "2024-02-29",
        "2024-01-01",
        "2024-12-31",
        "2025-06-08",
        "2029-09-19",
        "2026-03-30",
        "2025-04-11",
        "2028-07-23",
        "2030-01-31",
        "2025-05-21",
        "2027-08-09",
        "2026-10-11",
        "2025-11-11",
        "2024-04-09",
        "2026-12-25",
        "2027-07-07",
        "2026-01-19",
        "2028-08-18",
        "2025-12-13",
        "2024-04-24",
    ]
    sizes = [
        499,
        500,
        999,
        1000,
        1001,
        50,
        800,
        1200,
        1,
        10,
        580,
        700,
        10000,
        2000,
        150,
        501,
        900,
        350,
        120,
        1250,
    ]
    task(
        5,
        "Event",
        "Ghép eventCode từ S nếu lượng khách dưới 500, M nếu 500–999, L nếu từ 1000, rồi chữ đầu mỗi từ của eventName viết hoa (theo ví dụ) và ddMM lấy từ ngày yyyy-MM-dd.",
        [
            {"eventName": name, "eventDate": day, "expectedAttendance": size}
            for name, day, size in zip(events, dates, sizes)
        ],
        lambda e: dict(e, eventCode=event_code(e)),
    )
    modes = ["express", "Standard", "AIR", "ground", "Priority"]
    task(
        6,
        "Order",
        "Ghép orderCode từ hai ký tự đầu shippingType viết hoa, ba ký tự cuối customerCode và ddMM lấy từ orderDate dạng yyyy-MM-dd.",
        [
            {
                "customerCode": f"C{100000 + i * 137}",
                "orderDate": day,
                "shippingType": modes[i % 5],
            }
            for i, day in enumerate(dates)
        ],
        lambda r: dict(
            r,
            orderCode=r["shippingType"][:2].upper()
            + r["customerCode"][-3:]
            + date.fromisoformat(r["orderDate"]).strftime("%d%m"),
        ),
    )
    task(
        7,
        "Ticket",
        "Ghép ticketCode từ ký tự đầu và cuối eventName viết hoa, MMdd và hai chữ số lớn nhất rồi nhỏ nhất vắng mặt trong toàn bộ saleDate dạng dd/MM/yyyy.",
        [
            {
                "eventName": name,
                "saleDate": date.fromisoformat(day).strftime("%d/%m/%Y"),
            }
            for name, day in zip(events, dates)
        ],
        lambda t: dict(t, ticketCode=ticket_code(t)),
    )


def generate(add):
    characters(add)
    objects(add)
