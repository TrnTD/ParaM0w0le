# ParaM0w0le: ghi chú tiến độ

Đọc file này trước khi làm tiếp. Mỗi khi xong một phần, cập nhật ngay bảng "Tiến độ" và "Còn phải làm". Lỗi đã biết và gợi ý chưa làm nằm ở [IDEAS.md](IDEAS.md).

## Đang làm gì

Viết lại Param Miner 1.59 (code gốc ở `refs/param-miner`, chỉ đọc, không sửa) thành extension mới với giao diện Swing theo mock `mockups/param0w0le-ui-v3.html`. Mock bản 1 và bản 2 chỉ còn để tham khảo.

**Giao diện bản 3 (đã làm xong bằng Java 2026-12-27, chờ người dùng thử trong Burp).** Người dùng chê tab Scans của bản 2 vì một công tắc chạy hết mọi API, path bị cắt và không chỉnh riêng từng API được. Bản 3 bỏ tab Scans, đưa scan, thứ tự chạy và cài đặt vào từng API. Những gì đã làm:
- cài đặt thêm một tầng riêng cho từng API và từng scan, lưu theo project
- thứ tự scan theo lúc tick, thay cho thứ tự cố định trong `ScanKind`
- tick chỉ để chuẩn bị, bấm Start mới gửi request; API đang chạy thì scan mới tick tự chạy tiếp
- chép bộ scan và cài đặt sang API khác, có Undo
- mỗi dòng API tóm tắt scan: đang chạy, lỗi, đã dừng, có kết quả đứng trước; còn lại chỉ đếm ("3 more done, 4 more next")
- bộ lọc (làm lại 2026-12-27 vì người dùng thấy bản cũ kỳ): mỗi API ở đúng một tình trạng (`Tally.stage`): Not started, Running, Waiting, Done, Paused, Stopped, Failed. Chấm màu ở hàng lọc, chấm ở đầu cột Scans và vòng tiến độ dùng chung màu và chữ; chưa chạy là chấm rỗng. Rồi tới With finds và con bọ H M L I, Any scan, Any highlight. Bấm để lọc, bấm lại để thôi, chọn được nhiều mục, "Show all 11" bỏ hết. Bộ lọc giữ nguyên khi Burp đổi sáng tối (`TableMemory.filters`)
- nhóm còn API chưa chạy thì không bao giờ ghi "Finished", và phần trăm không lên 100
- API lỗi có nút Try again và ghi rõ lý do; DELETE bị giữ tới khi bấm Resume
- bố cục tab APIs: bảng API ở trên, request/response ở dưới, giữa hai phần có một dòng: API đang mở, tình trạng, nút Set up scans, Undo, More. Nút chạy nằm ở cột Run của bảng
- phần chỉnh scan là CỬA SỔ RIÊNG "Set up scans" (người dùng chọn cách A, 2026-12-27; cột phải và khung cạnh bảng đã bỏ vì chật). Trong Swing là `JDialog` modeless, nhớ vị trí và cỡ, đổi theo API đang bấm, trái là 15 scan, phải là cài đặt nhiều cột
- mở bằng: icon hai thanh trượt ở cột cuối mỗi dòng (sau Found, dòng nào cũng thấy, cả ô bấm được, có tooltip), bấm đúp vào dòng, nút Set up scans. Đang tick nhiều API mà bấm icon của một API trong nhóm thì mở cho cả nhóm
- cửa sổ này có: Start / Pause / Stop / Copy setup / Undo / More, 15 scan theo nhóm, số thứ tự chạy trong ô tick, nút lên xuống đổi thứ tự. Tick nhiều API thì áp dụng cho các API đã tick
- KHÔNG còn sub tab Scans / Found / Request. Phần dưới có một danh sách: dòng đầu Original request, rồi các kết quả tìm được. Bấm dòng nào thì hiện request (trái) và response (phải) của dòng đó, không bao giờ xếp dọc
- chuột phải hoặc nút More trên API: Send to Repeater, Copy URL, Copy setup to, Highlight, Add note, Remove (dòng cuối, màu đỏ, Undo được). Không cần tick, thanh nút khi tick không còn nút Remove. Kết quả: Send to Intruder, Organizer, Copy, Highlight, Add note
- tab Logger cùng kiểu: bảng ở trên, request/response ở dưới
- request/response là editor native của Burp (đã có `BurpViewer`). Mỗi bên một chữ tô sáng riêng: request tô cả dòng header/tham số tìm ra, response tô giá trị phản chiếu (hoặc status/header bị đổi), xem `ui/findings/Highlight`. Montoya chỉ cho tô một chuỗi mỗi khung (`setSearchExpression`)
- kết quả xếp nặng nhất trước, báo nhầm xuống cuối (`Finding.ORDER`). Chỉ dòng đang mở có nền hồng, dòng được tick chỉ có dấu tick
- khung log đóng sẵn thành một dòng, bấm vào để mở
- nút chọn của một kết quả: With <tên>, Asked again without it, Compare (bỏ Normal vì trùng Original request). Bấm số ở cột Found hoặc nút Show là tới thẳng kết quả. Tab Findings: bảng ở trên, cùng khung chi tiết ở dưới. Giữ Highlight, Add note và More của bản hiện tại
- báo tìm thấy nằm trên dòng Log dưới cùng, không che khung response
- tick, đổi cài đặt, chép, Start đều không hiện thông báo; chỉ báo khi tìm thấy kết quả, kèm nút Show. Undo là một nút nằm sẵn trong dòng giữa (và Ctrl+Z), chỉ hoàn tác phần chuẩn bị, không xoá kết quả

