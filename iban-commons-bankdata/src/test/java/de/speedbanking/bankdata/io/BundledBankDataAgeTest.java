package de.speedbanking.bankdata.io;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

import static java.util.stream.Collectors.toList;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

/**
 * Fails the build once a bundled {@code /bankdata/{CC}.csv} fallback file has not been modified for
 * longer than the number of days given by the {@code bankdata.bundled.maxAgeDays} property in this
 * module's {@code pom.xml}, as a reminder to regenerate it with {@code BundledDataRefreshTool}.
 * <p>
 * The age is taken from the source file's last-modified time. A value of {@code 0} or less (e.g.
 * {@code -Dbankdata.bundled.maxAgeDays=0}) disables the check.
 */
@SuppressWarnings("checkstyle:MethodName")
final class BundledBankDataAgeTest {

    private static final String DIR_PROPERTY     = "de.speedbanking.bankdata.bundled.dir";
    private static final String MAX_AGE_PROPERTY = "de.speedbanking.bankdata.bundled.maxAgeDays";

    @SuppressWarnings("TimeZoneUsage") // compared against file system timestamps, which are absolute instants
    @Test
    void bundledCsvFiles_lastModified_withinMaxAge() throws IOException {
        long maxAgeDays = Long.getLong(MAX_AGE_PROPERTY, 0L);
        assumeThat(maxAgeDays).as("system property %s", MAX_AGE_PROPERTY).isPositive();

        Path dir = Paths.get(System.getProperty(DIR_PROPERTY, "src/main/resources/bankdata"));
        Instant oldestAllowed = Instant.now().minus(Duration.ofDays(maxAgeDays));

        List<Path> csvFiles;
        try (Stream<Path> files = Files.list(dir)) {
            csvFiles = files.filter(p -> p.getFileName().toString().endsWith(".csv")).sorted().collect(toList());
        }
        assertThat(csvFiles).as("bundled CSV files in %s", dir).isNotEmpty();

        List<String> stale = csvFiles.stream()
            .filter(p -> lastModified(p).isBefore(oldestAllowed))
            .map(p -> String.format("%s (%s)", p.getFileName(), lastModified(p)))
            .collect(toList());

        assertThat(stale)
            .as("bundled bank data older than %d days, regenerate with 'mvn test-compile exec:java@refresh-bundled-bankdata'"
                + " or raise bankdata.bundled.maxAgeDays", maxAgeDays)
            .isEmpty();
    }

    /**
     * Returns the last-modified time of the given file.
     *
     * @param file the file
     * @return its last-modified time
     */
    private static Instant lastModified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant();
        } catch (IOException ex) {
            throw new IllegalStateException(String.format("Cannot read last-modified time of %s", file), ex);
        }
    }

}
