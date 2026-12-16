# PTIT NetworkLab

Server Java chạy trên máy cá nhân để luyện viết client. Chọn một bài, chạy client trong IDE và đối chiếu `Input`, `Expected`, `Submitted` ở cửa sổ server hoặc trong `history.log`.

**[Tra 128 câu theo trang và số câu](NGAN-HANG.md)** của tài liệu 85 trang. Dự án tạo riêng 20 testcase có đáp án cho mỗi câu, tổng cộng **2.560 ca**. Server chỉ chạy trên `127.0.0.1`.

| Phần | Số câu | Số ca | Cách kết nối |
|---|---:|---:|---|
| TCP | 37 | 740 | Byte, Data, Character, Object |
| UDP | 24 | 480 | Data, Character, Object |
| RMI | 37 | 740 | Byte, Data, Character, Object |
| SOAP | 30 | 600 | Data, Character, Object qua WSDL |

[Danh mục toàn bộ](BAI-TAP.md) có 163 mã và 2.952 ca, bao gồm 35 mã bổ sung bên ngoài bảng trên. Một số mã luyện cùng dạng bài với bộ dữ liệu hoặc quy ước khác nhau.

## Bắt đầu

Cài JDK 21 và kiểm tra `java -version` cùng `javac -version`. Lần chạy đầu cần Internet để Maven Wrapper tải Maven và các thư viện. Trên Linux cần thêm `unzip` và `curl` hoặc `wget`.

```sh
git clone https://github.com/trungduc81/PTIT-NetworkLab.git
cd PTIT-NetworkLab
```

Nếu đã có bản sao, chạy `git pull --ff-only` trong thư mục dự án. Chọn bài trong [ngân hàng](NGAN-HANG.md), dùng đúng mã ghi ở cột **Mã chạy** cho cả server và client.

| Mục đích | Windows | macOS hoặc Linux |
|---|---|---|
| **Mở giao diện trực quan (không cần gõ CMD)** | Nhấp đúp `judge-ui.cmd` | `sh judge-ui.sh` |
| **Chấm tự động toàn bộ testcase (CLI)** | `.\judge.cmd C89DAB45 --source "D:\Java\Client.java"` | `sh judge.sh C89DAB45 --source "/path/Client.java"` |
| Mở menu tương tác Auto Judge | `.\judge.cmd` | `sh judge.sh` |
| Chạy riêng ca 1 của mục 1.1 câu 8 (thủ công) | `.\run.cmd C89DAB45 1` | `sh run.sh C89DAB45 1` |
| Luyện liên tiếp 20 ca của câu đó (thủ công) | `.\run.cmd C89DAB45 all` | `sh run.sh C89DAB45 all` |
| Đổi sang cổng cao (thủ công) | `.\run.cmd C89DAB45 all 2206` | `sh run.sh C89DAB45 all 2206` |

> **Mới · Giao diện Local Server (giống DB-PTIT) & Auto Judge CLI:**
> - **Nhấp đúp `judge-ui.cmd`** để mở giao diện web cục bộ: chỉ cần chọn bài trên web, rồi bấm **Run** trực tiếp trong **NetBeans / IntelliJ** — terminal IDE hiện output của bạn, còn giao diện web tự cập nhật realtime từng testcase đúng/sai (`#01..#20`), lịch sử nộp bài và chi tiết lỗi (giống DB-PTIT).
> - Nếu muốn chấm tự động toàn bộ 20 ca bằng 1 dòng lệnh, dùng `.\judge.cmd <MÃ_BÀI> --source <file.java>`. Xem chi tiết tại **[AUTO-JUDGE.md](AUTO-JUDGE.md)**.

Ví dụ với `C89DAB45`, mở socket TCP tới `127.0.0.1:806` khi server báo sẵn sàng. Gửi các byte UTF-8 của `SV01;C89DAB45` rồi `flush()`. Ca 1 trả về `8,4,2,10,5,6,1,3`. Tổng các số nguyên tố là `10`. Gửi các byte của chuỗi `10` rồi đóng socket. Dùng cổng 2206 ở client nếu đã đổi cổng trong lệnh chạy.