**Bảng API làm lại, có nhóm API (đã làm xong bằng Java 2026-12-27, chờ người dùng thử trong Burp).** Theo mock `mockups/api-table.html`, ngăn các API bằng kẻ mảnh. Nhóm hiện theo kiểu đường nối: không tô nền, tên to, đường nối từ mũi tên gập mở xuống từng API (người dùng chọn kiểu 2 trong `mockups/group-layout.html`, bỏ dải nền xám). Kiểu 1 (danh sách bên trái) để dành, xem `IDEAS.md`. Hành vi:
- mỗi lần xem một host, đổi host bằng ô chọn ở trên (`HostBar`). Cạnh đó là ring cho cả host, đếm theo scan: done, running, waiting, paused, failed, not started. Số 0 thì ẩn
- cột tự vừa theo chữ (`ColFit`), kéo mép cột được, bấm đúp mép để về tự động, bấm tên cột để sắp xếp. Hẹp thì ẩn dần Requests, Status, Length, tác dụng của kết quả
- Found: mỗi kết quả một dòng, con bọ H/M/L/I, tên, loại input (Header, Query, Body, Cookie), tác dụng. Quá 4 thì hiện 3 và dòng "n more", bấm dòng đó thì hiện đủ ngay trong bảng, bấm "Show less" thì thu lại (`MoreFindsTest`; trước đây chỉ mở kết quả thứ 4 ở dưới, người dùng tưởng nút hỏng). Bấm vào một kết quả là mở đúng kết quả đó. Ở dòng API đang chọn, cả cụm kết quả nằm chung trên một nền trắng (bản tối: nền tối); cái đang mở có nền hồng nhạt và vạch hồng bên trái, cùng kiểu với dòng API. Con bọ luôn giữ màu mức độ, không đổi màu khi chọn
- ít API thì bảng tự thấp lại, tối đa 60% chiều cao. Người dùng kéo vạch thì giữ nguyên, bấm đúp vào vạch để về tự động
- **cột Run** (`ui/apis/Go`, `Runs`, `RowButtons`): mỗi dòng luôn có đúng hai nút, không bao giờ đổi chỗ. Nút đầu tự đổi hình theo tình trạng: Start hoặc Resume, Pause, chạy lại, hoặc chọn scan nếu chưa có scan nào. Nút sau là Stop, không có gì để dừng thì mờ đi. Chạy lại một API bị dừng hay bị lỗi thì chạy luôn cả scan chưa chạy. Bấm ở dòng đã tick thì áp dụng cho mọi API đã tick. Bấm không làm đổi API đang mở
- **nhóm**: tick rồi bấm Group them, thứ tự tick là thứ tự chạy, đặt tên ngay. Dòng nhóm có ring nhỏ, tổng kết quả, tổng request, hai nút của cột Run cho cả nhóm, menu "...", nút Set up scans cho cả nhóm
  - One by one hoặc All at once. Scan lỗi thì chạy tiếp hoặc dừng nhóm. Nhóm chạy xong bấm Run again là chạy lại từ API đầu
  - API đang chạy dở được chạy nốt, dù có API khác kéo lên trên. API DELETE bị giữ ở giữa thì cả nhóm đứng chờ tới khi bấm Resume. Thử lại riêng một kết quả thì không phải chờ tới lượt
  - vào nhóm đang chạy thì API tự xếp hàng, ra khỏi nhóm đang chạy thì API dừng. Nhóm chưa chạy thì không gửi gì
  - lưu theo project, mở lại thì không nhóm nào tự chạy
