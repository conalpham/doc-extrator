package com.example.docxextract.core;

/** Tuy chon cho {@link BookmarkExtractor}. */
public class ExtractOptions {

    public enum NumberingStrategy {
        /**
         * Cap mot {@code w:num} rieng cho TUNG paragraph duoc danh so, voi
         * {@code w:startOverride} day du cho moi cap. Vi moi num chi phuc vu dung mot
         * paragraph nen no luon o trang thai "vua bat dau" - so hien thi chinh xac tuyet doi
         * trong moi tinh huong (leo cap, lvlRestart, isLgl, multilevel).
         * Danh doi: numbering.xml phinh them N phan tu w:num.
         */
        PIN_PER_PARAGRAPH,
        /**
         * Mot {@code w:num} moi cho moi numId goc, dat {@code startOverride} theo trang thai
         * bo dem tai diem bat dau. Gon hon nhung SAI khi doan trich "leo len" cap nong hon
         * (vi startOverride cung duoc ap dung lai moi lan restart).
         */
        START_OVERRIDE,
        /**
         * Bien so thanh text that trong paragraph va tat numbering. Bao dam khop thi giac
         * 100% voi moi trinh render, ke ca trinh khong ho tro lvlOverride.
         * Danh doi: mat ngu nghia danh sach (copy ra se dinh so cung).
         */
        FLATTEN,
        /** Khong dieu chinh gi - de so tu dem lai tu dau. Chi dung de so sanh trong test. */
        NONE
    }

    /** Chien luoc xu ly so thu tu. */
    public NumberingStrategy numberingStrategy = NumberingStrategy.PIN_PER_PARAGRAPH;

    /**
     * true = cat den dung vi tri bookmark ben trong paragraph dau/cuoi.
     * false (mac dinh) = giu tron paragraph chua bookmarkStart/bookmarkEnd.
     */
    public boolean trimPartialParagraphs = false;

    /** Xoa anh/media khong con duoc tham chieu de giam kich thuoc. */
    public boolean pruneUnusedMedia = true;

    /** Giu w:sectPr cuoi body (kho giay, le, header/footer). */
    public boolean keepSectionProperties = true;

    /**
     * false (mac dinh): neu file co nhieu bookmarkStart trung ten - dau vet cua cong cu
     * ghi .docx bi loi (LibreOffice hay de lai bookmarkStart mo coi) - thi lay pham vi
     * RONG NHAT de phuc hoi y dinh ban dau.
     * true: bam sat file, chi lay cap w:id khop dau tien.
     */
    public boolean strictBookmarkPairing = false;

    public static ExtractOptions defaults() {
        return new ExtractOptions();
    }

    public ExtractOptions strategy(NumberingStrategy s) {
        this.numberingStrategy = s;
        return this;
    }

    public ExtractOptions trimPartialParagraphs(boolean b) {
        this.trimPartialParagraphs = b;
        return this;
    }

    public ExtractOptions strictBookmarkPairing(boolean b) {
        this.strictBookmarkPairing = b;
        return this;
    }

    public ExtractOptions pruneUnusedMedia(boolean b) {
        this.pruneUnusedMedia = b;
        return this;
    }
}
