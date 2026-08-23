package com.example.docxextract.core;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.List;

/**
 * Hang so namespace OOXML + cac helper thao tac DOM.
 *
 * <p>Toan bo extractor lam viec trung tiep tren DOM cua {@code word/document.xml} va
 * {@code word/numbering.xml} thay vi dung mot object model cap cao (POI/docx4j). Ly do:
 * moi thuoc tinh format (rPr, pPr, ind, spacing, theme...) duoc giu nguyen byte, khong
 * di qua buoc "dien dich" nao co the lam mat mat.
 */
public final class Ooxml {

    public static final String W  = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    public static final String R  = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    public static final String PKG_REL = "http://schemas.openxmlformats.org/package/2006/relationships";
    public static final String XML_NS  = "http://www.w3.org/XML/1998/namespace";

    public static final String PART_DOCUMENT   = "word/document.xml";
    public static final String PART_NUMBERING  = "word/numbering.xml";
    public static final String PART_STYLES     = "word/styles.xml";
    public static final String PART_DOC_RELS   = "word/_rels/document.xml.rels";
    public static final String PART_CONTENT_TYPES = "[Content_Types].xml";

    private Ooxml() {
    }

    /** Tat ca element con truc tiep. */
    public static List<Element> children(Node parent) {
        List<Element> out = new ArrayList<>();
        if (parent == null) {
            return out;
        }
        NodeList nl = parent.getChildNodes();
        for (int i = 0; i < nl.getLength(); i++) {
            Node n = nl.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE) {
                out.add((Element) n);
            }
        }
        return out;
    }

    /** Element con truc tiep co local name cho truoc, trong namespace w. */
    public static List<Element> childrenW(Node parent, String localName) {
        List<Element> out = new ArrayList<>();
        for (Element e : children(parent)) {
            if (isW(e, localName)) {
                out.add(e);
            }
        }
        return out;
    }

    /** Element con dau tien co local name cho truoc, hoac null. */
    public static Element childW(Node parent, String localName) {
        for (Element e : children(parent)) {
            if (isW(e, localName)) {
                return e;
            }
        }
        return null;
    }

    /** Di theo mot chuoi local name lien tiep, vd: path(p, "pPr", "numPr", "numId"). */
    public static Element pathW(Node from, String... localNames) {
        Node cur = from;
        for (String ln : localNames) {
            if (cur == null) {
                return null;
            }
            cur = childW(cur, ln);
        }
        return (Element) cur;
    }

    public static boolean isW(Node n, String localName) {
        return n != null
                && n.getNodeType() == Node.ELEMENT_NODE
                && W.equals(n.getNamespaceURI())
                && localName.equals(n.getLocalName());
    }

    /** Gia tri thuoc tinh w:val, hoac null. */
    public static String wVal(Element e) {
        return wAttr(e, "val");
    }

    public static String wAttr(Element e, String localName) {
        if (e == null) {
            return null;
        }
        String v = e.getAttributeNS(W, localName);
        return v == null || v.isEmpty() ? null : v;
    }

    public static Integer wValInt(Element e) {
        String v = wVal(e);
        if (v == null) {
            return null;
        }
        try {
            return Integer.valueOf(v.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * OOXML cho phep w:val dang boolean voi cac gia tri "1"/"0"/"true"/"false"/"on"/"off",
     * va element khong co w:val nghia la true.
     */
    public static boolean wOnOff(Element e) {
        if (e == null) {
            return false;
        }
        String v = wVal(e);
        if (v == null) {
            return true;
        }
        v = v.trim();
        return "1".equals(v) || "true".equalsIgnoreCase(v) || "on".equalsIgnoreCase(v);
    }

    /** Tat ca hau due (moi cap do) co local name cho truoc, theo thu tu tai lieu. */
    public static List<Element> descendantsW(Node root, String localName) {
        List<Element> out = new ArrayList<>();
        collect(root, localName, out);
        return out;
    }

    private static void collect(Node node, String localName, List<Element> out) {
        for (Element e : children(node)) {
            if (isW(e, localName)) {
                out.add(e);
            }
            collect(e, localName, out);
        }
    }

    /** To tien gan nhat cua {@code node} la con truc tiep cua {@code ancestor}. */
    public static Element topLevelAncestor(Node node, Node ancestor) {
        Node cur = node;
        while (cur != null && cur.getParentNode() != ancestor) {
            cur = cur.getParentNode();
        }
        return (Element) cur;
    }

    public static int indexOfChild(Node parent, Node child) {
        List<Element> kids = children(parent);
        for (int i = 0; i < kids.size(); i++) {
            if (kids.get(i) == child) {
                return i;
            }
        }
        return -1;
    }

    public static void remove(Node n) {
        if (n != null && n.getParentNode() != null) {
            n.getParentNode().removeChild(n);
        }
    }
}
