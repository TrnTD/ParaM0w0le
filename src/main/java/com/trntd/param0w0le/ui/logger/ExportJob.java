package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Ghi tung dong ra file tam canh file that, xong het moi doi ten. Dung giua chung thi file cu con nguyen. */
final class ExportJob implements Bulk.Job {

    enum Format {
        CSV("csv"), XML("xml");

        final String extension;

        Format(String extension) { this.extension = extension; }
    }

    private final Format format;
    private final Path to;
    private final Path part;
    private final Writer out;

    ExportJob(Format format, Path to) throws IOException {
        this.format = format;
        this.to = to;
        this.part = Files.createTempFile(to.toAbsolutePath().getParent(), to.getFileName().toString(), ".part");
        this.out = Files.newBufferedWriter(part);
        out.write(format == Format.CSV ? RowText.CSV_HEAD + "\r\n" : ItemsXml.head());
    }

    @Override
    public void each(LoggedRequest r) throws IOException { out.write(format == Format.CSV ? RowText.csv(r) + "\r\n" : ItemsXml.item(r)); }

    @Override
    public void finish() throws IOException {
        if (format == Format.XML) out.write(ItemsXml.FOOT);
        out.close();
        Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public void close() throws IOException {
        out.close();
        Files.deleteIfExists(part);
    }
}
