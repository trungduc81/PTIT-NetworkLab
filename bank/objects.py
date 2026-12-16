"""TCP and UDP Object Stream exercises, sections 1.4 and 2.3."""

from datetime import date

NAMES = [
    "ngo thu ha",
    "LE yen",
    "Bui AnH DuY",
    "vu minh ngoc nhi",
    "TrAn Van PHUC",
    "dinh bao an",
    "vu thu",
    "le VAN tai",
    "truong ngoc quynh anh",
    "LA KHA",
    "do gia linh",
    "nguyen thanh tung",
    "hoang thi mai chi",
    "PHAM MINH",
    "ha cong tu",
    "ly duc anh",
    "phan hong van",
    "mai thao",
    "DAO SON",
    "vuong hoang gia khang",
]

DATES = [
    "2023-07-15",
    "2000-02-29",
    "1999-12-31",
    "2024-01-01",
    "2009-09-09",
    "1995-05-23",
    "2007-02-28",
    "2006-06-08",
    "2008-04-30",
    "2010-10-10",
    "2011-03-02",
    "2012-02-29",
    "2013-07-04",
    "2014-09-30",
    "2015-11-17",
    "2016-08-05",
    "2017-12-20",
    "2018-03-31",
    "2019-11-01",
    "2020-02-29",
]

STOCK = [
    ("E14 thinkpad lenovo", 1899),
    ("air macbook", 7),
    ("14 pro notebook studio", 1012),
    ("G7 elitebook hp", 1100),
    ("tablet", 88),
    ("black 13 plus xps dell", 1001),
    ("A5 vivobook asus", 1),
    ("11 latitude dell", 100),
    ("pro surface", 45678),
    ("gold 7 slim yoga lenovo", 72),
    ("P14s gen 3 thinkpad", 42),
    ("14 swift acer", 3001),
    ("X zenbook", 5),
    ("15 pavilion hp", 24680),
    ("g3 precision dell", 45654),
    ("ultra book galaxy", 90000),
    ("M3 macbook", 1256),
    ("32 x1 carbon lenovo", 178032),
    ("mini 4 surface", 19876),
    ("16 pro creator msi", 543210987),
]


def digit_sum(number):
    return sum(map(int, str(int(number))))


def gpa(student):
    points = student["gpa"]
    letter = next(
        letter
        for minimum, letter in [
            (3.7, "A"),
            (3.0, "B"),
            (2.0, "C"),
            (1.0, "D"),
            (0, "F"),
        ]
        if points > minimum
    )
    return dict(student, gpaLetter=letter)


def fix_stock(item):
    words = item["name"].split()
    words[0], words[-1] = words[-1], words[0]
    return dict(item, name=" ".join(words), quantity=int(str(item["quantity"])[::-1]))


def customer(record):
    words = record["name"].lower().split()
    month, day, year = record["dayOfBirth"].split("-")
    return dict(
        record,
        name=words[-1].upper() + ", " + " ".join(words[:-1]).title(),
        dayOfBirth=f"{day}/{month}/{year}",
        userName="".join(w[0] for w in words[:-1]) + words[-1],
    )


def performance(record):
    scores = record["monthlyScores"]
    avg = sum(scores) / len(scores)
    rating = next(
        label
        for threshold, label in [
            (90, "Excellent"),
            (75, "Good"),
            (60, "Average"),
            (0, "Poor"),
        ]
        if avg >= threshold
    )
    return dict(record, avgScore=avg, rating=rating)


def student_email(record):
    words = record["name"].lower().split()
    local = words[-1] + "".join(w[0] for w in words[:-1])
    return dict(record, name=record["name"].title(), email=f"{local}@ptit.edu.vn")


def raise_salary(record):
    # The class has no birth date. The practice variant uses the hire year.
    hired = date.fromisoformat(record["hireDate"])
    return dict(
        record,
        name=record["name"].title(),
        salary=record["salary"] * (100 + digit_sum(hired.year)) / 100,
        hireDate=hired.strftime("%d/%m/%Y"),
    )


def isbn13(n):
    digits = f"978{n % 6}{(n * 7919321) % 100000000:08d}"
    check = -sum(int(d) * (1 if i % 2 == 0 else 3) for i, d in enumerate(digits)) % 10
    return digits + str(check)


