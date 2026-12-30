# Gợi ý để làm sau

Những việc đã phát hiện hoặc đề xuất nhưng chưa làm. Muốn làm mục nào thì nói số của mục đó.

Mỗi mục ghi: đang ra sao, nên sửa thế nào, sửa ở đâu. Làm xong thì chuyển xuống phần "Đã làm" kèm ngày. Đường dẫn tính từ `src/main/java/com/trntd/param0w0le/`.

## Lỗi

### 2. Issue có thể bị trùng trong Burp
- **Đang ra sao:** ParaM0w0le báo mỗi lỗi một lần trên mỗi API. Nhưng nếu xoá kết quả hoặc API ở đây rồi quét lại, issue được thêm lần nữa trong khi issue cũ vẫn còn trong Burp. Param Miner cũ cũng không lọc trùng khi quét lại, Burp chỉ gộp các issue cùng tên vào một dòng.
- **Nên sửa:** trước khi thêm, xem Burp đã có issue cùng tên, cùng URL và cùng header (hoặc param) chưa. Có rồi thì bỏ qua và ghi một dòng vào log.
- **Ở đâu:** `burp/IssueReporter.java`, dùng `api.siteMap().issues(...)`.
- **Ghi ngày:** 2026-12-26

### 26. Session hết hạn giữa chừng thì sót kết quả mà không báo
- **Đang ra sao:** scan không nhận ra session đã hết hạn. Tên thử trong lúc bị 401 vẫn tính là đã thử, Resume không thử lại, scan vẫn ghi "Finished". Đã đo bằng server giả: param `secret` nằm trong đoạn hết hạn bị bỏ sót, chạy lại bằng session mới thì tìm ra. Chuẩn so sánh (`GuessSession.normal`) còn học luôn trang 401 là bình thường.
- **Sửa session ngay trên request gốc thì:** phải sửa từng API, mọi scan của API đó về chưa bắt đầu, kể cả scan đã xong. API trong nhóm đang tạm dừng thì vừa bấm Save đã tự chạy lại, không chờ Resume (`ScanEngine.edit` gọi `plan.start` khi nhóm `going`).
- **Nên làm:** (1) nút "Update session": dán Cookie, Authorization mới hoặc cả request mới, áp dụng cho các API đang chọn hoặc cả host, ghi rõ số API. Scan đã xong thì giữ, scan dở thì chạy lại từ đầu, API đang tạm dừng thì vẫn tạm dừng. (2) Tự nhận ra hết hạn: response đang bình thường chuyển sang 401, 403 hoặc chuyển về trang đăng nhập liên tục, gửi lại request gốc cũng vậy, thì tạm dừng API và báo. (3) Edit trong nhóm đang tạm dừng thì giữ tạm dừng.
- **Ở đâu:** `engine/ScanEngine.java` (`edit`), `scan/guess/GuessSession.java`, `engine/Sender.java`, `ui/add/RequestEdit.java`.
- **Ghi ngày:** 2026-12-28

### 27. Sửa request lúc Pause rồi Resume chạy tiếp với request mới
- **Đang ra sao:** Save luôn đưa mọi scan của API về chưa bắt đầu, kể cả khi chỉ thay session. `Prober` chép request lúc scan bắt đầu, và `ScanEngine.edit` huỷ hết scan.
- **Người dùng đã gặp (2026-12-28):** sửa session xong bấm chạy lại thì vẫn gửi session cũ. Đã đo: chữ chưa bấm Save chỉ là bản nháp (`ui/Drafts`), nút ở cột Run không xem tới, nên Resume gửi bản cũ mà không báo gì. Phải sửa: bấm chạy khi còn bản nháp thì tự lưu rồi chạy bằng bản mới, bản nháp sai thì không chạy và nói vì sao.
- **Người dùng đề nghị (2026-12-28):** Pause, sửa thẳng trên request gốc, bấm Resume thì scan chạy **tiếp** với request mới.
  - Chỉ đổi giá trị header (Cookie, Authorization...): scan đã xong giữ nguyên. Scan dò tên đang dở thì đo lại `normal` bằng request mới, thử lại các tên đã thử lúc response là 401 hoặc trang đăng nhập, rồi chạy tiếp. Scan kiểm tra ngắn đang dở thì chạy lại riêng nó.
  - Đổi method, đường dẫn, param hoặc body: kết quả cũ không còn đúng, scan chạy lại từ đầu, nói rõ trước khi lưu.
