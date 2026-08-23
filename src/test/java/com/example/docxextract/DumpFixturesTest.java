package com.example.docxextract;

import com.example.docxextract.core.BookmarkExtractor;
import com.example.docxextract.core.ExtractOptions;
import com.example.docxextract.core.ExtractResult;
import com.example.docxextract.fixture.Fixtures;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Ghi toan bo fixture va ket qua trich xuat ra dia de kiem chung bang trinh render
 * DOC LAP (LibreOffice, docx-preview). Khong assert gi - chi xuat file.
 */
class DumpFixturesTest {

    /** Ky vong da tinh tay cho tung case. */
    static final Map<String, List<String>> EXPECTED = new LinkedHashMap<>();

    static {
        EXPECTED.put("tc1", List.of("2.3.5.", "2.3.6.", "2.4.", "3.", "3.1."));
        EXPECTED.put("tc2", List.of("II.B.1.", "II.B.2.", "II.C."));
        EXPECTED.put("tc2b", List.of("2.2.1.", "2.2.2.", "II.C."));
        EXPECTED.put("tc3", List.of("Điều 3.", "3.1.", "3.2."));
        EXPECTED.put("tc4", List.of("3)", "4)"));
        EXPECTED.put("tc5", List.of("3.", "4.", "5."));
        EXPECTED.put("tc6", List.of("2.", "3.", "3."));
        EXPECTED.put("tc7", List.of("2.3.", "2.4.", "3."));
        EXPECTED.put("tc8", List.of("B.ii)", "B.iii)", "C)"));
        EXPECTED.put("tc9", List.of("3.", "3.1.", "4."));
        EXPECTED.put("tc10", List.of("3.", "4."));
        EXPECTED.put("tc11", List.of("7.", "8."));
        EXPECTED.put("tc12", List.of("2.", "3."));
        EXPECTED.put("tc13", List.of("3.", "4."));
    }

    static final Map<String, Callable<byte[]>> SOURCES = new LinkedHashMap<>();

    static {
        SOURCES.put("tc1", Fixtures::tc1MidListAndClimb);
        SOURCES.put("tc2", Fixtures::tc2MixedFormats);
        SOURCES.put("tc2b", Fixtures::tc2bIsLgl);
        SOURCES.put("tc3", Fixtures::tc3VietnamesePrefix);
        SOURCES.put("tc4", Fixtures::tc4MarkerFormatting);
        SOURCES.put("tc5", Fixtures::tc5ListInsideTable);
        SOURCES.put("tc6", Fixtures::tc6SharedAbstractSeparateCounters);
        SOURCES.put("tc7", Fixtures::tc7NoRestart);
        SOURCES.put("tc8", Fixtures::tc8LetterRoman);
        SOURCES.put("tc9", Fixtures::tc9NumberingFromStyle);
        SOURCES.put("tc10", Fixtures::tc10SuffixNothing);
        SOURCES.put("tc11", Fixtures::tc11ExistingStartOverride);
        SOURCES.put("tc12", Fixtures::tc12DanglingBookmark);
        SOURCES.put("tc13", Fixtures::tc13NumStyleLink);
    }

    @Test
    void dump() throws Exception {
        Path out = Path.of(System.getProperty("dumpDir", "target/verify"));
        Files.createDirectories(out);

        StringBuilder manifest = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, Callable<byte[]>> e : SOURCES.entrySet()) {
            String name = e.getKey();
            byte[] full = e.getValue().call();
            Files.write(out.resolve(name + "-full.docx"), full);

            ExtractResult pinned = BookmarkExtractor.extract(full, Fixtures.BM);
            Files.write(out.resolve(name + "-frag.docx"), pinned.docx);

            ExtractResult flat = BookmarkExtractor.extract(full, Fixtures.BM,
                    ExtractOptions.defaults().strategy(ExtractOptions.NumberingStrategy.FLATTEN));
            Files.write(out.resolve(name + "-flat.docx"), flat.docx);

            ExtractResult so = BookmarkExtractor.extract(full, Fixtures.BM,
                    ExtractOptions.defaults().strategy(ExtractOptions.NumberingStrategy.START_OVERRIDE));
            Files.write(out.resolve(name + "-startoverride.docx"), so.docx);

            // Ghep nhan ky vong (tinh tay) voi text cua paragraph tuong ung, de script
            // kiem chung co the doi chieu voi text trich tu PDF do LibreOffice sinh ra.
            List<com.example.docxextract.core.NumberingSimulator.Item> items =
                    com.example.docxextract.core.NumberingSimulator.simulate(pinned.docx);
            List<String> expected = EXPECTED.get(name);
            StringBuilder entries = new StringBuilder("[");
            for (int k = 0; k < expected.size(); k++) {
                if (k > 0) {
                    entries.append(", ");
                }
                String text = k < items.size() ? items.get(k).text() : "";
                entries.append("{\"expected\": ").append(jsonStr(expected.get(k)))
                       .append(", \"text\": ").append(jsonStr(text)).append("}");
            }
            entries.append("]");

            if (i++ > 0) {
                manifest.append(",\n");
            }
            manifest.append("  \"").append(name).append("\": ").append(entries);
        }
        manifest.append("\n}\n");
        Files.writeString(out.resolve("expected.json"), manifest.toString(), StandardCharsets.UTF_8);
        System.out.println("Da ghi fixture vao " + out.toAbsolutePath());
    }

    private static String jsonStr(String s) {
        return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
