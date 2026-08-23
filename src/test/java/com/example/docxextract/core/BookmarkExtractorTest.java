package com.example.docxextract.core;

import com.example.docxextract.fixture.Fixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Bo kiem thu chinh.
 *
 * <p>Moi case duoc kiem hai lan, doc lap voi nhau:
 * <ol>
 *   <li><b>labels cua extractor</b> - phep tinh khi cat.</li>
 *   <li><b>{@link NumberingSimulator} chay tren FILE KET QUA</b> - mo phong mot trinh
 *       render sach se dem lai tu dau. Day moi la thu ma Word / docx-preview se hien thi.</li>
 * </ol>
 * Neu chien luoc ghim so sai, phep (1) van dung nhung phep (2) se lech - dung cai bay
 * ma bai toan nay hay dinh nhat.
 */
class BookmarkExtractorTest {

    private void assertLabels(byte[] fixture, List<String> expected) throws IOException {
        ExtractResult r = BookmarkExtractor.extract(fixture, Fixtures.BM);
        assertThat(r.numberLabels)
                .as("nhan so tinh boi extractor")
                .containsExactlyElementsOf(expected);
        assertThat(NumberingSimulator.labels(r.docx))
                .as("nhan so mot trinh render doc lap se hien thi tren file ket qua")
                .containsExactlyElementsOf(expected);
        assertOpensAsDocx(r.docx);
    }

    private void assertOpensAsDocx(byte[] docx) throws IOException {
        try (var d = new org.apache.poi.xwpf.usermodel.XWPFDocument(new ByteArrayInputStream(docx))) {
            assertThat(d.getDocument()).isNotNull();
        }
    }

    // ------------------------------------------------------------------ 14 cases

    @Test
    @DisplayName("TC1 - bat dau giua danh sach (2.3.5) va leo len cap nong hon")
    void tc1() throws Exception {
        assertLabels(Fixtures.tc1MidListAndClimb(),
                List.of("2.3.5.", "2.3.6.", "2.4.", "3.", "3.1."));
    }

    @Test
    @DisplayName("TC2a - multilevel tron dinh dang upperRoman/upperLetter/decimal")
    void tc2() throws Exception {
        assertLabels(Fixtures.tc2MixedFormats(),
                List.of("II.B.1.", "II.B.2.", "II.C."));
    }

    @Test
    @DisplayName("TC2b - w:isLgl ep moi cap ve thap phan")
    void tc2b() throws Exception {
        assertLabels(Fixtures.tc2bIsLgl(),
                List.of("2.2.1.", "2.2.2.", "II.C."));
    }

    @Test
    @DisplayName("TC3 - tien to tieng Viet co dau trong lvlText")
    void tc3() throws Exception {
        assertLabels(Fixtures.tc3VietnamesePrefix(),
                List.of("Điều 3.", "3.1.", "3.2."));
    }

    @Test
    @DisplayName("TC4 - marker in dam/mau do khac noi dung")
    void tc4() throws Exception {
        assertLabels(Fixtures.tc4MarkerFormatting(), List.of("3)", "4)"));

        // Dinh dang cua marker phai con nguyen trong file ket qua.
        ExtractResult r = BookmarkExtractor.extract(Fixtures.tc4MarkerFormatting(), Fixtures.BM);
        String numbering = new String(DocxPackage.read(r.docx).getRaw(Ooxml.PART_NUMBERING),
                java.nio.charset.StandardCharsets.UTF_8);
        assertThat(numbering).contains("FF0000").contains("<w:b/>");
    }

    @Test
    @DisplayName("TC5 - danh sach trong o bang, bookmark bao tron bang")
    void tc5() throws Exception {
        assertLabels(Fixtures.tc5ListInsideTable(), List.of("3.", "4.", "5."));

        ExtractResult r = BookmarkExtractor.extract(Fixtures.tc5ListInsideTable(), Fixtures.BM);
        assertThat(NumberingSimulator.allParagraphTexts(r.docx))
                .containsExactly("O thu nhat", "O thu hai", "O thu ba");
    }

    @Test
    @DisplayName("TC6 - hai numId cung abstractNum phai co bo dem doc lap")
    void tc6() throws Exception {
        assertLabels(Fixtures.tc6SharedAbstractSeparateCounters(), List.of("2.", "3.", "3."));
    }

    @Test
    @DisplayName("TC7 - w:lvlRestart=0 thi cap con khong reset")
    void tc7() throws Exception {
        assertLabels(Fixtures.tc7NoRestart(), List.of("2.3.", "2.4.", "3."));
    }