**Chế độ `all`** dành cho một người luyện lần lượt. Mỗi lần chạy client là một lượt lấy đề và nộp kết quả. Khi được `Accepted`, server chuyển sang ca tiếp theo. Nếu sai hoặc quá hạn, chạy lại client để thử lại chính ca đó. Qua ca cuối, server báo hoàn thành rồi quay về ca 1. Có thể viết vòng lặp trong client để chạy 20 lượt, mở kết nối mới cho từng lượt TCP. Với UDP, nên đợi server ghi nhận kết quả trước khi gửi yêu cầu tiếp theo.

## Chạy thử bằng client mẫu có sẵn

Mở hai terminal tại thư mục chứa `pom.xml`. Ở terminal đầu tiên, chọn lệnh theo hệ điều hành.

| Hệ điều hành | Khởi động server |
|---|---|
| Windows (PowerShell hoặc cmd) | `.\run.cmd 2Erk4uHa 1` |
| macOS hoặc Linux | `sh run.sh 2Erk4uHa 1` |

Khi thấy `TCP 127.0.0.1:2208`, chạy [client mẫu](src/Demo.java) ở terminal thứ hai.

```sh
java -cp target/classes Demo
```

Server sẽ ghi kết quả vào `history.log` và hiện nội dung tương tự bên dưới.

```text
2Erk4uHa #1 Accepted
Input     "abc.net, school.edu, lab.edu"
Expected  "school.edu, lab.edu"
Submitted "school.edu, lab.edu"
```

Dùng mã sinh viên tùy chọn, ví dụ `SV01`. Với bài này, dòng đầu client gửi là `SV01;2Erk4uHa`. Khi đã thử thành công, thay client mẫu bằng chương trình của bạn.

## Chọn bài và đọc kết quả

- Chạy `.\run.cmd` hoặc `sh run.sh` để liệt kê bài. Dùng số ca để luyện một đầu vào cố định, hoặc `all` để tiến dần qua từng ca. Mặc định là ca 1.
- Dùng Ctrl+C để dừng server rồi đổi mã hoặc số ca. Ví dụ, chọn `2Erk4uHa 3` để thử danh sách không có tên miền .edu.
- `Accepted` cho biết đáp án đúng ở ca hiện tại. Khi gặp `Wrong Answer`, so sánh cả dấu cách, dấu phân cách và thứ tự. Với `Protocol Error` hoặc `Timeout`, kiểm tra mã bài, định dạng và lúc gọi `flush()`.
- Muốn chạy ngoại tuyến sau lần biên dịch đầu, dùng `java -cp "target/classes;target/dependency/*" Lab 2Erk4uHa 1` trên Windows. Trên macOS/Linux, dùng `java -cp "target/classes:target/dependency/*" Lab 2Erk4uHa 1`.

## Ngân hàng đề · 1.1 TCP Byte Stream

Mỗi bài có 20 ca. Bấm vào mã để xem từng cặp `input` và `expected`. Câu 1 và câu 5 dùng lại hai bài DB-Lab và giữ thứ tự 12 ca cũ. Ví dụ ở câu 1 và 4 dùng chung mã, vì vậy hãy dùng mã trong bảng cho cả lệnh chạy server và chuỗi gửi từ client.

| Câu | Mã chạy | Cổng mặc định | Yêu cầu | Đáp án ca 1 |
|---|---|---:|---|---|
| 1 | [MzVo8JlW](cases/MzVo8JlW.json) | 2206 | Số lớn thứ hai phân biệt, lấy vị trí đầu tiên từ 0 | `20,5` |
| 2 | [C64967DD](cases/C64967DD.json) | 806 | Tính tổng các số ngăn cách bằng dấu gạch đứng | `27` |
| 3 | [10048F28](cases/10048F28.json) | 806 | Chuỗi con dài nhất không lặp ký tự, lấy đoạn đầu khi hòa | `abc;3` |
| 4 | [2B3A6510](cases/2B3A6510.json) | 806 | Dãy Collatz và số phần tử tính cả số đầu và số 1 | `7 22 11 34 17 52 26 13 40 20 10 5 16 8 4 2 1; 17` |
| 5 | [wGOKKH43](cases/wGOKKH43.json) | 2206 | Khoảng cách nhỏ nhất và cặp lớn nhất đạt nó | `1,19,20` |
| 6 | [A63D9404](cases/A63D9404.json) | 806 | Chẵn rồi lẻ, sắp tăng riêng từng nhóm | `[2, 4, 6, 8, 10];[1, 3, 7, 15]` |
| 7 | [76B68B3B](cases/76B68B3B.json) | 806 | Độ dài đoạn liên tiếp tăng nghiêm ngặt dài nhất | `4` |
| 8 | [C89DAB45](cases/C89DAB45.json) | 806 | Tổng các số nguyên tố | `10` |
| 9 | [D45EFA12](cases/D45EFA12.json) | 806 | Cặp có tổng gần nhất với trung bình toàn dãy | `5,15` |
| 10 | [E56FAB67](cases/E56FAB67.json) | 806 | Hai chỉ số của đoạn dài nhất có tổng chia hết cho 3 | `0,7` |

