package com.example.docxextract.core;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Xoa relationship va media khong con duoc tham chieu sau khi cat.
 *
 * <p>Chi cat tia nhung loai relationship gan voi NOI DUNG (anh, hyperlink, header/footer,
 * chart, OLE). Cac relationship cau truc (styles, numbering, theme, fontTable, settings...)
 * luon duoc giu vi chung khong duoc tro toi bang r:id trong document.xml ma bang loai.
 */
public final class RelationshipCleaner {

    private static final Set<String> PRUNABLE_TYPE_SUFFIX = Set.of(
            "image", "hyperlink", "oleObject", "chart", "header", "footer",
            "diagramData", "diagramLayout", "diagramQuickStyle", "diagramColors",
            "package", "video", "audio", "control", "frame", "embeddedObject");

    private RelationshipCleaner() {
    }

    public static void clean(DocxPackage pkg, ExtractOptions opts) {
        Document rels = pkg.getXml(Ooxml.PART_DOC_RELS);
        if (rels == null) {
            return;
        }
        Document doc = pkg.getXml(Ooxml.PART_DOCUMENT);
        Set<String> used = collectRelationshipIds(doc.getDocumentElement());

        List<Element> toRemove = new ArrayList<>();
        for (Element rel : Ooxml.children(rels.getDocumentElement())) {
            String id = rel.getAttribute("Id");
            String type = rel.getAttribute("Type");
            String suffix = type == null ? "" : type.substring(type.lastIndexOf('/') + 1);
            if (PRUNABLE_TYPE_SUFFIX.contains(suffix) && !used.contains(id)) {
                toRemove.add(rel);
            }
        }
        if (!toRemove.isEmpty()) {
            toRemove.forEach(Ooxml::remove);
            pkg.markDirty(Ooxml.PART_DOC_RELS);
        }

        if (opts.pruneUnusedMedia) {
            pruneMedia(pkg);
        }
    }

    /** Moi thuoc tinh trong namespace relationship (r:id, r:embed, r:link, r:href...). */
    private static Set<String> collectRelationshipIds(Element root) {
        Set<String> ids = new HashSet<>();
        collect(root, ids);
        return ids;
    }

    private static void collect(Node node, Set<String> ids) {
        if (node.getNodeType() == Node.ELEMENT_NODE) {
            NamedNodeMap attrs = node.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                Attr a = (Attr) attrs.item(i);
                if (Ooxml.R.equals(a.getNamespaceURI())) {
                    String v = a.getValue();
                    if (v != null && !v.isEmpty()) {
                        ids.add(v);
                    }
                }
            }
        }
        for (Element c : Ooxml.children(node)) {
            collect(c, ids);
        }
    }

    /** Xoa file trong word/media khong con duoc BAT KY file .rels nao tro toi. */
    private static void pruneMedia(DocxPackage pkg) {
        Set<String> referenced = new HashSet<>();
        for (String part : pkg.partNames()) {
            if (!part.endsWith(".rels")) {
                continue;
            }
            Document rels = pkg.getXml(part);
            if (rels == null) {
                continue;
            }
            String baseDir = part.substring(0, part.lastIndexOf("_rels/"));
            for (Element rel : Ooxml.children(rels.getDocumentElement())) {
                String target = rel.getAttribute("Target");
                if (target == null || target.isEmpty() || "External".equals(rel.getAttribute("TargetMode"))) {
                    continue;
                }
                referenced.add(normalize(baseDir + target));
            }
        }
        List<String> toRemove = new ArrayList<>();
        for (String part : pkg.partNames()) {
            if (part.startsWith("word/media/") && !referenced.contains(part)) {
                toRemove.add(part);
            }
        }
        toRemove.forEach(pkg::removePart);
    }

    /** Rut gon duong dan chua "../". */
    static String normalize(String path) {
        String[] segs = path.split("/");
        java.util.Deque<String> stack = new java.util.ArrayDeque<>();
        for (String s : segs) {
            if (s.isEmpty() || ".".equals(s)) {
                continue;
            }
            if ("..".equals(s)) {
                stack.pollLast();
            } else {
                stack.addLast(s);
            }
        }
        return String.join("/", stack);
    }
}
