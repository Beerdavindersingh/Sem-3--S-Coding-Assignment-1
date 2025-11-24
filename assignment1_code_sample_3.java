import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.net.URL;
import java.net.HttpURLConnection;
import java.sql.*;
import java.util.Scanner;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import javax.net.ssl.HttpsURLConnection;

public class VulnerableApp {

    // Use environment variables for credentials. Default to a less-privileged account (app_user).
    private static final String DB_URL = System.getenv().getOrDefault("DB_URL", "jdbc:mysql://mydatabase.com/mydb");
    private static final String DB_USER = System.getenv().getOrDefault("DB_USER", "app_user"); // avoid 'admin' as default
    private static final String DB_PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "");

    // Basic validation for incoming data: allow common printable characters and limit length
    private static final Pattern ALLOWED_DATA = Pattern.compile("^[\\p{Alnum}\\p{Punct}\\s]{0,2000}$");
    private static final int MAX_DATA_LENGTH = 2000;

    public static String getUserInput() {
        // Ensure Scanner is closed properly
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Enter your name: ");
            String name = scanner.nextLine().trim();
            // Basic validation for name (letters, spaces, hyphens, apostrophes)
            if (!isValidName(name)) {
                System.out.println("Invalid name format. Using empty name instead.");
                return "";
            }
            return name;
        } catch (Exception e) {
            // Generic message to avoid leaking internal state
            System.out.println("Error reading input.");
            return "";
        }
    }

    private static boolean isValidName(String name) {
        if (name == null || name.isEmpty()) return false;
        return name.matches("^[A-Za-z \\-']{1,100}$");
    }

    public static void sendEmail(String to, String subject, String body) {
        // Kept simple and safe: do not build shell commands from strings
        // For production, use a dedicated email library/service (e.g., JavaMail, SendGrid)
        System.out.println("Email sending skipped in this demo. Use JavaMail or a secure provider in production.");
    }

    public static String getData() {
        StringBuilder result = new StringBuilder();
        // Use HTTPS instead of HTTP to protect data in transit
        try {
            URL url = new URL("https://insecure-api.com/get-data"); // switched to HTTPS
            HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            try (InputStream inputStream = conn.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
            }
        } catch (Exception e) {
            System.out.println("Error fetching data.");
        }
        return result.toString();
    }

    public static void saveToDb(String data) {
        // Validate data before saving (prevents storing or acting on malformed/unexpected content)
        if (data == null) {
            System.out.println("No data to save.");
            return;
        }
        if (data.length() > MAX_DATA_LENGTH) {
            System.out.println("Data too large to save.");
            return;
        }
        Matcher m = ALLOWED_DATA.matcher(data);
        if (!m.matches()) {
            System.out.println("Data contains disallowed characters; refusing to save.");
            return;
        }

        String sql = "INSERT INTO mytable (column1, column2) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, data);
            ps.setString(2, "Another Value");
            ps.executeUpdate();
            System.out.println("Data saved to database.");

        } catch (SQLException e) {
            System.out.println("Database error.");
        }
    }

    public static void main(String[] args) {
        String userInput = getUserInput();   // Scanner is closed by try-with-resources
        String data = getData();            // Now fetched over HTTPS
        saveToDb(data);                     // Data validated + parameterized query used
        sendEmail("admin@example.com", "User Input", userInput); // Placeholder; use real email service in prod
    }
}
