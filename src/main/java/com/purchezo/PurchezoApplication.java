package com.purchezo;

import com.purchezo.store.DataStore;
import com.purchezo.web.ApiHandler;
import com.purchezo.web.StaticHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * Purchezo E-Commerce Java Server entry point.
 */
public class PurchezoApplication {

    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) {
        int port = resolvePort(args);

        try {
            DataStore store = DataStore.getInstance();
            String staticDir = resolveStaticDir();

            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/api", new ApiHandler());
            server.createContext("/", new StaticHandler(staticDir));
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.start();

            printBanner(port, staticDir);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n[Purchezo] Saving store state and shutting down...");
                store.saveToFile();
                server.stop(1);
                System.out.println("[Purchezo] Shutdown complete.");
            }));
        } catch (IOException e) {
            System.err.println("[Purchezo] Fatal error starting HTTP server on port " + port + ": " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static int resolvePort(String[] args) {
        if (args.length > 0) {
            try { return Integer.parseInt(args[0]); } catch (NumberFormatException ignored) {}
        }
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            try { return Integer.parseInt(envPort.trim()); } catch (NumberFormatException ignored) {}
        }
        return DEFAULT_PORT;
    }

    private static String resolveStaticDir() {
        String[] candidates = {
                "src/main/resources/static",
                "static",
                "resources/static"
        };
        for (String c : candidates) {
            if (new File(c).isDirectory()) return c;
        }
        return "src/main/resources/static";
    }

    private static void printBanner(int port, String staticDir) {
        System.out.println("===================================================================");
        System.out.println("   PURCHEZO  |  Shop the Flow  |  Java E-Commerce Platform");
        System.out.println("===================================================================");
        System.out.println("  Backend Runtime : Java " + System.getProperty("java.version") + " (Virtual Threads)");
        System.out.println("  Website URL     : http://localhost:" + port);
        System.out.println("  Health Check    : http://localhost:" + port + "/api/health");
        System.out.println("  Products API    : http://localhost:" + port + "/api/products");
        System.out.println("  Static Root     : " + new File(staticDir).getAbsolutePath());
        System.out.println("  Database File   : " + new File("data/purchezo_db.json").getAbsolutePath());
        System.out.println("===================================================================");
    }
}