- **Ở đâu:** `engine/ScanEngine.java` (`edit`), `scan/guess/Prober.java`, `scan/guess/GuessSession.java`, `ui/findings/OriginalEditor.java`.
- **Ghi ngày:** 2026-12-28

## Tính năng

### 35. Tắt Burp hoặc nạp lại extension thì scan đang dở chạy lại từ đầu

- **Hiện tại:** Pause rồi Resume thì chạy tiếp đúng chỗ, vì scan vẫn nằm trong bộ nhớ. Đóng Burp, nạp lại extension hay bấm Stop thì scan đó mất chỗ đang dừng, Resume chạy lại từ tên đầu tiên. Scan đã xong và kết quả thì còn.
- **Nên làm:** lưu các tên đã thử xong của scan đang dở, lần sau bỏ qua chúng. Cần xem lại khi người dùng đã đổi request hoặc wordlist.

### 37. Khó thấy chỗ đổi nhóm sang chạy song song
- **Người dùng gặp (2026-12-29):** tưởng 2 API trong cùng nhóm không chạy song song được. Chức năng đã có, nhưng nằm trong nút "..." của nhóm (All at once), còn mặc định là One by one.
- **Nên làm:** bấm được thẳng vào chữ "one by one" trên dòng nhóm để đổi. Khi một API đang chờ API khác trong nhóm thì có nút "Run now too" ở dòng giữa màn hình.
- **Ở đâu:** `ui/apis/GroupCell.java`, `ui/apis/GridMouse.java`, `ui/apis/ActionLine.java`.
- **Ghi ngày:** 2026-12-29

### 28. Bỏ qua tên nhanh hơn
- **Đang ra sao:** cửa sổ "See the names" đã xem, thêm và bỏ được từng tên (xem mục Đã làm). Còn thiếu ba việc dưới đây.
- **Nên làm:** cho dùng `*` khi bỏ tên (ví dụ `utm_*`). Thêm "Skip this name" vào menu chuột phải ở cửa sổ Names tested và ở kết quả. Xuất danh sách ra file (giờ chỉ copy được).
- **Ở đâu:** `scan/guess/KnownNames.java` (`skips`), `ui/setup/WordsPanel.java`, `ui/apis/NamesPanel.java`, `ui/findings/FindingButtons.java`.
- **Ghi ngày:** 2026-12-28

### 31. Scan đứng yên ở một số % mà không nói đang làm gì
- **Người dùng gặp (2026-12-28):** Query params đứng ở 74% rất lâu, 682 request, đã tìm ra `Page`.
- **Đã thử trên server giả, có hai lúc bị vậy:**
  1. % chỉ tăng khi xong một nhóm tên mới. Lúc chia nhỏ nhóm để tìm đúng tên, xác nhận và kiểm tra thêm thì % đứng yên: đo được 207 request ở cùng một số %. Server chậm thì mất nhiều phút.
  2. Server không trả lời một request: cả % lẫn số request đứng yên, log không ghi gì. `BurpTransport` không đặt giới hạn thời gian chờ, và `Sender` gửi tối đa 3 lần cho mỗi request.
- **Đã làm 2026-12-28:** giới hạn thời gian chờ (mục 33), cột Scans ghi "finding timeouts" ở đoạn cuối.
- **Còn lại:** cột Scans ghi việc đang làm trong lúc scan: "narrowing down 128 names", "checking Page", "waiting for the server 8s".
- **Ở đâu:** `scan/guess/GuessSession.java`, `model/ScanJob.java`, `engine/Sender.java`, `burp/BurpTransport.java`, `ui/apis/ScanWords.java`.
- **Ghi ngày:** 2026-12-28

### 32. Tên chỉ khác chữ hoa với param đã có vẫn bị báo là tìm thấy
- **Hiện tại:** API đã có `page`, server không phân biệt hoa thường thì `Page` và `PAGE` đều bị báo là param mới. Đã thấy trên server giả. Tốn thêm khoảng 200 request.
- **Nên làm:** nếu `Page` làm response đổi giống như gửi `page` hai lần thì gộp vào `page`, không báo riêng.
- **Ở đâu:** `scan/guess/KnownNames.java`, `scan/guess/GuessSession.java` (`confirm`).
- **Ghi ngày:** 2026-12-28

