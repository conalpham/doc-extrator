package com.example.docxextract.core;

import org.w3c.dom.Element;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Don cac "dau thua" sau khi cat: nhung element danh dau pham vi ma doi tac cua chung
 * da bi cat mat. Word coi file co bookmarkStart khong co bookmarkEnd la file hong.
 */
public final class FragmentCleaner {

    /** Cac cap element danh dau pham vi ghep nhau bang thuoc tinh w:id. */
    private static final String[][] RANGE_PAIRS = {
            {"bookmarkStart", "bookmarkEnd"},
            {"commentRangeStart", "commentRangeEnd"},
            {"moveFromRangeStart", "moveFromRangeEnd"},
            {"moveToRangeStart", "moveToRangeEnd"},
            {"customXmlInsRangeStart", "customXmlInsRangeEnd"},
            {"customXmlDelRangeStart", "customXmlDelRangeEnd"},
            {"customXmlMoveFromRangeStart", "customXmlMoveFromRangeEnd"},
            {"customXmlMoveToRangeStart", "customXmlMoveToRangeEnd"},
    };

    private FragmentCleaner() {
    }

    public static void removeDanglingRanges(Element body) {
        for (String[] pair : RANGE_PAIRS) {
            List<Element> starts = Ooxml.descendantsW(body, pair[0]);
            List<Element> ends = Ooxml.descendantsW(body, pair[1]);

            Set<String> startIds = new HashSet<>();
            for (Element s : starts) {
                String id = Ooxml.wAttr(s, "id");
                if (id != null) {
                    startIds.add(id);
                }
            }
            Set<String> endIds = new HashSet<>();
            for (Element e : ends) {
                String id = Ooxml.wAttr(e, "id");
                if (id != null) {
                    endIds.add(id);
                }
            }

            List<Element> toRemove = new ArrayList<>();
            for (Element s : starts) {
                String id = Ooxml.wAttr(s, "id");
                if (id == null || !endIds.contains(id)) {
                    toRemove.add(s);
                }
            }
            for (Element e : ends) {
                String id = Ooxml.wAttr(e, "id");
                if (id == null || !startIds.contains(id)) {
                    toRemove.add(e);
                }
            }
            toRemove.forEach(Ooxml::remove);
        }
    }
}