def fix_book(record):
    first, last = record["author"].split()
    isbn = record["isbn"]
    return dict(
        record,
        title=record["title"].title(),
        author=f"{last}, {first}",
        isbn=f"{isbn[:3]}-{isbn[3]}-{isbn[4:6]}-{isbn[6:12]}-{isbn[12]}",
        publishDate=date.fromisoformat(record["publishDate"]).strftime("%m/%Y"),
    )


def generate(add):
    grades = [
        3.45,
        0.01,
        0.5,
        0.99,
        1.0,
        1.01,
        1.75,
        1.99,
        2.0,
        2.01,
        2.50,
        2.99,
        3.0,
        3.01,
        3.69,
        3.7,
        3.71,
        3.82,
        3.99,
        4.0,
    ]
    add(
        "1.4",
        1,
        "TCP.Student. Đặt gpaLetter theo ngưỡng gpa lớn hơn 3.7f, 3.0f, 2.0f, 1.0f, 0 tương ứng A, B, C, D, F. Chọn ngưỡng cao nhất thỏa mãn.",
        [dict(id=i, code=f"SV{i:03d}", gpa=grade) for i, grade in enumerate(grades, 1)],
        gpa,
        objectType="TCP.Student",
        epsilon=1e-5,
    )

    for section, number, cls in [("1.4", 2, "TCP.Laptop"), ("2.3", 4, "UDP.Product")]:
        items = []
        for i, (name, qty) in enumerate(STOCK, 1):
            key = (
                dict(id=i, code=f"L{i:03d}")
                if section == "1.4"
                else dict(id=f"P{i:03d}")
            )
            items.append(dict(key, name=name, quantity=qty))
        add(
            section,
            number,
            f"{cls}. Đổi chỗ từ đầu và cuối trong name. Đảo chữ số của quantity rồi đọc lại dưới dạng số nguyên.",
            items,
            fix_stock,
            objectType=cls,
        )

    prices = [
        123.75,
        0.99,
        1.0,
        9.98,
        10.99,
        100.5,
        902.99,
        450.0,
        8181.25,
        9999.99,
        25010.75,
        11200.95,
        88.45,
        22.999,
        80.01,
        90101.0,
        1500000.25,
        105.50,
        987654321.75,
        1000000000.0,
    ]
    add(
        "1.4",
        3,
        "TCP.Product. Gán discount bằng tổng chữ số của phần nguyên của price.",
        [
            dict(id=i, name=f"Monitor {i}", price=p, discount=0)
            for i, p in enumerate(prices, 1)
        ],
        lambda x: dict(x, discount=digit_sum(x["price"])),
        objectType="TCP.Product",
    )

    for section, number, cls in [
        ("1.4", 4, "TCP.Customer"),
        ("2.3", 3, "UDP.Customer"),
    ]:
        records = [
            dict(
                id=i if section == "1.4" else f"K{i:03d}",
                code=f"C{i:03d}",
                name=name,
                dayOfBirth=date.fromisoformat(day).strftime("%m-%d-%Y"),
            )
            for i, (name, day) in enumerate(zip(NAMES, DATES), 1)
        ]
        add(
            section,
            number,
            f"{cls}. Đổi name thành TEN, Ho Dem và dayOfBirth từ MM-dd-yyyy sang dd/MM/yyyy. userName là các chữ cái đầu của họ, đệm rồi tên, viết thường.",
            records,
            customer,
            objectType=cls,
        )

    streets = ["duong lang", "le loi", "dien bien phu", "tran hung dao", "nguyễn trãi"]
    addresses = [
        dict(
            id=i,
            code=f"A{i:03d}",
            addressLine=f"{i * i} {streets[i % 5]}",
            city=["Ha Noi", "Hue", "Da Nang", "Ho Chi Minh"][i % 4],
            postalCode=f"{(i * 37651) % 1000000:06d}",
        )
        for i in range(1, 21)
    ]
    add(
        "1.4",
        5,
        "TCP.Address. Viết hoa chữ cái đầu từng từ của addressLine. Chuyển postalCode sáu chữ số sang xxx-xxx, giữ số 0 đầu.",
        addresses,
        lambda x: dict(
            x,
            addressLine=x["addressLine"].title(),
            postalCode=x["postalCode"][:3] + "-" + x["postalCode"][3:],
        ),
        objectType="TCP.Address",
    )

    scores = [
        [82, 75, 89],
        [0],
        [100],
        [59],
        [60],
        [75],
        [90],
        [59, 60],
        [60, 61],
        [74, 75],
        [75, 76],
        [89, 90],
        [90, 91],
        [0, 100, 80],
        [100, 60, 65],
        [89, 89, 92],
        [48, 73, 80, 62, 90],
        [99, 100, 99],
        [90, 80, 70, 60, 50, 40, 30, 20, 10, 0, 100, 100],
        [51, 99, 73, 77, 86, 92],
    ]
    add(
        "1.4",
        6,
        "TCP.EmployeePerformance. Tính avgScore kiểu float từ monthlyScores. Gán rating lần lượt Excellent, Good, Average, Poor theo ngưỡng từ 90, từ 75, từ 60 hoặc dưới 60.",
        [
            dict(id=i, name=name.title(), monthlyScores=s, avgScore=0.0)
            for i, (name, s) in enumerate(zip(NAMES, scores), 1)
        ],
        performance,
        objectType="TCP.EmployeePerformance",
        epsilon=1e-5,
    )

    transactions = [
        [15.5, 22.25, -4.5],
        [],
        [0],
        [4.5],
        [-12.25],
        [88, -88],
        [3.5, 3.5],
        [20, 0, 9.75],
        [100, -200.5],
        [99.25, 0.75],
        [-8, -4, -1],
        [40000.25, 1000.5, 10],
        [0.25, 0.5, 0.75],
        [90, 40, -30],
        [500, -100, 0, -200],
        [5, 10, 15, 20, 25],
        [-1.75, 1.5],
        [4999.75, -1000.25],
        [1000000, 1, -1000000],
        list(range(12)),
    ]
    add(
        "1.4",
        7,
        'TCP.BankAccount. Gán balanceSummary dạng "Total Transactions: 33.25" bằng tổng có dấu của transactions theo Double.toString. Giữ nguyên balance.',
        [
            dict(
                accountId=i,
                accountHolder=name.title(),
                balance=5000.0 + i,
                transactions=list(map(float, values)),
            )
            for i, (name, values) in enumerate(zip(NAMES, transactions), 1)
        ],
        lambda x: dict(
            x, balanceSummary=f"Total Transactions: {sum(x['transactions'], 0.0)}"
        ),
        objectType="TCP.BankAccount",
    )

    add(
        "2.3",
        1,
        "UDP.Student. Chuẩn hóa từng từ của name. Tạo email gồm tên rồi chữ cái đầu của họ và đệm, viết thường, thêm @ptit.edu.vn. Gửi lại Student.",
        [dict(id=f"S{i:03d}", name=name) for i, name in enumerate(NAMES, 1)],
        student_email,
        objectType="UDP.Student",
    )

    add(
        "2.3",
        2,
        "UDP.Employee. Viết hoa đầu mỗi từ của name. Đổi hireDate từ yyyy-MM-dd sang dd/MM/yyyy. Tăng salary theo phần trăm bằng tổng chữ số của năm vào làm vì lớp thiếu năm sinh.",
        [
            dict(id=f"E{i:03d}", name=name, salary=i * 270.25 + 1500, hireDate=day)
            for i, (name, day) in enumerate(zip(NAMES, DATES), 1)
        ],
        raise_salary,
        objectType="UDP.Employee",
        epsilon=1e-5,
    )

    titles = [
        "the moon at noon",
        "networks",
        "green fields",
        "river and sea",
        "a long walk home",
    ]
    given = ["Eli", "Anna", "Jane", "Tom", "Ada"]
    family = ["Stone", "Lake", "Lee", "Smith"]
    add(
        "2.3",
        5,
        "UDP.Book. Viết hoa đầu từng từ của title. Đổi author từ First Last sang Last, First. Chia isbn thành nhóm 3-1-2-6-1 bằng dấu gạch ngang và chuyển publishDate từ yyyy-MM-dd sang MM/yyyy.",
        [
            dict(
                id=f"B{i:03d}",
                title=titles[i % 5],
                author=given[i % 5] + " " + family[i % 4],
                isbn=isbn13(i),
                publishDate=day,
            )
            for i, day in enumerate(DATES, 1)
        ],
        fix_book,
        objectType="UDP.Book",
    )
