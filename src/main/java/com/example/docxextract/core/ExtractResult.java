package com.example.docxextract.core;

import java.util.List;

/** Ket qua trich xuat. */
public class ExtractResult {

    /** Noi dung file .docx con. */
    public final byte[] docx;
    /** Ten bookmark da trich. */
    public final String bookmarkName;
    /**
     * Nhan so cua tung paragraph duoc danh so trong doan trich, theo thu tu tai lieu.
     * Vd: ["2.3.", "2.4.", "2.4.1."]. Rat huu ich de assert trong test va de debug.
     */
    public final List<String> numberLabels;
    /** Tong so paragraph trong doan trich. */
    public final int paragraphCount;
    /** So paragraph duoc danh so. */
    public final int numberedParagraphCount;
    /** Canh bao ve chat luong file dau vao (vd bookmark bi cong cu khac lam hong). */
    public final List<String> warnings;

    public ExtractResult(byte[] docx, String bookmarkName, List<String> numberLabels,
                         int paragraphCount, int numberedParagraphCount, List<String> warnings) {
        this.docx = docx;
        this.bookmarkName = bookmarkName;
        this.numberLabels = numberLabels;
        this.paragraphCount = paragraphCount;
        this.numberedParagraphCount = numberedParagraphCount;
        this.warnings = warnings;
    }
}