Để dùng cổng 806 như trong đề cho cả 10 câu, thêm `806` sau số ca. Ví dụ trên Windows, chạy `.\run.cmd MzVo8JlW 1 806` rồi gửi `SV01;MzVo8JlW` tới `127.0.0.1:806`. Nếu máy hạn chế quyền mở cổng thấp, chọn `2206` cho cả server và client.

Ở câu 4, bản luyện dùng đúng một khoảng trắng sau dấu `;` và kết thúc bằng số phần tử. Ở câu 7, ví dụ gốc ghi 4 dù đoạn đầu `5,10,20,25,50` đã có 5 số tăng liên tiếp. Bộ ca dùng các dãy khác, có cùng đáp án cho cả hai cách hiểu tăng liên tiếp và tăng có thể bỏ qua phần tử.

Ở câu 9, tổng của 5 và 15 đúng bằng trung bình 20. Ở câu 10, tổng của cả dãy bằng 36, chia hết cho 3, còn 22 trong ví dụ thì không. Hai ca đầu này dùng yêu cầu bằng lời để tính đáp án. Xem [bảng tra đầy đủ](NGAN-HANG.md) để biết quy ước về đồng hạng, vị trí và định dạng của từng câu.

## Quy ước bản luyện

Mỗi JSON trong `cases/` có `task`, `protocol`, `tests` và có thể có `meta` mô tả cách trao đổi. `input` và `expected` là dữ liệu logic. Server xử lý mã lượt, nén, chia frame và chuyển object khi chạy. Hãy giữ dấu cách, dấu phẩy cuối và thứ tự. Dữ liệu chấm của trường và khả năng dùng nguyên client với máy chủ thi chưa được xác minh.

Mục 1.1 dùng các mã trong bảng trên. Từ mục 1.2, mã luyện gồm `BANK`, hai chữ số chỉ mục và hai chữ số chỉ câu. Ví dụ `BANK1203` là mục 1.2 câu 3 và `BANK4310` là mục 4.3 câu 10. Các mã ví dụ trong tài liệu đôi khi bị trùng.

### TCP và UDP

Các cặp cổng có thể thay thế cho nhau là 806/2206, 807/2207, 808/2208 và 809/2209. Thêm cổng mong muốn sau số ca hoặc sau `all`, giữ nguyên mã bài. Cổng 2210 và 2211 dùng cho các bài bổ sung.

- Với TCP, gửi `studentCode;qCode` trước theo kiểu dữ liệu của bài. Giới hạn chờ đọc 5 giây. Xem kết quả ở server, đóng socket sau khi nộp.
- 806 và 2206 dùng byte UTF-8 thuần, mã bài dài 8 ký tự, không thêm xuống dòng. Gửi mã rồi `flush()`. Server gửi đầu vào và kết thúc chiều ghi, nên client có thể đọc hết bằng `socket.getInputStream().readAllBytes()`. Ghi đáp án trên cùng socket rồi `flush()` và `socket.shutdownOutput()` hoặc đóng socket để server thấy EOF.
- 807 và 2207 dùng `DataOutputStream.writeUTF` cho chuỗi mở đầu. Đọc và ghi theo thứ tự trong danh mục bằng `readInt/writeInt`, `readUTF/writeUTF` hoặc `readFloat/writeFloat`. Với `meta.dataIn = ints`, đọc số lượng n dạng int rồi đọc n số int.
- 808 và 2208 dùng UTF-8 theo dòng. Gửi newline và flush sau từng dòng. Mục 1.3 câu 2 và 3 cần nộp hai dòng, câu 6 cần đọc hai dòng. Giữ cả dòng rỗng.
- 809 và 2209 dùng ObjectOutputStream, flush header, tạo ObjectInputStream. Dùng writeObject cho chuỗi đầu và kết quả. Sao chép thư mục `src/TCP` hoặc `src/UDP` vào thư mục mã nguồn của client, giữ tên package và serialVersionUID.
- 2210 dùng một luồng GZIP mỗi chiều. Tạo GZIPOutputStream(out,true) để flush đồng bộ. Mỗi dòng kết thúc bằng LF. Gửi xong dòng đầu phải flush trước khi chờ đọc. Server kết thúc luồng nén sau khi gửi đầu vào.
- 2211 dùng 4 byte độ dài big endian theo số byte UTF-8 rồi payload, áp dụng cả thông điệp đầu và đáp án. Đọc đủ từng frame bằng vòng lặp. Server chia payload thành các lần ghi nhỏ.
- UDP 807/808/809 hoặc 2207/2208/2209 gửi `;studentCode;qCode` bằng UTF-8, giữ nguyên DatagramSocket. 807/2207 và 808/2208 nhận `requestId;input` rồi gửi `requestId;answer`. Nếu đáp án rỗng, vẫn gửi `requestId;`. 809/2209 nhận và trả 8 byte ID nối liền dữ liệu ObjectOutputStream. Mỗi lượt chờ 5 giây theo quy ước local.

