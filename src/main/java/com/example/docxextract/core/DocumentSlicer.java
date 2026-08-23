package com.example.docxextract.core;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.List;

/** Cat {@code w:body} ve dung pham vi bookmark. */
public final class DocumentSlicer {

    private DocumentSlicer() {
    }

    public static void slice(Element body, BookmarkLocator.Range range, ExtractOptions opts) {
        List<Element> kids = Ooxml.children(body);

        // w:sectPr cuoi body mang thiet lap trang (kho giay, le, header/footer) - phai giu.
        Element trailingSectPr = null;
        if (!kids.isEmpty()) {
            Element last = kids.get(kids.size() - 1);
            if (Ooxml.isW(last, "sectPr")) {
                trailingSectPr = last;
            }
        }

        List<Element> toRemove = new ArrayList<>();
        for (int i = 0; i < kids.size(); i++) {
            Element k = kids.get(i);
            if (k == trailingSectPr && opts.keepSectionProperties) {
                continue;
            }
            if (i < range.startIndex || i > range.endIndex) {
                toRemove.add(k);
            }
        }
        toRemove.forEach(Ooxml::remove);

        if (opts.trimPartialParagraphs) {
            trimStart(range);
            trimEnd(range);
        }
    }

    /** Xoa noi dung dung truoc bookmarkStart trong paragraph dau tien. */
    private static void trimStart(BookmarkLocator.Range range) {
        if (!Ooxml.isW(range.startTop, "p")) {
            return; // bookmark bat dau o mot bang -> giu tron bang
        }
        Element anchor = directChildContaining(range.startTop, range.bookmarkStart);
        if (anchor == null) {
            return;
        }
        List<Element> kids = Ooxml.children(range.startTop);
        for (Element k : kids) {
            if (k == anchor) {
                break;
            }
            if (Ooxml.isW(k, "pPr")) {
                continue; // giu dinh dang paragraph
            }
            Ooxml.remove(k);
        }
    }

    /** Xoa noi dung dung sau bookmarkEnd trong paragraph cuoi cung. */
    private static void trimEnd(BookmarkLocator.Range range) {
        if (!Ooxml.isW(range.endTop, "p")) {
            return;
        }
        Element anchor = directChildContaining(range.endTop, range.bookmarkEnd);
        if (anchor == null) {
            return;
        }
        boolean after = false;
        for (Element k : Ooxml.children(range.endTop)) {
            if (k == anchor) {
                after = true;
                continue;
            }
            if (after) {
                Ooxml.remove(k);
            }
        }
    }

    /** Con truc tiep cua {@code parent} chua (hoac chinh la) {@code node}. */
    private static Element directChildContaining(Element parent, Node node) {
        Node cur = node;
        while (cur != null && cur.getParentNode() != parent) {
            cur = cur.getParentNode();
        }
        return (Element) cur;
    }
}
