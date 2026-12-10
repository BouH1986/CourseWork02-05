//многопоточный сервер
// без ошибок завершаются закрытые клиенты,
// счетчики клиентов отрабатывают,
// нельзя подключиться больше чем указано

package Server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class Server {
    private static final int MAX_CLIENTS = 2;
    private static AtomicInteger clientCounter = new AtomicInteger(0);
    private static ConcurrentHashMap<String, PrintWriter> clientsMap = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        //имя порта
        int port = 8090;
        //объявляем сокет сервера
        ServerSocket ss = null;
        try {
            //создаем сокет сервера
            ss = new ServerSocket(port);
            ServerSocket serverSocket = ss;
            System.out.println("Server is started on port: " + port);
            //поток для наблюдения за консолью сервера и выхода по команде
            Thread consoleWatcher = new Thread(() -> {
                Scanner scanner = new Scanner(System.in);
                while (true) {
                    String command = scanner.nextLine();
                    if (command.equalsIgnoreCase("exit")) {
                        try {
                            serverSocket.close();   // accept() в main сейчас проснётся с исключением
                        } catch (IOException e) {
                            System.err.println("Error closing server socket: " + e.getMessage());
                        }
                        break;
                    }
                    for (PrintWriter writer : clientsMap.values()) {
                        writer.println("Server: " + command);
                    }
                }
            });
            consoleWatcher.start();
            //цикл для сервера
            while (true) {
                //try для остановки сервера по команде exit
                try {
                    //объявляем и создаем сокет клиента
                    Socket clientSocket = serverSocket.accept();
                    if (clientCounter.get() < MAX_CLIENTS) {
                        System.out.println("Client connected: " + clientSocket.getInetAddress()
                                + ", port: " + clientSocket.getPort());
                        clientCounter.incrementAndGet();
                        Thread thread = new Thread(() -> {
                            handleClient(clientSocket);
                        });
                        thread.setDaemon(true);
                        thread.start();
                    } else {
                        PrintWriter outPut;
                        try {
                            outPut = new PrintWriter(clientSocket.getOutputStream(), true, StandardCharsets.UTF_8);
                            outPut.println("More clients");
                            outPut.close();
                            clientSocket.close();
                        } catch (IOException e) {
                            System.out.println("Failed to close rejected socket: " + e.getMessage());
                        }
                    }
                } catch (IOException e) {
                    if (serverSocket.isClosed()) {
                        System.out.println("Server stopped by command 'exit'");
                        break;   // выходим из while → main идёт в finally → всё чисто
                    }
                    System.err.println("Accept error: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Server NOT started on port: " + port + ". Error: " + e.getMessage());
        } finally {
            //закрываем сокет сервера, когда он завершается
            if (ss != null) {
                try {
                    ss.close();
                } catch (IOException e) {
                    System.err.println("Server socket NOT closed: " + e.getMessage());
                }
            }
        }
    }

    private static void handleClient(Socket clientSocket) {
        //объявляем писателя в консоль клиента
        PrintWriter outPut = null;
        //буфер для чтения от клиента
        BufferedReader inPut = null;
        //пишем в консоль клиенту
        String clientName = null;
        try {
            outPut = new PrintWriter(clientSocket.getOutputStream(), true, StandardCharsets.UTF_8);
            //читаем из консоли клиента
            inPut = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));
            //цикл для клиента
            clientName = inPut.readLine();
            if (clientName != null) {
                clientsMap.put(clientName, outPut);
                for (Map.Entry<String, PrintWriter> entry : clientsMap.entrySet()) {
                    if (!entry.getKey().equals(clientName)) {
                        entry.getValue().println(clientName + " join");
                    }
                }
                System.out.println("Client registered: " + clientName);
            }
            while (true) {
                //считываем введенную в клиенте строку
                String line = inPut.readLine();
                //выходим из клиента если 'exit'
                if (line == null || line.equals("exit")) {
                    break;
                }
                //печатаем себе в консоль, что ввел клиент
                System.out.println(clientName + " ask: " + line);
                //печатаем в консоль
                for (Map.Entry<String, PrintWriter> entry : clientsMap.entrySet()) {
                    if (!entry.getKey().equals(clientName)) {
                        entry.getValue().println(clientName + " ask: " + line);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error with client: " + e.getMessage());
        } finally {
            //закрываем PrintWriter, который пишет в консоль клиента
            if (outPut != null) {
                outPut.close();
            }
            //закрываем BufferedReader, который читает из консоли клиента
            if (inPut != null) {
                try {
                    inPut.close();
                } catch (IOException e) {
                    System.err.println("Error with close buffer: " + e.getMessage());
                }
            }
            //закрываем сокет клиента
            if (clientSocket != null) {
                try {
                    clientSocket.close();
                    System.out.println("Client disconnected");
                } catch (IOException e) {
                    System.err.println("Client socket NOT closed: " + e.getMessage());
                } finally {
                    clientCounter.decrementAndGet();
                    if (clientName != null) {
                        for (Map.Entry<String, PrintWriter> entry : clientsMap.entrySet()) {
                            if (!entry.getKey().equals(clientName)) {
                                entry.getValue().println(clientName + " left");
                            }
                        }
                        clientsMap.remove(clientName);
                    }
                }
            }
        }
    }
}
