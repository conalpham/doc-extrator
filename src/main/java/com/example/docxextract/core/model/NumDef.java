package com.example.docxextract.core.model;

import org.w3c.dom.Element;

import java.util.LinkedHashMap;
import java.util.Map;

/** w:num - mot the hien cu the cua abstractNum, co the mang lvlOverride rieng. */
public class NumDef {

    public int numId;
    public int abstractNumId;
    /** ilvl -> w:startOverride da khai bao san trong file goc. */
    public final Map<Integer, Integer> startOverrides = new LinkedHashMap<>();
    /** ilvl -> w:lvl nam trong w:lvlOverride (ghi de dinh dang cua cap do). */
    public final Map<Integer, NumLvl> lvlOverrides = new LinkedHashMap<>();
    public Element source;
}
