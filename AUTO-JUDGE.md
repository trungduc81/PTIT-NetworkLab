# PTIT NetworkLab · Auto Judge

Hệ thống chấm bài lập trình mạng tự động trên máy cá nhân (Local Network Programming Judge) dành cho sinh viên PTIT.

Auto Judge giúp bạn **giữ nguyên 100% mã nguồn Java Client giống khi đi thi thật** (chỉ kết nối 1 lần, xử lý 1 lần, gửi kết quả và đóng kết nối), nhưng tự động biên dịch 1 lần và chạy toàn bộ testcase của bài tập thông qua **giao tiếp mạng thật trên `127.0.0.1`** (TCP, UDP, RMI, SOAP/WSDL).

> **Lưu ý bảo mật:** Mỗi testcase chạy client trong một JVM con riêng bằng `ProcessBuilder` nhằm cô lập biến `static`, quản lý timeout và dọn tiến trình. **JVM riêng KHÔNG phải sandbox bảo mật** — chỉ dùng Auto Judge cho mã nguồn do chính bạn viết hoặc mã nguồn đáng tin cậy.

---

## 1. Yêu cầu môi trường

- **Java JDK 21** (`java -version`, `javac -version`).
- Windows 10/11 (PowerShell / CMD) hoặc Linux / macOS.
- Lần chạy đầu cần Internet để Maven Wrapper tải thư viện vào `target/dependency/` (nếu bạn chưa từng chạy `run.cmd`). Các lần sau có thể chạy **hoàn toàn offline**.

---

## 1.5. Giao diện trực quan (Chấm 1 lượt 20 ca · Giống DB-PTIT)

Nếu bạn không muốn gõ lệnh CMD mà muốn **chạy 1 phát đủ 20 ca** và xem ngay **Số test đúng / Số test sai** giống DB-PTIT:

1. **Nhấp đúp `judge-ui.cmd`** trong thư mục `PTIT-NetworkLab` (Linux/macOS chạy `sh judge-ui.sh`). Trình duyệt tự mở tại `http://127.0.0.1:8765` (chạy offline, không hiện cửa sổ CMD đen).
2. **Chọn bài tập ở cột bên trái** (lọc `TCP`, `UDP`, `RMI`, `SOAP` hoặc gõ mã bài) và chọn file `Client.java` (chỉ cần chọn **1 lần**, tự nhớ).
3. Chọn 1 trong 3 cách chạy mượt nhất với NetBeans / IntelliJ:
   - **Cách nhanh nhất (⚡ Tự chấm khi bấm `Ctrl+S`):** Bật công tắc **"Tự chấm 20 ca khi bấm Ctrl+S trong IDE"** → mỗi lần bạn sửa code và nhấn `Ctrl+S` trong NetBeans/IntelliJ, hệ thống tự chạy 1 lượt đủ **20 testcase** (~4 giây) và cập nhật ngay **Tổng số test / Số test đúng / Số test sai / Điểm**, lưới 20 ca xanh-đỏ, chi tiết lỗi và cả `System.out` của Client.
   - **Bấm Run trong NetBeans / IntelliJ (Run Configuration gọi `judge.cmd`):** Terminal của IDE in bảng kết quả 20 ca **đồng thời** tự đẩy realtime lên giao diện web đang mở!
   - **Debug từng ca bằng breakpoint trong IDE:** Bấm **"Debug IDE từng ca"** để mở server lắng nghe trực tiếp nút Run của NetBeans/IntelliJ.

---

## 2. Cách sử dụng qua dòng lệnh (CLI)

Trên Windows dùng `.\judge.cmd`, trên Linux/macOS dùng `sh judge.sh`.

### 2.1. Chấm một file Java độc lập

```powershell
.\judge.cmd C89DAB45 --source "D:\Java\Client.java"
```

Hệ thống tự động:
1. Đọc đề và toàn bộ testcase của `C89DAB45` trong `cases/C89DAB45.json`.
2. Nhận diện giao thức (`TCP Byte Stream`), cổng mặc định (`806`).
3. Biên dịch `Client.java` **một lần duy nhất** bằng UTF-8 vào thư mục tạm riêng (không làm bẩn thư mục của bạn).
4. Khởi động Network Server, chờ sẵn sàng.
5. Chạy lần lượt từng testcase trong JVM độc lập, chấm qua mạng thật, hiển thị kết quả và lưu báo cáo.

