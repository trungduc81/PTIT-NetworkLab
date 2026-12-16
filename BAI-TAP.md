# Danh mục bài luyện

[Tra theo trang và số câu](NGAN-HANG.md) · [Cách chạy server](README.md)

| Mã | Giao tiếp | Số ca | Yêu cầu |
|---|---|---|---|
| [0raOHJkT](cases/0raOHJkT.json) | TCP2207 | 10 | Nhận hai int a,b. Gửi hai int tổng rồi tích. |
| [10048F28](cases/10048F28.json) | TCP806 | 20 | Chuỗi con liên tiếp dài nhất không lặp ký tự, phân biệt hoa thường. Chọn đoạn đầu tiên nếu hòa. Gửi chuỗi;độ dài. |
| [1rsBqGCK](cases/1rsBqGCK.json) | TCP2210 | 13 | Đảo chuỗi, gửi chuỗi đảo rồi dấu gạch đứng rồi Base64 UTF-8 của chuỗi đảo. |
| [2B3A6510](cases/2B3A6510.json) | TCP806 | 20 | Dãy Collatz, 1 ≤ n &lt; 400. Chẵn chia 2, lẻ nhân 3 cộng 1, dừng ở 1. Gửi các số cách nhau một khoảng trắng rồi dấu chấm phẩy, một khoảng trắng và số phần tử kể cả n và 1. |
| [2Erk4uHa](cases/2Erk4uHa.json) | TCP2208 | 10 | Lọc đúng đuôi .edu, giữ thứ tự và trùng lặp, nối bằng dấu phẩy và một khoảng trắng. Gửi dòng rỗng nếu thiếu. |
| [37polvxC](cases/37polvxC.json) | RMIByteService | 10 | Trả byte[] gồm giá trị xuất hiện ít nhất rồi tần suất. |
| [3HfA1xgS](cases/3HfA1xgS.json) | UDP2208 | 10 | Ký tự nhiều nhất và vị trí từ 0, dạng a:0,2, có dấu phẩy cuối. |
| [4UMIQ5Ig](cases/4UMIQ5Ig.json) | TCP2208 | 12 | Liệt kê chữ và số lặp theo lần đầu, phân biệt hoa thường, dạng d:2,O:2, kể cả dấu phẩy cuối. |
| [76B68B3B](cases/76B68B3B.json) | TCP806 | 20 | Dãy CSV. Gửi số phần tử của đoạn liên tiếp tăng nghiêm ngặt dài nhất. |
| [A63D9404](cases/A63D9404.json) | TCP806 | 20 | Dãy CSV. Tách chẵn và lẻ, sắp tăng từng nhóm, giữ phần tử trùng. Gửi dạng [2, 4];[1, 3], nhóm rỗng là []. |
| [BANK1201](cases/BANK1201.json) | TCP807 | 20 | Nhận hai int. Gửi hai int theo thứ tự tổng rồi tích. |
| [BANK1202](cases/BANK1202.json) | TCP807 | 20 | Nhận hai int dương. Gửi bốn int lần lượt là ƯCLN, BCNN, tổng, tích. |
| [BANK1203](cases/BANK1203.json) | TCP807 | 20 | Nhận int không âm. Gửi một UTF dạng nhị phân;thập lục phân, dùng A–F in hoa. |
| [BANK1204](cases/BANK1204.json) | TCP807 | 20 | Nhận UTF rồi int s. Theo ví dụ A → D khi s = 3, dịch vòng tiến s trên A–Z và a–z, giữ ký tự khác. Gửi UTF. |
| [BANK1205](cases/BANK1205.json) | TCP807 | 20 | Nhận int n rồi n int. Gửi tổng (int), trung bình và phương sai tổng thể chia n (hai float). |
| [BANK1206](cases/BANK1206.json) | TCP807 | 20 | Nhận int n rồi n int là các mặt xúc xắc. Gửi sáu float bằng tần suất tương đối lần lượt của mặt 1 đến 6. |
| [BANK1207](cases/BANK1207.json) | TCP807 | 20 | Nhận int không âm. Gửi UTF biểu diễn nhị phân. |
| [BANK1208](cases/BANK1208.json) | TCP807 | 20 | Nhận int không âm. Gửi hai UTF lần lượt là bát phân và thập lục phân, dùng A–F in hoa. |
| [BANK1209](cases/BANK1209.json) | TCP807 | 20 | Nhận UTF chứa CSV số nguyên. Gửi UTF dãy con tăng nghiêm ngặt dài nhất (có thể bỏ phần tử, CSV), rồi int độ dài. Hòa thì ưu tiên chỉ số nhỏ hơn từ cuối dãy về đầu. |
| [BANK1210](cases/BANK1210.json) | TCP807 | 20 | Nhận int k rồi UTF chứa CSV số nguyên. Xoay phải k bước, gửi CSV bằng UTF. |
| [BANK1301](cases/BANK1301.json) | TCP808 | 20 | Nhận danh sách tên miền. Lọc đúng đuôi .edu, giữ thứ tự và trùng lặp. Nối bằng dấu phẩy và một khoảng trắng, gửi dòng rỗng nếu thiếu. |
| [BANK1302](cases/BANK1302.json) | TCP808 | 20 | Gửi hai dòng gồm từ dài nhất đầu tiên và vị trí bắt đầu tính từ 0 trong dòng gốc. Tách từ theo khoảng trắng. |
| [BANK1303](cases/BANK1303.json) | TCP808 | 20 | Gửi hai dòng lần lượt gồm chữ và số ASCII, rồi các ký tự khác (kể cả khoảng trắng). Giữ thứ tự, gửi cả dòng rỗng. |
| [BANK1304](cases/BANK1304.json) | TCP808 | 20 | Chỉ giữ các chữ cái ASCII. Mỗi chữ lấy lần đầu, phân biệt hoa thường và giữ thứ tự. |
| [BANK1305](cases/BANK1305.json) | TCP808 | 20 | Liệt kê chữ và số lặp, phân biệt hoa thường, theo lần đầu xuất hiện. Gửi dạng a:2,X:3, có dấu phẩy cuối. Gửi dòng rỗng nếu thiếu. |
| [BANK1306](cases/BANK1306.json) | TCP808 | 20 | Nhận hai dòng. Xóa khỏi dòng đầu mọi ký tự có trong dòng sau, phân biệt hoa thường. Gửi một dòng giữ nguyên thứ tự còn lại. |
| [BANK1307](cases/BANK1307.json) | TCP808 | 20 | Sắp từ tăng theo String.compareTo, phân biệt hoa thường. Nối bằng một khoảng trắng. |
| [BANK1308](cases/BANK1308.json) | TCP808 | 20 | Chia từ theo độ dài dưới 4, từ 4 đến 7, trên 7. Giữ thứ tự trong nhóm. Gửi dạng [a, is],[word],[practice], nhóm rỗng là []. |
| [BANK1309](cases/BANK1309.json) | TCP808 | 20 | Đảo ký tự của từng từ, giữ thứ tự các từ. Giữa các từ có một khoảng trắng. |
| [BANK1310](cases/BANK1310.json) | TCP808 | 20 | Lọc từ chứa ít nhất hai nguyên âm a e i o u, kể cả lặp, không phân biệt hoa thường. Giữ thứ tự, nối bằng phẩy và một khoảng trắng. Gửi dòng rỗng nếu thiếu. |
| [BANK1401](cases/BANK1401.json) | TCP809 | 20 | TCP.Student. Đặt gpaLetter theo ngưỡng gpa lớn hơn 3.7f, 3.0f, 2.0f, 1.0f, 0 tương ứng A, B, C, D, F. Chọn ngưỡng cao nhất thỏa mãn. |
| [BANK1402](cases/BANK1402.json) | TCP809 | 20 | TCP.Laptop. Đổi chỗ từ đầu và cuối trong name. Đảo chữ số của quantity rồi đọc lại dưới dạng số nguyên. |
| [BANK1403](cases/BANK1403.json) | TCP809 | 20 | TCP.Product. Gán discount bằng tổng chữ số của phần nguyên của price. |
| [BANK1404](cases/BANK1404.json) | TCP809 | 20 | TCP.Customer. Đổi name thành TEN, Ho Dem và dayOfBirth từ MM-dd-yyyy sang dd/MM/yyyy. userName là các chữ cái đầu của họ, đệm rồi tên, viết thường. |
| [BANK1405](cases/BANK1405.json) | TCP809 | 20 | TCP.Address. Viết hoa chữ cái đầu từng từ của addressLine. Chuyển postalCode sáu chữ số sang xxx-xxx, giữ số 0 đầu. |
| [BANK1406](cases/BANK1406.json) | TCP809 | 20 | TCP.EmployeePerformance. Tính avgScore kiểu float từ monthlyScores. Gán rating lần lượt Excellent, Good, Average, Poor theo ngưỡng từ 90, từ 75, từ 60 hoặc dưới 60. |
| [BANK1407](cases/BANK1407.json) | TCP809 | 20 | TCP.BankAccount. Gán balanceSummary dạng "Total Transactions: 33.25" bằng tổng có dấu của transactions theo Double.toString. Giữ nguyên balance. |
| [BANK2101](cases/BANK2101.json) | UDP807 | 20 | Nhận n;CSV với 1 ≤ n &lt; 100 và các số khác nhau thuộc 1..n. Gửi các số thiếu tăng dần, cách nhau bằng dấu phẩy. Nếu đủ, gửi phần dữ liệu rỗng. |
| [BANK2102](cases/BANK2102.json) | UDP807 | 20 | Nhận các cặp đoạn:vị_trí cách nhau bằng dấu phẩy. Ghép liền các đoạn theo vị trí số tăng từ 1. |
| [BANK2103](cases/BANK2103.json) | UDP807 | 20 | Nhận số nguyên không âm dạng chuỗi thập phân. Gửi tổng các chữ số ở dạng thập phân. |
| [BANK2104](cases/BANK2104.json) | UDP807 | 20 | Nhận n;CSV với 1 ≤ n &lt; 100 và các số thuộc 1..n có thể lặp. Gửi CSV các số thiếu tăng dần. Nếu đủ, gửi phần dữ liệu rỗng. |
| [BANK2105](cases/BANK2105.json) | UDP807 | 20 | Nhận 50 số nguyên cách nhau bằng dấu phẩy. Gửi max,min. |
| [BANK2106](cases/BANK2106.json) | UDP807 | 20 | Nhận strEncode;s. Theo ví dụ A → D khi s = 3, dịch tiến s bước vòng quanh A–Z và a–z, giữ ký tự khác. Gửi chuỗi kết quả. |
| [BANK2107](cases/BANK2107.json) | UDP807 | 20 | Nhận 50 số nguyên CSV. Xét các giá trị phân biệt. Gửi số lớn thứ hai rồi số nhỏ thứ hai, cách nhau bằng dấu phẩy. |
| [BANK2108](cases/BANK2108.json) | UDP807 | 20 | Nhận 1 ≤ n &lt; 100. Gửi n số nguyên tố đầu tiên từ 2, cách nhau bằng dấu phẩy. |
| [BANK2109](cases/BANK2109.json) | UDP807 | 20 | Nhận n;k;CSV gồm n số nguyên, 1 ≤ k &lt; n. Gửi CSV các giá trị lớn nhất của từng cửa sổ liên tiếp dài k, trượt mỗi lần một vị trí từ trái sang phải. |
| [BANK2110](cases/BANK2110.json) | UDP807 | 20 | Nhận a;b là hai số nguyên lớn dạng thập phân. Gửi tổng;hiệu với hiệu bằng a − b. Ca đầu giữ b có 9 chữ số theo ví dụ, các ca khác dùng ít nhất 10 chữ số mỗi số. |
| [BANK2201](cases/BANK2201.json) | UDP808 | 20 | Tìm ký tự xuất hiện nhiều nhất, phân biệt hoa thường. Nếu hòa chọn ký tự gặp trước. Đánh số từ 1 và giữ dấu phẩy cuối như 8:4,9, |
| [BANK2202](cases/BANK2202.json) | UDP808 | 20 | Nhận b1,b2 là hai số nhị phân không dấu. Gửi tổng ở dạng thập phân. |
| [BANK2203](cases/BANK2203.json) | UDP808 | 20 | Nhận str1;str2. Xóa mọi ký tự của str1 xuất hiện trong str2, phân biệt hoa thường. Gửi phần còn lại theo thứ tự cũ, có thể rỗng. |
| [BANK2204](cases/BANK2204.json) | UDP808 | 20 | Nhận chuỗi các từ cách nhau bằng một khoảng trắng. Gửi chuỗi đã viết hoa chữ đầu từng từ và viết thường phần còn lại. |
| [BANK2205](cases/BANK2205.json) | UDP808 | 20 | Chỉ giữ chữ cái A–Z, a–z. Giữ lần xuất hiện đầu tiên của từng chữ theo thứ tự cũ, phân biệt hoa thường. Có thể gửi phần dữ liệu rỗng. |
| [BANK2206](cases/BANK2206.json) | UDP808 | 20 | Đếm tổng số lần xuất hiện từng ký tự, phân biệt hoa thường. Theo thứ tự gặp lần đầu, ghép liền số lần rồi ký tự, ví dụ abba thành 2a2b. |
| [BANK2207](cases/BANK2207.json) | UDP808 | 20 | Nhận chuỗi chữ thường a–z. Gửi các cặp ký_tự:số_lần cách nhau bằng dấu phẩy, xếp theo tần suất giảm dần, hòa thì chữ cái tăng dần. Bỏ dấu phẩy cuối. |
| [BANK2208](cases/BANK2208.json) | UDP808 | 20 | Lọc các từ chỉ gồm nguyên âm a,e,i,o,u, bỏ qua hoa thường khi xét. Gửi CSV giữ nguyên chữ và thứ tự. Theo mô tả, ‘This is an example’ cho kết quả rỗng, khác ví dụ trong đề. |
| [BANK2209](cases/BANK2209.json) | UDP808 | 20 | Sắp các từ giảm dần theo String.compareTo của Java, phân biệt hoa thường. Gửi các từ cách nhau bằng dấu phẩy và giữ cả từ lặp. |
| [BANK2301](cases/BANK2301.json) | UDP809 | 20 | UDP.Student. Chuẩn hóa từng từ của name. Tạo email gồm tên rồi chữ cái đầu của họ và đệm, viết thường, thêm @ptit.edu.vn. Gửi lại Student. |
| [BANK2302](cases/BANK2302.json) | UDP809 | 20 | UDP.Employee. Viết hoa đầu mỗi từ của name. Đổi hireDate từ yyyy-MM-dd sang dd/MM/yyyy. Tăng salary theo phần trăm bằng tổng chữ số của năm vào làm vì lớp thiếu năm sinh. |
| [BANK2303](cases/BANK2303.json) | UDP809 | 20 | UDP.Customer. Đổi name thành TEN, Ho Dem và dayOfBirth từ MM-dd-yyyy sang dd/MM/yyyy. userName là các chữ cái đầu của họ, đệm rồi tên, viết thường. |
| [BANK2304](cases/BANK2304.json) | UDP809 | 20 | UDP.Product. Đổi chỗ từ đầu và cuối trong name. Đảo chữ số của quantity rồi đọc lại dưới dạng số nguyên. |
| [BANK2305](cases/BANK2305.json) | UDP809 | 20 | UDP.Book. Viết hoa đầu từng từ của title. Đổi author từ First Last sang Last, First. Chia isbn thành nhóm 3-1-2-6-1 bằng dấu gạch ngang và chuyển publishDate từ yyyy-MM-dd sang MM/yyyy. |
| [BANK3101](cases/BANK3101.json) | RMIByteService | 20 | Nhận byte[] ASCII. XOR từng byte với khóa PTIT lặp tuần hoàn, gửi byte[]. |
| [BANK3102](cases/BANK3102.json) | RMIByteService | 20 | Caesar trên byte[] ASCII. Cộng độ dài mảng vào từng byte, kể cả dấu cách. Hello dịch 5 thành Mjqqt. |
| [BANK3103](cases/BANK3103.json) | RMIByteService | 20 | Nén RLE. Trả byte[] gồm các cặp giá trị và độ dài đoạn liên tiếp theo thứ tự xuất hiện. |
| [BANK3104](cases/BANK3104.json) | RMIByteService | 20 | Giải mã byte[] chứa Base64 chuẩn. Gửi byte[] dữ liệu gốc. |
| [BANK3105](cases/BANK3105.json) | RMIByteService | 20 | Biểu diễn mỗi byte không dấu bằng hai chữ số hex thường. Nối liền rồi gửi byte[] ASCII. |
| [BANK3106](cases/BANK3106.json) | RMIByteService | 20 | Biểu diễn mỗi byte không dấu bằng ba chữ số bát phân. Nối liền rồi gửi byte[] ASCII. |
| [BANK3107](cases/BANK3107.json) | RMIByteService | 20 | Byte cuối là K. Sắp giảm các byte còn lại theo giá trị có dấu, giữ trùng. Trả byte[] gồm giá trị thứ K từ 1 và K. |
| [BANK3108](cases/BANK3108.json) | RMIByteService | 20 | Trả byte[] chẵn trước, lẻ sau. Giữ thứ tự ban đầu trong mỗi nhóm. |
| [BANK3109](cases/BANK3109.json) | RMIByteService | 20 | Trả byte[] gồm giá trị xuất hiện ít nhất và tần suất. Nếu hòa, chọn giá trị xuất hiện trước. |
| [BANK3110](cases/BANK3110.json) | RMIByteService | 20 | Trả byte[] gồm giá trị xuất hiện nhiều nhất và tần suất. Nếu hòa, chọn giá trị xuất hiện trước. |
| [BANK3201](cases/BANK3201.json) | RMIDataService | 20 | Nhận Integer N. Trả List&lt;Integer&gt; các số nguyên tố từ 2 đến N theo thứ tự tăng. |
| [BANK3202](cases/BANK3202.json) | RMIDataService | 20 | Nhận String dạng 3, 1, 5, 12, 2, 11; 3. Trả Integer lớn thứ K từ 1, tính cả phần tử trùng. |
| [BANK3203](cases/BANK3203.json) | RMIDataService | 20 | Nhận Integer N. Trả List&lt;Integer&gt; thừa số nguyên tố tăng dần, giữ trùng. N bằng 1 cho danh sách rỗng. |
| [BANK3204](cases/BANK3204.json) | RMIDataService | 20 | Nhận String dạng 1, 2, 3, 4; 2. Gửi String các tổ hợp K phần tử theo thứ tự từ điển số, định dạng như List&lt;List&lt;Integer&gt;&gt;.toString(). |
| [BANK3205](cases/BANK3205.json) | RMIDataService | 20 | Nhận String CSV số thực. Trả String phương sai tổng thể và độ lệch chuẩn dạng 4.00 : 2.00, làm tròn từng kết quả đến hai chữ số thập phân. |
| [BANK3206](cases/BANK3206.json) | RMIDataService | 20 | Nhận Integer N. Trả List&lt;Integer&gt; các số chính phương dương nhỏ hơn N theo thứ tự tăng. |
| [BANK3207](cases/BANK3207.json) | RMIDataService | 20 | Nhận int[] gồm N và K. Trả List&lt;Integer&gt; các số đối xứng thập phân thỏa N ≤ số &lt; K theo thứ tự tăng. |
| [BANK3208](cases/BANK3208.json) | RMIDataService | 20 | Nhận Integer N. Trả List&lt;List&lt;Integer&gt;&gt; tất cả bộ ba Pythagore 0 &lt; a &lt; b &lt; c ≤ N theo thứ tự a rồi b tăng. Bản luyện tính cả bội như (6, 8, 10) mà ví dụ trong đề bỏ qua. |
| [BANK3209](cases/BANK3209.json) | RMIDataService | 20 | Nhận Integer số tiền. Đổi ít xu nhất với mệnh giá 1, 2, 5, 10. Trả String gồm số xu rồi danh sách giảm dần dạng 4; 10,5,2,1. |
| [BANK3210](cases/BANK3210.json) | RMIDataService | 20 | Nhận String CSV số nguyên. Gửi String hoán vị kế tiếp theo thứ tự từ điển số, từ cuối quay về đầu. Nối bằng dấu phẩy và một khoảng trắng. |
| [BANK3301](cases/BANK3301.json) | RMICharacterService | 20 | Giải Caesar trên A–Z, a–z. Dịch lùi (độ dài chuỗi % 7), giữ các ký tự khác. |
| [BANK3302](cases/BANK3302.json) | RMICharacterService | 20 | Nhận KHÓA;VĂNBẢN (chữ A–Z). Mã hóa Vigenère với khóa lặp, A ứng với 0. |
| [BANK3303](cases/BANK3303.json) | RMICharacterService | 20 | Nhận khóa;văn bản. XOR từng char với char của khóa lặp, gửi nguyên chuỗi kể cả ký tự điều khiển. Chấm theo phép XOR vì ví dụ trong sách khác mô tả. |
| [BANK3304](cases/BANK3304.json) | RMICharacterService | 20 | Mã hóa chuỗi UTF-8 bằng Base64 chuẩn, có đệm và không xuống dòng. |
| [BANK3305](cases/BANK3305.json) | RMICharacterService | 20 | Mã hóa URL theo UTF-8, chỉ giữ chữ và số ASCII cùng -._~. Khoảng trắng thành %20. |
| [BANK3306](cases/BANK3306.json) | RMICharacterService | 20 | Đổi số La Mã sang chuỗi số nguyên thập phân. |
| [BANK3307](cases/BANK3307.json) | RMICharacterService | 20 | Đổi chuỗi số nguyên thập phân từ 1 đến 3999 sang số La Mã chuẩn, viết hoa. |
| [BANK3308](cases/BANK3308.json) | RMICharacterService | 20 | Đếm mọi ký tự kể cả khoảng trắng theo thứ tự gặp đầu tiên. Gửi JSON dạng {"a": 2, "b": 1}, phân biệt hoa thường. |
| [BANK3309](cases/BANK3309.json) | RMICharacterService | 20 | Nhận chuỗi JSON phẳng. Tách cặp theo chỉ số từ 0, nhóm chẵn trước lẻ sau, giữ thứ tự. Gửi dạng a: 1, c: 3; b: 2. |
| [BANK3310](cases/BANK3310.json) | RMICharacterService | 20 | Đếm mọi ký tự, phân biệt hoa thường. Ghép ký tự với tổng số lần xuất hiện theo thứ tự gặp lần đầu, ví dụ ABA thành A2B1. |
| [BANK3401](cases/BANK3401.json) | RMIObjectService | 20 | RMI.Employee. Đặt finalSalary = baseSalary × (1 + (y + tổng chữ số của y + số ước dương của y) / 100.0), y là experienceYears. |
| [BANK3402](cases/BANK3402.json) | RMIObjectService | 20 | RMI.Book. Tạo code từ chữ đầu từng từ của author viết hoa, hai số cuối năm, độ dài title kể cả khoảng trắng và pageCount đệm 0 cho đủ ít nhất ba chữ số. |
| [BANK3403](cases/BANK3403.json) | RMIObjectService | 20 | RMI.BookX. Tạo code từ chữ đầu từng từ của author viết hoa (theo ví dụ), hai số cuối năm, độ dài genre và độ dài title kể cả khoảng trắng modulo 10. |
| [BANK3404](cases/BANK3404.json) | RMIObjectService | 20 | RMI.Student. Chuẩn hóa name, chỉ viết hoa đầu mỗi từ theo mô tả. Tạo code ghép B, hai số cuối enrollmentYear, tên in hoa, dấu gạch dưới và chữ đầu họ đệm in hoa. |
| [BANK3405](cases/BANK3405.json) | RMIObjectService | 20 | RMI.Event. Ghép eventCode từ S nếu lượng khách dưới 500, M nếu 500–999, L nếu từ 1000, rồi chữ đầu mỗi từ của eventName viết hoa (theo ví dụ) và ddMM lấy từ ngày yyyy-MM-dd. |
| [BANK3406](cases/BANK3406.json) | RMIObjectService | 20 | RMI.Order. Ghép orderCode từ hai ký tự đầu shippingType viết hoa, ba ký tự cuối customerCode và ddMM lấy từ orderDate dạng yyyy-MM-dd. |
| [BANK3407](cases/BANK3407.json) | RMIObjectService | 20 | RMI.Ticket. Ghép ticketCode từ ký tự đầu và cuối eventName viết hoa, MMdd và hai chữ số lớn nhất rồi nhỏ nhất vắng mặt trong toàn bộ saleDate dạng dd/MM/yyyy. |
| [BANK4101](cases/BANK4101.json) | DataService | 20 | getData → submitDataInt. Tính tổng các số nguyên trong mảng, trả một int. |
| [BANK4102](cases/BANK4102.json) | DataService | 20 | getData → submitDataIntArray. Bỏ phần tử đầu K, gửi [lớn thứ K, nhỏ thứ K] của phần còn lại. Đếm từ 1, tính cả lần lặp. |
| [BANK4103](cases/BANK4103.json) | DataService | 20 | getData → submitDataIntMatrix. Trả ma trận từng dòng [giá trị, tần suất] theo thứ tự xuất hiện đầu tiên. |
| [BANK4104](cases/BANK4104.json) | DataService | 20 | getData → submitDataIntArray. Khử trùng lặp, giữ thứ tự xuất hiện đầu tiên. |
| [BANK4105](cases/BANK4105.json) | DataService | 20 | getData → submitDataIntArray. Xen kẽ chẵn rồi lẻ, giữ thứ tự trong mỗi nhóm. Nối phần dư vào cuối. |
| [BANK4106](cases/BANK4106.json) | DataService | 20 | getData → submitDataStringArray. Đổi từng số không âm sang chuỗi nhị phân, giữ thứ tự, bỏ các số 0 đầu. |
| [BANK4107](cases/BANK4107.json) | DataService | 20 | getData → submitDataIntMatrix. Phân tích từng số từ 2 trở lên. Mỗi dòng là các thừa số nguyên tố tăng dần, kể cả lần lặp. |
| [BANK4108](cases/BANK4108.json) | DataService | 20 | getData → submitDataStringMatrix. Mỗi số không âm cho một dòng [chuỗi bát phân, chuỗi thập lục phân]. Dùng a–f thường, không thêm tiền tố. |
| [BANK4109](cases/BANK4109.json) | DataService | 20 | getDataDouble → submitDataIntArray. Đổi double sang [tử, mẫu] tối giản theo giá trị thập phân, mẫu dương. |
| [BANK4110](cases/BANK4110.json) | DataService | 20 | getDataDouble → submitDataIntArray. Bỏ phần lẻ của double dương, trả số lượng ước dương rồi các ước tăng dần trong cùng mảng. |
| [BANK4111](cases/BANK4111.json) | DataService | 20 | getData → submitDataString. Xếp các số không âm để chuỗi ghép lớn nhất. Ghép đủ từng phần tử, kể cả mọi số 0. |
| [BANK4201](cases/BANK4201.json) | CharacterService | 20 | requestCharacter → submitCharacterCharArray. Sắp xếp tăng theo mã ký tự. Mảng char truyền bằng danh sách mã số. |
| [BANK4202](cases/BANK4202.json) | CharacterService | 20 | requestCharacter → submitCharacterCharArray. Xoay phải mảng n mã ký tự đúng n lần. Bản luyện theo mô tả nên mảng giữ nguyên, ví dụ gốc không khớp. |
| [BANK4203](cases/BANK4203.json) | CharacterService | 20 | requestString → submitCharacterStringArray. Tách từ theo khoảng trắng hoặc gạch dưới, bỏ từ rỗng, đưa về chữ thường. Gửi [PascalCase, camelCase, snake_case]. |
| [BANK4204](cases/BANK4204.json) | CharacterService | 20 | requestString → submitString. Giữ các chữ cái Unicode theo đúng hoa thường, rồi đảo ngược. Gửi chuỗi rỗng nếu không có chữ. |
| [BANK4205](cases/BANK4205.json) | CharacterService | 20 | requestString → submitString. Tách theo khoảng trắng, gửi từ dài nhất rồi từ ngắn nhất, ngăn bằng dấu chấm phẩy và một khoảng trắng. Lấy từ đầu tiên khi hòa. |
| [BANK4206](cases/BANK4206.json) | CharacterService | 20 | requestStringArray → submitString. Từ mảng, gửi từ dài nhất rồi từ ngắn nhất, ngăn bằng dấu chấm phẩy không có khoảng trắng như ví dụ. Lấy từ đầu tiên khi hòa. |
| [BANK4207](cases/BANK4207.json) | CharacterService | 20 | requestStringArray → submitCharacterStringArray. Sắp xếp theo độ dài tăng dần, giữ thứ tự khi bằng nhau. |
| [BANK4208](cases/BANK4208.json) | CharacterService | 20 | requestStringArray → submitCharacterStringArray. Nhóm theo số nguyên âm aeiou tăng dần, đếm cả chữ hoa. Trong nhóm sắp theo String.compareTo, nối bằng phẩy và một khoảng trắng. Ví dụ gốc đếm sai nguyên âm. |
| [BANK4209](cases/BANK4209.json) | CharacterService | 20 | requestStringArray → submitCharacterStringArray. Sắp xếp theo số nguyên âm aeiou tăng dần, đếm cả chữ hoa. Giữ thứ tự ban đầu khi bằng nhau. |
| [BANK4301](cases/BANK4301.json) | ObjectService | 20 | requestProductY → submitProductY. Tính finalPrice = price × (1 + taxRate/100) × (1 − discount/100). |
| [BANK4302](cases/BANK4302.json) | ObjectService | 20 | requestEmployee → submitEmployee. Tính workingDays từ startDate đến endDate, tính cả hai đầu và bỏ thứ Bảy, Chủ nhật. |
| [BANK4303](cases/BANK4303.json) | ObjectService | 20 | requestListEmployeeY → submitListEmployeeY. Sắp xếp ổn định theo startDate tăng dần. |
| [BANK4304](cases/BANK4304.json) | ObjectService | 20 | requestListStudent → submitStudentGroups. Gửi 4 nhóm tên A, B, C, D theo thứ tự đó, giữ thứ tự gốc trong mỗi nhóm, kể cả nhóm rỗng. Ngưỡng dưới lần lượt là 8, 6.5, 5, 0. |
| [BANK4305](cases/BANK4305.json) | ObjectService | 20 | requestListOrder → submitListOrder. Giữ đơn hàng của khách có tổng amount cao nhất, tính mọi trạng thái. Hòa thì chọn khách xuất hiện trước. Giữ thứ tự gốc. |
| [BANK4306](cases/BANK4306.json) | ObjectService | 20 | requestListOrderY → submitListOrderY. Giữ đơn pending hoặc processing trong khoảng từ 30 ngày trước đến hết 31/03/2026, tính cả hai mốc. |
| [BANK4307](cases/BANK4307.json) | ObjectService | 20 | requestListStudentY → submitListStudentY. Giữ người đạt điểm cao nhất từng môn, giữ cả đồng hạng theo thứ tự gốc. |
| [BANK4308](cases/BANK4308.json) | ObjectService | 20 | requestListProject → submitListProject. Giữ dự án hoàn thành từ 80% với dueDate từ 31/03/2026 đến 15/04/2026, tính cả hai mốc. |
| [BANK4309](cases/BANK4309.json) | ObjectService | 20 | requestListCustomer → submitListCustomer. Lọc khách ở mọi địa điểm theo totalSpent &gt; 5000 và purchaseCount ≥ 5. Giữ thứ tự gốc. |
| [BANK4310](cases/BANK4310.json) | ObjectService | 20 | requestListCustomerY → submitListCustomerY. Tại 31/03/2026, giữ khách có ngày giao dịch cuối trước 30/09/2025 (trừ 6 tháng lịch). |
| [C64967DD](cases/C64967DD.json) | TCP806 | 20 | Cộng các số nguyên ngăn cách bằng dấu &#124;. Gửi tổng ở dạng thập phân. |
| [C89DAB45](cases/C89DAB45.json) | TCP806 | 20 | Cộng các số nguyên tố trong dãy CSV, tính cả lần lặp. Gửi 0 nếu không có. |
| [D45EFA12](cases/D45EFA12.json) | TCP806 | 20 | Dãy CSV. Chọn hai vị trí khác nhau có tổng gần trung bình toàn dãy nhất. Gửi hai giá trị tăng dần dạng a,b. Nếu hòa lấy cặp nhỏ nhất theo thứ tự từ điển. |
| [E56FAB67](cases/E56FAB67.json) | TCP806 | 20 | Dãy CSV. Tìm đoạn liên tiếp dài nhất có tổng chia hết cho 3. Gửi chỉ số đầu,cuối từ 0, lấy đoạn đầu tiên nếu hòa. Không có đoạn nào thì gửi -1,-1. |
| [Fmv2hEo0](cases/Fmv2hEo0.json) | DataService | 13 | getData → submitDataStringArray. Trả hai chuỗi EVEN=n và ODD=m. |
| [Gl4xX1Ng](cases/Gl4xX1Ng.json) | ObjectService | 10 | requestListCustomer → submitListCustomer. totalSpent &gt;= 4000, purchaseCount &gt;= 6. Tổng chi giảm rồi mã tăng. |
| [IfI5AxFX](cases/IfI5AxFX.json) | RMIDataService | 12 | Nhận int[], trả List&lt;Integer&gt; vị trí từ 1 lớn hơn tất cả hàng xóm. |
| [JFr02H6P](cases/JFr02H6P.json) | RMICharacterService | 14 | Mã hóa đường dẫn URI UTF-8. |
| [Lbt3ekHk](cases/Lbt3ekHk.json) | DataService | 13 | getData → submitDataString. Ghép thành số lớn nhất. |
| [MzVo8JlW](cases/MzVo8JlW.json) | TCP2206 | 20 | Dãy CSV. Trả số lớn thứ hai phân biệt và vị trí đầu tiên từ 0, dạng số,vị trí. |
| [ORjmmeJj](cases/ORjmmeJj.json) | UDP2207 | 11 | Nhận n;CSV, gửi CSV các số thiếu trong 1..n tăng dần. |
| [P7XKUXuh](cases/P7XKUXuh.json) | TCP2209 | 10 | Customer. Đổi tên sang TEN, Ho Dem, ngày mm-dd-yyyy sang dd/mm/yyyy và userName dạng nvhduong. |
| [Pv5AaqHk](cases/Pv5AaqHk.json) | CharacterService | 13 | requestCharacter → submitCharacterCharArray. Xoay phải theo mã ASCII đầu tiên. |
| [SvjNDZXg](cases/SvjNDZXg.json) | TCP2211 | 10 | Ghép 2 frame JSON. Trả event=...;user=...;ok=1 hoặc 0. |
| [WM2niYqj](cases/WM2niYqj.json) | DataService | 13 | getData → submitDataInt. Tổng các số. |
| [ZKqdotNU](cases/ZKqdotNU.json) | DataService | 13 | getData → submitDataString. primeCount=n;checksum=m với m là tổng tích số và vị trí từ 1 modulo 100000. |
| [cMK9oPqs](cases/cMK9oPqs.json) | UDP2209 | 10 | Student. Viết hoa đầu mỗi từ, còn lại thường. Email dạng namnvt@ptit.edu.vn với nguyen van tuan nam. |
| [dFxfPTjT](cases/dFxfPTjT.json) | ObjectService | 10 | requestProductY → submitProductY. finalPrice = price × (1+taxRate/100) × (1-discount/100). |
| [dUNoDXVM](cases/dUNoDXVM.json) | CharacterService | 12 | requestString → submitString. Đảo chuỗi. |
| [eNc1hymT](cases/eNc1hymT.json) | RMICharacterService | 10 | Đổi số hệ 10 dạng String sang La Mã. |
| [igPsveGX](cases/igPsveGX.json) | RMIByteService | 10 | Trả byte[] gồm giá trị xuất hiện nhiều nhất rồi tần suất. |
| [iyQ5qBGI](cases/iyQ5qBGI.json) | RMIObjectService | 12 | TicketSla. Ngưỡng LOW 72, MEDIUM 24, HIGH 8, CRITICAL 2. Khi vượt gán breached, ESCALATE_L2 nếu CRITICAL hoặc trên 96h, còn lại ESCALATE_L1. Đúng hạn MONITOR. |
| [kKFbOkcs](cases/kKFbOkcs.json) | ObjectService | 10 | requestListEmployeeY → submitListEmployeeY. Sắp ổn định theo startDate tăng dần (UTC). |
| [ocRCT9gm](cases/ocRCT9gm.json) | ObjectService | 10 | requestListCustomer → submitListCustomer. Giữ nguyên thứ tự, totalSpent &gt; 5000, purchaseCount &gt;= 5. |
| [oiQighQU](cases/oiQighQU.json) | UDP2207 | 10 | Nhận 50 số CSV, trả max,min. |
| [oyXg5cVh](cases/oyXg5cVh.json) | TCP2211 | 12 | Ghép 3 frame HTTP. Gửi METHOD;PATH;HOST, giữ query. |
| [pIcOvU0k](cases/pIcOvU0k.json) | UDP2209 | 10 | Customer. Đổi tên sang TEN, Ho Dem, ngày mm-dd-yyyy sang dd/mm/yyyy và userName dạng nvhduong. |
| [qhw0yEFk](cases/qhw0yEFk.json) | CharacterService | 10 | requestStringArray → submitCharacterStringArray. Bản luyện nhóm theo số nguyên âm aeiou tăng dần, từ trong nhóm tăng dần, nối bằng phẩy và khoảng trắng. Ví dụ gốc chưa nhất quán. |
| [tVeC6asf](cases/tVeC6asf.json) | UDP2208 | 10 | Viết hoa ký tự đầu từng từ, còn lại viết thường. |
| [tvOzGEql](cases/tvOzGEql.json) | TCP2209 | 10 | Laptop. Hoán đổi từ đầu và cuối của name, đảo chữ số quantity. |
| [wGOKKH43](cases/wGOKKH43.json) | TCP2206 | 20 | Dãy CSV. Trả khoảng cách nhỏ nhất và cặp tăng dần lớn nhất đạt nó, dạng d,x,y. Hai phần tử trùng nhau có khoảng cách 0. |
| [wPKHTi1z](cases/wPKHTi1z.json) | CharacterService | 10 | requestStringArray → submitStringArray. Thay giá trị email, phone, token bằng [EMAIL], [PHONE], [TOKEN]. Sắp ổn định ERROR, WARN, INFO. |
| [wv0PF3ge](cases/wv0PF3ge.json) | TCP2210 | 12 | Sắp ký tự tăng dần ASCII. |
| [xzeLQiKU](cases/xzeLQiKU.json) | RMIDataService | 15 | CSV số thực. Trả average=25.00;stddev=11.18;p95=40.00 với độ lệch chuẩn tổng thể, p95 thứ ceil(0.95n) từ 1. |
| [zAMyZRi3](cases/zAMyZRi3.json) | TCP2207 | 12 | Nhận UTF rồi int s. Giải Caesar lùi s trên A-Z và a-z, giữ ký tự khác. Gửi UTF. |