### RMI và SOAP

- RMI dùng Registry 1099 và tên dịch vụ ở cột giao tiếp. Sao chép [package RMI](src/RMI) vào mã nguồn client. Mảng byte trong JSON dùng giá trị có dấu từ −128 đến 127. Byte và Data gọi requestData/submitData, Object gọi requestObject/submitObject, Character gọi requestCharacter/submitCharacter.
- SOAP 1.1 dùng http://127.0.0.1:2221/DataService?wsdl hoặc thay DataService bằng CharacterService hay ObjectService khi khởi động bài tương ứng. Sinh client từ WSDL đang chạy. Ví dụ Windows chạy `java -cp "target/dependency/*" com.sun.tools.ws.WsImport -keep -Xnocompile -p client.data http://127.0.0.1:2221/DataService?wsdl` trong thư mục dự án. Dùng package riêng cho từng dịch vụ, chẳng hạn `client.data`, `client.character` và `client.object`. Thêm `target/dependency/*.jar` vào classpath client. Các hàm nộp local trả AC/WA. Với SOAP và RMI hãy lấy đề trước mỗi lần nộp, dùng lại studentCode và qCode.
- Gọi đúng cặp phương thức lấy đề và nộp bài ở cột yêu cầu SOAP. WSDL dùng kiểu cụ thể cho từng loại dữ liệu. Ví dụ `BANK4109` gọi `getDataDouble`. Với ma trận, client sinh từ WSDL dùng `List<IntArray>` hoặc `List<StringArray>`. Tạo từng hàng bằng `IntArray row = new IntArray();` rồi thêm số bằng `row.getItem().addAll(List.of(2, 2, 7));`.
- Các ngày SOAP dùng UTC. Mục 4.3 câu 6, 8 và 10 lấy ngày 31/03/2026 làm hôm nay để đáp án cố định. Nếu đề chỉ cho mốc tương đối, dùng `LocalDate.of(2026, 3, 31)` trong lúc luyện.
- Các bài có trường `meta.epsilon` chấp nhận sai số tuyệt đối tối đa bằng giá trị đó khi so sánh số. Chuỗi vẫn được chấm chính xác từng ký tự. Với mã cũ `dFxfPTjT`, sai số của `finalPrice` cần dưới 0,000001.

## Thêm testcase

Mở [tệp JSON của bài mẫu](cases/2Erk4uHa.json), thêm một cặp `input` và `expected` vào cuối mảng `tests`, rồi khởi động server với số ca tương ứng. Với một mã bài mới, kiểm tra cả cách đọc ghi trong [Lab.java](src/Lab.java) và các phương thức dịch vụ liên quan.

Tùy chọn cho người muốn tái tạo dữ liệu từ đầu, chạy `python generate.py` với Python 3.10 trở lên tại thư mục gốc. Lệnh này **ghi đè các tệp JSON mặc định, BAI-TAP.md và NGAN-HANG.md**. Lưu các chỉnh sửa riêng trước khi chạy.

Dữ liệu luyện tập dựa trên các dạng bài đã khảo sát trên DB-Lab và ngân hàng đề. Đáp án tuân theo quy ước của từng bài trong danh mục.
