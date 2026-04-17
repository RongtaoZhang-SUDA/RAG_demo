package com.suda.ragassistant.knowledge.service;

import java.io.IOException;
import java.nio.file.Path;
import org.apache.tika.exception.TikaException;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;

@Service
public class DocumentTextExtractorService {

    private final Tika tika = new Tika();

    public String extractText(String storedPath) throws IOException {
        try {
            String parsed = tika.parseToString(Path.of(storedPath));
            return normalize(parsed);
        }
        catch (TikaException exception) {
            throw new IOException("Tika parse failed", exception);
        }
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('\u0000', ' ')
                .replace("\r\n", "\n")
                .replaceAll("[\\t\\x0B\\f]+", " ")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }
}
