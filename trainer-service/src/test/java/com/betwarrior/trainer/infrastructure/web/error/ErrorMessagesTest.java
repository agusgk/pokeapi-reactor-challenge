package com.betwarrior.trainer.infrastructure.web.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ErrorMessagesTest {

    private static final Pattern MESSAGE_KEY = Pattern.compile("[\"{]((?:error|validation)\\.[a-z0-9.-]+)[\"}]");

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

    private static Set<String> keysUsedInTheCode() {
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java"))) {
            return sources.filter(path -> path.toString().endsWith(".java"))
                    .flatMap(ErrorMessagesTest::errorKeysIn)
                    .collect(Collectors.toSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Stream<String> errorKeysIn(Path source) {
        try {
            Matcher keys = MESSAGE_KEY.matcher(Files.readString(source));
            return keys.results().map(key -> key.group(1));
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
