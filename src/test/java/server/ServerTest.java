package server;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

class ServerTest {

    @Test
    void logWriter_appendsLine() throws Exception {
        Path log = Path.of("./src/main/java/Server", "file.log");
        Files.deleteIfExists(log);

        Server.logWriter("Tester", "hello");

        String content = Files.readString(log);
        assertTrue(content.contains("Tester: hello"));
    }
}