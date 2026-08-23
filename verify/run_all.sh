#!/usr/bin/env bash
# Vong kiem chung day du:
#   JUnit -> xuat fixture -> render bang HAI trinh doc lap -> doi chieu nhan so.
#
# LibreOffice va docx-preview la hai cai dat OOXML hoan toan doc lap voi extractor.
# Neu ca hai deu hien thi dung so, nghia la phep ghim numbering that su hoat dong
# chu khong phai extractor "tu cham diem cho minh".
#
# Bien moi truong:
#   SOFFICE      duong dan toi soffice (mac dinh: tu do tim)
#   PW_CHROMIUM  duong dan toi Chromium cho Playwright (mac dinh: ban Playwright tu tai)
set -uo pipefail
cd "$(dirname "$0")/.."

VERIFY_DIR=target/verify
DXP_DIR=verify/docx-preview

# --- tim LibreOffice ---------------------------------------------------------
if [ -z "${SOFFICE:-}" ]; then
  if command -v soffice >/dev/null 2>&1; then
    SOFFICE=soffice
  elif [ -x "/Applications/LibreOffice.app/Contents/MacOS/soffice" ]; then
    SOFFICE="/Applications/LibreOffice.app/Contents/MacOS/soffice"
  fi
fi

echo "== 1. JUnit + xuat fixture =========================================="
rm -rf "$VERIFY_DIR"
mvn -B test -q 2>&1 | grep -vE "^\[INFO\]" | head -30
mvn -B test -Dtest=DumpFixturesTest -q >/dev/null 2>&1
echo "   Fixture da o $VERIFY_DIR"

rc=0
for VARIANT in frag flat; do

  echo
  echo "== 2. LibreOffice ($VARIANT) ========================================"
  if [ -z "${SOFFICE:-}" ]; then
    echo "   BO QUA: khong tim thay LibreOffice (cai dat roi dat bien SOFFICE)"
  else
    mkdir -p "$VERIFY_DIR/lo"
    HOME=${HOME:-/tmp} "$SOFFICE" --headless --norestore --convert-to pdf \
        --outdir "$VERIFY_DIR/lo" "$VERIFY_DIR"/*-"$VARIANT".docx >/dev/null 2>&1
    python3 verify/check_labels.py "$VERIFY_DIR" "$VARIANT" lo LibreOffice || rc=1
  fi

  echo
  echo "== 3. docx-preview ($VARIANT) ======================================="
  if [ ! -d "$DXP_DIR/node_modules" ]; then
    echo "   BO QUA: chua cai dependency. Chay:"
    echo "     (cd $DXP_DIR && npm install && npx playwright install chromium)"
  else
    (cd "$DXP_DIR" && node render_docx_preview.mjs "$OLDPWD/$VERIFY_DIR" "$VARIANT") >/dev/null 2>&1
    python3 verify/check_labels.py "$VERIFY_DIR" "$VARIANT" dxp docx-preview || rc=1
  fi
done

echo
if [ $rc -eq 0 ]; then
  echo "KET QUA: tat ca nhan so khop tren cac trinh render da chay."
else
  echo "KET QUA: con sai lech - xem chi tiet o tren."
fi
exit $rc
