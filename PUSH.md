# Cách đẩy lên GitHub

Repo `https://github.com/conalpham/doc-extrator` đang trống. Lịch sử git **đã được tạo sẵn** (3 commit trên branch `main`, remote `origin` đã trỏ đúng), chỉ còn thiếu bước `git push`.

---

## Vì sao tôi không push được

Hai rào cản, cả hai đều nằm ngoài tầm với của tôi:

1. **Git proxy của session chặn.** Repo `conalpham/doc-extrator` chưa nằm trong danh sách nguồn được phép của session này, nên proxy từ chối cấp credential.
2. **Không push được từ máy bạn qua tôi.** Kênh tôi dùng để chạy lệnh trên máy bạn không có mạng.

---

## Cách làm (một lần, ~30 giây)

Mở **Terminal** trên máy bạn:

```bash
cd ~/Desktop/Test/docxToHTML
tar xzf doc-extrator.tgz          # bung ra thư mục doc-extrator/ sạch
cd doc-extrator
git log --oneline                 # kiểm tra: phải thấy 3 commit
git push -u origin main
```

Nếu Git hỏi tài khoản, dùng **Personal Access Token** thay mật khẩu (GitHub bỏ đăng nhập bằng mật khẩu từ 2021). Tạo tại **GitHub → Settings → Developer settings → Personal access tokens → Fine-grained tokens**, cấp quyền `Contents: Read and write` cho repo `doc-extrator`.

Gọn hơn nếu có `gh`:

```bash
brew install gh && gh auth login
git push -u origin main
```

Hoặc dùng SSH nếu bạn đã cấu hình khoá:

```bash
git remote set-url origin git@github.com:conalpham/doc-extrator.git
git push -u origin main
```

---

## Dọn dẹp

Thư mục `docx-bookmark-extractor/` cũ có thể **xoá đi** — `doc-extrator/` đã chứa đầy đủ mọi thứ.

Nếu muốn giữ lại, cần xoá các file lock mà git để lại (tôi không có quyền xoá file trên máy bạn):

```bash
cd ~/Desktop/Test/docxToHTML/docx-bookmark-extractor
find .git -name '*.lock' -delete
rm -rf _to_delete
```

Lý do: thư mục được Cowork mount không cho phép `unlink`, mà git bắt buộc cần thao tác đó cho cơ chế lock của nó. Mọi lệnh git ghi dữ liệu đều để lại một file `.lock` không xoá được, và file đó chặn lệnh git tiếp theo. Trên Terminal của bạn thì không có hạn chế này.

---

## Lần sau

Thêm `conalpham/doc-extrator` vào **sources** của session trong ứng dụng Claude. Sau đó tôi tự tạo branch, commit và mở PR được, không cần bước thủ công nào.

---

## Lịch sử commit

```
Bo qua thu muc don dep tam
Them huong dan day len GitHub
Trich mot phan .docx theo bookmark, giu nguyen format va so thu tu
```

44 file, không bao gồm `target/` và `node_modules/`.

Tác giả đang đặt là `conalpham <qpham139@gmail.com>`. Muốn đổi trước khi push:

```bash
git commit --amend --author="Tên Bạn <email@cua.ban>" --no-edit
```