### 30. Thêm API vào nhóm đang chạy mà trông như không được
- **Người dùng gặp (2026-12-28):** một API trong nhóm đang chạy, thêm API khác vào nhóm đó thì "không được". Chưa rõ họ gặp trường hợp nào dưới đây.
- **Đã thử trên server giả:** code không cấm, API mới luôn vào nhóm. Nhưng có ba lúc trông như hỏng:
  1. Request cùng method, cùng đường dẫn với API đã có (chỉ khác query hoặc body) bị coi là trùng, không thêm gì, chỉ ghi một dòng trong log.
  2. API vào nhóm nhưng chưa tick scan nào nên đứng yên. Nút của nhóm lúc này là Pause nên không có chỗ Start cho riêng API mới, trừ nút trên dòng của nó.
  3. Người dùng Start riêng một API chứ không Start cả nhóm, nên nhóm không được tính là đang chạy (`ApiGroup.going` = false). API mới dù đã tick scan cũng không tự xếp hàng.
- **Nên làm:** (1) báo rõ ngay trong Burp là trùng với API nào, có nút "Add anyway". (2) dòng API mới ghi rõ "Choose scans". (3) có API nào trong nhóm đang chạy thì API mới đã tick scan tự xếp hàng.
- **Ở đâu:** `burp/Launcher.java` (`group`), `engine/Groups.java` (`add`, `change`), `engine/ApiFilter.java` (`key`).
- **Ghi ngày:** 2026-12-28

### 22. Menu "Add to group" không nói vì sao thiếu nhóm
- **Đang ra sao:** menu chuột phải trong Burp chỉ hiện nhóm của đúng host của request (tính cả http/https và port). Request ở host khác, hoặc chọn nhiều host cùng lúc, thì chỉ thấy "New group...", không một chữ giải thích. Người dùng tưởng nhóm bị mất hoặc mỗi lần thêm là tạo nhóm mới.
- **Nên làm:** ghi rõ trong menu, ví dụ "No groups on shop.test yet", và hiện mờ nhóm của các host khác kèm tên host. Nếu người dùng muốn thì cho nhóm chứa API của nhiều host (việc lớn hơn, vì bảng APIs đang chia theo host trước rồi mới tới nhóm).
- **Ở đâu:** `burp/GroupPicks.java`, `ui/add/QuickGroup.java`, `engine/Groups.java`.
- **Ghi ngày:** 2026-12-28

### 4. Chặn scan SSRF gửi ra ngoài scope
- **Đang ra sao:** hai scan SSRF thử các subdomain cùng tên miền và có thể gửi thẳng tới subdomain đó, không xem nó có trong scope của Burp không.
- **Nên làm:** thêm cài đặt chỉ gửi tới host trong scope, và cảnh báo trước khi chạy.
- **Ở đâu:** `scan/ssrf/HostMiner.java`, `scan/Environment.java`, `burp/BurpEnvironment.java`.
- **Ghi ngày:** 2026-12-26

### 5. Lưu Logger và log vào project
- **Đang ra sao:** tắt Burp là mất. Muốn giữ phải xuất ra file.
- **Nên làm:** lưu ít nhất những dòng có màu hoặc ghi chú, vì lưu hết có thể làm file project rất lớn.
- **Ở đâu:** `save`, `log/RequestLog.java`.
- **Ghi ngày:** 2026-12-25

### 6. Copy lệnh curl cho PowerShell và cmd
- **Đang ra sao:** lệnh copy ra chỉ chạy đúng trong bash.
- **Ở đâu:** `util/Curl.java` và các menu Copy.
- **Ghi ngày:** 2026-12-25

### 7. Dò host nội bộ kiểu `endswith`
- **Đang ra sao:** chưa port từ Param Miner. Bản gốc cũng làm dở.
- **Ở đâu:** `scan/ssrf`.
- **Ghi ngày:** 2026-12-25

### 8. Nhớ file cài đặt cho project tạm
- **Đang ra sao:** project tạm (Burp Community chỉ có loại này) quên cài đặt và cả đường dẫn file khi tắt Burp. Lần sau phải bấm "Also save to a file", chọn lại file, rồi "Use the file's values".
- **Nên làm:** nhớ đường dẫn file dùng gần nhất và gợi ý mở lại bằng một nút. Phần nhớ này phải nằm ở chỗ dùng chung của Burp, nên chỉ được gợi ý, không tự áp dụng.
- **Ở đâu:** `burp/SettingsSlots.java`, `ui/settings/SavedWhere.java`.
- **Ghi ngày:** 2026-12-26