    @Test
    @DisplayName("TC8 - upperLetter + lowerRoman voi hau to )")
    void tc8() throws Exception {
        assertLabels(Fixtures.tc8LetterRoman(), List.of("B.ii)", "B.iii)", "C)"));
    }

    @Test
    @DisplayName("TC9 - numbering thua ke qua pStyle + basedOn, numId=0 de tat")
    void tc9() throws Exception {
        assertLabels(Fixtures.tc9NumberingFromStyle(), List.of("3.", "3.1.", "4."));

        ExtractResult r = BookmarkExtractor.extract(Fixtures.tc9NumberingFromStyle(), Fixtures.BM);
        assertThat(NumberingSimulator.allParagraphTexts(r.docx))
                .containsExactly("Muc C", "Muc C1", "Ghi chu khong danh so", "Muc D");
    }

    @Test
    @DisplayName("TC10 - w:suff=nothing va hanging indent tuy bien")
    void tc10() throws Exception {
        assertLabels(Fixtures.tc10SuffixNothing(), List.of("3.", "4."));
    }

    @Test
    @DisplayName("TC11 - w:num goc da co san startOverride")
    void tc11() throws Exception {
        assertLabels(Fixtures.tc11ExistingStartOverride(), List.of("7.", "8."));
    }

    @Test
    @DisplayName("TC12 - bookmark mo coi phai bi xoa khoi file ket qua")
    void tc12() throws Exception {
        assertLabels(Fixtures.tc12DanglingBookmark(), List.of("2.", "3."));

        ExtractResult r = BookmarkExtractor.extract(Fixtures.tc12DanglingBookmark(), Fixtures.BM);
        String xml = new String(DocxPackage.read(r.docx).getRaw(Ooxml.PART_DOCUMENT),
                java.nio.charset.StandardCharsets.UTF_8);
        assertThat(xml).as("bookmarkStart SPILL khong con doi tac -> phai bi xoa")
                .doesNotContain("SPILL");
    }

    @Test
    @DisplayName("TC13 - w:numStyleLink: cac num dung chung bo dem")
    void tc13() throws Exception {
        assertLabels(Fixtures.tc13NumStyleLink(), List.of("3.", "4."));
    }

    @Test
    @DisplayName("TC14 - cat den dung vi tri bookmark ben trong paragraph")
    void tc14() throws Exception {
        byte[] fx = Fixtures.tc14InlineBookmark();

        ExtractResult whole = BookmarkExtractor.extract(fx, Fixtures.BM);
        assertThat(NumberingSimulator.allParagraphTexts(whole.docx))
                .as("mac dinh: giu tron paragraph dau va cuoi")
                .containsExactly("PHAN BO PHAN GIU", "Doan giua", "PHAN GIU CUOI PHAN BO CUOI");

        ExtractResult trimmed = BookmarkExtractor.extract(fx, Fixtures.BM,
                ExtractOptions.defaults().trimPartialParagraphs(true));
        assertThat(NumberingSimulator.allParagraphTexts(trimmed.docx))
                .as("trimPartialParagraphs=true: cat dung tai moc bookmark")
                .containsExactly("PHAN GIU", "Doan giua", "PHAN GIU CUOI");
    }

    // ------------------------------------------------------- giu nguyen dinh dang

    @Test
    @DisplayName("Cac part khong lien quan phai giong het byte-for-byte")
    void preservesUntouchedPartsByteForByte() throws Exception {
        byte[] fx = Fixtures.tc1MidListAndClimb();
        ExtractResult r = BookmarkExtractor.extract(fx, Fixtures.BM);

        DocxPackage in = DocxPackage.read(fx);
        DocxPackage out = DocxPackage.read(r.docx);

        assertThat(out.getRaw(Ooxml.PART_STYLES))
                .as("styles.xml khong duoc dong vao")
                .isEqualTo(in.getRaw(Ooxml.PART_STYLES));
        assertThat(out.getRaw(Ooxml.PART_CONTENT_TYPES))
                .isEqualTo(in.getRaw(Ooxml.PART_CONTENT_TYPES));
        assertThat(out.getRaw("_rels/.rels"))
                .isEqualTo(in.getRaw("_rels/.rels"));
        assertThat(out.partNames()).containsAll(in.partNames());
    }

