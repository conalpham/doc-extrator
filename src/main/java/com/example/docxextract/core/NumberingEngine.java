package com.example.docxextract.core;

import com.example.docxextract.core.model.AbstractNum;
import com.example.docxextract.core.model.NumDef;
import com.example.docxextract.core.model.NumLvl;
import com.example.docxextract.core.model.NumPr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Doc {@code word/numbering.xml} va mo phong dung may dem so cua Word.
 *
 * <p>So thu tu KHONG nam trong document.xml - Word tinh no luc render. De cat mot doan
 * ra ma so van dung, ta phai tai hien chinh xac phep tinh do.
 *
 * <p>Cac quy tac duoc mo phong:
 * <ul>
 *   <li>Ke thua numPr qua {@code w:pStyle} (ke ca chuoi {@code w:basedOn}).</li>
 *   <li>{@code numId="0"} = tat numbering.</li>
 *   <li>{@code w:lvlRestart}: mac dinh cap l restart khi bat ky cap nong hon tang;
 *       gia tri 0 = khong bao gio restart.</li>
 *   <li>{@code w:startOverride} co san trong {@code w:num} goc.</li>
 *   <li>{@code w:numStyleLink} / {@code w:styleLink}: cac num tro cung mot numbering
 *       style thi DUNG CHUNG bo dem.</li>
 *   <li>Cap chua bao gio xuat hien van hien thi gia tri {@code w:start} khi duoc
 *       tham chieu trong {@code lvlText} (vd "%1" trong "%1.%2").</li>
 * </ul>
 */
public class NumberingEngine {

    public static final int MAX_LEVELS = 9;

    private final Map<Integer, AbstractNum> abstractNums = new LinkedHashMap<>();
    private final Map<Integer, NumDef> nums = new LinkedHashMap<>();
    private final StyleResolver styles;
    private final Document numberingXml;
    /** pStyle -> numPr, cho truong hop abstractNum lien ket cap voi paragraph style. */
    private final Map<String, int[]> styleLevelLinks = new HashMap<>();

    /** counterKey -> mang bo dem theo cap. */
    private final Map<String, int[]> counters = new HashMap<>();

    public NumberingEngine(Document numberingXml, StyleResolver styles) {
        this.numberingXml = numberingXml;
        this.styles = styles;
        if (numberingXml != null) {
            parse(numberingXml.getDocumentElement());
        }
        buildStyleLevelLinks();
    }

    // ---------------------------------------------------------------- parsing

    private void parse(Element root) {
        for (Element an : Ooxml.childrenW(root, "abstractNum")) {
            AbstractNum a = new AbstractNum();
            a.source = an;
            Integer id = intAttr(an, "abstractNumId");
            if (id == null) {
                continue;
            }
            a.abstractNumId = id;
            a.multiLevelType = Ooxml.wVal(Ooxml.childW(an, "multiLevelType"));
            a.styleLink = Ooxml.wVal(Ooxml.childW(an, "styleLink"));
            a.numStyleLink = Ooxml.wVal(Ooxml.childW(an, "numStyleLink"));
            for (Element lvl : Ooxml.childrenW(an, "lvl")) {
                NumLvl l = parseLvl(lvl);
                if (l != null) {
                    a.levels.put(l.ilvl, l);
                }
            }
            abstractNums.put(a.abstractNumId, a);
        }
        for (Element n : Ooxml.childrenW(root, "num")) {
            NumDef d = new NumDef();
            d.source = n;
            Integer id = intAttr(n, "numId");
            if (id == null) {
                continue;
            }
            d.numId = id;
            Integer anId = Ooxml.wValInt(Ooxml.childW(n, "abstractNumId"));
            d.abstractNumId = anId == null ? -1 : anId;
            for (Element ov : Ooxml.childrenW(n, "lvlOverride")) {
                Integer ilvl = intAttr(ov, "ilvl");
                if (ilvl == null) {
                    continue;
                }
                Integer so = Ooxml.wValInt(Ooxml.childW(ov, "startOverride"));
                if (so != null) {
                    d.startOverrides.put(ilvl, so);
                }
                Element lvl = Ooxml.childW(ov, "lvl");
                if (lvl != null) {
                    NumLvl l = parseLvl(lvl);
                    if (l != null) {
                        l.ilvl = ilvl;
                        d.lvlOverrides.put(ilvl, l);
                    }
                }
            }
            nums.put(d.numId, d);
        }
    }

