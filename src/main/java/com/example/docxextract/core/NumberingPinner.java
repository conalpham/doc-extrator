package com.example.docxextract.core;

import com.example.docxextract.core.model.AbstractNum;
import com.example.docxextract.core.model.NumDef;
import com.example.docxextract.core.model.NumLvl;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ghim so thu tu vao doan trich sao cho no tiep tuc dung nhu trong tai lieu goc.
 *
 * <p>Van de: bo dem numbering mang trang thai tu dau tai lieu. Neu doan trich bat dau
 * o muc 2.3.5 ma ta chi cat roi ra, moi trinh render se dem lai tu 1.
 *
 * <p>Vi sao {@link ExtractOptions.NumberingStrategy#PIN_PER_PARAGRAPH} la mac dinh:
 * theo ECMA-376, {@code w:startOverride} duoc ap dung "khi cap do bat dau lan dau VA
 * moi lan no restart". Nghia la neu doan trich leo len cap nong hon (vd tu 2.3 len muc 3),
 * cap con se restart ve chinh gia tri startOverride (3.3) thay vi ve 1 (3.1) - SAI.
 * Cach duy nhat dung trong moi tinh huong la cap cho moi paragraph mot {@code w:num}
 * rieng: khi do moi num luon o trang thai "vua bat dau", startOverride luon dung.
 */
public final class NumberingPinner {

    private NumberingPinner() {
    }

    public static void apply(NumberingEngine engine,
                             List<NumberedParagraph> items,
                             ExtractOptions.NumberingStrategy strategy) {
        if (items.isEmpty() || strategy == ExtractOptions.NumberingStrategy.NONE) {
            return;
        }
        switch (strategy) {
            case PIN_PER_PARAGRAPH -> pinPerParagraph(engine, items);
            case START_OVERRIDE -> startOverride(engine, items);
            case FLATTEN -> flatten(engine, items);
            default -> {
            }
        }
    }

    // ------------------------------------------------------- PIN_PER_PARAGRAPH

    private static void pinPerParagraph(NumberingEngine engine, List<NumberedParagraph> items) {
        Document numDoc = engine.numberingDocument();
        if (numDoc == null) {
            return;
        }
        int nextNumId = maxNumId(engine) + 1;
        int nextAbstractId = maxAbstractNumId(engine) + 1;
        for (NumberedParagraph it : items) {
            Element abs = buildAbstractNum(engine, numDoc, nextAbstractId, it.numId, it.ilvl, it.label);
            if (abs == null) {
                continue;
            }
            insertAbstractNum(numDoc, abs);

            Element num = numDoc.createElementNS(Ooxml.W, "w:num");
            num.setAttributeNS(Ooxml.W, "w:numId", String.valueOf(nextNumId));
            Element anId = numDoc.createElementNS(Ooxml.W, "w:abstractNumId");
            anId.setAttributeNS(Ooxml.W, "w:val", String.valueOf(nextAbstractId));
            num.appendChild(anId);
            // startOverride la lop bao hiem thu hai cho trinh render doc no;
            // gia tri that da nam trong w:start cua abstractNum rieng o tren.
            Element ov = numDoc.createElementNS(Ooxml.W, "w:lvlOverride");
            ov.setAttributeNS(Ooxml.W, "w:ilvl", String.valueOf(it.ilvl));
            Element so = numDoc.createElementNS(Ooxml.W, "w:startOverride");
            so.setAttributeNS(Ooxml.W, "w:val",
                    String.valueOf(it.ilvl < it.label.length ? it.label[it.ilvl] : engine.startOf(it.numId, it.ilvl)));
            ov.appendChild(so);
            num.appendChild(ov);

            appendNum(numDoc, num);
            setParagraphNumbering(it.paragraph, nextNumId, it.ilvl);
            nextNumId++;
            nextAbstractId++;
        }
    }

    /**
     * Tao mot {@code w:abstractNum} RIENG cho mot paragraph, voi lvlText da literal hoa
     * cap cha va {@code w:start} dat dung gia tri can hien thi.
     *
     * <p>Vi sao phai tach ca abstractNum chu khong chi tach w:num: docx-preview (va mot so
     * trinh render khac) xay bang anh xa {@code abstractNumId -> numId} MOT-MOT, nen nhieu
     * {@code w:num} tro cung mot abstractNum se de len nhau va tat ca tru cai cuoi bi mat so.
     * Chung cung bo qua hoan toan {@code w:lvlOverride}. Dat gia tri vao {@code w:start} cua
     * mot abstractNum rieng la cach duy nhat ma CA Word, LibreOffice VA docx-preview deu hieu.
     */
    private static Element buildAbstractNum(NumberingEngine engine, Document numDoc,
                                            int newAbstractId, int srcNumId, int ilvl, int[] label) {
        AbstractNum eff = engine.effectiveAbstract(srcNumId);
        if (eff == null) {
            return null;
        }
        Element abs = numDoc.createElementNS(Ooxml.W, "w:abstractNum");
        abs.setAttributeNS(Ooxml.W, "w:abstractNumId", String.valueOf(newAbstractId));
        Element mlt = numDoc.createElementNS(Ooxml.W, "w:multiLevelType");
        mlt.setAttributeNS(Ooxml.W, "w:val",
                eff.multiLevelType == null ? "multilevel" : eff.multiLevelType);
        abs.appendChild(mlt);

        String pinnedLvlText = substituteAncestorLevels(engine, srcNumId, ilvl, label);

        for (int l = 0; l <= ilvl && l < NumberingEngine.MAX_LEVELS; l++) {
            Element lvlEl = cloneLevel(engine, numDoc, srcNumId, l);
            if (lvlEl == null) {
                continue;
            }
            int value = l < label.length ? label[l] : engine.startOf(srcNumId, l);
            setChildVal(lvlEl, "start", String.valueOf(value), numDoc);
            if (l == ilvl && pinnedLvlText != null) {
                setChildVal(lvlEl, "lvlText", pinnedLvlText, numDoc);
            }
            // Trong abstractNum rieng nay khong con "cap cha" nao de restart.
            Element restart = Ooxml.childW(lvlEl, "lvlRestart");
            if (restart != null) {
                Ooxml.remove(restart);
            }
            abs.appendChild(lvlEl);
        }
        return abs;
    }

    /** Moi w:abstractNum phai dung truoc moi w:num. */
    private static void insertAbstractNum(Document numDoc, Element abs) {
        Element root = numDoc.getDocumentElement();
        for (Element c : Ooxml.children(root)) {
            if (Ooxml.isW(c, "num") || Ooxml.isW(c, "numIdMacAtCleanup")) {
                root.insertBefore(abs, c);
                return;
            }
        }
        root.appendChild(abs);
    }

    private static int maxAbstractNumId(NumberingEngine engine) {
        int max = 0;
        for (Integer id : engine.allAbstractNums().keySet()) {
            max = Math.max(max, id);
        }
        return max;
    }

    /**
     * Thay cac tham chieu cap CHA trong lvlText bang text that.
     *
     * <p>Kiem chung bang LibreOffice cho thay: {@code w:startOverride} chi co tac dung voi
     * cap ma paragraph thuc su nam o do. Cac cap cha - neu khong co paragraph nao trong
     * doan trich lam chung tang - van hien thi theo {@code w:start} goc, BO QUA startOverride.
     * Vi du doan trich bat dau o muc 2.3.5 se ra "1.1.5." thay vi "2.3.5.".
     *
     * <p>Cach chua duy nhat khong phu thuoc trinh render: bien "%1.%2." thanh "2.3." ngay
     * trong lvlText, chi giu lai placeholder cua chinh cap do (%3) de startOverride xu ly.
     * Doan trich VAN la danh sach that - thut le, dinh dang marker, ngu nghia list deu con.
     */
    private static String substituteAncestorLevels(NumberingEngine engine, int numId, int ilvl, int[] label) {
        NumLvl lvl = engine.level(numId, ilvl);
        if (lvl == null || lvl.lvlText == null) {
            return null;
        }
        String pattern = lvl.lvlText;
        if ("bullet".equals(lvl.numFmt) || !pattern.contains("%")) {
            return null; // khong co gi de thay
        }
        StringBuilder sb = new StringBuilder();
        boolean changed = false;
        for (int i = 0; i < pattern.length(); i++) {
            char ch = pattern.charAt(i);
            if (ch == '%' && i + 1 < pattern.length() && Character.isDigit(pattern.charAt(i + 1))) {
                int ref = pattern.charAt(i + 1) - '1';
                if (ref >= 0 && ref != ilvl && ref < NumberingEngine.MAX_LEVELS) {
                    int value = ref < label.length ? label[ref] : engine.startOf(numId, ref);
                    NumLvl refLvl = engine.level(numId, ref);
                    String fmt = lvl.isLgl ? "decimal" : (refLvl == null ? "decimal" : refLvl.numFmt);
                    sb.append(LevelTextFormatter.format(fmt, value));
                    changed = true;
                    i++;
                    continue;
                }
            }
            sb.append(ch);
        }
        return changed ? sb.toString() : null;
    }

    // ----------------------------------------------------------- START_OVERRIDE

    private static void startOverride(NumberingEngine engine, List<NumberedParagraph> items) {
        Document numDoc = engine.numberingDocument();
        if (numDoc == null) {
            return;
        }
        Map<Integer, NumberedParagraph> firstOf = new LinkedHashMap<>();
        for (NumberedParagraph it : items) {
            firstOf.putIfAbsent(it.numId, it);
        }
        int nextNumId = maxNumId(engine) + 1;
        Map<Integer, Integer> remap = new LinkedHashMap<>();
        for (Map.Entry<Integer, NumberedParagraph> e : firstOf.entrySet()) {
            NumberedParagraph first = e.getValue();
            Element num = buildNum(engine, numDoc, nextNumId, first.numId, first.ilvl, first.label);
            if (num == null) {
                continue;
            }
            appendNum(numDoc, num);
            remap.put(e.getKey(), nextNumId);
            nextNumId++;
        }
        for (NumberedParagraph it : items) {
            Integer newId = remap.get(it.numId);
            if (newId != null) {
                setParagraphNumbering(it.paragraph, newId, it.ilvl);
            }
        }
    }

    // ------------------------------------------------------------------ FLATTEN

    private static void flatten(NumberingEngine engine, List<NumberedParagraph> items) {
        for (NumberedParagraph it : items) {
            Document doc = it.paragraph.getOwnerDocument();
            String text = LevelTextFormatter.format(engine, it.numId, it.ilvl, it.label);
            NumLvl lvl = engine.level(it.numId, it.ilvl);

            Element pPr = PPrOrder.ensurePPr(it.paragraph);

            // Thut le cua muc danh sach den tu w:lvl/w:pPr/w:ind - phai sao chep sang
            // paragraph, neu khong bo numbering se lam mat thut le.
            if (lvl != null && lvl.source != null && Ooxml.childW(pPr, "ind") == null) {
                Element lvlInd = Ooxml.pathW(lvl.source, "pPr", "ind");
                if (lvlInd != null) {
                    PPrOrder.insert(pPr, (Element) doc.importNode(lvlInd, true));
                }
            }

            // Tat numbering mot cach tuong minh (numId=0), ke ca khi no den tu pStyle.
            Element numPr = Ooxml.childW(pPr, "numPr");
            if (numPr != null) {
                Ooxml.remove(numPr);
            }
            numPr = doc.createElementNS(Ooxml.W, "w:numPr");
            Element ilvlEl = doc.createElementNS(Ooxml.W, "w:ilvl");
            ilvlEl.setAttributeNS(Ooxml.W, "w:val", "0");
            Element numIdEl = doc.createElementNS(Ooxml.W, "w:numId");
            numIdEl.setAttributeNS(Ooxml.W, "w:val", "0");
            numPr.appendChild(ilvlEl);
            numPr.appendChild(numIdEl);
            PPrOrder.insert(pPr, numPr);

            // Run chua nhan so, mang dung rPr cua marker (so co the dam/mau khac noi dung).
            Element run = doc.createElementNS(Ooxml.W, "w:r");
            if (lvl != null && lvl.source != null) {
                Element lvlRPr = Ooxml.childW(lvl.source, "rPr");
                if (lvlRPr != null) {
                    run.appendChild(doc.importNode(lvlRPr, true));
                }
            }
            Element t = doc.createElementNS(Ooxml.W, "w:t");
            t.setAttributeNS(Ooxml.XML_NS, "xml:space", "preserve");
            t.setTextContent(text);
            run.appendChild(t);

            String suff = lvl == null || lvl.suff == null ? "tab" : lvl.suff;
            if ("tab".equals(suff)) {
                run.appendChild(doc.createElementNS(Ooxml.W, "w:tab"));
            } else if ("space".equals(suff)) {
                Element sp = doc.createElementNS(Ooxml.W, "w:t");
                sp.setAttributeNS(Ooxml.XML_NS, "xml:space", "preserve");
                sp.setTextContent(" ");
                run.appendChild(sp);
            }

            Element anchor = null;
            for (Element c : Ooxml.children(it.paragraph)) {
                if (!Ooxml.isW(c, "pPr")) {
                    anchor = c;
                    break;
                }
            }
            if (anchor != null) {
                it.paragraph.insertBefore(run, anchor);
            } else {
                it.paragraph.appendChild(run);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Tao mot {@code w:num} moi tro toi abstractNum hieu dung, kem startOverride (START_OVERRIDE). */
    private static Element buildNum(NumberingEngine engine, Document numDoc, int newNumId,
                                    int srcNumId, int ilvl, int[] label) {
        AbstractNum eff = engine.effectiveAbstract(srcNumId);
        if (eff == null) {
            return null;
        }
        NumDef orig = engine.numDef(srcNumId);

        Element num = numDoc.createElementNS(Ooxml.W, "w:num");
        num.setAttributeNS(Ooxml.W, "w:numId", String.valueOf(newNumId));
        Element anId = numDoc.createElementNS(Ooxml.W, "w:abstractNumId");
        anId.setAttributeNS(Ooxml.W, "w:val", String.valueOf(eff.abstractNumId));
        num.appendChild(anId);

        for (int l = 0; l <= ilvl && l < NumberingEngine.MAX_LEVELS; l++) {
            Element ov = numDoc.createElementNS(Ooxml.W, "w:lvlOverride");
            ov.setAttributeNS(Ooxml.W, "w:ilvl", String.valueOf(l));
            Element so = numDoc.createElementNS(Ooxml.W, "w:startOverride");
            int value = l < label.length ? label[l] : engine.startOf(srcNumId, l);
            so.setAttributeNS(Ooxml.W, "w:val", String.valueOf(value));
            ov.appendChild(so);
            // Giu nguyen moi ghi de dinh dang cap do co san trong w:num goc.
            NumLvl origOv = orig == null ? null : orig.lvlOverrides.get(l);
            if (origOv != null && origOv.source != null) {
                ov.appendChild(numDoc.importNode(origOv.source, true));
            }
            num.appendChild(ov);
        }

        // Cac cap sau hon: khong dat startOverride (de chung restart ve w:start goc),
        // nhung van phai giu ghi de dinh dang neu co.
        if (orig != null) {
            for (Map.Entry<Integer, NumLvl> e : orig.lvlOverrides.entrySet()) {
                if (e.getKey() <= ilvl || e.getValue().source == null) {
                    continue;
                }
                Element ov = numDoc.createElementNS(Ooxml.W, "w:lvlOverride");
                ov.setAttributeNS(Ooxml.W, "w:ilvl", String.valueOf(e.getKey()));
                ov.appendChild(numDoc.importNode(e.getValue().source, true));
                num.appendChild(ov);
            }
        }
        return num;
    }

    /** Ban sao cua w:lvl hieu dung (uu tien lvlOverride cua w:num, roi den abstractNum). */
    private static Element cloneLevel(NumberingEngine engine, Document numDoc, int numId, int ilvl) {
        NumLvl lvl = engine.level(numId, ilvl);
        if (lvl == null || lvl.source == null) {
            return null;
        }
        Element clone = (Element) numDoc.importNode(lvl.source, true);
        clone.setAttributeNS(Ooxml.W, "w:ilvl", String.valueOf(ilvl));
        return clone;
    }

    /** Thu tu con cua CT_Lvl - chen sai vi tri se lam Word bao file hong. */
    private static final List<String> LVL_ORDER = List.of(
            "start", "numFmt", "lvlRestart", "pStyle", "isLgl", "suff", "lvlText",
            "lvlPicBulletId", "legacy", "lvlJc", "pPr", "rPr");

    private static void setChildVal(Element lvlEl, String localName, String val, Document doc) {
        Element existing = Ooxml.childW(lvlEl, localName);
        if (existing != null) {
            existing.setAttributeNS(Ooxml.W, "w:val", val);
            return;
        }
        Element el = doc.createElementNS(Ooxml.W, "w:" + localName);
        el.setAttributeNS(Ooxml.W, "w:val", val);
        int myPos = LVL_ORDER.indexOf(localName);
        for (Element c : Ooxml.children(lvlEl)) {
            if (LVL_ORDER.indexOf(c.getLocalName()) > myPos) {
                lvlEl.insertBefore(el, c);
                return;
            }
        }
        lvlEl.appendChild(el);
    }

    /** w:num phai dung sau tat ca w:abstractNum va truoc w:numIdMacAtCleanup. */
    private static void appendNum(Document numDoc, Element num) {
        Element root = numDoc.getDocumentElement();
        Element cleanup = Ooxml.childW(root, "numIdMacAtCleanup");
        if (cleanup != null) {
            root.insertBefore(num, cleanup);
        } else {
            root.appendChild(num);
        }
    }

    private static int maxNumId(NumberingEngine engine) {
        int max = 0;
        for (Integer id : engine.allNums().keySet()) {
            max = Math.max(max, id);
        }
        return Math.max(max, 0);
    }

    /**
     * Dat numbering tuong minh cho paragraph. Bat buoc phai ghi ca ilvl vi neu paragraph
     * von thua numbering tu pStyle thi no khong he co w:numPr nao.
     */
    private static void setParagraphNumbering(Element p, int numId, int ilvl) {
        Document doc = p.getOwnerDocument();
        Element pPr = PPrOrder.ensurePPr(p);
        Element numPr = Ooxml.childW(pPr, "numPr");
        if (numPr == null) {
            numPr = doc.createElementNS(Ooxml.W, "w:numPr");
            PPrOrder.insert(pPr, numPr);
        }
        setOrReplace(numPr, "ilvl", String.valueOf(ilvl), doc, 0);
        setOrReplace(numPr, "numId", String.valueOf(numId), doc, 1);
    }

    /** Trong CT_NumPr, thu tu la: ilvl, numId, numberingChange, ins. */
    private static void setOrReplace(Element numPr, String localName, String val, Document doc, int order) {
        Element existing = Ooxml.childW(numPr, localName);
        if (existing != null) {
            existing.setAttributeNS(Ooxml.W, "w:val", val);
            return;
        }
        Element el = doc.createElementNS(Ooxml.W, "w:" + localName);
        el.setAttributeNS(Ooxml.W, "w:val", val);
        List<String> ord = new ArrayList<>(List.of("ilvl", "numId", "numberingChange", "ins"));
        Element before = null;
        for (Element c : Ooxml.children(numPr)) {
            int pos = ord.indexOf(c.getLocalName());
            if (pos > order) {
                before = c;
                break;
            }
        }
        if (before != null) {
            numPr.insertBefore(el, before);
        } else {
            numPr.appendChild(el);
        }
    }
}
