package com.example.docxextract.fixture;

import com.example.docxextract.fixture.DocxFixtureBuilder.Lvl;

import java.io.IOException;

/**
 * Bo tai lieu .docx mau, moi cai nham vao mot cai bay cu the cua custom ordered list.
 * Ten bookmark trong moi fixture deu la {@code SEC}.
 */
public final class Fixtures {

    public static final String BM = "SEC";

    private Fixtures() {
    }

    /** Multilevel decimal chuan: %1. / %1.%2. / %1.%2.%3. */
    private static DocxFixtureBuilder multilevelDecimal() {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "decimal", "%1."),
                        new Lvl(1, "decimal", "%1.%2."),
                        new Lvl(2, "decimal", "%1.%2.%3."))
                .num(1, 0);
    }

    /**
     * TC1 - Bookmark bat dau giua danh sach (muc 2.3.5) VA doan trich "leo len" cap
     * nong hon (len muc 3). Day la case pha vo chien luoc startOverride don gian.
     * Ky vong: 2.3.5. / 2.3.6. / 2.4. / 3. / 3.1.
     */
    public static byte[] tc1MidListAndClimb() throws IOException {
        return multilevelDecimal()
                .p("Loi noi dau")
                .li("Muc mot", 1, 0)
                .li("Muc mot a", 1, 1)
                .li("Muc mot b", 1, 1)
                .li("Muc hai", 1, 0)
                .li("Muc hai a", 1, 1)
                .li("Muc hai b", 1, 1)
                .li("Muc hai c", 1, 1)
                .li("Chi tiet 1", 1, 2)
                .li("Chi tiet 2", 1, 2)
                .li("Chi tiet 3", 1, 2)
                .li("Chi tiet 4", 1, 2)
                .liWithBookmarkStart(BM, "Chi tiet 5", 1, 2)
                .li("Chi tiet 6", 1, 2)
                .li("Muc hai d", 1, 1)
                .li("Muc ba", 1, 0)
                .liWithBookmarkEnd("Muc ba a", 1, 1)
                .li("Muc ba b", 1, 1)
                .p("Ket luan")
                .build();
    }

    /** TC2a - Multilevel tron dinh dang: upperRoman / upperLetter / decimal. */
    public static byte[] tc2MixedFormats() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "upperRoman", "%1."),
                        new Lvl(1, "upperLetter", "%1.%2."),
                        new Lvl(2, "decimal", "%1.%2.%3."))
                .num(1, 0)
                .li("Phan I", 1, 0)
                .li("Phan II", 1, 0)
                .li("Muc A", 1, 1)
                .li("Muc B", 1, 1)
                .liWithBookmarkStart(BM, "Chi tiet 1", 1, 2)
                .li("Chi tiet 2", 1, 2)
                .liWithBookmarkEnd("Muc C", 1, 1)
                .li("Phan III", 1, 0)
                .build();
    }

    /** TC2b - w:isLgl ep moi cap ve thap phan trong nhan cua cap co isLgl. */
    public static byte[] tc2bIsLgl() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "upperRoman", "%1."),
                        new Lvl(1, "upperLetter", "%1.%2."),
                        new Lvl(2, "decimal", "%1.%2.%3.").isLgl())
                .num(1, 0)
                .li("Phan I", 1, 0)
                .li("Phan II", 1, 0)
                .li("Muc A", 1, 1)
                .li("Muc B", 1, 1)
                .liWithBookmarkStart(BM, "Chi tiet 1", 1, 2)
                .li("Chi tiet 2", 1, 2)
                .liWithBookmarkEnd("Muc C", 1, 1)
                .build();
    }

    /** TC3 - lvlText co tien to tieng Viet co dau: "Dieu %1." */
    public static byte[] tc3VietnamesePrefix() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "decimal", "Điều %1."),
                        new Lvl(1, "decimal", "%1.%2."))
                .num(1, 0)
                .li("Pham vi dieu chinh", 1, 0)
                .li("Giai thich tu ngu", 1, 0)
                .li("Khoan mot", 1, 1)
                .liWithBookmarkStart(BM, "Nguyen tac ap dung", 1, 0)
                .li("Khoan mot", 1, 1)
                .liWithBookmarkEnd("Khoan hai", 1, 1)
                .li("Dieu khoan thi hanh", 1, 0)
                .build();
    }

    /** TC4 - Marker co dinh dang rieng (dam + do) khac voi noi dung. */
    public static byte[] tc4MarkerFormatting() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "decimal", "%1)").rPr("<w:b/><w:color w:val=\"FF0000\"/>"),
                        new Lvl(1, "lowerLetter", "%2)"))
                .num(1, 0)
                .li("Muc mot", 1, 0)
                .li("Muc hai", 1, 0)
                .liWithBookmarkStart(BM, "Muc ba", 1, 0)
                .liWithBookmarkEnd("Muc bon", 1, 0)
                .li("Muc nam", 1, 0)
                .build();
    }

    /** TC5 - Danh sach nam trong o cua bang, bookmark bao tron bang (o cap body). */
    public static byte[] tc5ListInsideTable() throws IOException {
        return multilevelDecimal()
                .li("Truoc bang 1", 1, 0)
                .li("Truoc bang 2", 1, 0)
                .bookmarkStart(BM)
                .tableWithNumberedCells(1, 0, "O thu nhat", "O thu hai", "O thu ba")
                .bookmarkEnd(BM)
                .li("Sau bang", 1, 0)
                .build();
    }

    /** TC6 - Hai w:num tro cung mot abstractNum: bo dem PHAI doc lap. */
    public static byte[] tc6SharedAbstractSeparateCounters() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0, new Lvl(0, "decimal", "%1."))
                .num(1, 0)
                .num(2, 0)
                .li("Danh sach A - 1", 1, 0)
                .li("Danh sach B - 1", 2, 0)
                .li("Danh sach A - 2", 1, 0)
                .liWithBookmarkStart(BM, "Danh sach B - 2", 2, 0)
                .li("Danh sach A - 3", 1, 0)
                .liWithBookmarkEnd("Danh sach B - 3", 2, 0)
                .build();
    }

    /** TC7 - w:lvlRestart="0": cap con KHONG reset khi cap cha tang. */
    public static byte[] tc7NoRestart() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "decimal", "%1."),
                        new Lvl(1, "decimal", "%1.%2.").lvlRestart(0))
                .num(1, 0)
                .li("Chuong mot", 1, 0)
                .li("Tieu muc", 1, 1)
                .li("Tieu muc", 1, 1)
                .li("Chuong hai", 1, 0)
                .liWithBookmarkStart(BM, "Tieu muc", 1, 1)
                .li("Tieu muc", 1, 1)
                .liWithBookmarkEnd("Chuong ba", 1, 0)
                .build();
    }

    /** TC8 - upperLetter + lowerRoman, hau to ")" thay vi "." */
    public static byte[] tc8LetterRoman() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "upperLetter", "%1)"),
                        new Lvl(1, "lowerRoman", "%1.%2)"))
                .num(1, 0)
                .li("Nhom A", 1, 0)
                .li("Nhom B", 1, 0)
                .li("Y thu nhat", 1, 1)
                .liWithBookmarkStart(BM, "Y thu hai", 1, 1)
                .li("Y thu ba", 1, 1)
                .liWithBookmarkEnd("Nhom C", 1, 0)
                .build();
    }

    /** TC9 - Numbering thua ke qua w:pStyle (co ca chuoi w:basedOn) va numId=0 de tat. */
    public static byte[] tc9NumberingFromStyle() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "decimal", "%1."),
                        new Lvl(1, "decimal", "%1.%2."))
                .num(1, 0)
                .styleWithNumbering("ListBase", "List Base", 1, 0, null)
                .styleWithNumbering("ListChild", "List Child", null, null, "ListBase")
                .styledP("Muc A", "ListChild")
                .styledP("Muc B", "ListBase")
                .bookmarkStart(BM)
                .styledP("Muc C", "ListChild")
                .styledPAtLevel("Muc C1", "ListChild", 1)
                .styledPNoNumbering("Ghi chu khong danh so", "ListChild")
                .styledP("Muc D", "ListBase")
                .bookmarkEnd(BM)
                .styledP("Muc E", "ListChild")
                .build();
    }

    /** TC10 - w:suff="nothing" + hanging indent tuy bien. */
    public static byte[] tc10SuffixNothing() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0,
                        new Lvl(0, "decimal", "%1.").suff("nothing").ind(1440, 720))
                .num(1, 0)
                .li("Muc mot", 1, 0)
                .li("Muc hai", 1, 0)
                .liWithBookmarkStart(BM, "Muc ba", 1, 0)
                .liWithBookmarkEnd("Muc bon", 1, 0)
                .build();
    }

    /** TC11 - w:num goc da co san w:startOverride (danh sach bat dau tu 5). */
    public static byte[] tc11ExistingStartOverride() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0, new Lvl(0, "decimal", "%1."))
                .numWithStartOverride(1, 0, 0, 5)
                .li("Muc dau", 1, 0)
                .li("Muc ke", 1, 0)
                .liWithBookmarkStart(BM, "Muc trich 1", 1, 0)
                .liWithBookmarkEnd("Muc trich 2", 1, 0)
                .li("Muc cuoi", 1, 0)
                .build();
    }

    /** TC12 - Bookmark "SPILL" bat dau trong doan trich nhung ket thuc ben ngoai. */
    public static byte[] tc12DanglingBookmark() throws IOException {
        return multilevelDecimal()
                .li("Muc mot", 1, 0)
                .bookmarkStart(BM)
                .li("Muc hai", 1, 0)
                .rawXml("<w:bookmarkStart w:id=\"900\" w:name=\"SPILL\"/>")
                .li("Muc ba", 1, 0)
                .bookmarkEnd(BM)
                .li("Muc bon", 1, 0)
                .rawXml("<w:bookmarkEnd w:id=\"900\"/>")
                .li("Muc nam", 1, 0)
                .build();
    }

    /** TC13 - w:numStyleLink: cac num tro cung numbering style DUNG CHUNG bo dem. */
    public static byte[] tc13NumStyleLink() throws IOException {
        return new DocxFixtureBuilder()
                .abstractNum(0, "MyListStyle", null, new Lvl(0, "decimal", "%1."))
                .abstractNum(1, null, "MyListStyle")
                .num(2, 0)
                .num(1, 1)
                .numberingStyle("MyListStyle", "My List Style", 2)
                .li("Qua num 1", 1, 0)
                .li("Qua num 2", 2, 0)
                .liWithBookmarkStart(BM, "Qua num 1 lan hai", 1, 0)
                .liWithBookmarkEnd("Qua num 2 lan hai", 2, 0)
                .build();
    }

    /** TC14 - Bookmark bat dau/ket thuc o GIUA paragraph (test trimPartialParagraphs). */
    public static byte[] tc14InlineBookmark() throws IOException {
        return multilevelDecimal()
                .li("Muc mot", 1, 0)
                .pWithInlineBookmarkStart("PHAN BO ", BM, "PHAN GIU")
                .p("Doan giua")
                .pWithInlineBookmarkEnd("PHAN GIU CUOI", " PHAN BO CUOI")
                .li("Muc hai", 1, 0)
                .build();
    }
}