### 2.2. Chấm file Java có khai báo `package`

Auto Judge tự nhận diện `package` và tên lớp chính từ file nguồn, hoặc bạn có thể chỉ định rõ `--main`:

```powershell
.\judge.cmd C89DAB45 --source "D:\Java\src\tcp\Bai08.java" --main tcp.Bai08
```

Nếu bài tập gồm nhiều file `.java` trong cùng thư mục nguồn:

```powershell
.\judge.cmd C89DAB45 --source-root "D:\Java\src" --main tcp.Bai08
```

### 2.3. Chấm chương trình đã biên dịch (NetBeans Ant / IntelliJ)

```powershell
.\judge.cmd C89DAB45 --classpath "D:\Project\build\classes" --main tcp.Bai08
```

### 2.4. Chấm project Maven đã biên dịch

```powershell
.\judge.cmd C89DAB45 --classpath "D:\Project\target\classes" --main tcp.Bai08
```

### 2.5. Thêm thư viện `.jar` bên ngoài

```powershell
.\judge.cmd C89DAB45 --source "D:\Java\Client.java" --lib "D:\Java\libs"
```

### 2.6. Chấm một testcase hoặc một khoảng testcase

```powershell
# Chỉ chấm testcase số 5
.\judge.cmd C89DAB45 --source "D:\Java\Client.java" --test 5

# Chấm từ testcase 5 đến 15
.\judge.cmd C89DAB45 --source "D:\Java\Client.java" --from 5 --to 15
```

### 2.7. Chỉ chạy lại các testcase bị sai ở lần chấm gần nhất

```powershell
.\judge.cmd C89DAB45 --source "D:\Java\Client.java" --failed-only
```

### 2.8. Đổi giới hạn thời gian (`--timeout`) và cổng (`--port`)

```powershell
# Đặt timeout 3000 ms cho mỗi testcase
.\judge.cmd C89DAB45 --source "D:\Java\Client.java" --timeout 3000

# Đổi cổng server sang 2206 (Client cũng phải kết nối cổng 2206)
.\judge.cmd C89DAB45 --source "D:\Java\Client.java" --port 2206
```

### 2.9. Chế độ menu tương tác

Chạy không truyền tham số:

```powershell
.\judge.cmd
```

Menu hỗ trợ: chấm tự động, chấm 1 testcase, chấm lại testcase sai, xem danh sách bài tập, tìm kiếm bài tập theo mã/giao thức/nội dung, xem lịch sử chấm bài. Hệ thống tự lưu đường dẫn client gần nhất vào `.judge-config.json` (đã nằm trong `.gitignore`).

### 2.10. Bảng tổng hợp tham số

| Tham số | Ý nghĩa |
|---|---|
| `--source <file.java>` | Biên dịch và chấm một file Java |
| `--source-root <dir>` | Biên dịch toàn bộ file `.java` trong thư mục nguồn |
| `--classpath <path>` | Dùng thư mục `.class` hoặc `.jar` đã biên dịch |
| `--lib <dir>` | Thêm toàn bộ `*.jar` trong thư mục vào classpath |
| `--main <pkg.Class>` | Tên Main Class đầy đủ (tự nhận diện khi dùng `--source`) |
| `--test <N>` | Chấm duy nhất testcase thứ `N` (bắt đầu từ 1) |
| `--from <A> --to <B>` | Chấm khoảng testcase từ `A` đến `B` |
| `--failed-only` | Chấm lại các testcase chưa `AC` ở phiên chấm gần nhất |
| `--timeout <ms>` | Giới hạn thời gian giao tiếp mỗi testcase (mặc định `5000`) |
| `--startup-timeout <ms>` | Thời gian chờ khởi động JVM bổ sung (hữu ích với RMI/SOAP) |
| `--port <port>` | Đổi cổng server (nhớ đổi cổng tương ứng trong Client) |
| `--no-color` | Tắt màu ANSI trên terminal |
| `--no-report` | Không ghi thư mục báo cáo `reports/` |
| `--rebuild` | Ép biên dịch lại mã nguồn server qua Maven trước khi chấm |
| `--help`, `-h` | Hiển thị hướng dẫn nhanh |

---

## 3. Hỗ trợ đầy đủ giao thức

Auto Judge tái sử dụng toàn bộ cơ chế giao tiếp của `PTIT-NetworkLab` với `TestContext` cô lập riêng cho từng testcase:

