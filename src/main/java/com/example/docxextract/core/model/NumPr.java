package com.example.docxextract.core.model;

/** Ket qua phan giai numbering cua mot paragraph. */
public class NumPr {

    public final int numId;
    public final int ilvl;
    /** true neu numbering den tu w:pStyle chu khong phai w:pPr/w:numPr truc tiep. */
    public final boolean fromStyle;

    public NumPr(int numId, int ilvl, boolean fromStyle) {
        this.numId = numId;
        this.ilvl = ilvl;
        this.fromStyle = fromStyle;
    }

    @Override
    public String toString() {
        return "NumPr{numId=" + numId + ", ilvl=" + ilvl + ", fromStyle=" + fromStyle + '}';
    }
}