    @Test
    @DisplayName("Giu w:sectPr (kho giay, le trang)")
    void keepsSectionProperties() throws Exception {
        ExtractResult r = BookmarkExtractor.extract(Fixtures.tc1MidListAndClimb(), Fixtures.BM);
        String xml = new String(DocxPackage.read(r.docx).getRaw(Ooxml.PART_DOCUMENT),
                java.nio.charset.StandardCharsets.UTF_8);
        assertThat(xml).contains("w:pgSz").contains("11906");
    }

    // ------------------------------------------------- so sanh cac chien luoc so

    @Test
    @DisplayName("START_OVERRIDE sai khi doan trich leo len cap nong hon - PIN_PER_PARAGRAPH dung")
    void startOverrideStrategyIsWrongWhenClimbingLevels() throws Exception {
        byte[] fx = Fixtures.tc1MidListAndClimb();
        List<String> correct = List.of("2.3.5.", "2.3.6.", "2.4.", "3.", "3.1.");

        ExtractResult pinned = BookmarkExtractor.extract(fx, Fixtures.BM,
                ExtractOptions.defaults().strategy(ExtractOptions.NumberingStrategy.PIN_PER_PARAGRAPH));
        assertThat(NumberingSimulator.labels(pinned.docx)).containsExactlyElementsOf(correct);

        ExtractResult so = BookmarkExtractor.extract(fx, Fixtures.BM,
                ExtractOptions.defaults().strategy(ExtractOptions.NumberingStrategy.START_OVERRIDE));
        assertThat(NumberingSimulator.labels(so.docx))
                .as("day chinh la ly do PIN_PER_PARAGRAPH la mac dinh")
                .isNotEqualTo(correct);

        ExtractResult none = BookmarkExtractor.extract(fx, Fixtures.BM,
                ExtractOptions.defaults().strategy(ExtractOptions.NumberingStrategy.NONE));
        assertThat(NumberingSimulator.labels(none.docx))
                .as("khong ghim gi thi so dem lai tu dau")
                .startsWith("1.1.1.");
    }

    @Test
    @DisplayName("FLATTEN bien so thanh text that va tat numbering")
    void flattenStrategy() throws Exception {
        ExtractResult r = BookmarkExtractor.extract(Fixtures.tc1MidListAndClimb(), Fixtures.BM,
                ExtractOptions.defaults().strategy(ExtractOptions.NumberingStrategy.FLATTEN));

        assertThat(NumberingSimulator.labels(r.docx))
                .as("khong con paragraph nao duoc danh so nua")
                .isEmpty();
        assertThat(NumberingSimulator.allParagraphTexts(r.docx))
                .containsExactly("2.3.5.Chi tiet 5", "2.3.6.Chi tiet 6", "2.4.Muc hai d",
                        "3.Muc ba", "3.1.Muc ba a");
        assertOpensAsDocx(r.docx);
    }

    @Test
    @DisplayName("FLATTEN giu thut le cua muc danh sach")
    void flattenKeepsIndent() throws Exception {
        ExtractResult r = BookmarkExtractor.extract(Fixtures.tc10SuffixNothing(), Fixtures.BM,
                ExtractOptions.defaults().strategy(ExtractOptions.NumberingStrategy.FLATTEN));
        String xml = new String(DocxPackage.read(r.docx).getRaw(Ooxml.PART_DOCUMENT),
                java.nio.charset.StandardCharsets.UTF_8);
        assertThat(xml).as("w:ind cua w:lvl phai duoc sao chep sang paragraph")
                .contains("w:left=\"1440\"").contains("w:hanging=\"720\"");
    }

    // ------------------------------------------------------------------- API khac

    @Test
    @DisplayName("Liet ke bookmark, loc bookmark an cua Word")
    void listsBookmarks() throws Exception {
        var list = BookmarkExtractor.listBookmarks(Fixtures.tc12DanglingBookmark());
        assertThat(list).extracting(BookmarkLocator.BookmarkInfo::name)
                .containsExactly(Fixtures.BM, "SPILL");
        assertThat(BookmarkLocator.isHidden("_GoBack")).isTrue();
        assertThat(BookmarkLocator.isHidden("_Toc123")).isTrue();
        assertThat(BookmarkLocator.isHidden("DIEU_1")).isFalse();
    }

    @Test
    @DisplayName("Bookmark khong ton tai -> loi ro rang")
    void unknownBookmark() throws Exception {
        byte[] fx = Fixtures.tc1MidListAndClimb();
        assertThatThrownBy(() -> BookmarkExtractor.extract(fx, "KHONG_CO"))
                .isInstanceOf(BookmarkLocator.BookmarkNotFoundException.class)
                .hasMessageContaining("KHONG_CO");
    }
}
