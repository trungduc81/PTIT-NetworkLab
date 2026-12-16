# PTIT NetworkLab

Server Java chạy trên máy cá nhân để luyện viết client. Chọn một bài và số testcase, chạy client trong IDE rồi xem `Input`, `Expected` và `Submitted` ở cửa sổ server. Mỗi lần chạy lại client sẽ nhận đúng bộ dữ liệu đã chọn.

**42 bài · 532 testcase** gồm 17 bài TCP, 6 bài UDP, 12 bài SOAP và 7 bài RMI. Xem [danh mục bài tập](BAI-TAP.md) để tra mã, cổng hoặc dịch vụ, số ca và yêu cầu xử lý.

## Chạy thử bài lọc tên miền .edu

Cài JDK 21 và kiểm tra `java -version` cùng `javac -version`. Lần chạy đầu cần Internet để Maven Wrapper tải Maven và các thư viện. Nếu dùng Linux, hãy cài thêm `unzip` và `curl` hoặc `wget`.

```sh
git clone https://github.com/trungduc81/PTIT-NetworkLab.git
cd PTIT-NetworkLab
```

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

- Chạy `.\run.cmd` hoặc `sh run.sh` để liệt kê bài. Cú pháp chung là `run.cmd <mã bài> <số ca>` trên Windows và `sh run.sh <mã bài> <số ca>` trên macOS/Linux. Mặc định là ca 1.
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

Để dùng cổng 806 như trong đề cho cả 7 câu, thêm `806` sau số ca. Ví dụ trên Windows, chạy `.\run.cmd MzVo8JlW 1 806` rồi gửi `SV01;MzVo8JlW` tới `127.0.0.1:806`. Nếu máy hạn chế quyền mở cổng thấp, chọn `2206` cho cả server và client.

Ở câu 4, bản luyện dùng đúng một khoảng trắng sau dấu `;` và kết thúc bằng số phần tử. Ở câu 7, ví dụ gốc ghi 4 dù đoạn đầu `5,10,20,25,50` đã có 5 số tăng liên tiếp. Bộ ca dùng các dãy khác, có cùng đáp án cho cả hai cách hiểu tăng liên tiếp và tăng có thể bỏ qua phần tử.

## Quy ước bản luyện

Mỗi JSON trong cases có task, protocol và danh sách tests. Input và expected biểu diễn dữ liệu logic. Địa chỉ là 127.0.0.1. Server xử lý mã lượt, nén, chia frame và chuyển object ở lúc chạy. Hãy giữ dấu cách, dấu phẩy cuối và thứ tự. Các lựa chọn về cách kết thúc thông điệp, namespace SOAP, cổng Registry và trường hợp đề mơ hồ dưới đây là quy ước local. Chưa kiểm tra khả năng dùng nguyên client với máy chủ thi.

- TCP gửi studentCode;qCode đầu tiên bằng kiểu của cổng. Giới hạn chờ đọc 5 giây. Xem kết quả ở server, đóng socket sau khi nộp.
- 806 và 2206 dùng byte UTF-8 thuần, mã bài dài 8 ký tự, không thêm xuống dòng. Gửi mã rồi `flush()`. Server gửi đầu vào và kết thúc chiều ghi, nên client có thể đọc hết bằng `socket.getInputStream().readAllBytes()`. Ghi đáp án trên cùng socket rồi `flush()` và `socket.shutdownOutput()` hoặc đóng socket để server thấy EOF.
- 2207 dùng DataOutputStream.writeUTF cho chuỗi mở đầu. Đọc và ghi bằng readInt/writeInt hoặc readUTF/writeUTF theo thứ tự trong BAI-TAP.md.
- 2208 dùng UTF-8 theo dòng. Gửi newline và flush sau từng dòng.
- 2209 dùng ObjectOutputStream, flush header, tạo ObjectInputStream. Dùng writeObject cho chuỗi đầu và kết quả. Thêm `src/TCP` hoặc `src/UDP` vào source root của client, giữ tên package.
- 2210 dùng một luồng GZIP mỗi chiều. Tạo GZIPOutputStream(out,true) để flush đồng bộ. Mỗi dòng kết thúc bằng LF. Gửi xong dòng đầu phải flush trước khi chờ đọc. Server kết thúc luồng nén sau khi gửi đầu vào.
- 2211 dùng 4 byte độ dài big endian theo số byte UTF-8 rồi payload, áp dụng cả thông điệp đầu và đáp án. Đọc đủ từng frame bằng vòng lặp. Server chia payload thành các lần ghi nhỏ.
- UDP 2207/2208/2209 gửi ;studentCode;qCode bằng UTF-8, giữ nguyên DatagramSocket. 2207 và 2208 nhận requestId;input rồi gửi requestId;answer. 2209 nhận và trả 8 byte ID nối liền dữ liệu ObjectOutputStream. Mỗi lượt chờ 5 giây theo quy ước local.
- RMI dùng Registry 1099 và tên dịch vụ ở cột giao tiếp. Dùng package src/RMI trong client. Byte và Data gọi requestData/submitData, Object gọi requestObject/submitObject, Character gọi requestCharacter/submitCharacter.
- SOAP 1.1 dùng http://127.0.0.1:2221/DataService?wsdl hoặc thay DataService bằng CharacterService hay ObjectService khi khởi động bài tương ứng. Sinh client từ WSDL đang chạy. Ví dụ Windows chạy `java -cp "target/dependency/*" com.sun.tools.ws.WsImport -keep -Xnocompile -p client http://127.0.0.1:2221/DataService?wsdl` trong thư mục dự án. Thêm target/dependency/*.jar vào classpath client. Các hàm nộp local trả AC/WA. Với SOAP và RMI hãy lấy đề trước mỗi lần nộp, dùng lại studentCode và qCode.
- Khi so sánh ProductY, sai số tuyệt đối của finalPrice dưới 0.000001 được chấp nhận. Các trường khác cần đúng. Với qhw0yEFk xem quy tắc riêng trong danh mục.

## Thêm testcase

Mở [tệp JSON của bài mẫu](cases/2Erk4uHa.json), thêm một cặp `input` và `expected` vào cuối mảng `tests`, rồi khởi động server với số ca tương ứng. Với một mã bài mới, kiểm tra cả cách đọc ghi trong [Lab.java](src/Lab.java) và các phương thức dịch vụ liên quan.

Tùy chọn cho người muốn tái tạo dữ liệu từ đầu, chạy `python generate.py` với Python 3.10 trở lên tại thư mục gốc. Lệnh này **ghi đè các tệp JSON mặc định và BAI-TAP.md**. Lưu các chỉnh sửa riêng trước khi chạy.

Dữ liệu luyện tập dựa trên các dạng bài đã khảo sát trên DB-Lab và ngân hàng đề. Đáp án tuân theo quy ước của từng bài trong danh mục.
