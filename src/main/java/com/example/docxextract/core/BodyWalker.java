package com.example.docxextract.core;

import org.w3c.dom.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Duyet cac {@code w:p} theo dung thu tu tai lieu, bao gom paragraph nam trong bang
 * (ke ca bang long nhau) va trong content control ({@code w:sdt}).
 *
 * <p>Bo qua noi dung text box ({@code w:txbxContent}) vi chung nam trong
 * {@code mc:AlternateContent} va se bi dem hai lan (nhanh Choice + Fallback).
 */
public final class BodyWalker {

    private BodyWalker() {
    }

    public static List<Element> paragraphsInOrder(Element root) {
        List<Element> out = new ArrayList<>();
        walk(root, out::add);
        return out;
    }

    public static void walk(Element root, Consumer<Element> onParagraph) {
        for (Element child : Ooxml.children(root)) {
            visit(child, onParagraph);
        }
    }

    /** Duyet CHINH element nay (khong phai cac con cua no). */
    public static void visitOne(Element el, Consumer<Element> onParagraph) {
        visit(el, onParagraph);
    }

    private static void visit(Element el, Consumer<Element> onParagraph) {
        if (!Ooxml.W.equals(el.getNamespaceURI())) {
            return;
        }
        String ln = el.getLocalName();
        switch (ln) {
            case "p" -> onParagraph.accept(el);
            case "tbl" -> {
                for (Element tr : Ooxml.childrenW(el, "tr")) {
                    for (Element tc : Ooxml.childrenW(tr, "tc")) {
                        for (Element inner : Ooxml.children(tc)) {
                            visit(inner, onParagraph);
                        }
                    }
                    // w:sdt co the bao quanh w:tc
                    for (Element sdt : Ooxml.childrenW(tr, "sdt")) {
                        visitSdt(sdt, onParagraph);
                    }
                }
                for (Element sdt : Ooxml.childrenW(el, "sdt")) {
                    visitSdt(sdt, onParagraph);
                }
            }
            case "sdt" -> visitSdt(el, onParagraph);
            default -> {
                // w:customXml va cac wrapper khac
                if ("customXml".equals(ln)) {
                    for (Element inner : Ooxml.children(el)) {
                        visit(inner, onParagraph);
                    }
                }
            }
        }
    }

    private static void visitSdt(Element sdt, Consumer<Element> onParagraph) {
        Element content = Ooxml.childW(sdt, "sdtContent");
        if (content == null) {
            return;
        }
        for (Element inner : Ooxml.children(content)) {
            visit(inner, onParagraph);
        }
    }
}