### 10. Mở một finding đang bị bộ lọc giấu
- **Đang ra sao:** mở finding từ tab APIs mà bộ lọc ở Findings đang giấu nó thì phần dưới vẫn hiện, còn bảng chỉ ghi "The filters hide the find shown below".
- **Nên làm:** tự bỏ bộ lọc, hoặc thêm nút bỏ lọc ngay cạnh câu đó.
- **Ở đâu:** `ui/UiState.java`, `ui/findings/FindingsView.java`.
- **Ghi ngày:** 2026-12-26

### 15. Nhập cài đặt không nói rõ bộ scan mặc định bị đổi
- **Đang ra sao:** nhập file cài đặt thì danh sách "sẽ đổi những gì" không nhắc tới bộ scan tick sẵn cho API mới, dù nó có đổi.
- **Ở đâu:** `settings/SettingsImport.java` (hàm `changes`).
- **Ghi ngày:** 2026-12-27

### 17. Xếp API theo mới thêm nhất
- **Đang ra sao:** ô chọn sắp xếp đã bỏ, giờ bấm tên cột để sắp xếp, nên không còn cách xếp "Newest".
- **Nên làm:** thêm một ô chọn ở hàng lọc, hoặc cột "Added".
- **Ở đâu:** `ui/apis/Col.java`, `ui/apis/ApiSort.java`.
- **Ghi ngày:** 2026-12-27

### 18. Nút Start cho mọi API đã tick scan mà chưa chạy
- **Đang ra sao:** nút Start all đã bỏ cùng thanh cũ. Muốn chạy hết thì tick ô ở đầu bảng rồi bấm Start, hoặc bấm Start từng nhóm.
- **Ở đâu:** `ui/apis/HostBar.java`.
- **Ghi ngày:** 2026-12-27

### 19. Tự chia nhóm theo đường dẫn
- **Đang ra sao:** người dùng phải tự chọn API cho từng nhóm chức năng. Nhiều API thì mất công.
- **Nên làm:** nút "Group by path", gom theo đoạn đường dẫn khác nhau đầu tiên (`/v2/orders...` vào nhóm Orders), cho xem trước, sửa tên, bỏ bớt, rồi mới tạo. Hoàn tác được. Không đụng tới API đã có nhóm.
- **Ở đâu:** `ui/apis/GroupActions.java`, `engine/Groups.java`.
- **Ghi ngày:** 2026-12-27

## Kiểu trình bày để dành

Hai kiểu người dùng đã xem và muốn giữ lại, tính năng sau này cần thì dùng. Mock bấm được: `mockups/group-layout.html`, số trên thanh đen là số của kiểu.

### Kiểu 1. Danh sách bên trái (List on the left)
- **Trông thế nào:** cột trái 240px liệt kê các nhóm, mỗi dòng có ring nhỏ, tên, "1 of 4 done" và con bọ của mức nặng nhất. Dòng đầu là "All ...", dòng cuối là nút thêm mới. Bảng bên phải chỉ hiện phần đang chọn, tên và các nút của nó nằm ngay trên đầu bảng. Dòng đang chọn: nền hồng nhạt, vạch hồng bên trái.
- **Dùng khi:** có nhiều nhóm, mỗi lúc chỉ làm với một nhóm, và cần xem nhanh tình trạng của mọi nhóm. Hợp cho: nhiều host, Findings theo API hoặc theo mức, bộ cài đặt có sẵn.
- **Lưu ý:** bảng hẹp đi 240px (dưới 1250px thì cột trái còn 190px). Phải có dòng "All", lúc đó mỗi dòng của bảng ghi thêm tên nhóm. Thả vào tên ở cột trái là chuyển nhóm.
- **Trạng thái:** chưa dùng ở đâu.

### Kiểu 2. Đường nối (Joined by a line)
- **Trông thế nào:** không tô nền. Tên nhóm đậm và to hơn, có đường nối từ mũi tên gập mở xuống từng dòng con, dòng con thụt vào. Các nhóm ngăn nhau bằng một kẻ mảnh. Phần không thuộc nhóm nào có tên nhỏ, chữ nhạt, không có đường nối.
- **Dùng khi:** muốn thấy nhiều nhóm cùng lúc trong một danh sách, và nhóm chỉ có một cấp. Hợp cho: các bước của một lần chạy, request gốc và các request thử lại của nó, issue gộp theo tên.
- **Trạng thái:** đang dùng cho nhóm API từ 2026-12-27. Phần vẽ nằm ở `ui/apis/GroupCell.java` và `ui/apis/GroupLine.java`.

