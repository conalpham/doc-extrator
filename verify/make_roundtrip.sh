#!/usr/bin/env bash
# Cho LibreOffice ghi lai cac fixture thanh OOXML "kieu that" (phuong ngu khac han
# XML viet tay), de kiem tra extractor khong bi phu thuoc vao mot khuon XML duy nhat.
set -euo pipefail
cd "$(dirname "$0")/.."
export HOME=/tmp

VERIFY_DIR=target/verify
mkdir -p "$VERIFY_DIR/roundtrip"
soffice --headless --norestore --convert-to docx --outdir "$VERIFY_DIR/roundtrip" \
    "$VERIFY_DIR"/tc1-full.docx "$VERIFY_DIR"/tc2-full.docx \
    "$VERIFY_DIR"/tc8-full.docx "$VERIFY_DIR"/tc9-full.docx >/dev/null 2>&1
echo "Da tao du lieu round-trip trong $VERIFY_DIR/roundtrip"
