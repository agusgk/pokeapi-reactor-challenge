package com.betwarrior.trainer.infrastructure.web.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ErrorMessagesTest {

    private static final Pattern MESSAGE_KEY = Pattern.compile("[\"{]((?:error|validation)\\.[a-z0-9.-]+)[\"}]");
    private static final Pattern SENTENCE = Pattern.compile("\"\\p{Alpha}[^\"\\n]* [^\"\\n]*\"");
    private static final List<Path> EXCEPTIONS_SHOWN_TO_CLIENTS = List.of(
            Path.of("src/main/java/com/betwarrior/trainer/domain/exception"),
            Path.of("src/main/java/com/betwarrior/trainer/application/exception"));

    @Test
    void everyMessageUsedInTheCodeExists() {
        assertThat(bundle().stringPropertyNames()).containsAll(keysUsedInTheCode());
    }

    @Test
    void theBundleHasNoMessagesThatAreNeverUsed() {
        Set<String> errorMessages = bundle().stringPropertyNames().stream()
                .filter(key -> key.startsWith("error.") || key.startsWith("validation."))
                .collect(Collectors.toSet());

        assertThat(keysUsedInTheCode()).containsAll(errorMessages);
    }

    @Test
    void exceptionsShownToClientsCarryKeysInsteadOfText() {
        Set<String> sentences = EXCEPTIONS_SHOWN_TO_CLIENTS.stream()
                .flatMap(ErrorMessagesTest::javaFilesIn)
                .flatMap(source -> matches(SENTENCE, source, 0))
                .collect(Collectors.toSet());

        assertThat(sentences).isEmpty();
    }

    private static Set<String> keysUsedInTheCode() {
        return javaFilesIn(Path.of("src/main/java"))
                .flatMap(source -> matches(MESSAGE_KEY, source, 1))
                .collect(Collectors.toSet());
    }

    private static Stream<Path> javaFilesIn(Path directory) {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(path -> path.toString().endsWith(".java")).toList().stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Stream<String> matches(Pattern pattern, Path source, int group) {
        try {
            return pattern.matcher(Files.readString(source)).results().map(match -> match.group(group));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Properties bundle() {
        Properties properties = new Properties();
        try (InputStream messages = ErrorMessagesTest.class.getResourceAsStream("/messages.properties")) {
            assertThat(messages).as("messages.properties").isNotNull();
            properties.load(messages);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties;
    }
}
