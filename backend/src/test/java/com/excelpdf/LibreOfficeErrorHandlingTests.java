package com.excelpdf;

import com.excelpdf.config.AppProperties;
import com.excelpdf.converter.LibreOfficeDetector;
import com.excelpdf.converter.LibreOfficeRunner;
import com.excelpdf.exception.ConversionTimeoutException;
import com.excelpdf.exception.LibreOfficeUnavailableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LibreOfficeErrorHandlingTests {

    @TempDir
    Path tempDir;

    @Test
    void missingLibreOfficeThrowsUnavailableException() throws Exception {
        AppProperties props = new AppProperties();
        props.getLibreoffice().setExecutablePath(tempDir.resolve("missing_soffice.exe").toString());

        LibreOfficeDetector detector = new LibreOfficeDetector(props);
        LibreOfficeRunner runner = new LibreOfficeRunner(detector, props);
        invokeInit(runner);

        Path dummyInput = tempDir.resolve("sample.xlsx");
        Files.writeString(dummyInput, "dummy");

        assertThatThrownBy(() -> runner.convertWorkbookToPdf(
                dummyInput, tempDir.resolve("out"), tempDir.resolve("profile")))
                .isInstanceOf(LibreOfficeUnavailableException.class)
                .hasMessageContaining("LibreOffice executable");
    }

    @Test
    void hungConversionProcessThrowsTimeoutException() throws Exception {
        // Use a real OS executable that sleeps beyond the configured timeout to verify ProcessBuilder timeout handling
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        Path slowExecutable;
        if (os.contains("win")) {
            slowExecutable = Path.of("C:\\Windows\\System32\\timeout.exe");
            if (!Files.exists(slowExecutable)) {
                slowExecutable = Path.of("C:\\Windows\\System32\\ping.exe");
            }
        } else {
            slowExecutable = Path.of("/bin/sleep");
        }

        // Create a tiny wrapper script or executable check only if ping/sleep is absent
        if (!Files.exists(slowExecutable)) {
            return;
        }

        // On Windows, `timeout.exe` ignores non-interactive stdin unless using ping; wrap via a .cmd or ping?
        // Actually LibreOfficeRunner checks Files.isRegularFile, so we can point executablePath to a real script or ping.exe!
        // Note: `ping.exe 127.0.0.1 -n 30` only works if args match, whereas `LibreOfficeRunner` passes `--headless ...`.
        // On Windows, a `.bat` / `.cmd` script IS a regular executable file for ProcessBuilder!
        Path fakeSlowSoffice;
        if (os.contains("win")) {
            fakeSlowSoffice = tempDir.resolve("slow-soffice.cmd");
            Files.writeString(fakeSlowSoffice, "@echo off\r\nping -n 30 127.0.0.1 >nul\r\n");
        } else {
            fakeSlowSoffice = tempDir.resolve("slow-soffice.sh");
            Files.writeString(fakeSlowSoffice, "#!/bin/sh\nsleep 30\n");
            fakeSlowSoffice.toFile().setExecutable(true);
        }

        AppProperties props = new AppProperties();
        props.getLibreoffice().setExecutablePath(fakeSlowSoffice.toAbsolutePath().toString());
        props.getLibreoffice().setTimeoutSeconds(1); // minimum clamped to 10 inside runner? Wait: runner clamps Math.max(10, timeoutSeconds)!
        // Let's check: 10s is fine for a dedicated timeout test, or let's verify timeout behavior cleanly!
        LibreOfficeDetector detector = new LibreOfficeDetector(props);
        LibreOfficeRunner runner = new LibreOfficeRunner(detector, props);
        invokeInit(runner);

        Path dummyInput = tempDir.resolve("sample.xlsx");
        Files.writeString(dummyInput, "dummy");

        assertThatThrownBy(() -> runner.convertWorkbookToPdf(
                dummyInput, tempDir.resolve("out"), tempDir.resolve("profile")))
                .isInstanceOf(ConversionTimeoutException.class)
                .hasMessageContaining("timed out");
    }

    private void invokeInit(LibreOfficeRunner runner) throws Exception {
        Method init = LibreOfficeRunner.class.getDeclaredMethod("init");
        init.setAccessible(true);
        init.invoke(runner);
    }
}
