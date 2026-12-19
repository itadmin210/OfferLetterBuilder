package com.frankholdings.documentbuilder.offerletter;

import java.io.IOException;
import java.nio.file.Path;

public interface PdfConverter {
    void convert(Path docx, Path pdf) throws IOException;
}
