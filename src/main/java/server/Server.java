//многопоточный сервер
// без ошибок завершаются закрытые клиенты,
// счетчики клиентов отрабатывают,
// нельзя подключиться больше чем указано

package server;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class Server {
    private static final int MAX_CLIENTS = 25;
    private static final AtomicInteger clientCounter = new AtomicInteger(0);
    private static final Map<String, PrintWriter> clientsMap = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        int port = settingsReader();
        //объявляем сокет сервера
        ServerSocket ss = null;
        try {
            //создаем сокет сервера
            ss = new ServerSocket(port);
            ServerSocket serverSocket = ss;
            System.out.println("Server is started on port: " + port);
            //поток для наблюдения за консолью сервера, ввода сообщений и выхода по команде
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
                    //запись в файл
                    logWriter("server", command);
                    //вывод сообщения сервера всем пользователям
                    for (PrintWriter writer : clientsMap.values()) {
                        writer.println("Server: " + command);

                    }
                }
            });
            consoleWatcher.setDaemon(true);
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
                        break;   // выходим из while, main идёт в finally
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
            while (true) {
                clientName = inPut.readLine();
                if (clientName == null) {
                    break; //клиент разорвал соединение
                }
                if (clientsMap.putIfAbsent(clientName, outPut) != null) {
                    outPut.println("Name is already in use");
                } else {
                    outPut.println("Welcome, " + clientName);
                    for (Map.Entry<String, PrintWriter> entry : clientsMap.entrySet()) {
                        if (!entry.getKey().equals(clientName)) {
                            entry.getValue().println(clientName + " join");
                        }
                    }
                    System.out.println("Client registered: " + clientName);
                    break;
                }
            }
            while (true) {
                //считываем введенную в клиенте строку
                String line = inPut.readLine();
                //выходим из клиента если 'exit'
                if (line == null || line.equals("exit")) {
                    break;
                }
                //записываем в файл
                logWriter(clientName, line);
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

    static synchronized void logWriter(String logName, String message) {
        File logFile = new File("./public", "fileServers.log");
        try (FileWriter writer = new FileWriter(logFile, StandardCharsets.UTF_8, true)) {
            writer.write(LocalDateTime.now() + " | " + logName + ": " + message + " " + "\n");
            writer.flush();
        } catch (IOException ex) {
            System.out.println(ex.getMessage());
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
}