- **New group** (nút hồng cuối hàng bộ lọc, luôn hiện, hàng hẹp thì bộ lọc xuống dòng còn nút đứng yên; chưa có API nào thì hàng host ẩn đi): tạo nhóm trống, đặt tên ngay. Nhóm trống luôn hiện, kể cả khi đang lọc, để lọc rồi kéo API vào. Nhóm chỉ mất khi người dùng bỏ nó, kéo hết API ra thì nhóm vẫn còn. Được lưu theo project
- **thêm nhanh từ Burp**: `Ctrl+Alt+G` trong khung request/response mở ô chọn nhóm (`ui/add/QuickGroup`): nhóm vừa dùng ở trên cùng, gõ để lọc, gõ tên mới để tạo nhóm, Enter là xong. Chuột phải có thêm mục "Add to <nhóm vừa dùng>" bấm một lần. Phím tắt chỉ ăn trong khung soạn request vì API của Burp chỉ cho vậy
- **kéo thả**: tay cầm sáu chấm ở đầu mỗi dòng, nắm chỗ khác trên dòng cũng kéo được (cả cột Found). Chưa có nhóm nào thì thả API này lên API kia để tạo nhóm mới, API được thả lên chạy trước. Đã có nhóm thì đổi thứ tự, sang nhóm khác, ra khỏi nhóm, kéo cả loạt đang tick, kéo dòng nhóm để đổi thứ tự nhóm. Có nhãn cạnh chuột, tới mép thì tự cuộn, Escape là hủy. Chỉ đổi thứ tự được khi bảng đang xếp theo Order
- **Tên làm server không trả lời** (`scan/guess/LateNames`): không viết sẵn tên nào. Nhóm nào timeout thì để riêng, scan chạy tiếp. Hết danh sách mới chia nhỏ (16 phần) rồi thử từng tên, luôn từng request một, cách nhau "Gap while looking for names that time out" (1000 ms). Chờ nhanh = 5 lần lúc bình thường, ít nhất 3 giây; kết luận thì chờ đủ "Longest wait for an answer" (10 giây, mọi scan đều dùng, 0 là theo Burp). Mỗi API một kết quả "No answer" mức Info, tên của nó là cả danh sách (`Finding.names()`), không tính vào "Stop at the first find on a host". Sau mỗi timeout gửi một request bình thường, hỏng 3 lần liền thì tự Pause API và nói lý do (`ApiEntry.pause`)
- **Ô cài đặt tự lưu** (`ui/settings/SettingRow`): ngừng gõ 0,6 giây, bấm ra ngoài hay Enter đều lưu, ô xanh lên kèm dấu tích 2 giây (`SearchField.showSaved`). Esc trả lại giá trị trước khi gõ. Đường dẫn file chỉ lưu khi rời ô hoặc Enter
- **Thanh tiến độ dưới tên scan** (`ui/apis/ScanBar`): scan đang chạy, tạm dừng, bị dừng hay bị lỗi có thêm một dòng "5,167 of 6,541 names". Đây là số tên, không phải số request. Lúc tìm tên bị timeout thì ghi "finding timeouts, 128 left". Scan chỉ có một bước thì không có thanh. Mock: `mockups/scan-progress.html`, cách 2
- **Kết quả ở dòng nhóm** (`ui/apis/GroupCell`): mỗi mức một con bọ kèm số riêng, ví dụ M 2, I 1. Mức không có thì không hiện
- **Sửa request**: bấm vào API là request gốc mở ở khung dưới và gõ được luôn, không có nút Edit request (bỏ 2026-12-28 theo ý người dùng). Bấm vào kết quả (cột Found hoặc cột trái) mới mở bằng chứng, khung này chỉ xem. Có kết quả mới thì khung không tự nhảy đi. Đây là khung sửa gốc của Burp (`burp/BurpEditor`, `ui/findings/OriginalEditor`). Khác bản đã lưu thì hiện Save (Ctrl+Enter) và Cancel. Chữ chưa lưu được giữ theo từng API (`ui/Drafts`). Lưu thì scan về not started, kết quả giữ nguyên, có Undo, không cho đổi Host, không cho trùng API đã có. Khung thật trong Burp chưa được thử, test dùng khung giả
- **Hotkeys** trong tab Settings: 6 phím tắt trong khung request của Burp, bấm vào ô rồi nhấn phím mới, Turn off để tắt, có hiệu lực ngay (`settings/Hotkey`, `burp/Hotkeys`, `ui/settings/HotkeyBox`). Phím trùng trong extension thì không cho lưu, Burp từ chối thì báo đỏ dưới phím đó. **Khác các cài đặt khác: phím tắt nhớ chung cho mọi project** (Preferences của Burp, `settings/HotkeyState`), vì trùng với extension khác thì project nào cũng trùng. Menu chuột phải ghi phím, chỉ khi mở từ khung request
- **See the names** trong Set up scans (`ui/setup/WordsPanel`): kê mọi tên scan sẽ thử trên một API, đúng thứ tự, kèm nơi lấy ra tên đó. Thêm tên (thử trước tiên), Skip, Put back, Undo, tìm, lọc, copy. Chỉ đổi cho scan đó của API đó, tính từ lần chạy sau. Lưu ở hai cài đặt "Also try these names" và "Skip these names" nên chọn nhiều API thì sửa thẳng ở đó. Tên bị bỏ thì không gửi, dù lấy từ nguồn nào, trừ khi bấm Check again
- **Add to group** trong menu chuột phải của Proxy, Repeater, Target (`burp/GroupPicks`): các nhóm của đúng host, mọi nhóm trống và "New group...". **Không tự tick scan nào** (người dùng đã chê việc tự tick 7 scan): thêm xong thì bấm nút chính của nhóm để chọn scan cho cả nhóm. API đã có thì giữ scan của nó. Gõ trùng tên nhóm vào được (không phân biệt hoa thường) thì vào nhóm đó. API đã có thì chuyển vào nhóm chứ không thêm bản thứ hai. Nhiều host thì mỗi host một nhóm mới
- Undo được mọi việc với nhóm, tên nhóm, thứ tự, sửa request, Add APIs
- con bọ dùng ở bảng API, danh sách kết quả và tab Findings (`ui/kit/Bug`). Màu Medium cam tươi `#e86a00`, người dùng chưa nói rõ
- bỏ ô chọn sắp xếp (thay bằng bấm tên cột) và nút Start all. Kiểu xếp "Newest" không còn, xem `IDEAS.md`

