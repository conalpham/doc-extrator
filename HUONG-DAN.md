# Hướng dẫn chi tiết — docx-bookmark-extractor

Tài liệu này hướng dẫn cài đặt, sử dụng, tích hợp và bảo trì. Nếu bạn chỉ muốn nắm nhanh dự án làm gì và tại sao, đọc [README.md](README.md) trước.

---

## Mục lục

1. [Chuẩn bị môi trường](#1-chuẩn-bị-môi-trường)
2. [Chạy thử trong 3 phút](#2-chạy-thử-trong-3-phút)
3. [Chuẩn bị file .docx: tạo bookmark đúng cách](#3-chuẩn-bị-file-docx-tạo-bookmark-đúng-cách)
4. [Tham chiếu API](#4-tham-chiếu-api)
5. [Tích hợp frontend](#5-tích-hợp-frontend)
6. [Dùng như thư viện Java](#6-dùng-như-thư-viện-java)
7. [Chọn chiến lược numbering](#7-chọn-chiến-lược-numbering)
8. [Nguyên lý hoạt động](#8-nguyên-lý-hoạt-động)
9. [Chạy bộ kiểm chứng](#9-chạy-bộ-kiểm-chứng)
10. [Thêm test case mới](#10-thêm-test-case-mới)
11. [Xử lý sự cố](#11-xử-lý-sự-cố)
12. [Checklist đưa lên production](#12-checklist-đưa-lên-production)

---

## 1. Chuẩn bị môi trường

### Bắt buộc

| Thành phần | Phiên bản | Ghi chú |
|---|---|---|
| JDK | 17 trở lên | `pom.xml` đặt `maven.compiler.release=17`; chạy được trên JDK 21 |
| Maven | 3.8+ | hoặc dùng IDE có Maven tích hợp |

```bash
java -version    # cần 17+
mvn -version
```

### Tùy chọn — chỉ cần khi muốn chạy bộ kiểm chứng

| Thành phần | Dùng để |
|---|---|
| LibreOffice | Render file kết quả ra PDF để đối chiếu số thứ tự |
| `pdftotext` (gói `poppler-utils`) | Bóc text từ PDF |
| Node.js 18+ | Chạy harness docx-preview trong Chromium |
| Python 3.8+ | Script đối chiếu nhãn số |

Cài trên macOS:

```bash
brew install --cask libreoffice
brew install poppler node python
```

Cài trên Ubuntu/Debian:

```bash
sudo apt install libreoffice-writer poppler-utils nodejs npm python3
```

---

## 2. Chạy thử trong 3 phút

```bash
cd docx-bookmark-extractor
mvn test              # 29 test, phải PASS hết
mvn spring-boot:run   # server chạy ở cổng 8080
```

Mở `http://localhost:8080` — trang demo có sẵn:

1. Chọn file `.docx` → dropdown tự nạp danh sách bookmark.
2. Chọn bookmark, chọn chiến lược, bấm **Trích & hiển thị**.
3. Đoạn trích hiện ngay bên dưới, render bằng docx-preview.

Chưa có file mẫu? Trong thư mục `samples/`:

- `vi-du-tai-lieu-goc.docx` — tài liệu có danh sách nhiều cấp và bookmark tên `SEC` bao đoạn từ mục **2.3.5**.
- `vi-du-doan-trich.docx` — kết quả sau khi trích, để bạn thấy ngay số vẫn là 2.3.5 chứ không bị đếm lại.

---

## 3. Chuẩn bị file .docx: tạo bookmark đúng cách

Đây là phần hay bị làm sai nhất, và mọi lỗi ở đây đều biểu hiện thành "trích ra thiếu/thừa nội dung".

### Tạo bookmark trong Word

1. **Bôi đen** toàn bộ đoạn cần trích — kéo từ đầu paragraph đầu tiên đến hết paragraph cuối cùng.
2. Tab **Insert** (Chèn) → nhóm **Links** (Liên kết) → **Bookmark** (Dấu trang).
3. Nhập tên → **Add** (Thêm).

### Quy tắc đặt tên (Word bắt buộc)

- Bắt đầu bằng **chữ cái**, không phải số.
- Chỉ dùng chữ cái, chữ số và dấu gạch dưới `_`. **Không có dấu cách.**
- Tối đa 40 ký tự.
- Nên dùng ASCII không dấu: `DIEU_5`, `PHAN_II`, `PHU_LUC_A`.
- Tên **phân biệt hoa thường** khi gọi API.

### Bật hiển thị bookmark để kiểm tra

**File → Options → Advanced → Show document content → ✓ Show bookmarks**

Bookmark có phạm vi hiện thành cặp ngoặc vuông xám `[ ... ]`. Bookmark rỗng (chỉ là một vị trí con trỏ) hiện thành một dấu `I` — **loại này không dùng được**, phải tạo lại bằng cách bôi đen nội dung trước.

### Những cái làm hỏng bookmark

| Hành động | Hậu quả |
|---|---|
| Xóa toàn bộ nội dung bên trong bookmark | Bookmark biến mất |
| Cắt (Ctrl+X) rồi dán lại | Bookmark thường không đi theo |
| Mở & lưu lại bằng LibreOffice / Google Docs / thư viện bên thứ ba | Phạm vi có thể bị thu hẹp hoặc để lại `bookmarkStart` mồ côi |
| Trộn tài liệu (merge) | Trùng tên bookmark |

Hệ thống **tự phục hồi** trường hợp thứ ba (xem [mục 11](#11-xử-lý-sự-cố)) và trả về cảnh báo trong header `X-Warnings`.

### Cân nhắc Content Control thay cho bookmark

Nếu bạn kiểm soát được template, **Content Control** (Developer → Rich Text Content Control, đặt `Tag`) bền hơn hẳn bookmark: nó là một element bao ngoài thật sự (`w:sdt`), không thể bị "mồ côi", và không vỡ khi người dùng sửa nội dung bên trong. Bản hiện tại chưa hỗ trợ trích theo Content Control — nếu cần, đây là chỗ mở rộng tự nhiên nhất (thêm một `SdtLocator` song song với `BookmarkLocator`).

---

## 4. Tham chiếu API

### `POST /api/docx/bookmarks`

Liệt kê bookmark để frontend đổ vào dropdown.

**Request** — `multipart/form-data`

| Tham số | Kiểu | Mặc định | Ý nghĩa |
|---|---|---|---|
| `file` | file | — | File `.docx` |
| `includeHidden` | boolean | `false` | `true` = kèm cả bookmark hệ thống của Word |

**Response** `200` — `application/json`

```json
[
  { "name": "DIEU_5", "id": "12", "hidden": false },
  { "name": "PHU_LUC_A", "id": "18", "hidden": false }
]
```

Bookmark hệ thống bị lọc mặc định: tên bắt đầu bằng `_GoBack`, `_Toc`, `_Ref`, `_Hlk`, `OLE_LINK`. Đây là các bookmark Word tự sinh cho mục lục, tham chiếu chéo và vị trí con trỏ cuối — người dùng không bao giờ muốn thấy chúng.

```bash
curl -s -F "file=@tai-lieu.docx" http://localhost:8080/api/docx/bookmarks
```

---

### `POST /api/docx/extract`

Cắt đoạn tương ứng bookmark, trả về file `.docx` con.

**Request** — `multipart/form-data`

| Tham số | Kiểu | Mặc định | Ý nghĩa |
|---|---|---|---|
| `file` | file | — | File `.docx` gốc |
| `bookmark` | string | — | Tên bookmark (phân biệt hoa thường) |
| `strategy` | enum | `PIN_PER_PARAGRAPH` | `PIN_PER_PARAGRAPH` \| `FLATTEN` \| `START_OVERRIDE` \| `NONE` |
| `trimPartialParagraphs` | boolean | `false` | `true` = cắt đúng tại mốc bookmark bên trong paragraph đầu/cuối |
| `strictBookmarkPairing` | boolean | `false` | `true` = bám sát cặp `w:id` đầu tiên thay vì phục hồi phạm vi rộng nhất |

**Response** `200`

- Content-Type: `application/vnd.openxmlformats-officedocument.wordprocessingml.document`
- Content-Disposition: `inline; filename*=UTF-8''<tên-bookmark>.docx`

Header phụ trợ (đều URL-encoded vì header HTTP chỉ nhận ASCII, mà nhãn số có thể chứa tiếng Việt có dấu):

| Header | Nội dung |
|---|---|
| `X-Number-Labels` | Nhãn số backend tính được, ngăn cách bằng `\|`. VD: `2.3.5.%7C2.3.6.%7C2.4.` |
| `X-Paragraph-Count` | Tổng số paragraph trong đoạn trích |
| `X-Warnings` | Cảnh báo về chất lượng file đầu vào (chỉ xuất hiện khi có) |

`X-Number-Labels` rất đáng dùng: nó cho phép frontend (hoặc bạn khi debug) biết **backend nghĩ** số phải là bao nhiêu, để đối chiếu với thứ mà renderer **thực sự vẽ ra**. Khi hai thứ này lệch nhau, lỗi nằm ở renderer chứ không phải ở phép cắt.

**Lỗi**

| Mã | Body | Khi nào |
|---|---|---|
| `404` | `{"error":"BOOKMARK_NOT_FOUND","message":"..."}` | Không tìm thấy bookmark, hoặc có `bookmarkStart` nhưng không có `bookmarkEnd` |
| `400` | `{"error":"BAD_REQUEST","message":"..."}` | File không phải `.docx` hợp lệ, `strategy` không đúng tên |

```bash
curl -s -D headers.txt \
     -F "file=@tai-lieu.docx" \
     -F "bookmark=DIEU_5" \
     -F "strategy=PIN_PER_PARAGRAPH" \
     http://localhost:8080/api/docx/extract -o dieu-5.docx

grep -i "x-number-labels" headers.txt
```

---

## 5. Tích hợp frontend

### Cài đặt

```bash
npm install docx-preview jszip
```

**Quan trọng:** `docx-preview` cần `JSZip` là biến toàn cục. Nếu dùng thẻ `<script>`, phải nạp `jszip` **trước**:

```html
<script src="https://unpkg.com/jszip@3.10.1/dist/jszip.min.js"></script>
<script src="https://unpkg.com/docx-preview@0.3.5/dist/docx-preview.js"></script>
```

Nếu dùng bundler (Vite/Webpack), gán vào `window` trước khi import:

```js
import JSZip from 'jszip';
window.JSZip = JSZip;
import * as docx from 'docx-preview';
```

### Vanilla JS

```js
async function loadBookmarks(file) {
  const fd = new FormData();
  fd.append('file', file);
  const res = await fetch('/api/docx/bookmarks', { method: 'POST', body: fd });
  if (!res.ok) throw new Error('Không đọc được file');
  return res.json();
}

async function renderBookmark(file, bookmarkName, container) {
  const fd = new FormData();
  fd.append('file', file);
  fd.append('bookmark', bookmarkName);

  const res = await fetch('/api/docx/extract', { method: 'POST', body: fd });
  if (!res.ok) {
    const err = await res.json();
    throw new Error(err.message);
  }

  // Đối chiếu khi debug: backend tính ra số gì?
  const labels = decodeURIComponent(res.headers.get('X-Number-Labels') || '');
  console.log('Nhãn số backend tính:', labels.split('|'));

  const warn = res.headers.get('X-Warnings');
  if (warn) console.warn(decodeURIComponent(warn));

  const blob = await res.blob();
  container.innerHTML = '';
  await docx.renderAsync(blob, container, null, {
    inWrapper: true,
    breakPages: false,
    ignoreHeight: true,
    renderHeaders: false,
    renderFooters: false,
    experimental: true,
  });
  return blob;   // giữ lại nếu muốn cho người dùng tải về
}
```

### React

```jsx
import { useEffect, useRef, useState } from 'react';
import JSZip from 'jszip';
window.JSZip = JSZip;
import * as docx from 'docx-preview';

export function DocxSection({ file, bookmark }) {
  const ref = useRef(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!file || !bookmark || !ref.current) return;
    let cancelled = false;

    (async () => {
      const fd = new FormData();
      fd.append('file', file);
      fd.append('bookmark', bookmark);
      const res = await fetch('/api/docx/extract', { method: 'POST', body: fd });
      if (cancelled) return;
      if (!res.ok) {
        setError((await res.json()).message);
        return;
      }
      setError(null);
      const blob = await res.blob();
      if (cancelled) return;
      ref.current.innerHTML = '';
      await docx.renderAsync(blob, ref.current, null, {
        inWrapper: true, breakPages: false, ignoreHeight: true, experimental: true,
      });
    })();

    return () => { cancelled = true; };
  }, [file, bookmark]);

  if (error) return <div className="error">{error}</div>;
  return <div ref={ref} />;
}
```

### Ghi chú về CSS

`docx-preview` sinh ra một `.docx-wrapper` có nền xám và bóng đổ giả lập trang giấy. Muốn nhúng gọn vào giao diện:

```css
.docx-wrapper { background: transparent !important; padding: 0 !important; }
.docx-wrapper > section.docx { box-shadow: none !important; margin: 0 !important; width: 100% !important; }
```

### Font chữ

`docx-preview` **không nhúng font**. Nếu tài liệu dùng Times New Roman mà máy người xem không có, trình duyệt sẽ thay bằng font khác và chiều rộng dòng đổi. Nếu cần khớp tuyệt đối, nạp webfont tương ứng trong CSS của bạn.

### Đừng cache Blob quá lâu

Mỗi lần đổi bookmark là một request mới. Nếu tài liệu lớn và người dùng chuyển qua lại nhiều mục, cache phía **backend** (theo `hash(file) + bookmark`) chứ đừng giữ hàng loạt Blob trong bộ nhớ trình duyệt.

---

## 6. Dùng như thư viện Java

Lớp `core` **không phụ thuộc Spring và không phụ thuộc POI** — chỉ dùng JDK thuần (DOM + `java.util.zip`). Bạn có thể copy nguyên package `com.example.docxextract.core` vào project sẵn có.

```java
byte[] input = Files.readAllBytes(Path.of("hop-dong.docx"));

// 1. Liệt kê bookmark
List<BookmarkLocator.BookmarkInfo> marks = BookmarkExtractor.listBookmarks(input);

// 2. Trích với tùy chọn mặc định
ExtractResult r = BookmarkExtractor.extract(input, "DIEU_5");

Files.write(Path.of("dieu-5.docx"), r.docx);
System.out.println("Nhãn số: " + r.numberLabels);         // [3., 3.1., 3.2.]
System.out.println("Số paragraph: " + r.paragraphCount);
r.warnings.forEach(System.out::println);

// 3. Trích với tùy chọn riêng
ExtractResult flat = BookmarkExtractor.extract(input, "DIEU_5",
        ExtractOptions.defaults()
                .strategy(ExtractOptions.NumberingStrategy.FLATTEN)
                .trimPartialParagraphs(true)
                .pruneUnusedMedia(false));
```

### Công cụ tự kiểm tra

`NumberingSimulator` mô phỏng đúng một trình render "sạch sẽ": mở file, đếm số từ đầu, trả về nhãn của mọi paragraph được đánh số. Chạy nó trên **file kết quả** để biết Word/LibreOffice/docx-preview sẽ hiển thị gì — thay vì tin vào phép tính nội bộ của extractor.

```java
List<String> labels = NumberingSimulator.labels(r.docx);
// [2.3.5., 2.3.6., 2.4., 3., 3.1.]

for (NumberingSimulator.Item it : NumberingSimulator.simulate(r.docx)) {
    System.out.printf("cấp %d  %-10s %s%n", it.ilvl(), it.label(), it.text());
}

List<String> texts = NumberingSimulator.allParagraphTexts(r.docx);
```

Đây là công cụ debug hữu ích nhất khi gặp sự cố về số thứ tự.

---

## 7. Chọn chiến lược numbering

| Chiến lược | Giữ ngữ nghĩa list? | Kích thước file | An toàn với mọi renderer? | Dùng khi |
|---|---|---|---|---|
| **`PIN_PER_PARAGRAPH`** | ✅ Có | +1 `abstractNum` & `num` mỗi mục | ✅ Đã kiểm với Word-schema, LibreOffice, docx-preview | **Mặc định. Gần như luôn dùng cái này.** |
| `FLATTEN` | ❌ Số thành text cứng | Nhỏ nhất | ✅ Chắc chắn nhất | Renderer lạ không hiểu numbering; hoặc cần copy-paste ra nơi khác mà vẫn giữ số |
| `START_OVERRIDE` | ✅ Có | Nhỏ | ❌ **Sai khi đoạn trích leo lên cấp nông hơn** | Chỉ để so sánh/nghiên cứu |
| `NONE` | ✅ Có | Nhỏ nhất | — số đếm lại từ 1 | Chỉ dùng trong test |

### Khi nào cần `FLATTEN`

Ba dấu hiệu:

1. `X-Number-Labels` đúng nhưng renderer vẽ ra số khác.
2. Frontend dùng một thư viện render khác docx-preview và bạn chưa kiểm chứng được.
3. Người dùng cần copy đoạn trích sang email/CMS và muốn số đi theo.

Đánh đổi: đoạn trích không còn là danh sách thật. Thụt lề vẫn được giữ (code chép `w:ind` của cấp sang paragraph), nhưng nếu người dùng mở bằng Word và Enter thêm một dòng, Word sẽ **không** tự đánh số tiếp.

### Vì sao `START_OVERRIDE` sai

Theo ECMA-376, `w:startOverride` được áp dụng *"khi cấp độ bắt đầu lần đầu **và mỗi lần nó restart**"*. Đoạn trích bắt đầu ở mục 2.3, đến giữa chừng leo lên mục 3 — lúc đó cấp 1 restart về chính giá trị startOverride (3.3) thay vì về 1 (3.1).

Có một test khẳng định điều này để không ai vô tình đổi mặc định:

```
BookmarkExtractorTest#startOverrideStrategyIsWrongWhenClimbingLevels
```

---

## 8. Nguyên lý hoạt động

### Vấn đề cốt lõi

Trong OOXML, `document.xml` **không chứa số thứ tự**. Một mục danh sách chỉ ghi nó thuộc danh sách nào và ở cấp nào:

```xml
<w:p>
  <w:pPr><w:numPr>
    <w:ilvl w:val="2"/>      <!-- cấp 3 (0-based) -->
    <w:numId w:val="1"/>     <!-- thuộc danh sách số 1 -->
  </w:numPr></w:pPr>
  <w:r><w:t>Chi tiết 5</w:t></w:r>
</w:p>
```

Con số `2.3.5.` được **tính lúc render**, từ `numbering.xml` cộng với trạng thái bộ đếm tích lũy từ đầu tài liệu. Cắt đoạn ra là cắt đứt trạng thái đó.

### Luồng xử lý

```
1. DocxPackage.read()          đọc zip, mọi part giữ nguyên byte
2. BookmarkLocator.locate()    tìm phạm vi, chuẩn hoá về cấp w:body
3. Duyệt TOÀN BỘ tài liệu      chạy lại máy đếm từ paragraph đầu tiên,
                               ghi lại nhãn của các mục nằm trong phạm vi
4. DocumentSlicer.slice()      xoá các con của w:body ngoài phạm vi, giữ w:sectPr
5. NumberingPinner.apply()     ghim số vào đoạn trích
6. FragmentCleaner             xoá bookmark/comment-range mồ côi
7. RelationshipCleaner         xoá relationship & media không còn dùng
8. DocxPackage.write()         đóng gói lại
```

Bước 3 là bước không thể bỏ qua: muốn biết mục đầu tiên của đoạn trích là số mấy, **bắt buộc** phải đếm từ đầu tài liệu.

### Máy đếm mô phỏng những gì

`NumberingEngine` tái hiện các quy tắc sau của Word:

- **Kế thừa qua `w:pStyle`** — một paragraph có thể không có `w:numPr` nào mà vẫn được đánh số, vì style của nó (hoặc style cha, ông... theo chuỗi `w:basedOn`) khai báo `numPr`. Đây là cái bẫy bị bỏ sót nhiều nhất.
- **`numId="0"`** tắt numbering, kể cả khi style có.
- **`w:lvlRestart`** — mặc định cấp `l` reset khi bất kỳ cấp nông hơn tăng; giá trị `0` nghĩa là không bao giờ reset.
- **`w:startOverride`** có sẵn trong `w:num` gốc.
- **`w:numStyleLink` / `w:styleLink`** — các `w:num` trỏ về cùng một numbering style thì **dùng chung** bộ đếm; ngược lại, hai `numId` khác nhau trỏ cùng `abstractNum` vẫn có bộ đếm **riêng**.
- **`w:isLgl`** ép mọi cấp trong nhãn về dạng thập phân.
- Cấp chưa bao giờ xuất hiện vẫn hiển thị giá trị `w:start` khi được tham chiếu qua `%1` trong `lvlText`.
- Paragraph nằm trong ô bảng (kể cả bảng lồng nhau) và trong `w:sdt` **có** được đếm.

### Cách ghim số

Với mỗi paragraph được đánh số trong đoạn trích, `NumberingPinner` tạo **một `w:abstractNum` và một `w:num` riêng**:

```xml
<w:abstractNum w:abstractNumId="7">
  <w:multiLevelType w:val="multilevel"/>
  <w:lvl w:ilvl="2">
    <w:start w:val="5"/>                <!-- ← giá trị thật -->
    <w:numFmt w:val="decimal"/>
    <w:lvlText w:val="2.3.%3."/>        <!-- ← cấp cha đã literal hoá -->
    <w:pPr><w:ind w:left="2160" w:hanging="360"/></w:pPr>
  </w:lvl>
</w:abstractNum>
<w:num w:numId="9">
  <w:abstractNumId w:val="7"/>
  <w:lvlOverride w:ilvl="2"><w:startOverride w:val="5"/></w:lvlOverride>
</w:num>
```

Hai chi tiết quyết định, **cả hai đều chỉ lộ ra khi render bằng công cụ thật**:

**a. Literal hoá cấp cha.** `w:startOverride` chỉ có tác dụng với cấp mà paragraph thực sự nằm ở đó. Cấp cha — nếu không có mục nào trong đoạn trích làm chúng tăng — vẫn hiển thị theo `w:start` gốc. Đoạn trích bắt đầu ở 2.3.5 sẽ ra `1.1.5.` Cách chữa: thay `%1.%2.` bằng text thật `2.3.` ngay trong `lvlText`, chỉ giữ placeholder `%3` của chính cấp đó.

**b. Tách riêng cả `abstractNum`.** docx-preview xây ánh xạ `abstractNumId → numId` **một-một** (dòng 1680 trong dist) và bỏ qua hoàn toàn `w:lvlOverride`. Nhiều `w:num` trỏ cùng một `abstractNum` sẽ đè lên nhau, tất cả trừ cái cuối bị mất số. Đặt giá trị vào `w:start` của một `abstractNum` riêng là cách duy nhất mà **cả ba** trình render đều đọc.

Vì mỗi `num` chỉ phục vụ đúng một paragraph nên nó luôn ở trạng thái "vừa bắt đầu" — `startOverride` luôn đúng, bất kể đoạn trích leo cấp thế nào.

### Vì sao định dạng không mất

`DocxPackage` làm việc ở mức **zip entry**. Chỉ ba part bị serialize lại: `word/document.xml`, `word/numbering.xml`, `word/_rels/document.xml.rels`. Mọi thứ còn lại — `styles.xml`, `theme1.xml`, `fontTable.xml`, `settings.xml`, `media/` — được copy nguyên byte. Không có bước "diễn dịch" nào có thể làm rơi một thuộc tính.

Có test khẳng định điều này:

```
BookmarkExtractorTest#preservesUntouchedPartsByteForByte
```

Khi serialize lại XML, `INDENT` bắt buộc phải là `no`: thêm khoảng trắng để "cho đẹp" sẽ làm hỏng nội dung `w:t` có `xml:space="preserve"`.

---

## 9. Chạy bộ kiểm chứng

Nguyên tắc của dự án: **không tin vào phép tính của chính mình**. Unit test ban đầu pass 22/22 ngay lần đầu — nhưng đó là ảo giác, vì extractor và bộ kiểm tra dùng chung engine. Hai lỗi thật chỉ lộ ra khi bắt renderer độc lập vẽ file kết quả.

### Cài đặt một lần

```bash
cd verify/docx-preview
npm install
npx playwright install chromium
cd ../..
```

### Chạy

```bash
bash verify/run_all.sh
```

Script sẽ:

1. Chạy 29 JUnit test.
2. Xuất 14 fixture × 4 biến thể ra `target/verify/`.
3. **LibreOffice** `--convert-to pdf` → `pdftotext` → đối chiếu nhãn số với kỳ vọng tính tay.
4. **docx-preview** trong Chromium → `page.pdf()` → `pdftotext` → đối chiếu tiếp.

Kết quả mong đợi:

```
[LibreOffice / frag]   39/39 nhan khop -> TAT CA DUNG
[docx-preview / frag]  39/39 nhan khop -> TAT CA DUNG
[LibreOffice / flat]   39/39 nhan khop -> TAT CA DUNG
[docx-preview / flat]  39/39 nhan khop -> TAT CA DUNG
```

> **Vì sao phải in ra PDF thay vì đọc DOM?**
> docx-preview sinh số bằng CSS counter, nên nhãn **không nằm trong DOM text** — `element.textContent` chỉ trả về nội dung, không có số. `getComputedStyle(el, '::before').content` thì trả về biểu thức `counter(...)` chưa được giải. Nhưng khi Chromium in PDF, phần nội dung sinh bởi CSS được **vẽ vào PDF**, lúc đó `pdftotext` đọc được và ta so sánh tự động được.

### Test độ bền trên OOXML "kiểu thật"

Các fixture đều theo một khuôn XML duy nhất, nên có rủi ro extractor chỉ đúng với khuôn đó. Script này bắt LibreOffice ghi lại chúng thành một phương ngữ OOXML khác hẳn (`w:ind w:start` thay vì `w:left`, `w:lvlJc w:val="start"`, có `mc:Ignorable`, có `w:tabs` trong `lvl`, `abstractNumId` đánh số khác):

```bash
bash verify/make_roundtrip.sh
mvn test -Dtest=RoundTripRobustnessTest
```

Chính test này đã phát hiện lỗi thứ ba: LibreOffice làm hỏng bookmark khi ghi lại.

### Biến môi trường

| Biến | Ý nghĩa |
|---|---|
| `SOFFICE` | Đường dẫn tới `soffice` nếu không nằm trong `PATH` |
| `PW_CHROMIUM` | Đường dẫn tới Chromium nếu không dùng bản Playwright tự tải |

Thiếu LibreOffice hoặc Node, script vẫn chạy và chỉ báo "BO QUA" phần đó — không lỗi.

---

## 10. Thêm test case mới

Khi gặp một tài liệu thật gây lỗi, hãy biến nó thành test case. Ba bước:

### Bước 1 — Thêm fixture

Mở `src/test/java/com/example/docxextract/fixture/Fixtures.java`:

```java
/** TC15 - lvlText có dấu ngoặc và w:start khác 1 ở cấp 2. */
public static byte[] tc15MyCase() throws IOException {
    return new DocxFixtureBuilder()
            .abstractNum(0,
                    new Lvl(0, "decimal", "Chương %1"),
                    new Lvl(1, "lowerLetter", "%1.%2)").start(3))
            .num(1, 0)
            .li("Chương một", 1, 0)
            .li("Mục đầu", 1, 1)
            .liWithBookmarkStart(BM, "Mục trích", 1, 1)
            .liWithBookmarkEnd("Mục cuối", 1, 1)
            .build();
}
```

`DocxFixtureBuilder` hỗ trợ: `abstractNum` (kèm `styleLink`/`numStyleLink`), `num`, `numWithStartOverride`, `styleWithNumbering`, `numberingStyle`, `p`, `li`, `styledP`, `styledPAtLevel`, `styledPNoNumbering`, `tableWithNumberedCells`, `bookmarkStart`/`bookmarkEnd` ở cấp body, biến thể bookmark nằm trong paragraph, và `rawXml` cho trường hợp đặc biệt.

`Lvl` có các setter: `.start(n)`, `.lvlRestart(n)`, `.suff(s)`, `.isLgl()`, `.rPr(xml)`, `.pStyle(id)`, `.ind(left, hanging)`.

### Bước 2 — Tính nhãn kỳ vọng bằng tay

Đây là phần quan trọng nhất. **Đừng** chạy code rồi chép kết quả ra — như vậy test chỉ khẳng định "code làm đúng cái nó đang làm". Hãy tự suy ra từ quy tắc của Word, hoặc mở file thật bằng Word và nhìn.

Với ví dụ trên: `w:start=3` ở cấp 1, nên "Mục đầu" = `1.c)`, "Mục trích" = `1.d)`, "Mục cuối" = `1.e)`.

### Bước 3 — Đăng ký ở hai chỗ

Trong `BookmarkExtractorTest.java`:

```java
@Test
@DisplayName("TC15 - lvlText có ngoặc và start khác 1")
void tc15() throws Exception {
    assertLabels(Fixtures.tc15MyCase(), List.of("1.d)", "1.e)"));
}
```

Trong `DumpFixturesTest.java`, thêm vào cả hai map để bộ kiểm chứng renderer cũng chạy case này:

```java
EXPECTED.put("tc15", List.of("1.d)", "1.e)"));
SOURCES.put("tc15", Fixtures::tc15MyCase);
```

Rồi:

```bash
bash verify/run_all.sh
```

`assertLabels` kiểm tra hai lần độc lập: nhãn do extractor tính, **và** nhãn mà `NumberingSimulator` đếm lại từ đầu trên file kết quả. Cộng thêm hai renderer thật trong `run_all.sh` là bốn lớp bảo vệ.

---

## 11. Xử lý sự cố

| Triệu chứng | Nguyên nhân thường gặp | Cách xử lý |
|---|---|---|
| `404 BOOKMARK_NOT_FOUND` | Sai tên (phân biệt hoa thường), hoặc bookmark nằm trong header/footer | Gọi `/api/docx/bookmarks` để lấy danh sách chính xác |
| `404`, message nói *"có bookmarkStart nhưng không có bookmarkEnd"* | Bookmark rỗng (chỉ là vị trí con trỏ) | Mở Word, bôi đen nội dung và tạo lại bookmark |
| Đoạn trích **thiếu nội dung** ở đầu, kèm `X-Warnings` | File đã đi qua LibreOffice/Google Docs, bookmark bị thu hẹp | Hệ thống đã tự phục hồi. Nếu vẫn sai, sửa bookmark trong Word và lưu lại bằng Word |
| Số bắt đầu lại từ **1** | `strategy=NONE` | Đổi sang `PIN_PER_PARAGRAPH` |
| `X-Number-Labels` **đúng** nhưng màn hình hiện số khác | Renderer không hiểu cách ghim | Thử `strategy=FLATTEN` |
| `X-Number-Labels` **sai** ngay từ đầu | Máy đếm gặp cấu trúc chưa hỗ trợ | Chạy `NumberingSimulator.simulate()` trên **file gốc**, so với những gì Word hiển thị, rồi mở issue kèm file |
| Đoạn trích mất ảnh | Ảnh được tham chiếu theo cách bất thường và bị dọn nhầm | Đặt `pruneUnusedMedia=false` |
| docx-preview không hiện gì, console báo `loadAsync of undefined` | Thiếu JSZip | Nạp `jszip` **trước** `docx-preview` |
| Thụt lề sai sau khi dùng `FLATTEN` | Paragraph đã có `w:ind` riêng nên code không ghi đè | Chấp nhận, hoặc dùng `PIN_PER_PARAGRAPH` |
| Chữ đúng nhưng font/độ rộng dòng khác bản gốc | Máy người xem thiếu font | Nạp webfont tương ứng |
| `413 Payload Too Large` | File > 100MB | Tăng `spring.servlet.multipart.max-file-size` trong `application.yml` |
| `OutOfMemoryError` | Tài liệu rất lớn, `document.xml` load hết vào DOM | Tăng heap (`-Xmx`), hoặc chặn file quá lớn ở tầng API |
| Word báo *"file bị lỗi, cần khôi phục"* | Lỗi thứ tự schema (hiếm) | Gửi cho tôi file gốc — đây là lỗi cần sửa ở `PPrOrder` hoặc `LVL_ORDER` |

### Quy trình debug số thứ tự

Khi số hiển thị sai, làm theo đúng thứ tự này để khoanh vùng:

```java
// 1. Word hiển thị gì trên file GỐC? Máy đếm của ta có khớp không?
NumberingSimulator.simulate(fileGoc).forEach(System.out::println);

// 2. Extractor tính ra gì?
ExtractResult r = BookmarkExtractor.extract(fileGoc, "DIEU_5");
System.out.println(r.numberLabels);

// 3. Một trình render sạch sẽ sẽ thấy gì trên FILE KẾT QUẢ?
System.out.println(NumberingSimulator.labels(r.docx));
```

- **(1) sai** → máy đếm chưa hỗ trợ cấu trúc numbering của file này. Lỗi ở `NumberingEngine`.
- **(1) đúng, (2) sai** → lỗi ở việc xác định phạm vi bookmark. Lỗi ở `BookmarkLocator`.
- **(2) đúng, (3) sai** → lỗi ở việc ghim số. Lỗi ở `NumberingPinner`.
- **Cả ba đúng nhưng màn hình sai** → renderer phía frontend không hiểu. Dùng `FLATTEN`.

---

## 12. Checklist đưa lên production

### Bảo mật

- [ ] **Xác thực** endpoint — mặc định `@CrossOrigin` mở cho mọi origin, phải siết lại theo domain của bạn.
- [ ] **Giới hạn kích thước file** ở cả tầng proxy (nginx `client_max_body_size`) lẫn Spring.
- [ ] **Không log nội dung tài liệu** — hợp đồng, hồ sơ nhân sự thường là dữ liệu nhạy cảm. Chỉ log tên bookmark và kích thước.
- [ ] **Chống zip bomb**: một file `.docx` là zip, cần kiểm tra tổng kích thước sau giải nén trước khi xử lý.
- [ ] Tên bookmark do người dùng nhập — hiện chỉ dùng để so sánh chuỗi, không đưa vào truy vấn hay đường dẫn, nên an toàn. Giữ nguyên tính chất này nếu mở rộng.

### Hiệu năng

- [ ] **Cache theo `hash(file) + bookmark + strategy`** — trích cùng một đoạn nhiều lần là chuyện rất hay xảy ra (hợp đồng mẫu, tài liệu quy trình).
- [ ] Chi phí xử lý tỉ lệ với **tổng số paragraph của cả tài liệu**, không phải kích thước đoạn trích — vì phải đếm từ đầu. Tài liệu 1000 trang vẫn tốn thời gian dù chỉ trích 1 đoạn.
- [ ] Bộ nhớ: toàn bộ `document.xml` nằm trong DOM. Ước lượng ~10× kích thước `document.xml` giải nén.
- [ ] Đặt **timeout** ở tầng API.

### Vận hành

- [ ] Đưa `mvn test` vào CI.
- [ ] Cân nhắc đưa cả `verify/run_all.sh` vào CI (cần LibreOffice + Node trong image) — đây là thứ bắt được lỗi mà unit test bỏ sót.
- [ ] Theo dõi số lần trả về `X-Warnings` — tăng đột biến nghĩa là quy trình tạo tài liệu của người dùng đang làm hỏng bookmark.

### Việc còn lại chưa làm được

- [ ] **Mở file kết quả bằng Microsoft Word thật.** Đã kiểm bằng LibreOffice, docx-preview và Apache POI; output tuân thủ thứ tự schema `CT_PPr`, `CT_Lvl`, `CT_NumPr`. Nhưng Word là trọng tài cuối cùng và tôi không có nó trong môi trường phát triển. **Đây là việc đầu tiên nên làm.**
- [ ] Chạy trên tài liệu nghiệp vụ thật, đặc biệt các file do Word tạo có `hybridMultilevel`, `w:numPicBullet` (bullet bằng ảnh), header/footer, ảnh nhúng.

### Giới hạn đã biết

| Giới hạn | Chi tiết |
|---|---|
| Text box | Nội dung `w:txbxContent` bị bỏ qua khi đếm — chúng nằm trong `mc:AlternateContent` nên sẽ bị đếm hai lần nếu duyệt vào |
| Tracked changes | Paragraph có `w:pPr/w:rPr/w:del` vẫn tính là một mục — đúng với chế độ "All Markup" của Word, khác chế độ đã chấp nhận thay đổi |
| Bookmark trong header/footer | Không hỗ trợ — chỉ tìm trong `word/document.xml` |
| Kích thước `numbering.xml` | `PIN_PER_PARAGRAPH` làm nó lớn thêm theo số mục được đánh số. Vài trăm mục thì không đáng kể; hàng nghìn mục nên cân nhắc `FLATTEN` |
| Content Control | Chưa hỗ trợ trích theo `w:sdt` tag |
