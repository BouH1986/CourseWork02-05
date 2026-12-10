//клиент

package Client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Client3 {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter your name: ");
        String clientName = scanner.nextLine();
        int port = 8090;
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
}