## Quy tắc bắt buộc

1. Không dồn code vào một file. Mỗi class một việc, mỗi scan một file, mỗi màn hình một file.
2. Làm tới đâu ghi vào file này tới đó. Đề xuất gì mà chưa làm thì ghi ngay vào `IDEAS.md`.
3. Lõi scan không gọi thẳng Burp API. Chỉ package `burp` (và `ParaM0w0leExtension`) được import `burp.api.montoya`. Nhờ vậy test chạy được mà không cần mở Burp.
4. Chữ trên giao diện bằng tiếng Anh, câu ngắn, không dùng từ kỹ thuật về thuật toán.
5. Không làm nửa vời. Danh sách nào cũng phải có đủ các thao tác ở mục "Danh sách nào cũng phải có" bên dưới.

## Tiến độ

Cập nhật ngày 2026-12-30. Build sạch, 394 test đều qua. **Chưa nạp thử vào Burp thật.**

| Phần | Trạng thái |
|---|---|
| Khung project, wordlist | Xong |
| Danh mục cài đặt, giá trị riêng cho từng scan và từng API | Xong |
| Lưu cài đặt riêng cho từng project, và thêm vào một file nếu người dùng chọn | Xong, mới thử với project giả |
| So sánh response, xác nhận kết quả | Xong |
| 15 kiểu scan | Xong, đã thử trên trang web giả |
| Hàng đợi nhiều API, luồng, giới hạn tốc độ, tạm dừng | Xong |
| Nối với Burp: gửi request, menu chuột phải, phím tắt, issue, Organizer, proxy, Collaborator | Viết xong, mới thử với Burp giả |
| Giao diện bản 3: APIs, cửa sổ Set up scans, Findings, Logger, Settings, log, Add APIs, Speed | Xong, đã xem ảnh chụp sáng và tối |
| Bảng API mới: nhóm, ring, con bọ, kéo thả, sửa request, Add to group | Xong, đã xem ảnh chụp sáng và tối, test bằng chuột giả |
| Xoá, hoàn tác, tô màu, ghi chú, chọn nhiều, lọc, copy, xuất file trên mọi danh sách | Xong, xem hai mục bên dưới |
| Lưu API, kết quả, màu, ghi chú vào project của Burp | Xong, mới thử với project giả |
| Nút không viền, chỉ chỗ cần để ý mới có màu. Lọc theo API ở Findings, Logger và khung log | Xong |
| Thử trong Burp thật | **Chưa làm** |

## Còn phải làm