| Nhóm | Giao thức | Cổng mặc định | Ghi chú |
|---|---|---|---|
| **TCP** | Byte (`TCP806`/`TCP2206`), Data (`TCP807`/`TCP2207`), Character (`TCP808`/`TCP2208`), Object (`TCP809`/`TCP2209`), GZIP (`TCP2210`), NIO/Frame (`TCP2211`) | 806–809, 2206–2211 | Tự động cung cấp class model `TCP/*` cô lập khi cần; không lộ `Lab.class` |
| **UDP** | Data (`UDP807`/`UDP2207`), Character (`UDP808`/`UDP2208`), Object (`UDP809`/`UDP2209`) | 807–809, 2207–2209 | Sinh `requestId` riêng mỗi testcase, xóa trạng thái lượt cũ trước khi chuyển ca |
| **RMI** | `RMIByteService`, `RMIDataService`, `RMICharacterService`, `RMIObjectService` | 1099 | Khởi tạo Registry 1 lần cho cả phiên, cô lập session `request/submit` theo từng testcase |
| **SOAP** | `DataService`, `CharacterService`, `ObjectService` | 2221 | Khởi tạo Endpoint 1 lần cho cả phiên, tự gắn Jakarta XML WS (`target/dependency/*`) cho client JDK 21 |

> Với **Object Stream** và **RMI**, nếu project của bạn đã có sẵn package `TCP/`, `UDP/` hoặc `RMI/`, class của bạn luôn được ưu tiên trước. Nếu bạn chỉ viết 1 file `.java` độc lập, Auto Judge tự cung cấp bản `.class` cô lập của các lớp model/interface đó mà **không** đưa `Lab` hay dữ liệu đáp án vào classpath của client.

---

## 4. Hệ thống Verdict và thứ tự ưu tiên

| Verdict | Ý nghĩa |
|---|---|
| **AC (Accepted)** | Client giao tiếp đúng giao thức và trả về đáp án chính xác (tôn trọng `meta.epsilon` nếu có). |
| **WA (Wrong Answer)** | Client giao tiếp thành công nhưng đáp án sai. Có phân tích chi tiết vị trí ký tự đầu tiên khác nhau, gợi ý dấu cách/dấu phẩy/xuống dòng/hoa-thường/thứ tự, bảng sai từng thuộc tính với Object và từng chỉ số với mảng. |
| **TLE (Time Limit Exceeded)** | Client vượt quá `--timeout`. Judge đóng socket, dừng cây tiến trình con của testcase đó rồi chấm tiếp testcase sau. |
| **RE (Runtime Error)** | Client ném exception (như `ArithmeticException`, `NullPointerException`, ...) hoặc kết thúc với exit code khác 0 khi chưa nộp bài hợp lệ. |
| **CE (Compilation Error)** | Mã nguồn không biên dịch được. Hiển thị rõ tên file, số dòng và thông báo lỗi compiler; dừng phiên chấm. |
| **PE (Protocol Error)** | Vi phạm giao thức: sai định dạng header, sai mã câu hỏi, sai kiểu/class object, sai `requestId` UDP, gọi sai phương thức RMI/SOAP, nộp bài trước khi lấy đề, hoặc đóng kết nối trước khi gửi đáp án. |
| **NO_CONNECTION** | Client chạy xong bình thường (exit code 0) nhưng không kết nối tới server (ví dụ chỉ in kết quả ra `System.out`). |
| **INTERNAL_ERROR** | Lỗi từ phía hệ thống/server (ví dụ cổng đang bị tiến trình khác chiếm). |

**Quy tắc ưu tiên:**
1. Lỗi hệ thống (`INTERNAL_ERROR`) luôn tách biệt khỏi lỗi của sinh viên.
2. Vượt giới hạn thời gian → `TLE`.
3. Server phát hiện vi phạm giao thức rõ ràng (sai mã bài, sai phương thức RMI/SOAP, sai `requestId`, sai class) → `PE` (kể cả khi lỗi đó làm client văng `RemoteException`/`SOAPFaultException`).
4. Client crash (exit code ≠ 0) khi chưa có lượt nộp hợp lệ → `RE`.
5. Đã nộp bài hợp lệ và thoát bình thường → `AC` hoặc `WA`.
6. Đã kết nối/lấy đề nhưng đóng kết nối và thoát bình thường mà không nộp đáp án → `PE`.
7. Thoát bình thường mà chưa từng kết nối tới server → `NO_CONNECTION`.

