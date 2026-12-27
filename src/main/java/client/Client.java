//клиент

package client;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        String clientName = "";
        int port = settingsReader();
        Socket clientSocket = null;
        PrintWriter outPut = null;
        BufferedReader inPut = null;
        try {
            clientSocket = new Socket("localhost", port);
            outPut = new PrintWriter(clientSocket.getOutputStream(), true, StandardCharsets.UTF_8);
            inPut = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));
            boolean repeat = true;
            while (repeat) {
                System.out.print("Enter your name: ");
                clientName = scanner.nextLine();
                outPut.println(clientName);
                String serverResponse = inPut.readLine();
                if (serverResponse != null && !"Name is already in use".equals(serverResponse)) {
                    repeat = false;
                }
                System.out.println(serverResponse);
            }
            BufferedReader finalInPut = inPut;
            Thread readerThread = new Thread(() -> {
                try {
                    String message;
                    while ((message = finalInPut.readLine()) != null) {
                        System.out.println(message);
                        if (message.equals("More clients")) {
                            //нас не впустили - выходим
                            System.exit(0);
                        }
                    }
                    //readLine() вернул null — сервер закрыл соединение
                    System.out.println("Server closed connection");
                } catch (IOException e) {
                    System.out.println("Connection lost: " + e.getMessage());
                    System.exit(0);
                }
            });
            readerThread.setDaemon(true);
            readerThread.start();
            while (true) {
                String line = scanner.nextLine();
                if (line.equals("exit")) {
                    outPut.println("exit");
                    break;
                }
                logWriter(clientName, line);
                outPut.println(line);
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

    static int settingsReader() {
        File settingsFile = new File("./public", "settings.json");
        int port = 0;
        JSONParser parser = new JSONParser();
        try {
            Object obj = parser.parse(new FileReader(settingsFile));
            JSONObject jsonObject = (JSONObject) obj;
            port = ((Number) jsonObject.get("port")).intValue();
        } catch (IOException | ParseException ex) {
            System.out.println(ex.getMessage());
        }
        return port;
    }

    static synchronized void logWriter(String logName, String message) {
        File logFile = new File("./public", "fileClients.log");
        try (FileWriter writer = new FileWriter(logFile, StandardCharsets.UTF_8, true)) {
            writer.write(LocalDateTime.now() + " | " + logName + ": " + message + " " + "\n");
            writer.flush();
        } catch (IOException ex) {
            System.out.println(ex.getMessage());
        }
    }
}

