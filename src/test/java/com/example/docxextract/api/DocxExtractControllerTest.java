package com.example.docxextract.api;

import com.example.docxextract.core.NumberingSimulator;
import com.example.docxextract.fixture.Fixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DocxExtractControllerTest {

    @Autowired
    MockMvc mvc;

    private MockMultipartFile file(byte[] content) {
        return new MockMultipartFile("file", "tai-lieu.docx",
                DocxExtractController.DOCX_MIME, content);
    }

    @Test
    @DisplayName("POST /api/docx/bookmarks tra ve danh sach bookmark")
    void listsBookmarks() throws Exception {
        mvc.perform(multipart("/api/docx/bookmarks").file(file(Fixtures.tc12DanglingBookmark())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("SEC"))
                .andExpect(jsonPath("$[1].name").value("SPILL"));
    }

    @Test
    @DisplayName("POST /api/docx/extract tra ve .docx co so dung")
    void extractsFragment() throws Exception {
        MvcResult res = mvc.perform(multipart("/api/docx/extract")
                        .file(file(Fixtures.tc1MidListAndClimb()))
                        .param("bookmark", Fixtures.BM))
                .andExpect(status().isOk())
                .andReturn();

        byte[] out = res.getResponse().getContentAsByteArray();
        assertThat(res.getResponse().getContentType()).isEqualTo(DocxExtractController.DOCX_MIME);
        assertThat(NumberingSimulator.labels(out))
                .containsExactly("2.3.5.", "2.3.6.", "2.4.", "3.", "3.1.");

        String labels = URLDecoder.decode(
                res.getResponse().getHeader("X-Number-Labels"), StandardCharsets.UTF_8);
        assertThat(List.of(labels.split("\\|")))
                .containsExactly("2.3.5.", "2.3.6.", "2.4.", "3.", "3.1.");
    }

    @Test
    @DisplayName("Nhan so co dau tieng Viet van qua duoc header HTTP")
    void vietnameseLabelsSurviveHttpHeader() throws Exception {
        MvcResult res = mvc.perform(multipart("/api/docx/extract")
                        .file(file(Fixtures.tc3VietnamesePrefix()))
                        .param("bookmark", Fixtures.BM))
                .andExpect(status().isOk())
                .andReturn();

        String labels = URLDecoder.decode(
                res.getResponse().getHeader("X-Number-Labels"), StandardCharsets.UTF_8);
        assertThat(labels).startsWith("Điều 3.");
    }

    @Test
    @DisplayName("Bookmark khong ton tai -> 404 kem thong bao")
    void unknownBookmarkReturns404() throws Exception {
        mvc.perform(multipart("/api/docx/extract")
                        .file(file(Fixtures.tc1MidListAndClimb()))
                        .param("bookmark", "KHONG_TON_TAI"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("BOOKMARK_NOT_FOUND"));
    }
}
