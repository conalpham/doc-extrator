package com.example.docxextract.core;

import com.example.docxextract.core.model.NumPr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Trich mot phan tai lieu .docx theo bookmark, giu nguyen dinh dang va so thu tu.
 *
 * <p>Luong xu ly:
 * <ol>
 *   <li>Doc .docx o muc zip - moi part duoc giu nguyen byte.</li>
 *   <li>Xac dinh pham vi bookmark, chuan hoa ve cap {@code w:body}.</li>
 *   <li>Duyet TOAN BO tai lieu theo thu tu de mo phong may dem numbering, ghi lai
 *       nhan so cua cac paragraph nam trong pham vi.</li>
 *   <li>Cat body.</li>
 *   <li>Ghim lai numbering de so tiep tuc dung.</li>
 *   <li>Don bookmark/comment-range mo coi, relationship va media khong dung den.</li>
 *   <li>Dong goi lai thanh .docx.</li>
 * </ol>
 */
public final class BookmarkExtractor {

    private BookmarkExtractor() {
    }

    public static List<BookmarkLocator.BookmarkInfo> listBookmarks(byte[] docx) throws IOException {
        DocxPackage pkg = DocxPackage.read(docx);
        return BookmarkLocator.list(pkg.getXml(Ooxml.PART_DOCUMENT));
    }

    public static ExtractResult extract(byte[] docx, String bookmarkName) throws IOException {
        return extract(docx, bookmarkName, ExtractOptions.defaults());
    }

    public static ExtractResult extract(byte[] docx, String bookmarkName, ExtractOptions opts) throws IOException {
        DocxPackage pkg = DocxPackage.read(docx);

        Document doc = pkg.getXml(Ooxml.PART_DOCUMENT);
        Document stylesXml = pkg.getXml(Ooxml.PART_STYLES);
        Document numberingXml = pkg.getXml(Ooxml.PART_NUMBERING);

        StyleResolver styles = new StyleResolver(stylesXml);
        NumberingEngine engine = new NumberingEngine(numberingXml, styles);

        BookmarkLocator.Range range = BookmarkLocator.locate(doc, bookmarkName, opts.strictBookmarkPairing);

        List<String> warnings = new ArrayList<>();
        if (range.recovered) {
            warnings.add("File co nhieu bookmarkStart/bookmarkEnd mang ten '" + bookmarkName
                    + "'. Day thuong la dau vet cua cong cu ghi .docx khong phai Word. "
                    + "Da lay pham vi rong nhat de phuc hoi (dat strictBookmarkPairing=true de bam sat file).");
        }
        Element body = BookmarkLocator.body(doc);

        // --- Buoc quan trong nhat: chay lai may dem tu DAU tai lieu ---------------
        List<NumberedParagraph> inFragment = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int[] paragraphCount = {0};

        engine.resetCounters();
        List<Element> kids = Ooxml.children(body);
        for (int i = 0; i < kids.size(); i++) {
            final boolean inside = i >= range.startIndex && i <= range.endIndex;
            BodyWalker.visitOne(kids.get(i), p -> {
                if (inside) {
                    paragraphCount[0]++;
                }
                NumPr np = engine.resolveNumPr(p);
                if (np == null) {
                    return;
                }
                int[] label = engine.advance(np.numId, np.ilvl);
                if (inside) {
                    inFragment.add(new NumberedParagraph(p, np.numId, np.ilvl, label));
                    labels.add(LevelTextFormatter.format(engine, np.numId, np.ilvl, label));
                }
            });
        }

        // --- Cat ------------------------------------------------------------------
        DocumentSlicer.slice(body, range, opts);

        // --- Ghim so --------------------------------------------------------------
        NumberingPinner.apply(engine, inFragment, opts.numberingStrategy);
        if (numberingXml != null && opts.numberingStrategy != ExtractOptions.NumberingStrategy.NONE) {
            pkg.markDirty(Ooxml.PART_NUMBERING);
        }

        // --- Don dep --------------------------------------------------------------
        FragmentCleaner.removeDanglingRanges(body);
        pkg.markDirty(Ooxml.PART_DOCUMENT);
        RelationshipCleaner.clean(pkg, opts);

        return new ExtractResult(pkg.write(), bookmarkName, labels, paragraphCount[0], inFragment.size(), warnings);
    }
}