1. Nạp `build/libs/ParaM0w0le.jar` vào Burp (Extensions, Add, Java) rồi thử theo danh sách:
   - Tab hiện đúng, đổi Burp sang giao diện tối hoặc sáng thì màu đổi theo.
   - Chuột phải một request, chạy "Run the usual scans", thấy kết quả trong tab và trong Target, Site map.
   - Bấm icon cuối dòng API: cửa sổ Set up scans hiện trước Burp, bấm API khác thì nội dung đổi theo, sang tab khác của Burp thì cửa sổ ẩn, quay lại thì hiện.
   - Chuột phải vài request trong Proxy, Add to group, New group: nhóm hiện trong tab APIs, chưa có scan và chưa gửi gì. Chọn scan cho nhóm, bấm Start, các API chạy lần lượt.
   - Chưa có nhóm nào: kéo một API thả lên API khác, phải ra nhóm mới và hiện ô đặt tên.
   - Kéo API lên xuống, sang nhóm khác, kéo tới mép bảng để cuộn, Escape giữa chừng.
   - Mở một kết quả: header/param được tô sáng trong Request, giá trị phản chiếu được tô sáng trong Response.
   - Tick scan, đổi thứ tự, đổi cài đặt cho một API, lưu project rồi mở lại: còn nguyên và chưa chạy.
   - Request HTTP/2, và response nén gzip hoặc brotli.
   - Khung request, response của Burp hiện đúng trong Logger và Findings (Pretty, Raw, Hex, menu chuột phải), kể cả sau khi đổi sáng tối.
   - Ctrl+R khi con trỏ nằm trong khung request của kết quả: Repeater mở đúng một tab, có đúng header hay param tìm được. Phím tắt Ctrl+Alt+M, Q, H, C, B trong khung soạn request. Đổi hoặc tắt một phím ở Settings > Hotkeys: phím cũ có trả lại cho extension khác ngay không, và Burp có báo lỗi khi phím đã có chủ không.
   - Ctrl+Alt+G trong Repeater và Proxy: ô chọn nhóm hiện giữa cửa sổ Burp, con trỏ nằm sẵn trong ô gõ, Enter thêm vào nhóm. Chuột phải lần sau có mục "Add to <nhóm>".
   - New group: đặt tên, kéo API vào, đóng mở lại project thì nhóm trống vẫn còn.
   - Bật "Add dynamic cachebuster" rồi duyệt web qua proxy, trang vẫn chạy bình thường.
   - Gỡ extension khi đang scan, Burp không treo.
   - Menu chuột phải, bảng chọn màu, hộp ghi chú và thanh Undo hiện đúng chỗ (ảnh chụp không thấy được các phần này).
   - Lưu project, tắt Burp, mở lại: API, kết quả, màu và ghi chú còn nguyên, và không có request nào tự gửi.
   - Mở hai project khác nhau: cài đặt của project này không hiện ở project kia.
   - Bấm "Also save to a file" trong Settings, đổi một cài đặt rồi gỡ extension ngay: file có giá trị mới. Sửa file bằng tay rồi mở lại project: Settings hỏi dùng bên nào.
   - Đang scan thì bấm chậm qua từng dòng trong Findings, danh sách API và Logger: bấm một lần là phải ăn.
   - Mở ô chọn API, gõ để tìm, Enter để chọn, Esc để đóng, bấm ra ngoài cũng đóng.
   - Đóng, mở, kéo và phóng to khung log. Nút More ở khung log mở menu đúng chỗ khi khung nằm sát đáy.
   - Đang scan thì cuộn khung log lên: bảng phải đứng yên và hiện nút "n new".
   - Xuất Logger ra XML rồi mở bằng công cụ khác, xuất Findings ra HTML.
2. Lỗi đã biết và những phần chưa làm: xem `IDEAS.md`.

Hai điều nên biết:

- Xoá một kết quả ở đây không xoá issue đã gửi sang Burp.
- "Identify backend parameters" không cần port: trong bản gốc đó chỉ còn là mục menu, phần xử lý đã bị comment hết.

## Danh sách nào cũng phải có

| Thao tác | Phím | Ghi chú |
|---|---|---|
| Xoá | Delete | Xoá ngay, hiện thanh "Undo" |
| Hoàn tác | Ctrl+Z | |
| Tô màu | nút Highlight, menu chuột phải | Cùng 9 màu với Burp |
| Ghi chú | Ctrl+M | |
| Chọn hết, copy | Ctrl+A, Ctrl+C | |
| Gửi Repeater, Intruder | Ctrl+R, Ctrl+I | Gửi request đang xem ở khung dưới. Không làm nút riêng, người dùng đã bỏ |
| Mở | Enter | |

Dùng lại đồ có sẵn trong `ui/kit`: `RowMenu` (menu và phím tắt), `PickedBar` (nút Highlight, Add note, Delete), `Toast.undo`, `NoteDialog`, `SaveFile`. Đừng viết lại cho từng màn hình.

Nút thường để trung tính, không gọi `tone()`. Chỉ các nút này có màu: việc chính của màn hình (nền hồng), xoá và dừng hẳn (chữ đỏ), Resume (chữ xanh), mức độ log đang bật. Nút hay bộ lọc đang bật thì tự có nền hồng nhạt. Người dùng đã chê cả lúc thiếu màu lẫn lúc quá nhiều màu, nên `ButtonColourTest` và `ButtonColoursTest` giữ danh sách nút được có màu. Ý nghĩa từng màu ghi trong `ui/kit/Tone`. Ô lọc theo API dùng `ui/ApiPicker`.

