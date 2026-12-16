"""ObjectService fixtures. Dates are midnight UTC and the reference date is fixed."""

import random
from collections import Counter
from datetime import date, timedelta

TODAY = date(2026, 3, 31)


def stamp(day):
    return day.isoformat() + "T00:00:00Z"


def relative(days):
    return stamp(TODAY + timedelta(days=days))


def workdays(employee):
    start = date.fromisoformat(employee["startDate"][:10])
    end = date.fromisoformat(employee["endDate"][:10])
    days = sum(
        (start + timedelta(days=i)).weekday() < 5 for i in range((end - start).days + 1)
    )
    return dict(employee, workingDays=days)


def groups(students):
    result = [[], [], [], []]
    for s in students:
        group = sum(s["score"] < threshold for threshold in (8, 6.5, 5))
        result[group].append(s["name"])
    return result


def biggest_customer(orders):
    total = Counter()
    for item in orders:
        total[item["customerId"]] += item["amount"]
    winner = max(total, key=total.get)
    return [item for item in orders if item["customerId"] == winner]


def leaders(students):
    high = {}
    for s in students:
        subject = s["subject"]
        high[subject] = max(high.get(subject, 0), s["score"])
    return [s for s in students if s["score"] == high[s["subject"]]]


def generate(add):
    rng = random.Random(4300)
    names = ["An", "Mai", "Kiên", "Linh", "Nam", "Vy", "Đạt", "Huy", "Yến", "Bình"]

    def exercise(n, kind, title, inputs, solve, submit=None, **meta):
        add(
            "4.3",
            n,
            title,
            list(inputs),
            solve,
            methods=f"request{kind} submit{submit or kind}",
            **meta,
        )

    prices = [(100, 10, 5), (0, 10, 50), (99.5, 0, 0), (80, 15, 100), (15.75, 7.5, 2.5)]
    prices += [
        (rng.randrange(1, 2000) / 4, rng.choice([0, 5, 8, 10, 12]), rng.randrange(51))
        for _ in range(15)
    ]
    exercise(
        1,
        "ProductY",
        "Tính finalPrice = price × (1 + taxRate/100) × (1 − discount/100).",
        (
            dict(name=f"P{i}", price=p, taxRate=t, discount=d, finalPrice=0)
            for i, (p, t, d) in enumerate(prices)
        ),
        lambda x: dict(
            x,
            finalPrice=round(
                x["price"] * (1 + x["taxRate"] / 100) * (1 - x["discount"] / 100), 8
            ),
        ),
        epsilon=1e-6,
    )

    periods = [
        (date(2023, 9, 1), 6),
        (date(2024, 2, 29), 0),
        (date(2024, 6, 1), 1),
        (date(2024, 6, 2), 0),
        (date(2024, 12, 30), 5),
        (date(2024, 2, 27), 4),
    ]
    periods += [
        (date(2025, 1, 1) + timedelta(days=i), d)
        for i, d in enumerate([0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 14, 29, 60, 365])
    ]
    exercise(
        2,
        "Employee",
        "Tính workingDays từ startDate đến endDate, tính cả hai đầu và bỏ thứ Bảy, Chủ nhật.",
        (
            dict(
                startDate=stamp(start),
                endDate=stamp(start + timedelta(days=length)),
                workingDays=0,
            )
            for start, length in periods
        ),
        workdays,
    )

    # Short lists include boundary cases. Later lists include shuffled ties.
    def lists(build):
        for k in range(20):
            rows = [build(k, i) for i in range(1 + k % 10)]
            if k >= 10:
                rng.shuffle(rows)
            yield rows

    exercise(
        3,
        "ListEmployeeY",
        "Sắp xếp ổn định theo startDate tăng dần.",
        lists(
            lambda k, i: dict(
                name=names[(i + k) % 10], startDate=relative(-k - 30 * (i % 4))
            )
        ),
        lambda rows: sorted(rows, key=lambda r: r["startDate"]),
    )
    scores = [8, 6.5, 5, 4.99, 0, 10, 7.99, 6.49, 9.5, 2]
    exercise(
        4,
        "ListStudent",
        "Gửi 4 nhóm tên A, B, C, D theo thứ tự đó, giữ thứ tự gốc trong mỗi nhóm, kể cả nhóm rỗng. Ngưỡng dưới lần lượt là 8, 6.5, 5, 0.",
        lists(
            lambda k, i: dict(
                name=names[(k + i) % 10], score=scores[(k // 10 + i) % 10]
            )
        ),
        groups,
        submit="StudentGroups",
    )
    orders = list(
        lists(
            lambda k, i: dict(
                customerId=f"C{k}-{i % 3}",
                amount=rng.randrange(1, 1200) / 4,
                status=["completed", "pending", "canceled"][(i + k) % 3],
            )
        )
    )
    orders[2][0]["amount"] = orders[2][1]["amount"] = 500
    exercise(
        5,
        "ListOrder",
        "Giữ đơn hàng của khách có tổng amount cao nhất, tính mọi trạng thái. Hòa thì chọn khách xuất hiện trước. Giữ thứ tự gốc.",
        orders,
        biggest_customer,
    )
    exercise(
        6,
        "ListOrderY",
        "Giữ đơn pending hoặc processing trong khoảng từ 30 ngày trước đến hết 31/03/2026, tính cả hai mốc.",
        lists(
            lambda k, i: dict(
                orderId=f"O{k}-{i}",
                customerId=f"C{i % 3}",
                status=["pending", "processing", "completed"][(k + i) % 3],
                orderDate=relative([0, -30, -31, -1, -29, 1, -15, -60, -3, -10][i]),
            )
        ),
        lambda rows: [
            x
            for x in rows
            if x["status"] in ("pending", "processing")
            and relative(-30) <= x["orderDate"] <= relative(0)
        ],
    )
    exercise(
        7,
        "ListStudentY",
        "Giữ người đạt điểm cao nhất từng môn, giữ cả đồng hạng theo thứ tự gốc.",
        lists(
            lambda k, i: dict(
                studentId=f"S{k}-{i}",
                name=names[i],
                subject=["Java", "SQL", "OS"][(k + i) % 3],
                score=[8, 9, 5, 8, 5, 10, 7, 9, 9.5, 6][i],
            )
        ),
        leaders,
    )
    exercise(
        8,
        "ListProject",
        "Giữ dự án hoàn thành từ 80% với dueDate từ 31/03/2026 đến 15/04/2026, tính cả hai mốc.",
        lists(
            lambda k, i: dict(
                projectId=f"P{k}-{i}",
                projectName=f"Lab {i}",
                completionPercentage=[80, 79.99, 100, 85, 60][(k + i) % 5],
                dueDate=relative([0, 15, 16, -1, 1, 7, 14, -5, 30, 3][i]),
            )
        ),
        lambda rows: [
            x
            for x in rows
            if x["completionPercentage"] >= 80
            and relative(0) <= x["dueDate"] <= relative(15)
        ],
    )
    exercise(
        9,
        "ListCustomer",
        "Lọc khách ở mọi địa điểm theo totalSpent > 5000 và purchaseCount ≥ 5. Giữ thứ tự gốc.",
        lists(
            lambda k, i: dict(
                customerId=f"C{k}-{i}",
                location=["HN", "HCM", "DN"][i % 3],
                totalSpent=[5000, 5000.5, 4999, 7000][(i + k) % 4],
                purchaseCount=[4, 5, 6, 8, 1][(i + k) % 5],
            )
        ),
        lambda rows: [
            x for x in rows if x["totalSpent"] > 5000 and x["purchaseCount"] >= 5
        ],
    )
    exercise(
        10,
        "ListCustomerY",
        "Tại 31/03/2026, giữ khách có ngày giao dịch cuối trước 30/09/2025 (trừ 6 tháng lịch).",
        lists(
            lambda k, i: dict(
                customerId=f"C{k}-{i}",
                lastTransactionDate=stamp(
                    date(2025, 9, 30)
                    + timedelta(
                        days=[0, -1, 1, 5, -5, 100, -100, 2, -2, -365][(k + i) % 10]
                    )
                ),
            )
        ),
        lambda rows: [
            x for x in rows if x["lastTransactionDate"] < stamp(date(2025, 9, 30))
        ],
    )
