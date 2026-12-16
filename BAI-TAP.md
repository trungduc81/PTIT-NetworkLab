# Danh mục bài luyện

| Mã | Giao tiếp | Số ca | Yêu cầu |
|---|---|---|---|
| 0raOHJkT | TCP2207 | 10 | Nhận hai int a,b. Gửi hai int tổng rồi tích. |
| 10048F28 | TCP806 | 20 | Chuỗi con liên tiếp dài nhất không lặp ký tự, phân biệt hoa thường. Chọn đoạn đầu tiên nếu hòa. Gửi chuỗi;độ dài. |
| 1rsBqGCK | TCP2210 | 13 | Đảo chuỗi, gửi chuỗi đảo rồi dấu gạch đứng rồi Base64 UTF-8 của chuỗi đảo. |
| 2B3A6510 | TCP806 | 20 | Dãy Collatz, 1 ≤ n < 400. Chẵn chia 2, lẻ nhân 3 cộng 1, dừng ở 1. Gửi các số cách nhau một khoảng trắng rồi dấu chấm phẩy, một khoảng trắng và số phần tử kể cả n và 1. |
| 2Erk4uHa | TCP2208 | 10 | Lọc đúng đuôi .edu, giữ thứ tự và trùng lặp, nối bằng dấu phẩy và một khoảng trắng. Gửi dòng rỗng nếu thiếu. |
| 37polvxC | RMIByteService | 10 | Trả byte[] gồm giá trị xuất hiện ít nhất rồi tần suất. |
| 3HfA1xgS | UDP2208 | 10 | Ký tự nhiều nhất và vị trí từ 0, dạng a:0,2, có dấu phẩy cuối. |
| 4UMIQ5Ig | TCP2208 | 12 | Liệt kê chữ và số lặp theo lần đầu, phân biệt hoa thường, dạng d:2,O:2, kể cả dấu phẩy cuối. |
| 76B68B3B | TCP806 | 20 | Dãy CSV. Gửi số phần tử của đoạn liên tiếp tăng nghiêm ngặt dài nhất. |
| A63D9404 | TCP806 | 20 | Dãy CSV. Tách chẵn và lẻ, sắp tăng từng nhóm, giữ phần tử trùng. Gửi dạng [2, 4];[1, 3], nhóm rỗng là []. |
| C64967DD | TCP806 | 20 | Cộng các số nguyên ngăn cách bằng dấu &#124;. Gửi tổng ở dạng thập phân. |
| Fmv2hEo0 | DataService | 13 | getData → submitDataStringArray. Trả hai chuỗi EVEN=n và ODD=m. |
| Gl4xX1Ng | ObjectService | 10 | requestListCustomer → submitListCustomer. totalSpent >= 4000, purchaseCount >= 6. Tổng chi giảm rồi mã tăng. |
| IfI5AxFX | RMIDataService | 12 | Nhận int[], trả List<Integer> vị trí từ 1 lớn hơn tất cả hàng xóm. |
| JFr02H6P | RMICharacterService | 14 | Mã hóa đường dẫn URI UTF-8. |
| Lbt3ekHk | DataService | 13 | getData → submitDataString. Ghép thành số lớn nhất. |
| MzVo8JlW | TCP2206 | 20 | Dãy CSV. Trả số lớn thứ hai phân biệt và vị trí đầu tiên từ 0, dạng số,vị trí. |
| ORjmmeJj | UDP2207 | 11 | Nhận n;CSV, gửi CSV các số thiếu trong 1..n tăng dần. |
| P7XKUXuh | TCP2209 | 10 | Customer. Đổi tên sang TEN, Ho Dem, ngày mm-dd-yyyy sang dd/mm/yyyy và userName dạng nvhduong. |
| Pv5AaqHk | CharacterService | 13 | requestCharacter → submitCharacterCharArray. Xoay phải theo mã ASCII đầu tiên. |
| SvjNDZXg | TCP2211 | 10 | Ghép 2 frame JSON. Trả event=...;user=...;ok=1 hoặc 0. |
| WM2niYqj | DataService | 13 | getData → submitDataInt. Tổng các số. |
| ZKqdotNU | DataService | 13 | getData → submitDataString. primeCount=n;checksum=m với m là tổng tích số và vị trí từ 1 modulo 100000. |
| cMK9oPqs | UDP2209 | 10 | Student. Viết hoa đầu mỗi từ, còn lại thường. Email dạng namnvt@ptit.edu.vn với nguyen van tuan nam. |
| dFxfPTjT | ObjectService | 10 | requestProductY → submitProductY. finalPrice = price × (1+taxRate/100) × (1-discount/100). |
| dUNoDXVM | CharacterService | 12 | requestString → submitString. Đảo chuỗi. |
| eNc1hymT | RMICharacterService | 10 | Đổi số hệ 10 dạng String sang La Mã. |
| igPsveGX | RMIByteService | 10 | Trả byte[] gồm giá trị xuất hiện nhiều nhất rồi tần suất. |
| iyQ5qBGI | RMIObjectService | 12 | TicketSla. Ngưỡng LOW 72, MEDIUM 24, HIGH 8, CRITICAL 2. Khi vượt gán breached, ESCALATE_L2 nếu CRITICAL hoặc trên 96h, còn lại ESCALATE_L1. Đúng hạn MONITOR. |
| kKFbOkcs | ObjectService | 10 | requestListEmployeeY → submitListEmployeeY. Sắp ổn định theo startDate tăng dần (UTC). |
| ocRCT9gm | ObjectService | 10 | requestListCustomer → submitListCustomer. Giữ nguyên thứ tự, totalSpent > 5000, purchaseCount >= 5. |
| oiQighQU | UDP2207 | 10 | Nhận 50 số CSV, trả max,min. |
| oyXg5cVh | TCP2211 | 12 | Ghép 3 frame HTTP. Gửi METHOD;PATH;HOST, giữ query. |
| pIcOvU0k | UDP2209 | 10 | Customer. Đổi tên sang TEN, Ho Dem, ngày mm-dd-yyyy sang dd/mm/yyyy và userName dạng nvhduong. |
| qhw0yEFk | CharacterService | 10 | requestStringArray → submitCharacterStringArray. Bản luyện nhóm theo số nguyên âm aeiou tăng dần, từ trong nhóm tăng dần, nối bằng phẩy và khoảng trắng. Ví dụ gốc chưa nhất quán. |
| tVeC6asf | UDP2208 | 10 | Viết hoa ký tự đầu từng từ, còn lại viết thường. |
| tvOzGEql | TCP2209 | 10 | Laptop. Hoán đổi từ đầu và cuối của name, đảo chữ số quantity. |
| wGOKKH43 | TCP2206 | 20 | Dãy CSV. Trả khoảng cách nhỏ nhất và cặp tăng dần lớn nhất đạt nó, dạng d,x,y. Hai phần tử trùng nhau có khoảng cách 0. |
| wPKHTi1z | CharacterService | 10 | requestStringArray → submitStringArray. Thay giá trị email, phone, token bằng [EMAIL], [PHONE], [TOKEN]. Sắp ổn định ERROR, WARN, INFO. |
| wv0PF3ge | TCP2210 | 12 | Sắp ký tự tăng dần ASCII. |
| xzeLQiKU | RMIDataService | 15 | CSV số thực. Trả average=25.00;stddev=11.18;p95=40.00 với độ lệch chuẩn tổng thể, p95 thứ ceil(0.95n) từ 1. |
| zAMyZRi3 | TCP2207 | 12 | Nhận UTF rồi int s. Giải Caesar lùi s trên A-Z và a-z, giữ ký tự khác. Gửi UTF. |