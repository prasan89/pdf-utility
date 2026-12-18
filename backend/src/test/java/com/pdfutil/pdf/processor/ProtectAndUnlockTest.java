package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingResult;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class ProtectAndUnlockTest {

    @TempDir
    Path tempDir;

    @Test
    void protect_thenUnlock_producesReadablePdf() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 2);
        Path protectOut = tempDir.resolve("protect");
        Path unlockOut = tempDir.resolve("unlock");
        Files.createDirectories(protectOut);
        Files.createDirectories(unlockOut);

        // Protect
        ProtectPdfProcessor protect = new ProtectPdfProcessor();
        ProcessingResult protResult = protect.process(
            buildCtx(input, protectOut, "PROTECT"),
            Map.of("userPassword", "test123", "ownerPassword", "owner456"));

        Path protectedFile = protResult.getOutputFiles().get(0);
        assertThat(Files.size(protectedFile)).isGreaterThan(100);

        // Unlock
        UnlockPdfProcessor unlock = new UnlockPdfProcessor();
        ProcessingResult unlockResult = unlock.process(
            buildCtx(protectedFile, unlockOut, "UNLOCK"),
            Map.of("password", "test123"));

        Path unlockedFile = unlockResult.getOutputFiles().get(0);
        try (PDDocument doc = Loader.loadPDF(unlockedFile.toFile())) {
            assertThat(doc.isEncrypted()).isFalse();
            assertThat(doc.getNumberOfPages()).isEqualTo(2);
        }
    }

    @Test
    void unlock_withWrongPassword_throwsProcessingException() throws Exception {
        Path input = createProtectedPdf(tempDir, "protected.pdf", "correctpass");
        Path unlockOut = tempDir.resolve("unlock");
        Files.createDirectories(unlockOut);

        assertThatThrownBy(() -> {
            UnlockPdfProcessor unlock = new UnlockPdfProcessor();
            unlock.process(buildCtx(input, unlockOut, "UNLOCK"), Map.of("password", "wrongpass"));
        }).isInstanceOf(com.pdfutil.pdf.processing.ProcessingException.class);
    }

    private static Path createTestPdf(Path dir, String filename, int pageCount) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < pageCount; i++) doc.addPage(new PDPage());
            Path path = dir.resolve(filename);
            doc.save(path.toFile());
            return path;
        }
    }

    private static Path createProtectedPdf(Path dir, String filename, String password) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            doc.addPage(new PDPage());
            AccessPermission ap = new AccessPermission();
            StandardProtectionPolicy policy = new StandardProtectionPolicy(password + "_owner", password, ap);
            policy.setEncryptionKeyLength(256);
            doc.protect(policy);
            Path path = dir.resolve(filename);
            doc.save(path.toFile());
            return path;
        }
    }

    private static ProcessingContext buildCtx(Path input, Path outputDir, String op) {
        return ProcessingContext.builder()
            .jobId(UUID.randomUUID()).correlationId(UUID.randomUUID()).userId(UUID.randomUUID())
            .operation(op).inputPaths(List.of(input)).outputDirectory(outputDir)
            .maxProcessingTimeSeconds(60).build();
    }
}
