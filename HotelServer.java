// HotelServer.java - Main file. Run this to start the server.
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class HotelServer {

    // All rooms in the hotel
    static Room[] rooms = {
        new Room(101, "Single", 1000),
        new Room(102, "Single", 1000),
        new Room(201, "Double", 2000),
        new Room(202, "Double", 2000),
        new Room(301, "Suite",  5000),
        new Room(302, "Suite",  5000)
    };

    // All bookings stored in memory
    static ArrayList<Booking> bookings = new ArrayList<Booking>();
    static int bookingCounter = 1;

    public static void main(String[] args) throws Exception {
        // Create HTTP server on port 8080
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Register routes
        server.createContext("/",          new FrontendHandler());
        server.createContext("/rooms",     new RoomsHandler());
        server.createContext("/book",      new BookHandler());
        server.createContext("/bookings",  new BookingsHandler());
        server.createContext("/bill",      new BillHandler());
        server.createContext("/checkout",  new CheckoutHandler());

        server.start();
        System.out.println("==========================================");
        System.out.println("  The Bennett Suites - Server Started!");
        System.out.println("  Open browser and go to:");
        System.out.println("  http://localhost:8080");
        System.out.println("==========================================");
    }

    // ─── Helper: send JSON response ───────────────────────────────────────────
    static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        byte[] bytes = json.getBytes("UTF-8");
        ex.sendResponseHeaders(code, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.getResponseBody().close();
    }

    // ─── Helper: read POST body ────────────────────────────────────────────────
    static String readBody(HttpExchange ex) throws IOException {
        InputStreamReader isr = new InputStreamReader(ex.getRequestBody(), "UTF-8");
        BufferedReader br = new BufferedReader(isr);
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        return sb.toString();
    }

    // ─── Helper: parse query params (key=value&key=value) ─────────────────────
    static Map<String, String> parseParams(String query) throws Exception {
        Map<String, String> params = new HashMap<String, String>();
        if (query == null || query.isEmpty()) return params;
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2)
                params.put(parts[0], URLDecoder.decode(parts[1], "UTF-8"));
        }
        return params;
    }

    // ─── Handler: Serve index.html ─────────────────────────────────────────────
    static class FrontendHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            // Handle preflight
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                sendJson(ex, 200, "{}"); return;
            }
            // Read and serve index.html from same folder
            File file = new File("index.html");
            if (!file.exists()) {
                String msg = "index.html not found. Put it in the same folder as HotelServer.java";
                ex.sendResponseHeaders(404, msg.length());
                ex.getResponseBody().write(msg.getBytes());
                ex.getResponseBody().close();
                return;
            }
            ex.getResponseHeaders().add("Content-Type", "text/html");
            byte[] bytes = new FileInputStream(file).readAllBytes();
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.getResponseBody().close();
        }
    }

    // ─── Handler: GET /rooms — return all rooms as JSON ───────────────────────
    static class RoomsHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { sendJson(ex, 200, "{}"); return; }
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < rooms.length; i++) {
                json.append(rooms[i].toJson());
                if (i < rooms.length - 1) json.append(",");
            }
            json.append("]");
            sendJson(ex, 200, json.toString());
        }
    }

    // ─── Handler: POST /book — book a room ────────────────────────────────────
    static class BookHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { sendJson(ex, 200, "{}"); return; }
            try {
                String body = readBody(ex);
                Map<String, String> params = parseParams(body);

                String name     = params.get("guestName");
                String phone    = params.get("phone");
                String roomType = params.get("roomType");
                int days        = Integer.parseInt(params.get("days"));

                // Validate phone
                if (phone == null || phone.length() != 10) {
                    sendJson(ex, 400, "{\"error\":\"Phone must be 10 digits\"}"); return;
                }

                // Find available room
                Room selected = null;
                for (Room r : rooms) {
                    if (r.roomType.equals(roomType) && !r.isBooked) {
                        selected = r; break;
                    }
                }
                if (selected == null) {
                    sendJson(ex, 400, "{\"error\":\"No " + roomType + " rooms available\"}"); return;
                }

                // Create booking
                selected.isBooked = true;
                Booking b = new Booking(bookingCounter++, name, phone,
                                        roomType, selected.roomNumber, days, selected.pricePerNight);
                bookings.add(b);

                System.out.println("[NEW BOOKING] ID:" + b.bookingId + " Guest:" + name + " Room:" + selected.roomNumber);
                sendJson(ex, 200, "{\"success\":true,\"bookingId\":" + b.bookingId +
                                  ",\"roomNumber\":" + selected.roomNumber +
                                  ",\"totalBill\":" + b.totalBill + "}");
            } catch (Exception e) {
                sendJson(ex, 400, "{\"error\":\"Invalid input\"}");
            }
        }
    }

    // ─── Handler: GET /bookings — return all bookings as JSON ─────────────────
    static class BookingsHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { sendJson(ex, 200, "{}"); return; }
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < bookings.size(); i++) {
                json.append(bookings.get(i).toJson());
                if (i < bookings.size() - 1) json.append(",");
            }
            json.append("]");
            sendJson(ex, 200, json.toString());
        }
    }

    // ─── Handler: GET /bill?bookingId=X ───────────────────────────────────────
    static class BillHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { sendJson(ex, 200, "{}"); return; }
            try {
                String query = ex.getRequestURI().getQuery();
                Map<String, String> params = parseParams(query);
                int id = Integer.parseInt(params.get("bookingId"));

                for (Booking b : bookings) {
                    if (b.bookingId == id) {
                        sendJson(ex, 200, b.toJson()); return;
                    }
                }
                sendJson(ex, 404, "{\"error\":\"Booking not found\"}");
            } catch (Exception e) {
                sendJson(ex, 400, "{\"error\":\"Invalid booking ID\"}");
            }
        }
    }

    // ─── Handler: POST /checkout?bookingId=X ──────────────────────────────────
    static class CheckoutHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { sendJson(ex, 200, "{}"); return; }
            try {
                String query = ex.getRequestURI().getQuery();
                Map<String, String> params = parseParams(query);
                int id = Integer.parseInt(params.get("bookingId"));

                Booking toRemove = null;
                for (Booking b : bookings) {
                    if (b.bookingId == id) { toRemove = b; break; }
                }
                if (toRemove == null) {
                    sendJson(ex, 404, "{\"error\":\"Booking not found\"}"); return;
                }

                // Free the room
                for (Room r : rooms) {
                    if (r.roomNumber == toRemove.roomNumber) { r.isBooked = false; break; }
                }
                bookings.remove(toRemove);
                System.out.println("[CHECKOUT] BookingID:" + id + " Room freed.");
                sendJson(ex, 200, "{\"success\":true,\"message\":\"Checkout successful\"}");
            } catch (Exception e) {
                sendJson(ex, 400, "{\"error\":\"Invalid booking ID\"}");
            }
        }
    }
}