---

## 5. Báo cáo kết quả & Lịch sử (`reports/`)

Sau mỗi phiên chấm, báo cáo được lưu vào thư mục không bao giờ ghi đè nhau:

```text
reports/
  C89DAB45/
    2026-12-16_16-53-10/
      summary.json   # Dữ liệu JSON đầy đủ (dùng cho --failed-only)
      report.html    # Báo cáo web trực quan, mở trực tiếp offline không cần CDN
      details.txt    # Bản text đầy đủ giống terminal (không mã màu ANSI)
```

Mở trực tiếp `report.html` bằng trình duyệt (Chrome/Edge/Firefox) để:
- Xem điểm số, thanh tiến trình, thống kê số ca theo từng verdict.
- Lọc nhanh theo `All`, `Accepted`, `Wrong Answer`, `Runtime Error`, `Timeout`, `Protocol Error`.
- Click vào từng testcase để xem `Input`, `Expected`, `Submitted`, phân tích khác biệt, `stdout` và `stderr`.

---

## 6. Tích hợp với NetBeans và IntelliJ IDEA

### Khác biệt giữa "Run Client" thông thường và "Run Auto Judge"

- **Run Client bình thường (Shift+F6 / Run Main):** IDE chỉ chạy chương trình Client của bạn **1 lần duy nhất**. Bạn phải tự bật server (`.\run.cmd ...`) ở cửa sổ khác và bấm Run lặp lại 20 lần.
- **Run cấu hình Auto Judge:** IDE gọi `judge.cmd` chỉ vào thư mục `.class` (hoặc file `.java` đang mở) của bạn. Auto Judge tự khởi động server, chạy client qua đủ 20 testcase, in bảng kết quả ngay trong cửa sổ Output/Run của IDE và xuất `report.html`.

### A. NetBeans · Java Ant Project

1. Xác định thư mục output của Ant project: mặc định là `<Thư_mục_Project>\build\classes`.
   - Đảm bảo **Project Properties → Build → Compiling → Compile on Save** đang bật (hoặc bấm `Build Project / F11` trước khi chấm).
2. Xác định tên Main Class đầy đủ theo khai báo `package`, ví dụ file `src/tcp/Bai08.java` có `package tcp;` → Main Class là `tcp.Bai08`.
3. Chạy từ terminal (hoặc Terminal tích hợp trong NetBeans: **Window → IDE Tools → Terminal**):

```powershell
D:\path\to\PTIT-NetworkLab\judge.cmd C89DAB45 --classpath "D:\NetBeansProjects\LTM\build\classes" --main tcp.Bai08
```

> **Mẹo bấm 1 nút trong NetBeans (Ant):** Mở `build.xml` của project bài tập, thêm một Ant target gọi `judge.cmd`, sau đó chuột phải vào `build.xml` → **Run Target → auto-judge**:
> ```xml
> <target name="auto-judge" depends="compile">
>   <exec executable="cmd" dir="D:\path\to\PTIT-NetworkLab">
>     <arg value="/c"/>
>     <arg value="judge.cmd"/>
>     <arg value="C89DAB45"/>
>     <arg value="--classpath"/>
>     <arg value="${basedir}\build\classes"/>
>     <arg value="--main"/>
>     <arg value="tcp.Bai08"/>
>   </exec>
> </target>
> ```

### B. NetBeans · Maven Project

1. Thư mục class sau khi biên dịch là `<Thư_mục_Project>\target\classes`.
2. Nếu bài dùng **SOAP (WSDL)**, thêm dependency Jakarta XML WS vào `pom.xml` của project sinh viên (hoặc dùng `--lib` trỏ tới `PTIT-NetworkLab\target\dependency`):
   ```xml
   <dependency>
     <groupId>com.sun.xml.ws</groupId>
     <artifactId>jaxws-rt</artifactId>
     <version>4.0.3</version>
   </dependency>
   ```
3. Build project (`F11`) rồi chạy:

```powershell
D:\path\to\PTIT-NetworkLab\judge.cmd C89DAB45 --classpath "D:\NetBeansProjects\LTM-Maven\target\classes" --main tcp.Bai08
```

### C. IntelliJ IDEA

#### Cách 1: Cấu hình External Tools (chấm nhanh file `.java` đang mở)

