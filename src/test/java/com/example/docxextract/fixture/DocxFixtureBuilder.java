package com.example.docxextract.fixture;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Sinh file .docx tu XML viet tay.
 *
 * <p>Khong dung POI vi POI khong cho kiem soat day du {@code numbering.xml}
 * (lvlText tuy bien, lvlRestart, isLgl, startOverride, numStyleLink) - ma do chinh la
 * nhung thu can kiem thu.
 */
public class DocxFixtureBuilder {

    private static final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String R_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String PKG_REL_NS = "http://schemas.openxmlformats.org/package/2006/relationships";

    private final StringBuilder body = new StringBuilder();
    private final List<String> abstractNums = new ArrayList<>();
    private final List<String> nums = new ArrayList<>();
    private final List<String> styles = new ArrayList<>();
    private int bookmarkId = 100;

    // ------------------------------------------------------------------ levels

    /** Mot cap trong abstractNum. */
    public static class Lvl {
        final int ilvl;
        String start = "1";
        String numFmt = "decimal";
        String lvlText;
        Integer lvlRestart;
        String suff;
        boolean isLgl;
        String rPr;
        String pStyle;
        int indLeft;
        int indHanging = 360;

        public Lvl(int ilvl, String numFmt, String lvlText) {
            this.ilvl = ilvl;
            this.numFmt = numFmt;
            this.lvlText = lvlText;
            this.indLeft = 720 * (ilvl + 1);
        }

        public Lvl start(int s) {
            this.start = String.valueOf(s);
            return this;
        }

        public Lvl lvlRestart(int r) {
            this.lvlRestart = r;
            return this;
        }

        public Lvl suff(String s) {
            this.suff = s;
            return this;
        }

        public Lvl isLgl() {
            this.isLgl = true;
            return this;
        }

        /** rPr rieng cho marker, vd "<w:b/><w:color w:val=\"FF0000\"/>". */
        public Lvl rPr(String inner) {
            this.rPr = inner;
            return this;
        }

        public Lvl pStyle(String id) {
            this.pStyle = id;
            return this;
        }

        public Lvl ind(int left, int hanging) {
            this.indLeft = left;
            this.indHanging = hanging;
            return this;
        }

        String toXml() {
            StringBuilder sb = new StringBuilder();
            sb.append("<w:lvl w:ilvl=\"").append(ilvl).append("\">");
            sb.append("<w:start w:val=\"").append(start).append("\"/>");
            sb.append("<w:numFmt w:val=\"").append(numFmt).append("\"/>");
            if (lvlRestart != null) {
                sb.append("<w:lvlRestart w:val=\"").append(lvlRestart).append("\"/>");
            }
            if (pStyle != null) {
                sb.append("<w:pStyle w:val=\"").append(pStyle).append("\"/>");
            }
            if (isLgl) {
                sb.append("<w:isLgl/>");
            }
            sb.append("<w:lvlText w:val=\"").append(esc(lvlText)).append("\"/>");
            if (suff != null) {
                sb.append("<w:suff w:val=\"").append(suff).append("\"/>");
            }
            sb.append("<w:lvlJc w:val=\"left\"/>");
            sb.append("<w:pPr><w:ind w:left=\"").append(indLeft)
              .append("\" w:hanging=\"").append(indHanging).append("\"/></w:pPr>");
            if (rPr != null) {
                sb.append("<w:rPr>").append(rPr).append("</w:rPr>");
            }
            sb.append("</w:lvl>");
            return sb.toString();
        }
    }

    // ------------------------------------------------------------- numbering.xml

    public DocxFixtureBuilder abstractNum(int id, Lvl... levels) {
        return abstractNum(id, null, null, levels);
    }

