package com.example.docxextract.core;

import org.w3c.dom.Element;

import java.util.Arrays;
import java.util.List;

/**
 * Chen element con vao {@code w:pPr} dung thu tu schema.
 *
 * <p>CT_PPr la mot {@code xsd:sequence}: chen sai vi tri se lam Word bao file hong.
 */
public final class PPrOrder {

    /** Thu tu con cua CT_PPrBase + phan mo rong cua CT_PPr. */
    private static final List<String> ORDER = Arrays.asList(
            "pStyle", "keepNext", "keepLines", "pageBreakBefore", "framePr", "widowControl",
            "numPr", "suppressLineNumbers", "pBdr", "shd", "tabs", "suppressAutoHyphens",
            "kinsoku", "wordWrap", "overflowPunct", "topLinePunct", "autoSpaceDE", "autoSpaceDN",
            "bidi", "adjustRightInd", "snapToGrid", "spacing", "ind", "contextualSpacing",
            "mirrorIndents", "suppressOverlap", "jc", "textDirection", "textAlignment",
            "textboxTightWrap", "outlineLvl", "divId", "cnfStyle",
            "rPr", "sectPr", "pPrChange");

    private PPrOrder() {
    }

    public static void insert(Element pPr, Element child) {
        String ln = child.getLocalName();
        int myPos = ORDER.indexOf(ln);
        if (myPos < 0) {
            pPr.appendChild(child);
            return;
        }
        for (Element existing : Ooxml.children(pPr)) {
            int pos = ORDER.indexOf(existing.getLocalName());
            if (pos > myPos) {
                pPr.insertBefore(child, existing);
                return;
            }
        }
        pPr.appendChild(child);
    }

    /** Lay (hoac tao) w:pPr, dam bao no la con dau tien cua w:p. */
    public static Element ensurePPr(Element p) {
        Element pPr = Ooxml.childW(p, "pPr");
        if (pPr != null) {
            return pPr;
        }
        pPr = p.getOwnerDocument().createElementNS(Ooxml.W, "w:pPr");
        if (p.getFirstChild() != null) {
            p.insertBefore(pPr, p.getFirstChild());
        } else {
            p.appendChild(pPr);
        }
        return pPr;
    }
}
