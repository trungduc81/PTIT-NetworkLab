"""Generate the 14 sections and verify that every exercise is indexed exactly once."""

from pathlib import Path

from . import byte, objects, rminum, rmiother, soap, soap_objects, tcp, udp

# Section, name, local endpoint and the starting PDF page of each question.
SECTIONS = {
    "1.1": ("TCP Byte Stream", "TCP806", [4, 4, 4, 5, 5, 6, 6, 6, 7, 7]),
    "1.2": ("TCP Data Stream", "TCP807", [8, 8, 8, 9, 9, 9, 10, 10, 10, 11]),
    "1.3": ("TCP Character Stream", "TCP808", [11, 12, 12, 13, 13, 13, 14, 14, 15, 15]),
    "1.4": ("TCP Object Stream", "TCP809", [15, 16, 16, 17, 18, 18, 19]),
    "2.1": ("UDP Data", "UDP807", [20, 20, 20, 21, 21, 21, 22, 22, 23, 23]),
    "2.2": ("UDP Character", "UDP808", [24, 24, 24, 25, 25, 25, 26, 26, 27]),
    "2.3": ("UDP Object", "UDP809", [27, 28, 29, 30, 30]),
    "3.1": ("RMI Byte", "RMIByteService", [32, 33, 34, 34, 35, 36, 37, 38, 39, 40]),
    "3.2": ("RMI Data", "RMIDataService", [41, 42, 42, 43, 44, 45, 46, 47, 47, 48]),
    "3.3": (
        "RMI Character",
        "RMICharacterService",
        [49, 50, 51, 52, 53, 53, 54, 55, 56, 57],
    ),
    "3.4": ("RMI Object", "RMIObjectService", [58, 59, 61, 62, 64, 65, 66]),
    "4.1": ("SOAP Data", "DataService", [68, 68, 69, 69, 70, 70, 71, 71, 72, 72, 73]),
    "4.2": ("SOAP Character", "CharacterService", [73, 74, 74, 75, 75, 76, 77, 77, 78]),
    "4.3": ("SOAP Object", "ObjectService", [78, 79, 80, 80, 81, 81, 82, 82, 83, 83]),
}
BYTE_CODES = [
    "MzVo8JlW",
    "C64967DD",
    "10048F28",
    "2B3A6510",
    "wGOKKH43",
    "A63D9404",
    "76B68B3B",
    "C89DAB45",
    "D45EFA12",
    "E56FAB67",
]


def generate(save, records):
    registered = {("1.1", i): code for i, code in enumerate(BYTE_CODES[:7], 1)}

    def add(section, number, title, inputs, solve, **meta):
        position = section, number
        assert position not in registered, position
        code = (
            BYTE_CODES[number - 1]
            if section == "1.1"
            else f"BANK{section.replace('.', '')}{number:02d}"
        )
        assert code not in records, code
        if "methods" in meta:
            receive, submit = meta["methods"].split()
            title = f"{receive} → {submit}. {title}"
        save(code, SECTIONS[section][1], title, inputs, solve, **meta)
        registered[position] = code

    for module in (byte, tcp, objects, udp, rminum, rmiother, soap, soap_objects):
        module.generate(add)

    contents = [
        "# Ngân hàng bài tập theo trang",
        "",
        "Mỗi câu có 20 ca. Bấm vào mã để xem `input` và `expected`. Dùng đúng mã ở cả server và client. Cột trang chỉ nơi bắt đầu câu trong tài liệu 85 trang.",
        "",
        "Ví dụ trên Windows, chạy `.\\run.cmd C89DAB45 1` rồi gửi `SV01;C89DAB45` qua TCP byte đến `127.0.0.1:806`. Xem [hướng dẫn từng giao thức](README.md#quy-ước-bản-luyện).",
        "",
        "Các quy ước xử lý trường hợp mơ hồ nằm trong cột yêu cầu. Đề có ngày tương đối dùng mốc 31/03/2026 UTC. Bộ ca do dự án tự sinh.",
        "",
    ]
    for section, (label, _, _) in SECTIONS.items():
        anchor = section.replace(".", "") + "-" + label.lower().replace(" ", "-")
        contents.append(f"- [{section} {label}](#{anchor})")
    contents.append("")
    for sec, (name, _, pages) in SECTIONS.items():
        contents.extend(
            [
                f"## {sec} {name}",
                "",
                "| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |",
                "|---:|---:|---|---|---|",
            ]
        )
        for n, page in enumerate(pages, 1):
            code = registered.pop((sec, n))
            info = records[code]
            assert len(info["tests"]) == 20, code
            desc = markdown(info["task"])
            contents.append(
                f"| {n} | {page} | [{code}](cases/{code}.json) | {info['protocol']} | {desc} |"
            )
        contents.append("")
    assert not registered, registered
    Path("NGAN-HANG.md").write_text("\n".join(contents), encoding="utf8")


def markdown(s):
    return (
        s.replace("|", "&#124;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\n", " ")
    )
