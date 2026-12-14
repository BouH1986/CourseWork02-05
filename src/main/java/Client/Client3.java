//клиент

package Client;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Client3 {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter your name: ");
        String clientName = scanner.nextLine();
        int port = settingsReader();
        Socket clientSocket = null;
        PrintWriter outPut = null;
        BufferedReader inPut = null;
        try {
            clientSocket = new Socket("localhost", port);
            outPut = new PrintWriter(clientSocket.getOutputStream(), true, StandardCharsets.UTF_8);
            inPut = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));
            outPut.println(clientName);
            BufferedReader finalInPut = inPut;
            Thread readerThread = new Thread(() -> {
                try {
                    String message;
                    while ((message = finalInPut.readLine()) != null) {
                        System.out.println(message);
                        if (message.equals("More clients")) {
                            //нас не впустили — жить этому клиенту больше негде
                            System.exit(0);
                        }
                    }
                    //readLine() вернул null — сервер закрыл соединение
                    System.out.println("Server closed connection");
                } catch (IOException e) {
                    System.out.println("Connection lost: " + e.getMessage());
                }
            });
            readerThread.setDaemon(true);
            readerThread.start();
            while (true) {
                String str = scanner.nextLine();
                if (str.equals("exit")) {
                    outPut.println("exit");
                    break;
                }
                outPut.println(str);
            }
        } catch (IOException e) {
            System.err.println("Client NOT started on port: " + port + ". Error: " + e.getMessage());
        } finally {
            if (outPut != null) {
                outPut.close();
            }
            if (inPut != null) {
                try {
                    inPut.close();
                } catch (IOException e) {
                    System.err.println("Error with close buffer: " + e.getMessage());
                }
            }
            if (clientSocket != null) {
                try {
                    clientSocket.close();
                } catch (IOException e) {
                    System.err.println("Socket NOT closed: " + e.getMessage());
                }
            }
        }
    }

    private static int settingsReader() {
        File settingsFile = new File("./src/main/java/Server", "settings.json");
        int port = 0;
        JSONParser parser3 = new JSONParser();
        try {
            Object obj = parser3.parse(new FileReader(settingsFile));
            JSONObject jsonObject = (JSONObject) obj;
            port = Integer.parseInt((String) jsonObject.get("port"));
        } catch (IOException | ParseException ex) {
            System.out.println(ex.getMessage());
        }
        return port;
    }
}