Bảng nào tự chọn lại dòng khi làm mới thì phải xem `getValueIsAdjusting()` trước, vì người dùng có thể đang giữ chuột. Test việc bấm chuột bằng `support/Hand` và gọi `Tick.of(tab)` giữa lúc nhấn và lúc thả, không dùng `setRowSelectionInterval`: cách đó đã để lọt lỗi bấm finding không ăn.

Riêng từng màn hình:

- **APIs**: bảng API ở trên (`ui/apis/ApiGrid` giữ dòng, `GridMouse` lo bấm chuột, `ApiDrag` và `DropPlace` lo kéo thả, `ApiCell` và `GroupCell` lo vẽ, `GroupActions` lo các việc với nhóm), kết quả và request/response ở dưới. Bấm dòng để mở, bấm ô tick để chọn nhiều (Shift chọn cả đoạn, Ctrl+bấm thêm dòng). "All names" nằm trong menu More, mở cửa sổ riêng, thử lại từng tên và xuất CSV.
- **Set up scans** (`ui/setup`): cửa sổ riêng cho API đang mở hoặc các API đang tick. Mọi thao tác scan nằm ở lớp `Setup`. `KindRow` và `KindTicks` dùng chung với tab Settings.
- **Add APIs**: lọc theo host, method, scope, bỏ file tĩnh. Dán được request, nhiều lệnh curl, hoặc mỗi dòng một URL. Thứ tự tick là thứ tự chạy. "Add, start later" thêm vào mà chưa gửi gì.
- **Findings**: xuất HTML, JSON, CSV. Kiểm tra lại từng kết quả. Đánh dấu báo nhầm.
- **Logger**: xuất CSV, XML (đúng byte gốc). Xoá theo nhóm. Dòng có màu hoặc ghi chú được giữ lại khi đầy, tối đa nửa giới hạn.
- **Settings**: bên trái là bộ scan tick sẵn cho API mới (không đụng tới API đã có) và mặc định của từng scan. Giá trị dùng theo thứ tự: riêng API, riêng scan, dùng chung. Mọi nhóm trên một trang, tự chia cột theo bề ngang (`ui/kit/Columns`). Các công tắc cùng loại gom thành hàng nút (`SettingChips`, khai báo bằng `Setting.chip`). Xuất, nhập và Reset all nằm trong nút More. Lưu thêm vào file, dùng lại hoặc xoá cài đặt của bản cũ.
- **Khung log**: mỗi lần scan là một dòng (`model/ScanRun` gắn vào từng dòng log, `ui/log/RunBook` gom lại), số liệu tự chạy.
  - Rộng từ 1100 px thì các bước nằm ở khung bên phải. Hẹp hơn thì bấm vào dòng để mở các bước ngay bên dưới.
  - Đang ở cuối bảng thì chạy theo dòng mới, cuộn lên hoặc chọn một dòng thì đứng yên và hiện nút "3 new" (`ui/log/rows/Tail`). Esc để quay về cuối.
  - Xoá một lần scan là xoá cả những dòng đang bị bộ lọc giấu. Copy và lưu thì chỉ lấy dòng đang hiện.
  - Đóng lại thì còn một dòng mỏng, bấm vào đâu trên đó cũng mở lại.

## Lệnh hay dùng

| Lệnh | Làm gì |
|---|---|
| `./gradlew build` | Biên dịch, chạy test, tạo `build/libs/ParaM0w0le.jar` |
| `./gradlew test --tests '*GuessScanTest'` | Chạy một lớp test |
| `./gradlew snapshots -Pflatlaf=<thư mục cài Burp>/.install4j/flatlaf.jar` | Chụp mọi màn hình ra `build/snapshots`, không cần mở Burp |
| thêm `-Pshots=logger.LogSnapshots`, `settings.SettingsShots`, `kit.KitShots`, `apis.DragShots` hoặc `FindingShots` | Chụp kỹ hơn từng màn hình: nhiều dòng, có màu, rỗng, lỗi |

## Code nằm ở đâu

Gốc: `src/main/java/com/trntd/param0w0le/`

