# Ngân hàng bài tập theo trang

Mỗi câu có 20 ca. Bấm vào mã để xem `input` và `expected`. Dùng đúng mã ở cả server và client. Cột trang chỉ nơi bắt đầu câu trong tài liệu 85 trang.

Ví dụ trên Windows, chạy `.\run.cmd C89DAB45 1` rồi gửi `SV01;C89DAB45` qua TCP byte đến `127.0.0.1:806`. Xem [hướng dẫn từng giao thức](README.md#quy-ước-bản-luyện).

Các quy ước xử lý trường hợp mơ hồ nằm trong cột yêu cầu. Đề có ngày tương đối dùng mốc 31/03/2026 UTC. Bộ ca do dự án tự sinh.

- [1.1 TCP Byte Stream](#11-tcp-byte-stream)
- [1.2 TCP Data Stream](#12-tcp-data-stream)
- [1.3 TCP Character Stream](#13-tcp-character-stream)
- [1.4 TCP Object Stream](#14-tcp-object-stream)
- [2.1 UDP Data](#21-udp-data)
- [2.2 UDP Character](#22-udp-character)
- [2.3 UDP Object](#23-udp-object)
- [3.1 RMI Byte](#31-rmi-byte)
- [3.2 RMI Data](#32-rmi-data)
- [3.3 RMI Character](#33-rmi-character)
- [3.4 RMI Object](#34-rmi-object)
- [4.1 SOAP Data](#41-soap-data)
- [4.2 SOAP Character](#42-soap-character)
- [4.3 SOAP Object](#43-soap-object)

## 1.1 TCP Byte Stream

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 4 | [MzVo8JlW](cases/MzVo8JlW.json) | TCP2206 | Dãy CSV. Trả số lớn thứ hai phân biệt và vị trí đầu tiên từ 0, dạng số,vị trí. |
| 2 | 4 | [C64967DD](cases/C64967DD.json) | TCP806 | Cộng các số nguyên ngăn cách bằng dấu &#124;. Gửi tổng ở dạng thập phân. |
| 3 | 4 | [10048F28](cases/10048F28.json) | TCP806 | Chuỗi con liên tiếp dài nhất không lặp ký tự, phân biệt hoa thường. Chọn đoạn đầu tiên nếu hòa. Gửi chuỗi;độ dài. |
| 4 | 5 | [2B3A6510](cases/2B3A6510.json) | TCP806 | Dãy Collatz, 1 ≤ n &lt; 400. Chẵn chia 2, lẻ nhân 3 cộng 1, dừng ở 1. Gửi các số cách nhau một khoảng trắng rồi dấu chấm phẩy, một khoảng trắng và số phần tử kể cả n và 1. |
| 5 | 5 | [wGOKKH43](cases/wGOKKH43.json) | TCP2206 | Dãy CSV. Trả khoảng cách nhỏ nhất và cặp tăng dần lớn nhất đạt nó, dạng d,x,y. Hai phần tử trùng nhau có khoảng cách 0. |
| 6 | 6 | [A63D9404](cases/A63D9404.json) | TCP806 | Dãy CSV. Tách chẵn và lẻ, sắp tăng từng nhóm, giữ phần tử trùng. Gửi dạng [2, 4];[1, 3], nhóm rỗng là []. |
| 7 | 6 | [76B68B3B](cases/76B68B3B.json) | TCP806 | Dãy CSV. Gửi số phần tử của đoạn liên tiếp tăng nghiêm ngặt dài nhất. |
| 8 | 6 | [C89DAB45](cases/C89DAB45.json) | TCP806 | Cộng các số nguyên tố trong dãy CSV, tính cả lần lặp. Gửi 0 nếu không có. |
| 9 | 7 | [D45EFA12](cases/D45EFA12.json) | TCP806 | Dãy CSV. Chọn hai vị trí khác nhau có tổng gần trung bình toàn dãy nhất. Gửi hai giá trị tăng dần dạng a,b. Nếu hòa lấy cặp nhỏ nhất theo thứ tự từ điển. |
| 10 | 7 | [E56FAB67](cases/E56FAB67.json) | TCP806 | Dãy CSV. Tìm đoạn liên tiếp dài nhất có tổng chia hết cho 3. Gửi chỉ số đầu,cuối từ 0, lấy đoạn đầu tiên nếu hòa. Không có đoạn nào thì gửi -1,-1. |

## 1.2 TCP Data Stream

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 8 | [BANK1201](cases/BANK1201.json) | TCP807 | Nhận hai int. Gửi hai int theo thứ tự tổng rồi tích. |
| 2 | 8 | [BANK1202](cases/BANK1202.json) | TCP807 | Nhận hai int dương. Gửi bốn int lần lượt là ƯCLN, BCNN, tổng, tích. |
| 3 | 8 | [BANK1203](cases/BANK1203.json) | TCP807 | Nhận int không âm. Gửi một UTF dạng nhị phân;thập lục phân, dùng A–F in hoa. |
| 4 | 9 | [BANK1204](cases/BANK1204.json) | TCP807 | Nhận UTF rồi int s. Theo ví dụ A → D khi s = 3, dịch vòng tiến s trên A–Z và a–z, giữ ký tự khác. Gửi UTF. |
| 5 | 9 | [BANK1205](cases/BANK1205.json) | TCP807 | Nhận int n rồi n int. Gửi tổng (int), trung bình và phương sai tổng thể chia n (hai float). |
| 6 | 9 | [BANK1206](cases/BANK1206.json) | TCP807 | Nhận int n rồi n int là các mặt xúc xắc. Gửi sáu float bằng tần suất tương đối lần lượt của mặt 1 đến 6. |
| 7 | 10 | [BANK1207](cases/BANK1207.json) | TCP807 | Nhận int không âm. Gửi UTF biểu diễn nhị phân. |
| 8 | 10 | [BANK1208](cases/BANK1208.json) | TCP807 | Nhận int không âm. Gửi hai UTF lần lượt là bát phân và thập lục phân, dùng A–F in hoa. |
| 9 | 10 | [BANK1209](cases/BANK1209.json) | TCP807 | Nhận UTF chứa CSV số nguyên. Gửi UTF dãy con tăng nghiêm ngặt dài nhất (có thể bỏ phần tử, CSV), rồi int độ dài. Hòa thì ưu tiên chỉ số nhỏ hơn từ cuối dãy về đầu. |
| 10 | 11 | [BANK1210](cases/BANK1210.json) | TCP807 | Nhận int k rồi UTF chứa CSV số nguyên. Xoay phải k bước, gửi CSV bằng UTF. |

## 1.3 TCP Character Stream

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 11 | [BANK1301](cases/BANK1301.json) | TCP808 | Nhận danh sách tên miền. Lọc đúng đuôi .edu, giữ thứ tự và trùng lặp. Nối bằng dấu phẩy và một khoảng trắng, gửi dòng rỗng nếu thiếu. |
| 2 | 12 | [BANK1302](cases/BANK1302.json) | TCP808 | Gửi hai dòng gồm từ dài nhất đầu tiên và vị trí bắt đầu tính từ 0 trong dòng gốc. Tách từ theo khoảng trắng. |
| 3 | 12 | [BANK1303](cases/BANK1303.json) | TCP808 | Gửi hai dòng lần lượt gồm chữ và số ASCII, rồi các ký tự khác (kể cả khoảng trắng). Giữ thứ tự, gửi cả dòng rỗng. |
| 4 | 13 | [BANK1304](cases/BANK1304.json) | TCP808 | Chỉ giữ các chữ cái ASCII. Mỗi chữ lấy lần đầu, phân biệt hoa thường và giữ thứ tự. |
| 5 | 13 | [BANK1305](cases/BANK1305.json) | TCP808 | Liệt kê chữ và số lặp, phân biệt hoa thường, theo lần đầu xuất hiện. Gửi dạng a:2,X:3, có dấu phẩy cuối. Gửi dòng rỗng nếu thiếu. |
| 6 | 13 | [BANK1306](cases/BANK1306.json) | TCP808 | Nhận hai dòng. Xóa khỏi dòng đầu mọi ký tự có trong dòng sau, phân biệt hoa thường. Gửi một dòng giữ nguyên thứ tự còn lại. |
| 7 | 14 | [BANK1307](cases/BANK1307.json) | TCP808 | Sắp từ tăng theo String.compareTo, phân biệt hoa thường. Nối bằng một khoảng trắng. |
| 8 | 14 | [BANK1308](cases/BANK1308.json) | TCP808 | Chia từ theo độ dài dưới 4, từ 4 đến 7, trên 7. Giữ thứ tự trong nhóm. Gửi dạng [a, is],[word],[practice], nhóm rỗng là []. |
| 9 | 15 | [BANK1309](cases/BANK1309.json) | TCP808 | Đảo ký tự của từng từ, giữ thứ tự các từ. Giữa các từ có một khoảng trắng. |
| 10 | 15 | [BANK1310](cases/BANK1310.json) | TCP808 | Lọc từ chứa ít nhất hai nguyên âm a e i o u, kể cả lặp, không phân biệt hoa thường. Giữ thứ tự, nối bằng phẩy và một khoảng trắng. Gửi dòng rỗng nếu thiếu. |

## 1.4 TCP Object Stream

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 15 | [BANK1401](cases/BANK1401.json) | TCP809 | TCP.Student. Đặt gpaLetter theo ngưỡng gpa lớn hơn 3.7f, 3.0f, 2.0f, 1.0f, 0 tương ứng A, B, C, D, F. Chọn ngưỡng cao nhất thỏa mãn. |
| 2 | 16 | [BANK1402](cases/BANK1402.json) | TCP809 | TCP.Laptop. Đổi chỗ từ đầu và cuối trong name. Đảo chữ số của quantity rồi đọc lại dưới dạng số nguyên. |
| 3 | 16 | [BANK1403](cases/BANK1403.json) | TCP809 | TCP.Product. Gán discount bằng tổng chữ số của phần nguyên của price. |
| 4 | 17 | [BANK1404](cases/BANK1404.json) | TCP809 | TCP.Customer. Đổi name thành TEN, Ho Dem và dayOfBirth từ MM-dd-yyyy sang dd/MM/yyyy. userName là các chữ cái đầu của họ, đệm rồi tên, viết thường. |
| 5 | 18 | [BANK1405](cases/BANK1405.json) | TCP809 | TCP.Address. Viết hoa chữ cái đầu từng từ của addressLine. Chuyển postalCode sáu chữ số sang xxx-xxx, giữ số 0 đầu. |
| 6 | 18 | [BANK1406](cases/BANK1406.json) | TCP809 | TCP.EmployeePerformance. Tính avgScore kiểu float từ monthlyScores. Gán rating lần lượt Excellent, Good, Average, Poor theo ngưỡng từ 90, từ 75, từ 60 hoặc dưới 60. |
| 7 | 19 | [BANK1407](cases/BANK1407.json) | TCP809 | TCP.BankAccount. Gán balanceSummary dạng "Total Transactions: 33.25" bằng tổng có dấu của transactions theo Double.toString. Giữ nguyên balance. |

## 2.1 UDP Data

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 20 | [BANK2101](cases/BANK2101.json) | UDP807 | Nhận n;CSV với 1 ≤ n &lt; 100 và các số khác nhau thuộc 1..n. Gửi các số thiếu tăng dần, cách nhau bằng dấu phẩy. Nếu đủ, gửi phần dữ liệu rỗng. |
| 2 | 20 | [BANK2102](cases/BANK2102.json) | UDP807 | Nhận các cặp đoạn:vị_trí cách nhau bằng dấu phẩy. Ghép liền các đoạn theo vị trí số tăng từ 1. |
| 3 | 20 | [BANK2103](cases/BANK2103.json) | UDP807 | Nhận số nguyên không âm dạng chuỗi thập phân. Gửi tổng các chữ số ở dạng thập phân. |
| 4 | 21 | [BANK2104](cases/BANK2104.json) | UDP807 | Nhận n;CSV với 1 ≤ n &lt; 100 và các số thuộc 1..n có thể lặp. Gửi CSV các số thiếu tăng dần. Nếu đủ, gửi phần dữ liệu rỗng. |
| 5 | 21 | [BANK2105](cases/BANK2105.json) | UDP807 | Nhận 50 số nguyên cách nhau bằng dấu phẩy. Gửi max,min. |
| 6 | 21 | [BANK2106](cases/BANK2106.json) | UDP807 | Nhận strEncode;s. Theo ví dụ A → D khi s = 3, dịch tiến s bước vòng quanh A–Z và a–z, giữ ký tự khác. Gửi chuỗi kết quả. |
| 7 | 22 | [BANK2107](cases/BANK2107.json) | UDP807 | Nhận 50 số nguyên CSV. Xét các giá trị phân biệt. Gửi số lớn thứ hai rồi số nhỏ thứ hai, cách nhau bằng dấu phẩy. |
| 8 | 22 | [BANK2108](cases/BANK2108.json) | UDP807 | Nhận 1 ≤ n &lt; 100. Gửi n số nguyên tố đầu tiên từ 2, cách nhau bằng dấu phẩy. |
| 9 | 23 | [BANK2109](cases/BANK2109.json) | UDP807 | Nhận n;k;CSV gồm n số nguyên, 1 ≤ k &lt; n. Gửi CSV các giá trị lớn nhất của từng cửa sổ liên tiếp dài k, trượt mỗi lần một vị trí từ trái sang phải. |
| 10 | 23 | [BANK2110](cases/BANK2110.json) | UDP807 | Nhận a;b là hai số nguyên lớn dạng thập phân. Gửi tổng;hiệu với hiệu bằng a − b. Ca đầu giữ b có 9 chữ số theo ví dụ, các ca khác dùng ít nhất 10 chữ số mỗi số. |

## 2.2 UDP Character

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 24 | [BANK2201](cases/BANK2201.json) | UDP808 | Tìm ký tự xuất hiện nhiều nhất, phân biệt hoa thường. Nếu hòa chọn ký tự gặp trước. Đánh số từ 1 và giữ dấu phẩy cuối như 8:4,9, |
| 2 | 24 | [BANK2202](cases/BANK2202.json) | UDP808 | Nhận b1,b2 là hai số nhị phân không dấu. Gửi tổng ở dạng thập phân. |
| 3 | 24 | [BANK2203](cases/BANK2203.json) | UDP808 | Nhận str1;str2. Xóa mọi ký tự của str1 xuất hiện trong str2, phân biệt hoa thường. Gửi phần còn lại theo thứ tự cũ, có thể rỗng. |
| 4 | 25 | [BANK2204](cases/BANK2204.json) | UDP808 | Nhận chuỗi các từ cách nhau bằng một khoảng trắng. Gửi chuỗi đã viết hoa chữ đầu từng từ và viết thường phần còn lại. |
| 5 | 25 | [BANK2205](cases/BANK2205.json) | UDP808 | Chỉ giữ chữ cái A–Z, a–z. Giữ lần xuất hiện đầu tiên của từng chữ theo thứ tự cũ, phân biệt hoa thường. Có thể gửi phần dữ liệu rỗng. |
| 6 | 25 | [BANK2206](cases/BANK2206.json) | UDP808 | Đếm tổng số lần xuất hiện từng ký tự, phân biệt hoa thường. Theo thứ tự gặp lần đầu, ghép liền số lần rồi ký tự, ví dụ abba thành 2a2b. |
| 7 | 26 | [BANK2207](cases/BANK2207.json) | UDP808 | Nhận chuỗi chữ thường a–z. Gửi các cặp ký_tự:số_lần cách nhau bằng dấu phẩy, xếp theo tần suất giảm dần, hòa thì chữ cái tăng dần. Bỏ dấu phẩy cuối. |
| 8 | 26 | [BANK2208](cases/BANK2208.json) | UDP808 | Lọc các từ chỉ gồm nguyên âm a,e,i,o,u, bỏ qua hoa thường khi xét. Gửi CSV giữ nguyên chữ và thứ tự. Theo mô tả, ‘This is an example’ cho kết quả rỗng, khác ví dụ trong đề. |
| 9 | 27 | [BANK2209](cases/BANK2209.json) | UDP808 | Sắp các từ giảm dần theo String.compareTo của Java, phân biệt hoa thường. Gửi các từ cách nhau bằng dấu phẩy và giữ cả từ lặp. |

## 2.3 UDP Object

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 27 | [BANK2301](cases/BANK2301.json) | UDP809 | UDP.Student. Chuẩn hóa từng từ của name. Tạo email gồm tên rồi chữ cái đầu của họ và đệm, viết thường, thêm @ptit.edu.vn. Gửi lại Student. |
| 2 | 28 | [BANK2302](cases/BANK2302.json) | UDP809 | UDP.Employee. Viết hoa đầu mỗi từ của name. Đổi hireDate từ yyyy-MM-dd sang dd/MM/yyyy. Tăng salary theo phần trăm bằng tổng chữ số của năm vào làm vì lớp thiếu năm sinh. |
| 3 | 29 | [BANK2303](cases/BANK2303.json) | UDP809 | UDP.Customer. Đổi name thành TEN, Ho Dem và dayOfBirth từ MM-dd-yyyy sang dd/MM/yyyy. userName là các chữ cái đầu của họ, đệm rồi tên, viết thường. |
| 4 | 30 | [BANK2304](cases/BANK2304.json) | UDP809 | UDP.Product. Đổi chỗ từ đầu và cuối trong name. Đảo chữ số của quantity rồi đọc lại dưới dạng số nguyên. |
| 5 | 30 | [BANK2305](cases/BANK2305.json) | UDP809 | UDP.Book. Viết hoa đầu từng từ của title. Đổi author từ First Last sang Last, First. Chia isbn thành nhóm 3-1-2-6-1 bằng dấu gạch ngang và chuyển publishDate từ yyyy-MM-dd sang MM/yyyy. |

## 3.1 RMI Byte

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 32 | [BANK3101](cases/BANK3101.json) | RMIByteService | Nhận byte[] ASCII. XOR từng byte với khóa PTIT lặp tuần hoàn, gửi byte[]. |
| 2 | 33 | [BANK3102](cases/BANK3102.json) | RMIByteService | Caesar trên byte[] ASCII. Cộng độ dài mảng vào từng byte, kể cả dấu cách. Hello dịch 5 thành Mjqqt. |
| 3 | 34 | [BANK3103](cases/BANK3103.json) | RMIByteService | Nén RLE. Trả byte[] gồm các cặp giá trị và độ dài đoạn liên tiếp theo thứ tự xuất hiện. |
| 4 | 34 | [BANK3104](cases/BANK3104.json) | RMIByteService | Giải mã byte[] chứa Base64 chuẩn. Gửi byte[] dữ liệu gốc. |
| 5 | 35 | [BANK3105](cases/BANK3105.json) | RMIByteService | Biểu diễn mỗi byte không dấu bằng hai chữ số hex thường. Nối liền rồi gửi byte[] ASCII. |
| 6 | 36 | [BANK3106](cases/BANK3106.json) | RMIByteService | Biểu diễn mỗi byte không dấu bằng ba chữ số bát phân. Nối liền rồi gửi byte[] ASCII. |
| 7 | 37 | [BANK3107](cases/BANK3107.json) | RMIByteService | Byte cuối là K. Sắp giảm các byte còn lại theo giá trị có dấu, giữ trùng. Trả byte[] gồm giá trị thứ K từ 1 và K. |
| 8 | 38 | [BANK3108](cases/BANK3108.json) | RMIByteService | Trả byte[] chẵn trước, lẻ sau. Giữ thứ tự ban đầu trong mỗi nhóm. |
| 9 | 39 | [BANK3109](cases/BANK3109.json) | RMIByteService | Trả byte[] gồm giá trị xuất hiện ít nhất và tần suất. Nếu hòa, chọn giá trị xuất hiện trước. |
| 10 | 40 | [BANK3110](cases/BANK3110.json) | RMIByteService | Trả byte[] gồm giá trị xuất hiện nhiều nhất và tần suất. Nếu hòa, chọn giá trị xuất hiện trước. |

## 3.2 RMI Data

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 41 | [BANK3201](cases/BANK3201.json) | RMIDataService | Nhận Integer N. Trả List&lt;Integer&gt; các số nguyên tố từ 2 đến N theo thứ tự tăng. |
| 2 | 42 | [BANK3202](cases/BANK3202.json) | RMIDataService | Nhận String dạng 3, 1, 5, 12, 2, 11; 3. Trả Integer lớn thứ K từ 1, tính cả phần tử trùng. |
| 3 | 42 | [BANK3203](cases/BANK3203.json) | RMIDataService | Nhận Integer N. Trả List&lt;Integer&gt; thừa số nguyên tố tăng dần, giữ trùng. N bằng 1 cho danh sách rỗng. |
| 4 | 43 | [BANK3204](cases/BANK3204.json) | RMIDataService | Nhận String dạng 1, 2, 3, 4; 2. Gửi String các tổ hợp K phần tử theo thứ tự từ điển số, định dạng như List&lt;List&lt;Integer&gt;&gt;.toString(). |
| 5 | 44 | [BANK3205](cases/BANK3205.json) | RMIDataService | Nhận String CSV số thực. Trả String phương sai tổng thể và độ lệch chuẩn dạng 4.00 : 2.00, làm tròn từng kết quả đến hai chữ số thập phân. |
| 6 | 45 | [BANK3206](cases/BANK3206.json) | RMIDataService | Nhận Integer N. Trả List&lt;Integer&gt; các số chính phương dương nhỏ hơn N theo thứ tự tăng. |
| 7 | 46 | [BANK3207](cases/BANK3207.json) | RMIDataService | Nhận int[] gồm N và K. Trả List&lt;Integer&gt; các số đối xứng thập phân thỏa N ≤ số &lt; K theo thứ tự tăng. |
| 8 | 47 | [BANK3208](cases/BANK3208.json) | RMIDataService | Nhận Integer N. Trả List&lt;List&lt;Integer&gt;&gt; tất cả bộ ba Pythagore 0 &lt; a &lt; b &lt; c ≤ N theo thứ tự a rồi b tăng. Bản luyện tính cả bội như (6, 8, 10) mà ví dụ trong đề bỏ qua. |
| 9 | 47 | [BANK3209](cases/BANK3209.json) | RMIDataService | Nhận Integer số tiền. Đổi ít xu nhất với mệnh giá 1, 2, 5, 10. Trả String gồm số xu rồi danh sách giảm dần dạng 4; 10,5,2,1. |
| 10 | 48 | [BANK3210](cases/BANK3210.json) | RMIDataService | Nhận String CSV số nguyên. Gửi String hoán vị kế tiếp theo thứ tự từ điển số, từ cuối quay về đầu. Nối bằng dấu phẩy và một khoảng trắng. |

## 3.3 RMI Character

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 49 | [BANK3301](cases/BANK3301.json) | RMICharacterService | Giải Caesar trên A–Z, a–z. Dịch lùi (độ dài chuỗi % 7), giữ các ký tự khác. |
| 2 | 50 | [BANK3302](cases/BANK3302.json) | RMICharacterService | Nhận KHÓA;VĂNBẢN (chữ A–Z). Mã hóa Vigenère với khóa lặp, A ứng với 0. |
| 3 | 51 | [BANK3303](cases/BANK3303.json) | RMICharacterService | Nhận khóa;văn bản. XOR từng char với char của khóa lặp, gửi nguyên chuỗi kể cả ký tự điều khiển. Chấm theo phép XOR vì ví dụ trong sách khác mô tả. |
| 4 | 52 | [BANK3304](cases/BANK3304.json) | RMICharacterService | Mã hóa chuỗi UTF-8 bằng Base64 chuẩn, có đệm và không xuống dòng. |
| 5 | 53 | [BANK3305](cases/BANK3305.json) | RMICharacterService | Mã hóa URL theo UTF-8, chỉ giữ chữ và số ASCII cùng -._~. Khoảng trắng thành %20. |
| 6 | 53 | [BANK3306](cases/BANK3306.json) | RMICharacterService | Đổi số La Mã sang chuỗi số nguyên thập phân. |
| 7 | 54 | [BANK3307](cases/BANK3307.json) | RMICharacterService | Đổi chuỗi số nguyên thập phân từ 1 đến 3999 sang số La Mã chuẩn, viết hoa. |
| 8 | 55 | [BANK3308](cases/BANK3308.json) | RMICharacterService | Đếm mọi ký tự kể cả khoảng trắng theo thứ tự gặp đầu tiên. Gửi JSON dạng {"a": 2, "b": 1}, phân biệt hoa thường. |
| 9 | 56 | [BANK3309](cases/BANK3309.json) | RMICharacterService | Nhận chuỗi JSON phẳng. Tách cặp theo chỉ số từ 0, nhóm chẵn trước lẻ sau, giữ thứ tự. Gửi dạng a: 1, c: 3; b: 2. |
| 10 | 57 | [BANK3310](cases/BANK3310.json) | RMICharacterService | Đếm mọi ký tự, phân biệt hoa thường. Ghép ký tự với tổng số lần xuất hiện theo thứ tự gặp lần đầu, ví dụ ABA thành A2B1. |

## 3.4 RMI Object

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 58 | [BANK3401](cases/BANK3401.json) | RMIObjectService | RMI.Employee. Đặt finalSalary = baseSalary × (1 + (y + tổng chữ số của y + số ước dương của y) / 100.0), y là experienceYears. |
| 2 | 59 | [BANK3402](cases/BANK3402.json) | RMIObjectService | RMI.Book. Tạo code từ chữ đầu từng từ của author viết hoa, hai số cuối năm, độ dài title kể cả khoảng trắng và pageCount đệm 0 cho đủ ít nhất ba chữ số. |
| 3 | 61 | [BANK3403](cases/BANK3403.json) | RMIObjectService | RMI.BookX. Tạo code từ chữ đầu từng từ của author viết hoa (theo ví dụ), hai số cuối năm, độ dài genre và độ dài title kể cả khoảng trắng modulo 10. |
| 4 | 62 | [BANK3404](cases/BANK3404.json) | RMIObjectService | RMI.Student. Chuẩn hóa name, chỉ viết hoa đầu mỗi từ theo mô tả. Tạo code ghép B, hai số cuối enrollmentYear, tên in hoa, dấu gạch dưới và chữ đầu họ đệm in hoa. |
| 5 | 64 | [BANK3405](cases/BANK3405.json) | RMIObjectService | RMI.Event. Ghép eventCode từ S nếu lượng khách dưới 500, M nếu 500–999, L nếu từ 1000, rồi chữ đầu mỗi từ của eventName viết hoa (theo ví dụ) và ddMM lấy từ ngày yyyy-MM-dd. |
| 6 | 65 | [BANK3406](cases/BANK3406.json) | RMIObjectService | RMI.Order. Ghép orderCode từ hai ký tự đầu shippingType viết hoa, ba ký tự cuối customerCode và ddMM lấy từ orderDate dạng yyyy-MM-dd. |
| 7 | 66 | [BANK3407](cases/BANK3407.json) | RMIObjectService | RMI.Ticket. Ghép ticketCode từ ký tự đầu và cuối eventName viết hoa, MMdd và hai chữ số lớn nhất rồi nhỏ nhất vắng mặt trong toàn bộ saleDate dạng dd/MM/yyyy. |

## 4.1 SOAP Data

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 68 | [BANK4101](cases/BANK4101.json) | DataService | getData → submitDataInt. Tính tổng các số nguyên trong mảng, trả một int. |
| 2 | 68 | [BANK4102](cases/BANK4102.json) | DataService | getData → submitDataIntArray. Bỏ phần tử đầu K, gửi [lớn thứ K, nhỏ thứ K] của phần còn lại. Đếm từ 1, tính cả lần lặp. |
| 3 | 69 | [BANK4103](cases/BANK4103.json) | DataService | getData → submitDataIntMatrix. Trả ma trận từng dòng [giá trị, tần suất] theo thứ tự xuất hiện đầu tiên. |
| 4 | 69 | [BANK4104](cases/BANK4104.json) | DataService | getData → submitDataIntArray. Khử trùng lặp, giữ thứ tự xuất hiện đầu tiên. |
| 5 | 70 | [BANK4105](cases/BANK4105.json) | DataService | getData → submitDataIntArray. Xen kẽ chẵn rồi lẻ, giữ thứ tự trong mỗi nhóm. Nối phần dư vào cuối. |
| 6 | 70 | [BANK4106](cases/BANK4106.json) | DataService | getData → submitDataStringArray. Đổi từng số không âm sang chuỗi nhị phân, giữ thứ tự, bỏ các số 0 đầu. |
| 7 | 71 | [BANK4107](cases/BANK4107.json) | DataService | getData → submitDataIntMatrix. Phân tích từng số từ 2 trở lên. Mỗi dòng là các thừa số nguyên tố tăng dần, kể cả lần lặp. |
| 8 | 71 | [BANK4108](cases/BANK4108.json) | DataService | getData → submitDataStringMatrix. Mỗi số không âm cho một dòng [chuỗi bát phân, chuỗi thập lục phân]. Dùng a–f thường, không thêm tiền tố. |
| 9 | 72 | [BANK4109](cases/BANK4109.json) | DataService | getDataDouble → submitDataIntArray. Đổi double sang [tử, mẫu] tối giản theo giá trị thập phân, mẫu dương. |
| 10 | 72 | [BANK4110](cases/BANK4110.json) | DataService | getDataDouble → submitDataIntArray. Bỏ phần lẻ của double dương, trả số lượng ước dương rồi các ước tăng dần trong cùng mảng. |
| 11 | 73 | [BANK4111](cases/BANK4111.json) | DataService | getData → submitDataString. Xếp các số không âm để chuỗi ghép lớn nhất. Ghép đủ từng phần tử, kể cả mọi số 0. |

## 4.2 SOAP Character

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 73 | [BANK4201](cases/BANK4201.json) | CharacterService | requestCharacter → submitCharacterCharArray. Sắp xếp tăng theo mã ký tự. Mảng char truyền bằng danh sách mã số. |
| 2 | 74 | [BANK4202](cases/BANK4202.json) | CharacterService | requestCharacter → submitCharacterCharArray. Xoay phải mảng n mã ký tự đúng n lần. Bản luyện theo mô tả nên mảng giữ nguyên, ví dụ gốc không khớp. |
| 3 | 74 | [BANK4203](cases/BANK4203.json) | CharacterService | requestString → submitCharacterStringArray. Tách từ theo khoảng trắng hoặc gạch dưới, bỏ từ rỗng, đưa về chữ thường. Gửi [PascalCase, camelCase, snake_case]. |
| 4 | 75 | [BANK4204](cases/BANK4204.json) | CharacterService | requestString → submitString. Giữ các chữ cái Unicode theo đúng hoa thường, rồi đảo ngược. Gửi chuỗi rỗng nếu không có chữ. |
| 5 | 75 | [BANK4205](cases/BANK4205.json) | CharacterService | requestString → submitString. Tách theo khoảng trắng, gửi từ dài nhất rồi từ ngắn nhất, ngăn bằng dấu chấm phẩy và một khoảng trắng. Lấy từ đầu tiên khi hòa. |
| 6 | 76 | [BANK4206](cases/BANK4206.json) | CharacterService | requestStringArray → submitString. Từ mảng, gửi từ dài nhất rồi từ ngắn nhất, ngăn bằng dấu chấm phẩy không có khoảng trắng như ví dụ. Lấy từ đầu tiên khi hòa. |
| 7 | 77 | [BANK4207](cases/BANK4207.json) | CharacterService | requestStringArray → submitCharacterStringArray. Sắp xếp theo độ dài tăng dần, giữ thứ tự khi bằng nhau. |
| 8 | 77 | [BANK4208](cases/BANK4208.json) | CharacterService | requestStringArray → submitCharacterStringArray. Nhóm theo số nguyên âm aeiou tăng dần, đếm cả chữ hoa. Trong nhóm sắp theo String.compareTo, nối bằng phẩy và một khoảng trắng. Ví dụ gốc đếm sai nguyên âm. |
| 9 | 78 | [BANK4209](cases/BANK4209.json) | CharacterService | requestStringArray → submitCharacterStringArray. Sắp xếp theo số nguyên âm aeiou tăng dần, đếm cả chữ hoa. Giữ thứ tự ban đầu khi bằng nhau. |

## 4.3 SOAP Object

| Câu | Trang | Mã chạy | Giao tiếp | Yêu cầu bản luyện |
|---:|---:|---|---|---|
| 1 | 78 | [BANK4301](cases/BANK4301.json) | ObjectService | requestProductY → submitProductY. Tính finalPrice = price × (1 + taxRate/100) × (1 − discount/100). |
| 2 | 79 | [BANK4302](cases/BANK4302.json) | ObjectService | requestEmployee → submitEmployee. Tính workingDays từ startDate đến endDate, tính cả hai đầu và bỏ thứ Bảy, Chủ nhật. |
| 3 | 80 | [BANK4303](cases/BANK4303.json) | ObjectService | requestListEmployeeY → submitListEmployeeY. Sắp xếp ổn định theo startDate tăng dần. |
| 4 | 80 | [BANK4304](cases/BANK4304.json) | ObjectService | requestListStudent → submitStudentGroups. Gửi 4 nhóm tên A, B, C, D theo thứ tự đó, giữ thứ tự gốc trong mỗi nhóm, kể cả nhóm rỗng. Ngưỡng dưới lần lượt là 8, 6.5, 5, 0. |
| 5 | 81 | [BANK4305](cases/BANK4305.json) | ObjectService | requestListOrder → submitListOrder. Giữ đơn hàng của khách có tổng amount cao nhất, tính mọi trạng thái. Hòa thì chọn khách xuất hiện trước. Giữ thứ tự gốc. |
| 6 | 81 | [BANK4306](cases/BANK4306.json) | ObjectService | requestListOrderY → submitListOrderY. Giữ đơn pending hoặc processing trong khoảng từ 30 ngày trước đến hết 31/03/2026, tính cả hai mốc. |
| 7 | 82 | [BANK4307](cases/BANK4307.json) | ObjectService | requestListStudentY → submitListStudentY. Giữ người đạt điểm cao nhất từng môn, giữ cả đồng hạng theo thứ tự gốc. |
| 8 | 82 | [BANK4308](cases/BANK4308.json) | ObjectService | requestListProject → submitListProject. Giữ dự án hoàn thành từ 80% với dueDate từ 31/03/2026 đến 15/04/2026, tính cả hai mốc. |
| 9 | 83 | [BANK4309](cases/BANK4309.json) | ObjectService | requestListCustomer → submitListCustomer. Lọc khách ở mọi địa điểm theo totalSpent &gt; 5000 và purchaseCount ≥ 5. Giữ thứ tự gốc. |
| 10 | 83 | [BANK4310](cases/BANK4310.json) | ObjectService | requestListCustomerY → submitListCustomerY. Tại 31/03/2026, giữ khách có ngày giao dịch cuối trước 30/09/2025 (trừ 6 tháng lịch). |