1. Mở **Settings (Ctrl+Alt+S) → Tools → External Tools → `+`**.
2. Điền thông tin:
   - **Name:** `PTIT Auto Judge`
   - **Program:** `D:\path\to\PTIT-NetworkLab\judge.cmd`
   - **Arguments:** `$Prompt$ --source "$FilePath$"`
   - **Working directory:** `D:\path\to\PTIT-NetworkLab`
3. Nhấn **OK**.
4. Khi đang mở bất kỳ file client nào, chuột phải vào editor → **External Tools → PTIT Auto Judge**, nhập mã bài (ví dụ `C89DAB45`) → IntelliJ tự chạy toàn bộ testcase và hiện kết quả ngay trong pane Run!

#### Cách 2: Tạo Shell Script / Application Run Configuration (1 nút bấm cho project có package)

1. Xác định thư mục output của IntelliJ:
   - Project thường: `<Project>\out\production\<ModuleName>`
   - Project Maven: `<Project>\target\classes`
2. Vào **Run → Edit Configurations → `+` → Shell Script** (hoặc **Application**):
   - **Execute:** `Script text`
   - **Script text:**
     ```cmd
     D:\path\to\PTIT-NetworkLab\judge.cmd C89DAB45 --classpath "$ProjectFileDir$\out\production\LTM" --main tcp.Bai08
     ```
   - Ở mục **Before launch**, nhấn `+` → **Build** để IntelliJ luôn tự biên dịch code mới nhất trước khi chấm.
3. Chọn cấu hình này trên thanh công cụ và bấm **Run (Shift+F10)** mỗi lần sửa code!

---

## 7. Thử nghiệm nhanh bằng Client mẫu (`examples/`)

Dự án cung cấp sẵn các client mẫu độc lập để bạn kiểm tra nhanh từng giao thức và từng loại lỗi:

```powershell
# TCP Byte Stream (AC 20/20)
.\judge.cmd C89DAB45 --source examples\tcp\PrimeSumClient.java

# Kiểm tra các loại verdict lỗi
.\judge.cmd C89DAB45 --source examples\tcp\WrongAnswerClient.java
.\judge.cmd C89DAB45 --source examples\tcp\RuntimeErrorClient.java --test 1
.\judge.cmd C89DAB45 --source examples\tcp\TimeoutClient.java --test 1 --timeout 2000
.\judge.cmd C89DAB45 --source examples\tcp\NoConnectionClient.java --test 1
.\judge.cmd C89DAB45 --source examples\tcp\WrongCodeClient.java --test 1
.\judge.cmd C89DAB45 --source examples\tcp\CloseEarlyClient.java --test 1

# TCP Data / Character / Object / GZIP / NIO Frame
.\judge.cmd BANK1201 --source examples\tcp\DataStreamClient.java
.\judge.cmd BANK1301 --source examples\tcp\CharacterStreamClient.java
.\judge.cmd BANK1401 --source examples\tcp\ObjectStreamClient.java
.\judge.cmd 1rsBqGCK --source examples\tcp\GzipStreamClient.java
.\judge.cmd SvjNDZXg --source examples\tcp\NioFrameClient.java

# UDP Data / Character / Object
.\judge.cmd BANK2101 --source examples\udp\UdpDataClient.java
.\judge.cmd BANK2201 --source examples\udp\UdpCharacterClient.java
.\judge.cmd BANK2301 --source examples\udp\UdpObjectClient.java

# RMI Byte / Data / Character / Object
.\judge.cmd BANK3101 --source examples\rmi\RmiByteClient.java
.\judge.cmd BANK3201 --source examples\rmi\RmiDataClient.java
.\judge.cmd BANK3301 --source examples\rmi\RmiCharacterClient.java
.\judge.cmd BANK3401 --source examples\rmi\RmiObjectClient.java

# SOAP Data / Character / Object
.\judge.cmd BANK4101 --source examples\soap\SoapDataClient.java
.\judge.cmd BANK4201 --source examples\soap\SoapCharacterClient.java
.\judge.cmd BANK4301 --source examples\soap\SoapObjectClient.java
```

---

## 8. Chạy bộ kiểm thử tự động (`tests/`)

```powershell
javac -encoding UTF-8 --release 21 -d target/test-classes -cp "target/classes;target/dependency/*" tests/AutoJudgeTestSuite.java
java "-Dfile.encoding=UTF-8" -cp "target/test-classes;target/classes;target/dependency/*" AutoJudgeTestSuite
```