    private NumLvl parseLvl(Element lvl) {
        NumLvl l = new NumLvl();
        l.source = lvl;
        Integer ilvl = intAttr(lvl, "ilvl");
        l.ilvl = ilvl == null ? 0 : ilvl;
        Integer start = Ooxml.wValInt(Ooxml.childW(lvl, "start"));
        if (start != null) {
            l.start = start;
        }
        String fmt = Ooxml.wVal(Ooxml.childW(lvl, "numFmt"));
        if (fmt != null) {
            l.numFmt = fmt;
        }
        String text = Ooxml.wVal(Ooxml.childW(lvl, "lvlText"));
        if (text != null) {
            l.lvlText = text;
        }
        l.lvlRestart = Ooxml.wValInt(Ooxml.childW(lvl, "lvlRestart"));
        String suff = Ooxml.wVal(Ooxml.childW(lvl, "suff"));
        if (suff != null) {
            l.suff = suff;
        }
        Element lgl = Ooxml.childW(lvl, "isLgl");
        l.isLgl = lgl != null && Ooxml.wOnOff(lgl);
        l.pStyle = Ooxml.wVal(Ooxml.childW(lvl, "pStyle"));
        return l;
    }

    private void buildStyleLevelLinks() {
        for (NumDef d : nums.values()) {
            AbstractNum a = abstractNums.get(d.abstractNumId);
            if (a == null) {
                continue;
            }
            for (NumLvl l : a.levels.values()) {
                if (l.pStyle != null && !styleLevelLinks.containsKey(l.pStyle)) {
                    styleLevelLinks.put(l.pStyle, new int[]{d.numId, l.ilvl});
                }
            }
        }
    }

