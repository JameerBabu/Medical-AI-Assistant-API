package com.medai;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/saved")
public class SavedController {
    public record Item(String kind, String title, String content) {}

    private final JdbcClient db;

    public SavedController(JdbcClient db) {
        this.db = db;
    }

    @GetMapping
    List<Map<String, Object>> list() {
        return db.sql("select id, kind, title, content from saved_item order by id desc").query().listOfRows();
    }

    @PostMapping
    void create(@RequestBody Item item) {
        db.sql("insert into saved_item(kind, title, content) values (?,?,?)")
                .params(item.kind(), item.title(), item.content()).update();
    }

    @DeleteMapping("/{id}")
    void delete(@PathVariable long id) {
        db.sql("delete from saved_item where id = ?").param(id).update();
    }
}
