package com.medai;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/cases")
public class CaseController {
    public record Case(LocalDate caseDate, String title, String specialty, String diagnosis, String procedureName,
                       String ageBand, Integer asaGrade, Integer durationMin, Integer bloodLossMl, String myRole,
                       boolean complication, String notes, String learning) {}

    private final JdbcClient db;

    public CaseController(JdbcClient db) {
        this.db = db;
    }

    @GetMapping
    List<Map<String, Object>> list() {
        return db.sql("select * from surgical_case order by case_date desc, id desc").query().listOfRows()
                .stream().peek(r -> r.put("case_date", r.get("case_date").toString())).toList();
    }

    @PostMapping
    void create(@RequestBody Case c) {
        if (c.caseDate() == null || c.title() == null || c.title().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date and title are required");
        }
        db.sql("""
                insert into surgical_case(case_date, title, specialty, diagnosis, procedure_name, age_band,
                  asa_grade, duration_min, blood_loss_ml, my_role, complication, notes, learning)
                values (?,?,?,?,?,?,?,?,?,?,?,?,?)
                """)
                .params(java.util.Arrays.asList(c.caseDate(), Redactor.clean(c.title()), c.specialty(),
                        Redactor.clean(c.diagnosis()), c.procedureName(), c.ageBand(), c.asaGrade(),
                        c.durationMin(), c.bloodLossMl(), c.myRole(), c.complication(),
                        Redactor.clean(c.notes()), Redactor.clean(c.learning())))
                .update();
    }

    @DeleteMapping("/{id}")
    void delete(@PathVariable long id) {
        db.sql("delete from surgical_case where id = ?").param(id).update();
    }

    @GetMapping("/stats")
    List<Map<String, Object>> stats() {
        return db.sql("""
                select coalesce(nullif(procedure_name, ''), 'Unspecified') as procedure,
                       count(*) as total,
                       round(avg(duration_min)) as avg_minutes,
                       round(avg(blood_loss_ml)) as avg_blood_loss,
                       count(*) filter (where complication) as complications
                from surgical_case group by 1 order by total desc
                """).query().listOfRows();
    }

    @GetMapping("/export")
    ResponseEntity<String> export() {
        var rows = db.sql("select * from surgical_case order by case_date").query().listOfRows();
        String header = "id,case_date,title,specialty,diagnosis,procedure_name,age_band,asa_grade,"
                + "duration_min,blood_loss_ml,my_role,complication,notes,learning,created_at";
        String body = rows.stream()
                .map(r -> r.values().stream().map(CaseController::csv).collect(Collectors.joining(",")))
                .collect(Collectors.joining("\n"));
        return ResponseEntity.ok()
                .header("Content-Type", "text/csv; charset=utf-8")
                .header("Content-Disposition", "attachment; filename=cases.csv")
                .body(header + "\n" + body);
    }

    static String csv(Object value) {
        String s = value == null ? "" : value.toString();
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) s = "'" + s; // spreadsheet formula injection
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
