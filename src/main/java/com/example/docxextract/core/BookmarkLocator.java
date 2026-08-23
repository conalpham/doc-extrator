package com.example.docxextract.core;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tim pham vi cua mot bookmark trong {@code word/document.xml}.
 *
 * <p>Cac cai bay duoc xu ly:
 * <ul>
 *   <li>{@code w:bookmarkStart} va {@code w:bookmarkEnd} la HAI element roi nhau,
 *       ghep bang {@code w:id} - khong phai cau truc long nhau. Chung co the nam o
 *       hai paragraph khac nhau, thanh chi khac nhau, hoac o cap body.</li>
 *   <li>Bookmark co the bao tron mot bang, hoac bat dau giua bang va ket thuc ngoai bang.</li>
 *   <li>Word tu sinh bookmark an: {@code _GoBack}, {@code _Toc*}, {@code _Ref*}, {@code _Hlk*}.</li>
 *   <li>Trung ten: lay lan xuat hien dau tien theo thu tu tai lieu.</li>
 * </ul>
 */
public final class BookmarkLocator {

    public record BookmarkInfo(String name, String id, boolean hidden) {
    }

    /** Pham vi da chuan hoa ve cap body. */
    public static class Range {
        public Element bookmarkStart;
        public Element bookmarkEnd;
        /** Con truc tiep cua w:body chua bookmarkStart. */
        public Element startTop;
        /** Con truc tiep cua w:body chua bookmarkEnd. */
        public Element endTop;
        public int startIndex;
        public int endIndex;
        /** true neu file co nhieu bookmarkStart/End trung ten - dau hieu file bi cong cu khac lam hong. */
        public boolean recovered;
    }

    private BookmarkLocator() {
    }

    public static Element body(Document documentXml) {
        Element body = Ooxml.childW(documentXml.getDocumentElement(), "body");
        if (body == null) {
            throw new IllegalArgumentException("document.xml khong co w:body");
        }
        return body;
    }

    public static List<BookmarkInfo> list(Document documentXml) {
        Map<String, BookmarkInfo> seen = new LinkedHashMap<>();
        for (Element bs : Ooxml.descendantsW(documentXml.getDocumentElement(), "bookmarkStart")) {
            String name = Ooxml.wAttr(bs, "name");
            String id = Ooxml.wAttr(bs, "id");
            if (name == null) {
                continue;
            }
            seen.putIfAbsent(name, new BookmarkInfo(name, id, isHidden(name)));
        }
        return new ArrayList<>(seen.values());
    }

    public static boolean isHidden(String name) {
        return name.startsWith("_GoBack")
                || name.startsWith("_Toc")
                || name.startsWith("_Ref")
                || name.startsWith("_Hlk")
                || name.startsWith("OLE_LINK");
    }

    /**
     * @throws BookmarkNotFoundException neu khong tim thay bookmark hoac thieu bookmarkEnd
     */
    public static Range locate(Document documentXml, String bookmarkName) {
        return locate(documentXml, bookmarkName, false);
    }

    /**
     * @param strict true = bam sat cap w:id dau tien; false (mac dinh) = lay pham vi rong
     *               nhat de phuc hoi cac file co bookmarkStart mo coi trung ten
     */
    public static Range locate(Document documentXml, String bookmarkName, boolean strict) {
        Element body = body(documentXml);

        // Mot ten bookmark co the co NHIEU bookmarkStart trong file that. Vi du LibreOffice
        // khi ghi lai .docx co the de lai mot bookmarkStart mo coi (w:id=0) o dung vi tri
        // dau pham vi, roi tao cap moi (w:id=1) chi bao quanh doan cuoi - tuc la lam
        // HEP pham vi bookmark so voi ban goc.
        List<Element> starts = new ArrayList<>();
        Set<String> startIds = new HashSet<>();
        for (Element bs : Ooxml.descendantsW(body, "bookmarkStart")) {
            if (bookmarkName.equals(Ooxml.wAttr(bs, "name"))) {
                starts.add(bs);
                String id = Ooxml.wAttr(bs, "id");
                if (id != null) {
                    startIds.add(id);
                }
            }
        }
        if (starts.isEmpty()) {
            throw new BookmarkNotFoundException("Khong tim thay bookmark '" + bookmarkName + "' trong document.xml");
        }

        List<Element> ends = new ArrayList<>();
        for (Element be : Ooxml.descendantsW(body, "bookmarkEnd")) {
            if (startIds.contains(Ooxml.wAttr(be, "id"))) {
                ends.add(be);
            }
        }
        if (ends.isEmpty()) {
            throw new BookmarkNotFoundException("Bookmark '" + bookmarkName
                    + "' co bookmarkStart nhung khong co bookmarkEnd tuong ung nao");
        }

        Element start = null;
        Element end = null;
        if (strict) {
            // Bam sat file: cap start/end dau tien khop w:id.
            outer:
            for (Element s : starts) {
                String id = Ooxml.wAttr(s, "id");
                for (Element e : ends) {
                    if (id != null && id.equals(Ooxml.wAttr(e, "id")) && isAfter(s, e)) {
                        start = s;
                        end = e;
                        break outer;
                    }
                }
            }
        } else {
            // Phuc hoi: lay pham vi RONG NHAT - tu bookmarkStart som nhat den bookmarkEnd
            // muon nhat. bookmarkStart mo coi trung ten luon la dau vet cua cong cu ghi
            // file bi loi, nen lay rong hon la dung y nguoi dung hon.
            start = starts.get(0);
            for (Element e : ends) {
                if (isAfter(start, e)) {
                    end = e;
                }
            }
            if (end == null) {
                start = null;
            }
        }
        if (start == null) {
            throw new BookmarkNotFoundException("Bookmark '" + bookmarkName
                    + "' co pham vi khong hop le (khong ghep duoc bookmarkStart voi bookmarkEnd)");
        }
        boolean recovered = starts.size() > 1 || ends.size() > 1;

        Range r = new Range();
        r.bookmarkStart = start;
        r.bookmarkEnd = end;
        r.recovered = recovered;
        r.startTop = Ooxml.topLevelAncestor(start, body);
        r.endTop = Ooxml.topLevelAncestor(end, body);
        List<Element> kids = Ooxml.children(body);
        r.startIndex = kids.indexOf(r.startTop);
        r.endIndex = kids.indexOf(r.endTop);
        if (r.startIndex < 0 || r.endIndex < 0) {
            throw new BookmarkNotFoundException("Khong chuan hoa duoc pham vi bookmark '" + bookmarkName + "' ve cap body");
        }
        if (r.endIndex < r.startIndex) {
            throw new BookmarkNotFoundException("Bookmark '" + bookmarkName + "' co pham vi khong hop le (end truoc start)");
        }
        return r;
    }

    /** So sanh thu tu tai lieu cua hai node. */
    private static boolean isAfter(Element ref, Element other) {
        short cmp = ref.compareDocumentPosition(other);
        return (cmp & org.w3c.dom.Node.DOCUMENT_POSITION_FOLLOWING) != 0;
    }

    public static class BookmarkNotFoundException extends RuntimeException {
        public BookmarkNotFoundException(String message) {
            super(message);
        }
    }
}
