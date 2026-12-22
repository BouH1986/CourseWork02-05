package Client;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ClientTest {

    @Test
    void settingsReader_readsPort() throws Exception {
        Path file = Path.of("./src/main/java/Server", "settings.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{\"port\": 7777}");

        assertEquals(7777, Client.settingsReader());
    }
}