| Package | Việc |
|---|---|
| `ParaM0w0leExtension` | Điểm vào của Burp, chỉ nối các phần với nhau |
| `net` | Request, response, cổng gửi `Transport` |
| `util`, `log` | JSON, chuỗi ngẫu nhiên, nhật ký, và `RequestLog` giữ mọi request đã gửi |
| `model` | API, scan, kết quả. `ScanKind` là danh sách 15 scan |
| `settings`, `settings/catalog` | Giá trị cài đặt, và danh mục từng mục. `SettingsHome` lo việc lưu vào project, `LinkedFile` lo file gắn thêm |
| `diff` | So sánh response, xác nhận khác biệt là thật |
| `engine` | `ScanEngine` lo danh sách và scan, `Workers` lo các luồng, `Groups` và `GroupBook` lo nhóm API, `ApiBook` giữ danh sách API, còn lại là tốc độ và kho kết quả |
| `save` | Lưu và đọc lại project. Phần gọi Burp nằm ở `burp/ProjectVault` |
| `scan/guess` | Đoán tên. `send` là cách gửi tên theo từng loại input |
| `scan/followup` | Kiểm tra thêm sau khi tìm thấy một tên |
| `scan/check`, `inject`, `mutate`, `ssrf` | Các scan kiểm tra lỗi |
| `burp` | Mọi thứ gọi Burp API |
| `ui/kit` | Nút, bảng, màu, bố cục dùng chung |
| `ui/apis`, `setup`, `findings`, `logger`, `settings`, `add`, `log` | Mỗi màn hình một package. `findings/compare`, `findings/export` và `log/rows` là phần con |

Muốn thêm một scan: thêm vào `ScanKind`, viết lớp scan, nối trong `scan/Scans`, khai báo cài đặt trong `settings/catalog`, thêm test. Giao diện và menu chuột phải tự có thêm mục.

Muốn thêm một cài đặt: khai báo trong `settings/catalog` và đọc nó ở nơi dùng. `SettingsTest` báo lỗi nếu có mục khai báo mà không ai đọc.

Test dùng `support/Stage` (danh sách API đủ mọi tình trạng, để chụp hình), `support/FakeSite` (trang web giả) và `burp/FakeBurp` (Burp giả).

## Quyết định đã chốt