    private static Integer intAttr(Element e, String name) {
        String v = Ooxml.wAttr(e, name);
        if (v == null) {
            return null;
        }
        try {
            return Integer.valueOf(v.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // ------------------------------------------------------------- resolution

    /** Phan giai numbering cua mot {@code w:p}. Tra ve null neu paragraph khong duoc danh so. */
    public NumPr resolveNumPr(Element p) {
        Element pPr = Ooxml.childW(p, "pPr");
        Element numPr = pPr == null ? null : Ooxml.childW(pPr, "numPr");

        Integer numId = null;
        Integer ilvl = null;
        boolean fromStyle = false;

        if (numPr != null) {
            numId = Ooxml.wValInt(Ooxml.childW(numPr, "numId"));
            ilvl = Ooxml.wValInt(Ooxml.childW(numPr, "ilvl"));
        }

        String styleId = pPr == null ? null : Ooxml.wVal(Ooxml.childW(pPr, "pStyle"));
        if (numId == null) {
            String sid = styleId != null ? styleId : styles.defaultParagraphStyleId();
            if (sid != null) {
                Integer sNum = styles.numIdOfStyle(sid);
                if (sNum != null) {
                    numId = sNum;
                    fromStyle = true;
                    if (ilvl == null) {
                        ilvl = styles.ilvlOfStyle(sid);
                    }
                }
            }
        }
        // Phuong an cuoi: abstractNum lien ket cap voi paragraph style qua w:lvl/w:pStyle.
        if (numId == null && styleId != null) {
            int[] link = styleLevelLinks.get(styleId);
            if (link != null) {
                numId = link[0];
                fromStyle = true;
                if (ilvl == null) {
                    ilvl = link[1];
                }
            }
        }

        if (numId == null || numId == 0) {
            return null;
        }
        int lv = ilvl == null ? 0 : Math.max(0, Math.min(MAX_LEVELS - 1, ilvl));
        // numId tro toi mot w:num khong ton tai -> khong danh so
        if (!nums.containsKey(numId)) {
            return null;
        }
        return new NumPr(numId, lv, fromStyle);
    }

    /** abstractNum thuc su dieu khien numId, sau khi di theo w:numStyleLink. */
    public AbstractNum effectiveAbstract(int numId) {
        NumDef d = nums.get(numId);
        if (d == null) {
            return null;
        }
        AbstractNum a = abstractNums.get(d.abstractNumId);
        Set<Integer> seen = new HashSet<>();
        while (a != null && a.numStyleLink != null && seen.add(a.abstractNumId)) {
            Integer linkedNumId = styles.numIdOfStyle(a.numStyleLink);
            if (linkedNumId == null) {
                break;
            }
            NumDef ld = nums.get(linkedNumId);
            if (ld == null) {
                break;
            }
            AbstractNum next = abstractNums.get(ld.abstractNumId);
            if (next == null || next == a) {
                break;
            }
            a = next;
        }
        return a;
    }

    /**
     * Khoa bo dem. Cac num cung tro ve mot numbering style thi dung chung bo dem
     * (dung nhu Word), con lai moi numId co bo dem rieng - ke ca khi chung cung
     * abstractNumId.
     */
    public String counterKey(int numId) {
        NumDef d = nums.get(numId);
        if (d == null) {
            return "N:" + numId;
        }
        AbstractNum direct = abstractNums.get(d.abstractNumId);
        if (direct != null && direct.numStyleLink != null) {
            return "S:" + direct.numStyleLink;
        }
        AbstractNum eff = effectiveAbstract(numId);
        if (eff != null && eff.styleLink != null) {
            return "S:" + eff.styleLink;
        }
        return "N:" + numId;
    }

    /** Dinh nghia cap {@code ilvl} cua {@code numId}, uu tien lvlOverride cua w:num. */
    public NumLvl level(int numId, int ilvl) {
        NumDef d = nums.get(numId);
        if (d != null) {
            NumLvl ov = d.lvlOverrides.get(ilvl);
            if (ov != null) {
                return ov;
            }
        }
        AbstractNum a = effectiveAbstract(numId);
        return a == null ? null : a.level(ilvl);
    }

    public int startOf(int numId, int ilvl) {
        NumDef d = nums.get(numId);
        if (d != null) {
            Integer so = d.startOverrides.get(ilvl);
            if (so != null) {
                return so;
            }
        }
        NumLvl l = level(numId, ilvl);
        return l == null ? 1 : l.start;
    }

    public NumDef numDef(int numId) {
        return nums.get(numId);
    }

    public Map<Integer, NumDef> allNums() {
        return nums;
    }

    public Map<Integer, AbstractNum> allAbstractNums() {
        return abstractNums;
    }

    public Document numberingDocument() {
        return numberingXml;
    }

    // ---------------------------------------------------------------- counting

    public void resetCounters() {
        counters.clear();
    }

    private int[] countersFor(int numId) {
        return counters.computeIfAbsent(counterKey(numId), k -> {
            int[] c = new int[MAX_LEVELS];
            for (int l = 0; l < MAX_LEVELS; l++) {
                c[l] = startOf(numId, l) - 1;
            }
            return c;
        });
    }

    /**
     * Tang bo dem cho mot paragraph duoc danh so va tra ve nhan so day du
     * {@code [c0, c1, ..., cIlvl]} - chinh la cac gia tri se thay vao %1..%n cua lvlText.
     */
    public int[] advance(int numId, int ilvl) {
        int[] c = countersFor(numId);
        c[ilvl] = c[ilvl] + 1;

        for (int l = ilvl + 1; l < MAX_LEVELS; l++) {
            NumLvl lv = level(numId, l);
            int threshold = lv == null ? l : lv.effectiveLvlRestart();
            // threshold == 0 -> w:lvlRestart="0" -> khong bao gio restart
            if (threshold != 0 && ilvl < threshold) {
                c[l] = startOf(numId, l) - 1;
            }
        }

        int[] label = new int[ilvl + 1];
        for (int l = 0; l <= ilvl; l++) {
            label[l] = Math.max(c[l], startOf(numId, l));
        }
        return label;
    }

    /** Anh chup bo dem hien tai (dung de debug / test). */
    public Map<String, int[]> snapshot() {
        Map<String, int[]> out = new LinkedHashMap<>();
        counters.forEach((k, v) -> out.put(k, v.clone()));
        return out;
    }
}
