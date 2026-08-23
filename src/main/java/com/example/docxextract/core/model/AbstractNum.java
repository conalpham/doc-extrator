package com.example.docxextract.core.model;

import org.w3c.dom.Element;

import java.util.LinkedHashMap;
import java.util.Map;

/** w:abstractNum - khuon dinh dang cua mot danh sach. */
public class AbstractNum {

    public int abstractNumId;
    public String multiLevelType;
    /** w:styleLink - abstractNum nay LA dinh nghia cua mot numbering style. */
    public String styleLink;
    /** w:numStyleLink - abstractNum nay TRO SANG numbering style khac. */
    public String numStyleLink;
    public final Map<Integer, NumLvl> levels = new LinkedHashMap<>();
    public Element source;

    public NumLvl level(int ilvl) {
        return levels.get(ilvl);
    }
}
