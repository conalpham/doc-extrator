package com.example.docxextract.core;

import org.w3c.dom.Element;

/** Mot paragraph duoc danh so, kem nhan so da tinh san. */
public class NumberedParagraph {

    public final Element paragraph;
    public final int numId;
    public final int ilvl;
    /** label[l] = gia tri se thay vao %(l+1) trong lvlText. */
    public final int[] label;

    public NumberedParagraph(Element paragraph, int numId, int ilvl, int[] label) {
        this.paragraph = paragraph;
        this.numId = numId;
        this.ilvl = ilvl;
        this.label = label;
    }
}
