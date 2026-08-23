package com.example.docxextract.core;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Phan giai numbering ke thua qua w:pStyle trong styles.xml.
 *
 * <p>Day la cai bay bi bo sot nhieu nhat: mot paragraph co the KHONG co
 * {@code w:pPr/w:numPr} nao ca ma van duoc danh so, vi style cua no (hoac style cha,
 * ong, cu... theo chuoi w:basedOn) khai bao numPr.
 */
public class StyleResolver {

    private static class StyleInfo {
        String id;
        String basedOn;
        Integer numId;
        Integer ilvl;
        /** w:style co w:type="numbering" - dung cho numStyleLink. */
        boolean numberingType;
    }

    private final Map<String, StyleInfo> styles = new HashMap<>();
    private final String defaultParagraphStyleId;

    public StyleResolver(Document stylesXml) {
        String defaultId = null;
        if (stylesXml != null) {
            for (Element st : Ooxml.childrenW(stylesXml.getDocumentElement(), "style")) {
                StyleInfo si = new StyleInfo();
                si.id = Ooxml.wAttr(st, "styleId");
                if (si.id == null) {
                    continue;
                }
                si.numberingType = "numbering".equals(Ooxml.wAttr(st, "type"));
                Element basedOn = Ooxml.childW(st, "basedOn");
                si.basedOn = basedOn == null ? null : Ooxml.wVal(basedOn);

                Element numPr = Ooxml.pathW(st, "pPr", "numPr");
                if (numPr != null) {
                    Element numIdEl = Ooxml.childW(numPr, "numId");
                    Element ilvlEl = Ooxml.childW(numPr, "ilvl");
                    si.numId = Ooxml.wValInt(numIdEl);
                    si.ilvl = Ooxml.wValInt(ilvlEl);
                }
                styles.put(si.id, si);

                if ("paragraph".equals(Ooxml.wAttr(st, "type"))
                        && Ooxml.wOnOff(Ooxml.childW(st, "default"))) {
                    defaultId = si.id;
                }
            }
        }
        this.defaultParagraphStyleId = defaultId;
    }

    /** numId khai bao boi style (di theo chuoi basedOn), hoac null. */
    public Integer numIdOfStyle(String styleId) {
        StyleInfo si = walk(styleId, s -> s.numId != null);
        return si == null ? null : si.numId;
    }

    /** ilvl khai bao boi style (di theo chuoi basedOn), hoac null. */
    public Integer ilvlOfStyle(String styleId) {
        StyleInfo si = walk(styleId, s -> s.ilvl != null);
        return si == null ? null : si.ilvl;
    }

    /** styleId cua paragraph style mac dinh (khi w:p khong co w:pStyle). */
    public String defaultParagraphStyleId() {
        return defaultParagraphStyleId;
    }

    private StyleInfo walk(String styleId, java.util.function.Predicate<StyleInfo> stop) {
        Set<String> seen = new HashSet<>();
        String cur = styleId;
        while (cur != null && seen.add(cur)) {
            StyleInfo si = styles.get(cur);
            if (si == null) {
                return null;
            }
            if (stop.test(si)) {
                return si;
            }
            cur = si.basedOn;
        }
        return null;
    }
}
