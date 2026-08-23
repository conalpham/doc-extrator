package com.example.docxextract.api;

import com.example.docxextract.core.BookmarkExtractor;
import com.example.docxextract.core.BookmarkLocator;
import com.example.docxextract.core.ExtractOptions;
import com.example.docxextract.core.ExtractResult;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/docx")
@CrossOrigin
public class DocxExtractController {

    public static final String DOCX_MIME =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    /** Liet ke bookmark trong file, de frontend hien dropdown chon. */
    @PostMapping(value = "/bookmarks", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<BookmarkLocator.BookmarkInfo> bookmarks(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "includeHidden", defaultValue = "false") boolean includeHidden)
            throws IOException {
        List<BookmarkLocator.BookmarkInfo> all = BookmarkExtractor.listBookmarks(file.getBytes());
        return includeHidden ? all : all.stream().filter(b -> !b.hidden()).toList();
    }

    /**
     * Cat doan tuong ung bookmark va tra ve mot file .docx con.
     * Frontend render bang docx-preview.
     */
    @PostMapping(value = "/extract", produces = DOCX_MIME)
    public ResponseEntity<byte[]> extract(
            @RequestParam("file") MultipartFile file,
            @RequestParam("bookmark") String bookmark,
            @RequestParam(value = "strategy", defaultValue = "PIN_PER_PARAGRAPH") String strategy,
            @RequestParam(value = "trimPartialParagraphs", defaultValue = "false") boolean trim,
            @RequestParam(value = "strictBookmarkPairing", defaultValue = "false") boolean strict)
            throws IOException {

        ExtractOptions opts = ExtractOptions.defaults()
                .strategy(ExtractOptions.NumberingStrategy.valueOf(strategy))
                .trimPartialParagraphs(trim)
                .strictBookmarkPairing(strict);

        ExtractResult result = BookmarkExtractor.extract(file.getBytes(), bookmark, opts);

        String filename = URLEncoder.encode(bookmark + ".docx", StandardCharsets.UTF_8).replace("+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, DOCX_MIME);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename*=UTF-8''" + filename);
        // Cho frontend doc duoc de debug ma khong can mo file
        headers.set("X-Number-Labels", encodeHeader(String.join("|", result.numberLabels)));
        headers.set("X-Paragraph-Count", String.valueOf(result.paragraphCount));
        if (!result.warnings.isEmpty()) {
            headers.set("X-Warnings", encodeHeader(String.join(" | ", result.warnings)));
        }
        headers.set(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS,
                "X-Number-Labels, X-Paragraph-Count, X-Warnings");
        return new ResponseEntity<>(result.docx, headers, org.springframework.http.HttpStatus.OK);
    }

    /** Header HTTP chi cho phep ASCII - nhan so co the chua tieng Viet co dau. */
    private static String encodeHeader(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    @ExceptionHandler(BookmarkLocator.BookmarkNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(BookmarkLocator.BookmarkNotFoundException ex) {
        return ResponseEntity.status(404).body(Map.of("error", "BOOKMARK_NOT_FOUND", "message", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", "BAD_REQUEST", "message", String.valueOf(ex.getMessage())));
    }
}
