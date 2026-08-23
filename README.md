# docx-bookmark-extractor

> **Hướng dẫn chi tiết:** [HUONG-DAN.md](HUONG-DAN.md) — cài đặt, cách tạo bookmark trong Word, tham chiếu API, tích hợp frontend, xử lý sự cố, checklist production.

Trích một phần tài liệu `.docx` theo **bookmark**, giữ nguyên định dạng và **số thứ tự của danh sách tùy biến**, trả về một file `.docx` con cho frontend render.

- Backend: Java 17 + Spring Boot 3, không phụ thuộc POI/docx4j ở lớp core.
- Frontend: render file `.docx` con bằng [docx-preview](https://github.com/VolodymyrBaydalka/docxjs).

---

## Vì sao bài toán này khó hơn vẻ ngoài

Số thứ tự trong Word **không nằm trong `document.xml`** — nó được tính lúc render từ `numbering.xml`. Cắt một đoạn ra khỏi tài liệu là cắt đứt bộ đếm: một đoạn bắt đầu ở mục **2.3.5** sẽ bị mọi trình render đếm lại thành **1.1.1**.

Dự án này mô phỏng lại đúng máy đếm của Word, rồi **ghim** giá trị vào file kết quả theo cách mà cả Word, LibreOffice và docx-preview đều hiểu.

---

## Kiến trúc

```
core/
  DocxPackage         Đọc/ghi .docx ở mức zip. Part nào không đụng thì giữ NGUYÊN BYTE.
  BookmarkLocator     Tìm phạm vi bookmark, chuẩn hoá về cấp w:body.
  StyleResolver       Phân giải numPr kế thừa qua w:pStyle + chuỗi w:basedOn.
  NumberingEngine     Mô phỏng máy đếm numbering của Word.
  LevelTextFormatter  Dựng chuỗi nhãn từ lvlText + numFmt (decimal, roman, letter, isLgl...).
  DocumentSlicer      Cắt body, giữ w:sectPr.
  NumberingPinner     Ghim số vào đoạn trích (4 chiến lược).
  FragmentCleaner     Xoá bookmark/comment-range mồ côi.
  RelationshipCleaner Xoá relationship và media không còn dùng.
  NumberingSimulator  Công cụ kiểm chứng: đọc file bất kỳ và đếm lại số từ đầu.
api/
  DocxExtractController   POST /api/docx/bookmarks, POST /api/docx/extract
```

**Nguyên tắc giữ format:** core thao tác trực tiếp trên DOM của `document.xml` và `numbering.xml`. Mọi part khác — `styles.xml`, `theme1.xml`, `fontTable.xml`, `settings.xml`, `media/` — được copy byte-for-byte. Không có bước "diễn dịch" nào có thể làm mất thuộc tính định dạng. Có unit test khẳng định điều này.

---

## Chiến lược ghim số

| Chiến lược | Cách làm | Dùng khi |
|---|---|---|
| **`PIN_PER_PARAGRAPH`** (mặc định) | Mỗi paragraph được đánh số nhận một `w:abstractNum` + `w:num` riêng, với `w:start` đặt đúng giá trị và phần cấp cha trong `lvlText` đã literal hoá | Mặc định. Đúng trong mọi tình huống, vẫn là danh sách thật (thụt lề, định dạng marker, ngữ nghĩa list còn nguyên) |
| `FLATTEN` | Biến số thành text thật trong paragraph, tắt numbering, chép `w:ind` sang để giữ thụt lề | Khi cần chắc chắn tuyệt đối với một trình render lạ |
| `START_OVERRIDE` | Một `w:num` mới cho mỗi numId gốc, dùng `w:startOverride` | Chỉ để so sánh — **sai** khi đoạn trích leo lên cấp nông hơn |
| `NONE` | Không ghim gì | Chỉ dùng trong test |

### Hai điều đã học được từ việc kiểm chứng bằng renderer thật

Cả hai đều được phát hiện bằng cách render file kết quả bằng LibreOffice/docx-preview, **không phải** bằng unit test — vì unit test ban đầu dùng chung engine với extractor nên tự cho mình điểm cao.

**1. `w:startOverride` chỉ có tác dụng với cấp mà paragraph thực sự nằm ở đó.**
Cấp cha — nếu không có paragraph nào trong đoạn trích làm chúng tăng — vẫn hiển thị theo `w:start` gốc và **bỏ qua** `startOverride`. Đoạn trích bắt đầu ở 2.3.5 sẽ ra `1.1.5.`

→ Cách chữa: thay `%1.%2.` thành text thật `2.3.` ngay trong `lvlText`, chỉ giữ lại placeholder của chính cấp đó.

**2. docx-preview xây ánh xạ `abstractNumId → numId` một-một** (và bỏ qua hoàn toàn `w:lvlOverride`). Nhiều `w:num` trỏ cùng một `abstractNum` sẽ đè lên nhau, tất cả trừ cái cuối bị mất số.

→ Cách chữa: tách cả `w:abstractNum` riêng cho từng paragraph, đặt giá trị vào `w:start` — thứ mà **cả ba** trình render đều đọc.

---

## Kiểm chứng

Điểm mấu chốt của dự án: **không tin vào phép tính của chính mình**. Mọi kết quả đều được một trình render độc lập phán xử.

```bash
mvn test                          # 29 unit + integration test

# Kiem chung bang renderer that (can LibreOffice + Node):
cd verify/docx-preview && npm install && npx playwright install chromium && cd ../..
bash verify/make_roundtrip.sh     # cho LibreOffice ghi lại fixture thành OOXML "kiểu thật"
bash verify/run_all.sh            # render bằng LibreOffice VÀ docx-preview rồi đối chiếu nhãn số
```

`verify/run_all.sh` làm việc này cho từng file kết quả:

1. LibreOffice `--convert-to pdf` → `pdftotext` → so nhãn số với kỳ vọng tính tay.
2. docx-preview trong Chromium → `page.pdf()` → `pdftotext` → so tiếp.
   (In ra PDF là bắt buộc: docx-preview dùng CSS counter nên nhãn **không** nằm trong DOM text, nhưng nó được vẽ vào PDF.)

Kết quả hiện tại: **156/156 nhãn khớp** (14 case × 2 chiến lược × 2 trình render).

### Bộ test case

| # | Cái bẫy được nhắm tới |
|---|---|
| TC1 | Bắt đầu giữa danh sách (2.3.5) **và** đoạn trích leo lên cấp nông hơn |
| TC2a | Multilevel trộn định dạng: upperRoman / upperLetter / decimal |
| TC2b | `w:isLgl` ép mọi cấp về thập phân |
| TC3 | `lvlText` có tiền tố tiếng Việt có dấu: `Điều %1.` |
| TC4 | Marker in đậm/màu đỏ khác với nội dung (`w:rPr` của cấp) |
| TC5 | Danh sách trong ô bảng, bookmark bao trọn bảng (bookmarkStart ở cấp body) |
| TC6 | Hai `numId` cùng `abstractNum` → bộ đếm phải độc lập |
| TC7 | `w:lvlRestart="0"` → cấp con không reset |
| TC8 | `upperLetter` + `lowerRoman`, hậu tố `)` |
| TC9 | Numbering kế thừa qua `w:pStyle` + `w:basedOn`; `numId=0` để tắt |
| TC10 | `w:suff="nothing"` + hanging indent tuỳ biến |
| TC11 | `w:num` gốc đã có sẵn `w:startOverride` |
| TC12 | Bookmark mồ côi (start trong đoạn, end ngoài đoạn) phải bị xoá |
| TC13 | `w:numStyleLink` → các num dùng chung bộ đếm |
| TC14 | Bookmark nằm giữa paragraph (`trimPartialParagraphs`) |
| RT | Chạy lại toàn bộ trên OOXML do **LibreOffice** ghi (phương ngữ khác: `w:ind w:start`, `w:lvlJc="start"`, `mc:Ignorable`...) |

---

## API

### `POST /api/docx/bookmarks`
`multipart/form-data`: `file`, `includeHidden` (mặc định `false`)

```json
[{ "name": "DIEU_5", "id": "12", "hidden": false }]
```
Bookmark hệ thống của Word (`_GoBack`, `_Toc*`, `_Ref*`, `_Hlk*`) bị lọc mặc định.

### `POST /api/docx/extract`
`multipart/form-data`:

| Tham số | Mặc định | Ý nghĩa |
|---|---|---|
| `file` | — | file .docx gốc |
| `bookmark` | — | tên bookmark |
| `strategy` | `PIN_PER_PARAGRAPH` | xem bảng chiến lược |
| `trimPartialParagraphs` | `false` | `true` = cắt đúng tại mốc bookmark bên trong paragraph |
| `strictBookmarkPairing` | `false` | `true` = bám sát cặp `w:id` đầu tiên thay vì phục hồi phạm vi rộng nhất |

Trả về `.docx` (`application/vnd.openxmlformats-officedocument.wordprocessingml.document`) kèm header debug:

- `X-Number-Labels`: nhãn số backend tính được, ngăn bởi `|`, URL-encoded
- `X-Paragraph-Count`
- `X-Warnings`: cảnh báo về chất lượng file đầu vào (nếu có)

Lỗi: `404` + `{"error":"BOOKMARK_NOT_FOUND", ...}`

### Trang demo
`http://localhost:8080/` — chọn file, chọn bookmark, xem kết quả render ngay bằng docx-preview.

---

## Chạy

```bash
mvn spring-boot:run
```

Frontend tối thiểu:

```js
const fd = new FormData();
fd.append('file', file);
fd.append('bookmark', 'DIEU_5');
const blob = await (await fetch('/api/docx/extract', { method: 'POST', body: fd })).blob();
await docx.renderAsync(blob, document.getElementById('view'), null, { inWrapper: true });
```

---

## Giới hạn đã biết

- **Chưa kiểm chứng bằng Microsoft Word thật** (không có trong môi trường phát triển). Đã kiểm bằng LibreOffice và docx-preview; file kết quả tuân thủ thứ tự schema của `CT_PPr`, `CT_Lvl`, `CT_NumPr` và mở được bằng Apache POI. Đây là việc đầu tiên nên làm khi tiếp nhận dự án.
- **Text box** (`w:txbxContent`) bị bỏ qua khi đếm numbering — chúng nằm trong `mc:AlternateContent` nên sẽ bị đếm hai lần nếu duyệt vào.
- **Tracked changes**: paragraph có `w:pPr/w:rPr/w:del` (dấu paragraph bị xoá) vẫn được tính là một mục. Đúng với chế độ hiển thị "All Markup" của Word, khác với chế độ đã chấp nhận thay đổi.
- **Bookmark trong header/footer** không được hỗ trợ — chỉ tìm trong `word/document.xml`.
- `PIN_PER_PARAGRAPH` làm `numbering.xml` lớn thêm theo số paragraph được đánh số. Với đoạn trích vài trăm mục thì không đáng kể; nếu trích cả nghìn mục, cân nhắc `FLATTEN`.
