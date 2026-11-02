package votingSystem;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VotingServer {

    private static final int PORT = 8080;
    private static final List<Candidate> candidates = new ArrayList<>();
    private static final Map<String, Voter> voters = new HashMap<>();
    private static final List<String> departments = new ArrayList<>();

    static {
        // Pre-populate with default departments
        departments.add("Computer Science");
        departments.add("Information Technology");
        departments.add("Graphic Design");
    }

    public static void main(String[] args) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            
            // Set up context handlers
            server.createContext("/", new StaticFileHandler());
            server.createContext("/api", new ApiHandler());
            
            // Use multi-threaded executor
            server.setExecutor(Executors.newFixedThreadPool(10));
            
            System.out.println("🚀 Voting System Server started on http://localhost:" + PORT);
            server.start();
        } catch (IOException e) {
            System.err.println("❌ Failed to start server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // --- Data Models ---

    static class Candidate {
        String id;
        String name;
        String party;
        String department;
        int votes;

        public Candidate(String id, String name, String party, String department) {
            this.id = id;
            this.name = name;
            this.party = party;
            this.department = department;
            this.votes = 0;
        }

        public String toJson() {
            return String.format("{\"id\":\"%s\",\"name\":\"%s\",\"party\":\"%s\",\"department\":\"%s\",\"votes\":%d}",
                    escapeJson(id), escapeJson(name), escapeJson(party), escapeJson(department), votes);
        }
    }

    static class Voter {
        String username;
        String password;
        String displayName;
        String department;
        boolean voted;
        String votedForId;

        public Voter(String username, String password, String displayName, String department) {
            this.username = username;
            this.password = password;
            this.displayName = displayName;
            this.department = department;
            this.voted = false;
            this.votedForId = null;
        }

        public String toJson() {
            return String.format("{\"username\":\"%s\",\"displayName\":\"%s\",\"department\":\"%s\",\"voted\":%b,\"votedForId\":%s}",
                    escapeJson(username), escapeJson(displayName), escapeJson(department), voted,
                    votedForId == null ? "null" : "\"" + escapeJson(votedForId) + "\"");
        }
    }

    // --- Handlers ---

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }

            File baseDir = new File("src/votingSystem/resources/web").getAbsoluteFile();
            File file = new File(baseDir, path).getAbsoluteFile();

            // Safety check for directory traversal
            if (!file.getPath().startsWith(baseDir.getPath()) || !file.exists() || file.isDirectory()) {
                String errorMsg = "404 Not Found";
                exchange.sendResponseHeaders(404, errorMsg.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(errorMsg.getBytes());
                }
                return;
            }

            String contentType = "text/plain";
            if (path.endsWith(".html")) contentType = "text/html; charset=utf-8";
            else if (path.endsWith(".css")) contentType = "text/css; charset=utf-8";
            else if (path.endsWith(".js")) contentType = "application/javascript; charset=utf-8";
            else if (path.endsWith(".png")) contentType = "image/png";
            else if (path.endsWith(".jpg") || path.endsWith(".jpeg")) contentType = "image/jpeg";
            else if (path.endsWith(".ico")) contentType = "image/x-icon";

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, file.length());
            try (InputStream is = new FileInputStream(file); OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
            }
        }
    }

    static class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Enable CORS
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();.
            String method = exchange.getRequestMethod();

            try {
                if (path.equals("/api/candidates") && method.equalsIgnoreCase("GET")) {
                    handleGetCandidates(exchange);
                } else if (path.equals("/api/departments") && method.equalsIgnoreCase("GET")) {
                    handleGetDepartments(exchange);
                } else if (path.equals("/api/register-department") && method.equalsIgnoreCase("POST")) {
                    handleRegisterDepartment(exchange);
                } else if (path.equals("/api/register-candidate") && method.equalsIgnoreCase("POST")) {
                    handleRegisterCandidate(exchange);
                } else if (path.equals("/api/register-voter") && method.equalsIgnoreCase("POST")) {
                    handleRegisterVoter(exchange);
                } else if (path.equals("/api/login") && method.equalsIgnoreCase("POST")) {
                    handleLogin(exchange);
                } else if (path.equals("/api/vote") && method.equalsIgnoreCase("POST")) {
                    handleVote(exchange);
                } else if (path.equals("/api/results") && method.equalsIgnoreCase("GET")) {
                    handleGetResults(exchange);
                } else {
                    sendJsonResponse(exchange, 404, "{\"error\":\"Not Found\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }

        private void handleGetCandidates(HttpExchange exchange) throws IOException {
            synchronized (candidates) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < candidates.size(); i++) {
                    sb.append(candidates.get(i).toJson());
                    if (i < candidates.size() - 1) sb.append(",");
                }
                sb.append("]");
                sendJsonResponse(exchange, 200, sb.toString());
            }
        }

        private void handleGetDepartments(HttpExchange exchange) throws IOException {
            synchronized (departments) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < departments.size(); i++) {
                    sb.append("\"").append(escapeJson(departments.get(i))).append("\"");
                    if (i < departments.size() - 1) sb.append(",");
                }
                sb.append("]");
                sendJsonResponse(exchange, 200, sb.toString());
            }
        }

        private void handleRegisterDepartment(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String name = getJsonStringField(body, "name").trim();

            if (name.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Department name is required\"}");
                return;
            }

            synchronized (departments) {
                for (String dept : departments) {
                    if (dept.equalsIgnoreCase(name)) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Department already exists\"}");
                        return;
                    }
                }
                departments.add(name);
            }
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Department registered successfully\"}");
        }

        private void handleRegisterCandidate(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String id = getJsonStringField(body, "id").trim();
            String name = getJsonStringField(body, "name").trim();
            String party = getJsonStringField(body, "party").trim();
            String department = getJsonStringField(body, "department").trim();

            if (id.isEmpty() || name.isEmpty() || party.isEmpty() || department.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"All fields are required\"}");
                return;
            }

            synchronized (candidates) {
                for (Candidate c : candidates) {
                    if (c.id.equalsIgnoreCase(id)) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Candidate ID already exists\"}");
                        return;
                    }
                }
                candidates.add(new Candidate(id, name, party, department));
            }
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Candidate registered successfully\"}");
        }

        private void handleRegisterVoter(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            String password = getJsonStringField(body, "password").trim();
            String displayName = getJsonStringField(body, "displayName").trim();
            String department = getJsonStringField(body, "department").trim();

            if (username.isEmpty() || password.isEmpty() || displayName.isEmpty() || department.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"All fields are required\"}");
                return;
            }

            synchronized (voters) {
                if (voters.containsKey(username)) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Username already exists\"}");
                    return;
                }
                voters.put(username, new Voter(username, password, displayName, department));
            }
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Voter registered successfully\"}");
        }

        private void handleLogin(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            String password = getJsonStringField(body, "password").trim();

            Voter voter;
            synchronized (voters) {
                voter = voters.get(username);
            }

            if (voter != null && voter.password.equals(password)) {
                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Login successful\",\"voter\":" + voter.toJson() + "}");
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid username or password\"}");
            }
        }

        private void handleVote(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            String candidateId = getJsonStringField(body, "candidateId").trim();

            Voter voter;
            synchronized (voters) {
                voter = voters.get(username);
            }

            if (voter == null) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Voter not logged in or doesn't exist\"}");
                return;
            }

            if (voter.voted) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"You have already voted!\"}");
                return;
            }

            boolean candidateFound = false;
            synchronized (candidates) {
                for (Candidate c : candidates) {
                    if (c.id.equals(candidateId)) {
                        c.votes++;
                        candidateFound = true;
                        break;
                    }
                }
            }

            if (!candidateFound) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid Candidate ID\"}");
                return;
            }

            synchronized (voters) {
                voter.voted = true;
                voter.votedForId = candidateId;
            }

            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Vote recorded successfully!\"}");
        }

        private void handleGetResults(HttpExchange exchange) throws IOException {
            synchronized (candidates) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < candidates.size(); i++) {
                    sb.append(candidates.get(i).toJson());
                    if (i < candidates.size() - 1) sb.append(",");
                }
                sb.append("]");
                sendJsonResponse(exchange, 200, sb.toString());
            }
        }
    }

    // --- Helper Methods ---

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int len;
        while ((len = is.read(buffer)) != -1) {
            bos.write(buffer, 0, len);
        }
        return bos.toString(StandardCharsets.UTF_8.name());
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] responseBytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String getJsonStringField(String json, String field) {
        String pattern = "\"" + field + "\"[\\s]*:[\\s]*\"([^\"]*)\"";
        Matcher matcher = Pattern.compile(pattern).matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }
}
