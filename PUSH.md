# Cách đẩy lên GitHub

Repo `https://github.com/conalpham/doc-extrator` đang trống. Commit đầu tiên **đã được tạo sẵn** trong thư mục này (branch `main`, remote `origin` đã trỏ đúng), chỉ còn thiếu bước push.

Tôi không push được từ phía mình: git proxy của session chặn vì repo chưa nằm trong danh sách nguồn được phép. Có hai cách.

---

## Cách 1 — Push từ máy bạn (nhanh nhất)

```bash
cd ~/Desktop/Test/docxToHTML/docx-bookmark-extractor
git log --oneline          # kiểm tra commit đã có
git push -u origin main
```

Nếu Git hỏi tài khoản, dùng **Personal Access Token** thay cho mật khẩu (GitHub đã bỏ đăng nhập bằng mật khẩu từ 2021). Tạo token tại **GitHub → Settings → Developer settings → Personal access tokens → Fine-grained tokens**, cấp quyền `Contents: Read and write` cho repo `doc-extrator`.

Hoặc dùng `gh` cho gọn:

```bash
brew install gh      # nếu chưa có
gh auth login
git push -u origin main
```

Hoặc chuyển sang SSH nếu bạn đã cấu hình khoá:

```bash
git remote set-url origin git@github.com:conalpham/doc-extrator.git
git push -u origin main
```

---

## Cách 2 — Cho phép session này truy cập repo, rồi bảo tôi push

Thêm `conalpham/doc-extrator` vào **sources** của session trong ứng dụng Claude, sau đó nhắn tôi "push lại". Cách này tiện cho những lần sau — tôi sẽ tự tạo branch, commit và mở PR được.

---

## Kiểm tra commit trước khi push

```bash
git show --stat HEAD
```

Nội dung commit: 43 file, không bao gồm `target/` và `node_modules/` (đã có `.gitignore`).

Tác giả commit đang đặt là `conalpham <qpham139@gmail.com>`. Muốn đổi:

```bash
git commit --amend --author="Tên Bạn <email@cua.ban>" --no-edit
```