    public DocxFixtureBuilder abstractNum(int id, String styleLink, String numStyleLink, Lvl... levels) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:abstractNum w:abstractNumId=\"").append(id).append("\">");
        sb.append("<w:multiLevelType w:val=\"multilevel\"/>");
        if (styleLink != null) {
            sb.append("<w:styleLink w:val=\"").append(styleLink).append("\"/>");
        }
        if (numStyleLink != null) {
            sb.append("<w:numStyleLink w:val=\"").append(numStyleLink).append("\"/>");
        }
        for (Lvl l : levels) {
            sb.append(l.toXml());
        }
        sb.append("</w:abstractNum>");
        abstractNums.add(sb.toString());
        return this;
    }

    public DocxFixtureBuilder num(int numId, int abstractNumId) {
        nums.add("<w:num w:numId=\"" + numId + "\"><w:abstractNumId w:val=\"" + abstractNumId + "\"/></w:num>");
        return this;
    }

    /** w:num co san startOverride (vd tai lieu goc da bat dau danh sach tu so 5). */
    public DocxFixtureBuilder numWithStartOverride(int numId, int abstractNumId, int ilvl, int startValue) {
        nums.add("<w:num w:numId=\"" + numId + "\"><w:abstractNumId w:val=\"" + abstractNumId + "\"/>"
                + "<w:lvlOverride w:ilvl=\"" + ilvl + "\"><w:startOverride w:val=\"" + startValue + "\"/></w:lvlOverride>"
                + "</w:num>");
        return this;
    }

    // ---------------------------------------------------------------- styles.xml

    /** Style paragraph co numPr -> paragraph dung style nay se duoc danh so ma khong can numPr rieng. */
    public DocxFixtureBuilder styleWithNumbering(String styleId, String name, Integer numId, Integer ilvl, String basedOn) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:style w:type=\"paragraph\" w:styleId=\"").append(styleId).append("\">");
        sb.append("<w:name w:val=\"").append(name).append("\"/>");
        if (basedOn != null) {
            sb.append("<w:basedOn w:val=\"").append(basedOn).append("\"/>");
        }
        if (numId != null) {
            sb.append("<w:pPr><w:numPr>");
            if (ilvl != null) {
                sb.append("<w:ilvl w:val=\"").append(ilvl).append("\"/>");
            }
            sb.append("<w:numId w:val=\"").append(numId).append("\"/>");
            sb.append("</w:numPr></w:pPr>");
        }
        sb.append("</w:style>");
        styles.add(sb.toString());
        return this;
    }

    /** w:style type="numbering" - dich den cua w:numStyleLink. */
    public DocxFixtureBuilder numberingStyle(String styleId, String name, int numId) {
        styles.add("<w:style w:type=\"numbering\" w:styleId=\"" + styleId + "\">"
                + "<w:name w:val=\"" + name + "\"/>"
                + "<w:pPr><w:numPr><w:numId w:val=\"" + numId + "\"/></w:numPr></w:pPr>"
                + "</w:style>");
        return this;
    }

    // -------------------------------------------------------------- document.xml

    /** Paragraph thuong, khong danh so. */
    public DocxFixtureBuilder p(String text) {
        body.append("<w:p><w:r><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>");
        return this;
    }

    /** Paragraph duoc danh so bang w:numPr truc tiep. */
    public DocxFixtureBuilder li(String text, int numId, int ilvl) {
        body.append("<w:p><w:pPr><w:numPr><w:ilvl w:val=\"").append(ilvl)
            .append("\"/><w:numId w:val=\"").append(numId).append("\"/></w:numPr></w:pPr>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>");
        return this;
    }

    /** Paragraph chi co w:pStyle - numbering phai duoc suy ra tu styles.xml. */
    public DocxFixtureBuilder styledP(String text, String styleId) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"").append(styleId).append("\"/></w:pPr>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>");
        return this;
    }

    /** Paragraph co pStyle danh so nhung bi tat bang numId=0. */
    public DocxFixtureBuilder styledPNoNumbering(String text, String styleId) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"").append(styleId).append("\"/>")
            .append("<w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"0\"/></w:numPr></w:pPr>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>");
        return this;
    }

    /** Paragraph co pStyle danh so + ilvl ghi de truc tiep. */
    public DocxFixtureBuilder styledPAtLevel(String text, String styleId, int ilvl) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"").append(styleId).append("\"/>")
            .append("<w:numPr><w:ilvl w:val=\"").append(ilvl).append("\"/></w:numPr></w:pPr>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>");
        return this;
    }

    /** bookmarkStart o cap body (giua hai paragraph) - vd de bao tron mot bang. */
    public DocxFixtureBuilder bookmarkStart(String name) {
        body.append("<w:bookmarkStart w:id=\"").append(bookmarkId).append("\" w:name=\"").append(esc(name)).append("\"/>");
        return this;
    }

    public DocxFixtureBuilder bookmarkEnd(String name) {
        body.append("<w:bookmarkEnd w:id=\"").append(bookmarkId).append("\"/>");
        bookmarkId++;
        return this;
    }

    /** bookmarkStart nam BEN TRONG paragraph tiep theo se duoc tao (dat truoc noi dung). */
    public DocxFixtureBuilder liWithBookmarkStart(String bookmarkName, String text, int numId, int ilvl) {
        body.append("<w:p><w:pPr><w:numPr><w:ilvl w:val=\"").append(ilvl)
            .append("\"/><w:numId w:val=\"").append(numId).append("\"/></w:numPr></w:pPr>")
            .append("<w:bookmarkStart w:id=\"").append(bookmarkId).append("\" w:name=\"").append(esc(bookmarkName)).append("\"/>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>");
        return this;
    }

    public DocxFixtureBuilder liWithBookmarkEnd(String text, int numId, int ilvl) {
        body.append("<w:p><w:pPr><w:numPr><w:ilvl w:val=\"").append(ilvl)
            .append("\"/><w:numId w:val=\"").append(numId).append("\"/></w:numPr></w:pPr>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r>")
            .append("<w:bookmarkEnd w:id=\"").append(bookmarkId).append("\"/></w:p>");
        bookmarkId++;
        return this;
    }

    /** Paragraph co bookmarkStart o GIUA (sau mot run) - de test trimPartialParagraphs. */
    public DocxFixtureBuilder pWithInlineBookmarkStart(String before, String bookmarkName, String after) {
        body.append("<w:p>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(before)).append("</w:t></w:r>")
            .append("<w:bookmarkStart w:id=\"").append(bookmarkId).append("\" w:name=\"").append(esc(bookmarkName)).append("\"/>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(after)).append("</w:t></w:r>")
            .append("</w:p>");
        return this;
    }

    public DocxFixtureBuilder pWithInlineBookmarkEnd(String before, String after) {
        body.append("<w:p>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(before)).append("</w:t></w:r>")
            .append("<w:bookmarkEnd w:id=\"").append(bookmarkId).append("\"/>")
            .append("<w:r><w:t xml:space=\"preserve\">").append(esc(after)).append("</w:t></w:r>")
            .append("</w:p>");
        bookmarkId++;
        return this;
    }

    /** bookmarkEnd don le o cap body, ghep voi bookmarkStart truoc do. */
    public DocxFixtureBuilder rawXml(String xml) {
        body.append(xml);
        return this;
    }

    /**
     * Bang 1 cot, moi hang la mot o chua cac paragraph duoc danh so.
     *
     * @param cells moi phan tu la mang {text, numId, ilvl} duoi dang chuoi
     */
    public DocxFixtureBuilder tableWithNumberedCells(int numId, int ilvl, String... cellTexts) {
        body.append("<w:tbl><w:tblPr><w:tblW w:w=\"0\" w:type=\"auto\"/>")
            .append("<w:tblBorders>")
            .append("<w:top w:val=\"single\" w:sz=\"4\" w:color=\"auto\"/>")
            .append("<w:left w:val=\"single\" w:sz=\"4\" w:color=\"auto\"/>")
            .append("<w:bottom w:val=\"single\" w:sz=\"4\" w:color=\"auto\"/>")
            .append("<w:right w:val=\"single\" w:sz=\"4\" w:color=\"auto\"/>")
            .append("<w:insideH w:val=\"single\" w:sz=\"4\" w:color=\"auto\"/>")
            .append("<w:insideV w:val=\"single\" w:sz=\"4\" w:color=\"auto\"/>")
            .append("</w:tblBorders></w:tblPr>")
            .append("<w:tblGrid><w:gridCol w:w=\"9000\"/></w:tblGrid>");
        for (String text : cellTexts) {
            body.append("<w:tr><w:tc><w:tcPr><w:tcW w:w=\"9000\" w:type=\"dxa\"/></w:tcPr>")
                .append("<w:p><w:pPr><w:numPr><w:ilvl w:val=\"").append(ilvl)
                .append("\"/><w:numId w:val=\"").append(numId).append("\"/></w:numPr></w:pPr>")
                .append("<w:r><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>")
                .append("</w:tc></w:tr>");
        }
        body.append("</w:tbl>");
        return this;
    }

    // --------------------------------------------------------------------- build

    public byte[] build() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(bos)) {
            put(z, "[Content_Types].xml", contentTypes());
            put(z, "_rels/.rels", rootRels());
            put(z, "word/document.xml", documentXml());
            put(z, "word/_rels/document.xml.rels", documentRels());
            put(z, "word/styles.xml", stylesXml());
            put(z, "word/numbering.xml", numberingXml());
        }
        return bos.toByteArray();
    }

    private static void put(ZipOutputStream z, String name, String content) throws IOException {
        z.putNextEntry(new ZipEntry(name));
        z.write(content.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }

    private static final String DECL = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";

    private String contentTypes() {
        return DECL + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                + "<Override PartName=\"/word/numbering.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml\"/>"
                + "</Types>";
    }

    private String rootRels() {
        return DECL + "<Relationships xmlns=\"" + PKG_REL_NS + "\">"
                + "<Relationship Id=\"rId1\" Type=\"" + R_NS + "/officeDocument\" Target=\"word/document.xml\"/>"
                + "</Relationships>";
    }

    private String documentRels() {
        return DECL + "<Relationships xmlns=\"" + PKG_REL_NS + "\">"
                + "<Relationship Id=\"rId1\" Type=\"" + R_NS + "/styles\" Target=\"styles.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"" + R_NS + "/numbering\" Target=\"numbering.xml\"/>"
                + "</Relationships>";
    }

    private String documentXml() {
        return DECL + "<w:document xmlns:w=\"" + W_NS + "\" xmlns:r=\"" + R_NS + "\"><w:body>"
                + body
                + "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/>"
                + "<w:pgMar w:top=\"1134\" w:right=\"850\" w:bottom=\"1134\" w:left=\"1701\" w:header=\"708\" w:footer=\"708\" w:gutter=\"0\"/>"
                + "</w:sectPr></w:body></w:document>";
    }

    private String stylesXml() {
        return DECL + "<w:styles xmlns:w=\"" + W_NS + "\">"
                + "<w:docDefaults><w:rPrDefault><w:rPr>"
                + "<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/>"
                + "</w:rPr></w:rPrDefault></w:docDefaults>"
                + "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>"
                + String.join("", styles)
                + "</w:styles>";
    }

    private String numberingXml() {
        return DECL + "<w:numbering xmlns:w=\"" + W_NS + "\">"
                + String.join("", abstractNums)
                + String.join("", nums)
                + "</w:numbering>";
    }

    static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
