package com.medai;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    private final JdbcClient db;

    public ResourceController(JdbcClient db) {
        this.db = db;
    }

    @GetMapping
    List<Map<String, Object>> list() {
        return db.sql("""
                select r.id, r.title, count(c.id) as chunks from resource r
                left join resource_chunk c on c.resource_id = r.id
                group by r.id order by r.id desc
                """).query().listOfRows();
    }

    @PostMapping
    @Transactional
    public void upload(@RequestParam("file") MultipartFile file) throws IOException {
        String name = file.getOriginalFilename() == null ? "untitled" : file.getOriginalFilename();
        String lower = name.toLowerCase();
        String text;
        if (lower.endsWith(".pdf")) {
            try (var pdf = Loader.loadPDF(file.getBytes())) {
                text = new PDFTextStripper().getText(pdf);
            }
        } else if (lower.endsWith(".txt") || lower.endsWith(".md")) {
            text = new String(file.getBytes(), StandardCharsets.UTF_8);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload a PDF, TXT or MD file");
        }
        var chunks = chunk(text.replace("\u0000", ""), 1500);
        if (chunks.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No text found (scanned PDFs need OCR first)");
        }
        long id = db.sql("insert into resource(title) values (?) returning id")
                .param(name).query(Long.class).single();
        for (int i = 0; i < chunks.size(); i++) {
            db.sql("insert into resource_chunk(resource_id, seq, content) values (?,?,?)")
                    .params(id, i, chunks.get(i)).update();
        }
    }

    @DeleteMapping("/{id}")
    void delete(@PathVariable long id) {
        db.sql("delete from resource where id = ?").param(id).update();
    }

    /** Splits on whitespace into pieces of at most `size` characters. */
    static List<String> chunk(String text, int size) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (word.isEmpty()) continue;
            if (!current.isEmpty() && current.length() + word.length() + 1 > size) {
                out.add(current.toString());
                current.setLength(0);
            }
            if (!current.isEmpty()) current.append(' ');
            current.append(word);
        }
        if (!current.isEmpty()) out.add(current.toString());
        return out;
    }
}
