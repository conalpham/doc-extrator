#!/usr/bin/env python3
"""
Doi chieu nhan so trong PDF voi ky vong tinh tay.

    check_labels.py <verifyDir> <variant> <pdfSubdir> <tenTrinhRender>

PDF duoc coi la nguon su that vi no chua NHUNG GI THUC SU HIEN LEN MAN HINH - ke ca
nhan sinh boi CSS counter (docx-preview) hay boi may numbering noi bo (LibreOffice).
"""
import json
import os
import subprocess
import sys

RESET, RED, GREEN, YELLOW = "\033[0m", "\033[31m", "\033[32m", "\033[33m"


def pdf_lines(pdf):
    out = subprocess.run(["pdftotext", "-layout", "-enc", "UTF-8", pdf, "-"],
                         check=True, capture_output=True, timeout=120).stdout.decode("utf-8")
    return [ln for ln in out.splitlines() if ln.strip()]


def main():
    verify_dir, variant, pdf_sub, renderer = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
    manifest = json.load(open(os.path.join(verify_dir, "expected.json"), encoding="utf-8"))

    total = failed = 0
    for name, entries in manifest.items():
        lines = pdf_lines(os.path.join(verify_dir, pdf_sub, f"{name}-{variant}.pdf"))
        # Nhan va noi dung co the bi tach thanh hai dong rieng khi bocs text tu PDF,
        # nen ghep tat ca lai roi do khop theo thu tu tren mot chuoi phang.
        blob = "\n".join(lines)
        cursor = 0
        bad = []
        for entry in entries:
            total += 1
            want, text = entry["expected"], entry["text"]
            idx = blob.find(text, cursor)
            got = None
            if idx >= 0:
                # Nhan la phan van ban dung ngay truoc noi dung, tren cung dong
                # hoac tren dong lien ke phia truoc.
                head = blob[cursor:idx]
                segments = [s for s in head.split("\n") if s.strip()]
                got = segments[-1].strip() if segments else ""
                cursor = idx + len(text)
            if got != want:
                failed += 1
                bad.append((text, want, got))
        if bad:
            print(f"{RED}FAIL{RESET} {name}")
            for text, want, got in bad:
                print(f"     '{text}': mong doi {YELLOW}{want!r}{RESET}, {renderer} hien thi {RED}{got!r}{RESET}")
        else:
            print(f"{GREEN}OK  {RESET} {name}  ({len(entries)} nhan)")

    status = f"{GREEN}TAT CA DUNG{RESET}" if failed == 0 else f"{RED}{failed} NHAN SAI{RESET}"
    print(f"\n[{renderer} / {variant}] {total - failed}/{total} nhan khop -> {status}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
