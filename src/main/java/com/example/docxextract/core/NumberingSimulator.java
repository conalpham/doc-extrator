package com.example.docxextract.core;

import com.example.docxextract.core.model.NumPr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Mo phong dung mot trinh render "sach se": mo file, dem so tu dau, tra ve nhan cua
 * moi paragraph duoc danh so.
 *
 * <p>Day la cong cu kiem chung quan trong nhat cua du an: chay no tren FILE KET QUA
 * se cho biet mot trinh render doc lap (Word, docx-preview, LibreOffice) se hien thi
 * so nhu the nao - khong phai tin vao phep tinh noi bo cua extractor.
 */
public final class NumberingSimulator {

    private NumberingSimulator() {
    }

    public record Item(String label, String text, int ilvl) {
    }

    public static List<String> labels(byte[] docx) throws IOException {
        List<String> out = new ArrayList<>();
        for (Item it : simulate(docx)) {
            out.add(it.label());
        }
        return out;
    }

    public static List<Item> simulate(byte[] docx) throws IOException {
        DocxPackage pkg = DocxPackage.read(docx);
        Document doc = pkg.getXml(Ooxml.PART_DOCUMENT);
        StyleResolver styles = new StyleResolver(pkg.getXml(Ooxml.PART_STYLES));
        NumberingEngine engine = new NumberingEngine(pkg.getXml(Ooxml.PART_NUMBERING), styles);

        List<Item> out = new ArrayList<>();
        engine.resetCounters();
        BodyWalker.walk(BookmarkLocator.body(doc), p -> {
            NumPr np = engine.resolveNumPr(p);
            if (np == null) {
                return;
            }
            int[] label = engine.advance(np.numId, np.ilvl);
            out.add(new Item(LevelTextFormatter.format(engine, np.numId, np.ilvl, label), textOf(p), np.ilvl));
        });
        return out;
    }

    /** Toan bo text cua paragraph, ke ca run trong hyperlink/smartTag. */
    public static String textOf(Element p) {
        StringBuilder sb = new StringBuilder();
        for (Element t : Ooxml.descendantsW(p, "t")) {
            sb.append(t.getTextContent());
        }
        return sb.toString();
    }

    /** Text cua moi paragraph trong tai lieu, theo thu tu. */
    public static List<String> allParagraphTexts(byte[] docx) throws IOException {
        DocxPackage pkg = DocxPackage.read(docx);
        Document doc = pkg.getXml(Ooxml.PART_DOCUMENT);
        List<String> out = new ArrayList<>();
        BodyWalker.walk(BookmarkLocator.body(doc), p -> out.add(textOf(p)));
        return out;
    }
}
