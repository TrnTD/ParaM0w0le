package com.trntd.param0w0le.ui.findings.export;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.Finding;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Cac dang file xuat ra. Ghi dan ra dia, khong dung ca file trong bo nho. */
public enum ExportFormat {
    HTML("Report with evidence (HTML)", "html", HtmlReport::write),
    JSON("Data with evidence (JSON)", "json", JsonExport::write),
    CSV("Table for a spreadsheet (CSV)", "csv", CsvExport::write);

    interface Body { void write(Writer to, List<Finding> all, ScanEngine engine) throws IOException; }

    public final String label;
    public final String extension;
    private final Body body;

    ExportFormat(String label, String extension, Body body) {
        this.label = label;
        this.extension = extension;
        this.body = body;
    }

    public void save(Path file, List<Finding> all, ScanEngine engine) throws IOException {
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            body.write(w, all, engine);
        }
    }
}
