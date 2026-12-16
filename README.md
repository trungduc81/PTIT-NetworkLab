# PTIT NetworkLab

Server Java chạy trên máy cá nhân để luyện viết client. Chọn một bài và số testcase, chạy client trong IDE rồi xem `Input`, `Expected` và `Submitted` ở cửa sổ server. Mỗi lần chạy lại client sẽ nhận đúng bộ dữ liệu đã chọn.

**37 bài · 416 testcase tự sinh** gồm 12 bài TCP, 6 bài UDP, 12 bài SOAP và 7 bài RMI. Xem [danh mục bài tập](BAI-TAP.md) để tra mã, cổng hoặc dịch vụ, số ca và yêu cầu xử lý.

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

## Quy ước bản luyện

Mỗi JSON trong cases có task, protocol và danh sách tests. Input và expected biểu diễn dữ liệu logic. Địa chỉ là 127.0.0.1. Server xử lý mã lượt, nén, chia frame và chuyển object ở lúc chạy. Hãy giữ dấu cách, dấu phẩy cuối và thứ tự. Các lựa chọn về cách kết thúc thông điệp, namespace SOAP, cổng Registry và trường hợp đề mơ hồ dưới đây là quy ước local. Chưa kiểm tra khả năng dùng nguyên client với máy chủ thi.

- TCP gửi studentCode;qCode đầu tiên bằng kiểu của cổng. Giới hạn chờ đọc 5 giây. Xem kết quả ở server, đóng socket sau khi nộp.
- 2206 dùng byte UTF-8 thuần, mã bài dài 8 ký tự, không thêm xuống dòng. Bản luyện gửi dãy CSV ngắn trong một lần ghi. TCP có thể phân mảnh, đề không nêu dấu kết thúc đầu vào. Sau khi ghi đáp án hãy flush và shutdownOutput() hoặc đóng socket để server thấy EOF.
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

Tùy chọn cho người muốn tái tạo dữ liệu từ đầu, chạy `python generate.py` với Python 3.10 trở lên tại thư mục gốc. Lệnh này **ghi đè 37 tệp JSON mặc định và BAI-TAP.md**. Lưu các chỉnh sửa riêng trước khi chạy.

Dữ liệu được tạo cho mục đích luyện tập dựa trên các dạng bài đã khảo sát trên DB-Lab. Đáp án tuân theo quy ước của từng bài trong danh mục.
