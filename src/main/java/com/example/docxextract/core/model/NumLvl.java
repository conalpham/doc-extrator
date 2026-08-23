package com.example.docxextract.core.model;

import org.w3c.dom.Element;

/** Mot cap (w:lvl) trong dinh nghia danh sach. */
public class NumLvl {

    public int ilvl;
    /** w:start - gia tri bat dau. Mac dinh 1. */
    public int start = 1;
    /** w:numFmt - decimal, lowerLetter, upperRoman, bullet, none, ... */
    public String numFmt = "decimal";
    /** w:lvlText - vd "%1.", "%1.%2.", "Dieu %1.", "·". */
    public String lvlText = "%1.";
    /**
     * w:lvlRestart. null = mac dinh (restart khi bat ky cap nong hon tang).
     * 0 = khong bao gio restart.
     */
    public Integer lvlRestart;
    /** w:suff - tab (mac dinh) | space | nothing. */
    public String suff = "tab";
    /** w:isLgl - ep moi cap hien thi duoi dang so thap phan. */
    public boolean isLgl;
    /** w:pStyle lien ket voi cap nay (numbering style link cua paragraph style). */
    public String pStyle;
    /** Node w:lvl goc, de clone khi tao lvlOverride. */
    public Element source;

    public int effectiveLvlRestart() {
        // Mac dinh: cap l restart khi bat ky cap co ilvl < l duoc tang.
        // Bieu dien duoi dang nguong: restart iff incrementedLevel < threshold.
        return lvlRestart == null ? ilvl : lvlRestart;
    }
}