## Đã làm

- **2026-12-28:** mục 29, nhóm Hotkeys trong tab Settings: xem, đổi, tắt từng phím tắt, báo khi phím không dùng được, ghi phím trong menu chuột phải (`settings/Hotkey.java`, `burp/Hotkeys.java`, `ui/settings/HotkeyBox.java`).
- **2026-12-28:** mục 25, phần cài đặt mở ra đã cuộn xuống dưới. Giờ mở cửa sổ, đổi scan, đổi API hay lọc lại đều về đầu, chỉnh một mục thì giữ chỗ đang xem. Tab Settings cũng bị, sửa luôn (`ui/kit/WrapText.java`).
- **2026-12-28:** phần chính mục 28, xem các tên sẽ thử và thêm bớt tên cho một scan trên một API (`ui/setup/WordsPanel.java`, `scan/guess/WordList.java`, `scan/guess/OwnNames.java`).
- **2026-12-28:** mục 34, dòng nhóm ghi riêng số kết quả của từng mức.
- **2026-12-28:** mục 36, thanh nhỏ dưới tên scan ghi đã thử bao nhiêu trên bao nhiêu tên (`ui/apis/ScanBar`).
- **2026-12-28:** mục 33, tự lọc tên làm server không trả lời. Nhóm timeout để riêng, hết danh sách mới tìm từng tên, gửi từng request cách nhau 1 giây, hiện một dòng "No answer" ở Found (`scan/guess/LateNames`). Đo trên server giả với `runcmd`: từ 148 còn 4 request phải chờ. Chưa có hạn chờ cho cặp request gửi cùng lúc (`sendTogether`), vì Montoya không cho đặt.
- **2026-12-28:** phần đầu mục 27, Edit request dùng khung gốc của Burp: gõ thẳng vào Original request ở khung dưới, có Save và Cancel, bỏ cửa sổ riêng (`burp/BurpEditor.java`, `ui/findings/OriginalEditor.java`).
- **2026-12-28:** mục 24, thêm vào nhóm không còn tự tick 7 scan. Gõ trùng tên nhóm đang có thì vào luôn nhóm đó (trước nằm trong mục 22).
- **2026-12-28:** mục 23, tạo được nhóm khi chưa có API nào. Nhóm trống chưa thuộc host nào nên hiện ở mọi host và mọi menu chuột phải, API đầu tiên vào thì nhóm nhận host đó.
- 2026-12-28 (mục 21): nút False positive, Restore, Highlight và Add note ở phần dưới tab Findings chỉ đổi API đang xem. Muốn đổi hết thì vào More, "On all 4 APIs". Danh sách "Found on" chia theo host và không còn hai dòng giống hệt nhau.
- **2026-12-28:** false positive nằm nguyên chỗ, có nút Restore; nền dòng đang chọn bo góc 4 px.
- **2026-12-27:** mục 20, cột Found có dòng "1 false positive", bấm vào mở lại kết quả đã đánh dấu báo nhầm.
- **2026-12-27:** bảng API mới có nhóm, kéo thả, sửa request. Xong luôn mục 1 (thêm API bằng chuột phải làm mất trạng thái Pause) và 16 (hai file code dài, đã tách `engine/Workers` và `ui/apis/GridMouse`).
- **2026-12-27:** giao diện bản 3. Xong luôn mục 11 (bật scan là chạy ngay), 12 (bảng By API phải cuộn ngang), 13 (tự chọn thứ tự scan) và 14 (khó bật scan cho đúng một API), và mục 3: "Scan in-scope traffic as it arrives" giờ chạy đúng bộ scan đã tick trong Settings. Findings có nút Undo và giữ được khi Burp đổi màu.
- **2026-12-27:** giao diện bản 2 cho khung log, tab Scans và tab Settings.
- **2026-12-26:** cài đặt lưu riêng từng project và lưu thêm được vào file; bấm finding một lần là ăn; nút không viền, chỉ chỗ cần để ý mới có màu; lọc theo API ở Findings, Logger, Scans và khung log.