- Một target, nhiều API. Mỗi API có bộ scan, thứ tự và cài đặt riêng. Không có nút nào bật một scan cho mọi API cùng lúc, muốn vậy phải tick các API trước.
- API dùng method DELETE bị giữ lại cho tới khi bấm Resume, vì scan có thể xoá dữ liệu thật.
- Tick chỉ là chuẩn bị, bấm Start mới gửi request. API đang chạy thì scan mới tick tự chạy tiếp.
- Đổi cài đặt không hiện thông báo, chỉ báo khi tìm thấy kết quả, ngay trên dòng log.
- Vào nhóm chỉ là sắp xếp, bấm Start ở nhóm mới gửi request. Mỗi API chỉ ở một nhóm, mỗi nhóm một host. **Nhóm trống chưa thuộc host nào**: hiện ở mọi host, mọi menu chuột phải, và tạo được cả khi chưa có API nào. API đầu tiên vào thì nhóm nhận host đó, hết API thì lại thành nhóm trống. Muốn biết nhóm nào dùng được cho một host thì hỏi `Groups.on`, đừng so `ApiGroup.host()`. `FreeGroupTest` giữ các điều này.
- Bấm Pause thì việc mới chỉ xếp hàng, không tự chạy.
- Chuột phải scan một API đã có trong danh sách thì scan đó chạy trên chính API đó, không thêm dòng mới.
- Burp Community không có danh sách issue, nên kết quả được gửi sang Organizer.
- Màu sáng hay tối đi theo Burp, nên không có nút đổi màu như trong mock.
- Bản sáng chỉ có một nền trắng, các khung ngăn nhau bằng đường kẻ, dòng đang chọn màu hồng nhạt. Không trộn nhiều sắc xám (người dùng đã chê). Màu nền và chữ nằm ở `ui/kit/Palette`, màu nút ở `ui/kit/Tone`, màu mức độ log ở `ui/log/LevelTone`. Nút không có viền.
- Kết quả bị đánh dấu báo nhầm nằm nguyên chỗ cũ trong ô Found và cột trái phía dưới, con bọ và tên chuyển xám, có nút **Restore** ngay trên dòng. Không được đếm vào found, H/M/L/I và tab Findings. Từ 3 cái trở lên, hoặc ô đã đầy, thì gom vào dòng "3 false positives", bấm để mở ra (`FoundLine`). Nút False positive ở dưới đổi thành Restore tại chỗ, cùng bề rộng. Người dùng chọn cách A trong `mockups/rounded-rows.html`. `RestoreTest` giữ các điều này.
- Tab Findings: nút ở phần dưới chỉ đổi **đúng API đang xem**, vì một API báo nhầm không có nghĩa API khác cũng nhầm. Đổi cho mọi API thì vào More, "On all N APIs" (luôn ghi rõ số). Nút phía trên bảng, phím tắt và chuột phải trên bảng tác động lên cả dòng đang chọn. Danh sách "Found on" chia theo host, tên trùng thì nối thêm query, cổng hoặc mã trả về (`ApiNames`). `OneApiTest` giữ các điều này.
- Nền của dòng đang chọn và dòng tô màu bo góc 4 px (`kit/RoundBack`), chừa mép phải 6 px, kẻ mảnh sát trên và dưới được ẩn để không cắt ngang góc. Vạch hồng nằm trong nền nên cong theo góc. Bảng ở tab Findings và Logger vẫn vuông.
- Dòng tên nhóm không tô nền. Người dùng đã chê màu xám, và chê nhóm với API đang chọn lẫn vào nhau. Nhóm nổi lên nhờ tên to, đường nối (`GroupLine`) và API thụt vào (`ApiCell.INDENT`). Chỉ API đang chọn hoặc được tô màu mới có nền. Phần "Not in a group" không phải nhóm nên tên nhỏ, chữ nhạt, không có đường nối. `GroupLineTest` giữ các điều này.
- Chạy, tạm dừng và dừng chỉ nằm ở cột Run, không đưa vào chuột phải, menu "..." của nhóm hay dòng giữa (người dùng yêu cầu). Cửa sổ Set up scans có nút chữ riêng, Pause all ở trên cùng là cho cả extension.
- Nút trong bảng luôn phải có nền, không để chữ hay hình trơ (người dùng đã chê "nhìn như chữ"). Trên dòng có màu, nền nút sáng hơn nền dòng. `RunColumnTest` giữ điều này.
- Thanh kéo giữa các khung để nguyên kiểu mặc định của Burp, không tự vẽ.
- Hộp thoại Add APIs không ước lượng số request như trong mock.
- Tab Logger ghi mọi request các scan gửi, chỗ ghi duy nhất là `engine/Sender`. Giữ tối đa 10.000 request hoặc 1.000 MB trong file tạm của Burp, đầy thì bỏ cái cũ nhất và báo trên màn hình.
- Request và response luôn hiện bằng khung gốc của Burp (`burp/BurpViewer`), không tự vẽ bằng ô chữ. `Exchange.raw` giữ đối tượng `HttpRequestResponse` gốc, dùng cho Logger, Findings, Issue, Organizer, Repeater và Intruder. Chỉ phần Compare là tự vẽ, vì API của Burp không cho nhúng khung so sánh.
- "Check again" và "Test again" chạy như một việc riêng (`ScanJob.check`), không huỷ và không xoá số liệu của scan chính.
- Mở lại project thì không tự gửi request nào. Scan đang dở được giữ lại, chờ bấm Resume.
- Hoàn tác việc xoá API chỉ xếp hàng lại những scan đang dở lúc xoá. Scan người dùng đã dừng thì vẫn dừng.
- Cài đặt nằm trong project của Burp, không dùng chung giữa các project. Lúc mở, bản trong project là bản đúng. File gắn thêm mà khác đi thì chỉ hỏi, không bao giờ tự ghi đè. Preferences của Burp chỉ để đọc hoặc xoá cài đặt bản cũ. Khoá mới trong file project không được bắt đầu bằng `api.` hoặc `find.`.
- Không tự làm mới giao diện khi người dùng đang giữ chuột trong tab (`ui/HeldMouse`), thả ra thì làm mới ngay.
- Danh sách có ô tìm phải mở bằng `ui/kit/Pop`, không dùng JPopupMenu, vì popup thường không nhận được chữ gõ vào.
- 5 cài đặt cũ bị bỏ, lý do hiện ở cuối tab Settings.

## Ra bản mới

Commit vào `main`, rồi đẩy một tag dạng `v1.2.3`. GitHub tự build, chạy hết test, kiểm tra jar và đăng release (`.github/workflows/release.yml`, `.github/scripts/check_jar.py`). Tag quyết định số bản, không cần sửa `build.gradle`. Test bấm trên giao diện thật nên chạy trên máy Windows của GitHub, không phải Ubuntu. Có test lỗi thì không có release nào được đăng.

## Khác Param Miner

- So sánh thêm danh sách khoá JSON và danh sách thẻ XML trong response.
- Thử trước các từ lấy từ chính target.
- Có giới hạn request mỗi giây, và tự chậm lại khi gặp 429 hoặc 503.
- Payload injection được mã hoá theo loại input, để đỡ báo nhầm.
- Đoán tên trong body XML: thêm thẻ cạnh các thẻ có sẵn, giữ nguyên namespace. Kết quả dạng này được báo là "XML element".
- Cuối mỗi lần đoán tên có thêm một request sạch, để phát hiện giá trị bị server lưu lại.
- Fat GET và Rails chỉ thử trên query param.
- Nhận ra tên miền gốc bằng một danh sách đuôi ngắn, không dùng Public Suffix List đầy đủ. Đuôi lạ có thể bị nhận sai.
- Sửa hai lỗi của bản gốc: cỡ nhóm header ban đầu, và phép so mã trạng thái khi thử đầu độc cache.
