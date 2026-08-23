package com.example.docxextract;

import com.example.docxextract.core.BookmarkExtractor;
import com.example.docxextract.core.ExtractResult;
import com.example.docxextract.core.NumberingSimulator;
import com.example.docxextract.fixture.Fixtures;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kiem thu do ben tren OOXML "kieu that".
 *
 * <p>Cac fixture do {@code DocxFixtureBuilder} sinh ra deu theo mot khuon XML duy nhat -
 * co rui ro extractor chi dung voi khuon do. Test nay chay tren file da duoc LIBREOFFICE
 * ghi lai, tuc la mot phuong ngu OOXML khac han: {@code w:ind w:start} thay vi
 * {@code w:left}, {@code w:lvlJc w:val="start"}, co {@code mc:Ignorable}, co
 * {@code w:tabs} trong lvl, abstractNumId danh so khac, namespace du thua...
 *
 * <p>Chay {@code verify/make_roundtrip.sh} de sinh du lieu; khong co thi test tu bo qua.
 */
class RoundTripRobustnessTest {

    private static final Path DIR = Path.of("target/verify/roundtrip");

    private static final Map<String, List<String>> EXPECTED = Map.of(
            "tc1-full.docx", List.of("2.3.5.", "2.3.6.", "2.4.", "3.", "3.1."),
            "tc2-full.docx", List.of("II.B.1.", "II.B.2.", "II.C."),
            "tc8-full.docx", List.of("B.ii)", "B.iii)", "C)"),
            "tc9-full.docx", List.of("3.", "3.1.", "4."));

    @Test
    @DisplayName("Trich dung tren file OOXML do LibreOffice ghi lai (phuong ngu khac)")
    void worksOnLibreOfficeFlavouredOoxml() throws Exception {
        Assumptions.assumeTrue(Files.isDirectory(DIR),
                "Chua co du lieu round-trip - chay verify/make_roundtrip.sh truoc");

        Path outDir = DIR.resolve("out");
        Files.createDirectories(outDir);

        for (Map.Entry<String, List<String>> e : EXPECTED.entrySet()) {
            Path src = DIR.resolve(e.getKey());
            Assumptions.assumeTrue(Files.exists(src), "Thieu " + src);

            byte[] input = Files.readAllBytes(src);
            ExtractResult r = BookmarkExtractor.extract(input, Fixtures.BM);
            Files.write(outDir.resolve(e.getKey().replace("-full", "-frag")), r.docx);

            assertThat(r.numberLabels).as(e.getKey()).containsExactlyElementsOf(e.getValue());
            assertThat(NumberingSimulator.labels(r.docx)).as(e.getKey() + " (dem lai tu dau)")
                    .containsExactlyElementsOf(e.getValue());
        }
    }

    @Test
    @DisplayName("Che do strict bam sat file bi hong -> pham vi hep hon che do phuc hoi")
    void strictModeFollowsTheBrokenFileLiterally() throws Exception {
        Path src = DIR.resolve("tc9-full.docx");
        Assumptions.assumeTrue(Files.exists(src), "Chua co du lieu round-trip");
        byte[] input = Files.readAllBytes(src);

        ExtractResult recovered = BookmarkExtractor.extract(input, Fixtures.BM);
        assertThat(recovered.numberLabels).containsExactly("3.", "3.1.", "4.");
        assertThat(recovered.warnings).as("phai bao cho nguoi dung biet da phuc hoi").isNotEmpty();

        ExtractResult strict = BookmarkExtractor.extract(input, Fixtures.BM,
                com.example.docxextract.core.ExtractOptions.defaults().strictBookmarkPairing(true));
        assertThat(strict.numberLabels)
                .as("bam sat cap w:id=1 ma LibreOffice tao ra -> chi con doan cuoi")
                .containsExactly("4.");
    }
}
