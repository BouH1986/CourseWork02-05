package Server;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.jupiter.api.Assertions.*;

class ServerTest {

    @Test
    void parsePort_defaultsAndBounds() {
        assertEquals(8090, Server.parsePort(""));        // пусто → дефолт
        assertEquals(8090, Server.parsePort("abc"));     // не число → дефолт
        assertEquals(8090, Server.parsePort("0"));       // вне диапазона
        assertEquals(8090, Server.parsePort("70000"));   // вне диапазона
        assertEquals(9090, Server.parsePort(" 9090 ")); // пробелы отрезаются
    }

    @Test
    void logWriter_appendsLine() throws Exception {
        Path log = Path.of("./src/main/java/Server", "file.log");
        Files.deleteIfExists(log);

        Server.logWriter("Tester", "hello");

        String content = Files.readString(log);
        assertTrue(content.contains("Tester: hello"));
    }
}