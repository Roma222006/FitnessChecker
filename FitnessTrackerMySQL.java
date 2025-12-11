import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class FitnessTrackerMySQL {

    // JDBC connection details
    static final String URL = "jdbc:mysql://localhost:3306/fitnessdb";
    static final String USER = "root"; // change to your MySQL username
    static final String PASS = "Roma2006#"; // change to your MySQL password

    public static void main(String[] args) {
        FitnessTrackerMySQL app = new FitnessTrackerMySQL();
        app.runMenu();
    }

    private void runMenu() {
        Scanner sc = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n=== Personalized Fitness Tracker (MySQL) ===");
            System.out.println("1. Add workout entry");
            System.out.println("2. View all entries");
            System.out.println("3. Generate weekly report");
            System.out.println("4. Exit");
            System.out.print("Choose option: ");

            switch (sc.nextLine()) {
                case "1": addEntry(sc); break;
                case "2": viewEntries(); break;
                case "3": generateWeeklyReport(sc); break;
                case "4": running = false; break;
                default: System.out.println("Invalid option.");
            }
        }

        sc.close();
        System.out.println("Goodbye!");
    }

    // --------------------------------------------------------
    // Add workout entry
    // --------------------------------------------------------
    private void addEntry(Scanner sc) {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {

            System.out.print("Enter date (yyyy-mm-dd) or press enter for today: ");
            String dateStr = sc.nextLine().trim();
            LocalDate date = dateStr.isEmpty() ? LocalDate.now() : LocalDate.parse(dateStr);

            System.out.print("Activity: ");
            String activity = sc.nextLine();

            System.out.print("Duration (minutes): ");
            int duration = Integer.parseInt(sc.nextLine());

            System.out.print("Calories burned: ");
            int calories = Integer.parseInt(sc.nextLine());

            System.out.print("Notes: ");
            String notes = sc.nextLine();

            String sql = "INSERT INTO workouts(date, activity, duration, calories, notes) VALUES (?, ?, ?, ?, ?)";

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setDate(1, java.sql.Date.valueOf(date));
            ps.setString(2, activity);
            ps.setInt(3, duration);
            ps.setInt(4, calories);
            ps.setString(5, notes);

            ps.executeUpdate();
            System.out.println("Workout saved successfully!");

        } catch (Exception e) {
            System.out.println("Error adding workout: " + e.getMessage());
        }
    }

    // --------------------------------------------------------
    // View all entries
    // --------------------------------------------------------
    private void viewEntries() {
        String sql = "SELECT * FROM workouts ORDER BY date";

        try (Connection conn = DriverManager.getConnection(URL, USER, PASS);
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            System.out.println("\n--- All Workout Entries ---");

            while (rs.next()) {
                System.out.printf("%s | %-12s | %3d min | %4d kcal | %s\n",
                        rs.getDate("date"),
                        rs.getString("activity"),
                        rs.getInt("duration"),
                        rs.getInt("calories"),
                        rs.getString("notes"));
            }

        } catch (Exception e) {
            System.out.println("Error reading data: " + e.getMessage());
        }
    }

    // --------------------------------------------------------
    // Weekly report
    // --------------------------------------------------------
    private void generateWeeklyReport(Scanner sc) {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {

            System.out.print("Enter week end date (yyyy-mm-dd): ");
            LocalDate end = LocalDate.parse(sc.nextLine().trim());
            LocalDate start = end.minusDays(6);

            String sql = "SELECT * FROM workouts WHERE date BETWEEN ? AND ?";

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setDate(1, java.sql.Date.valueOf(start));
            ps.setDate(2, java.sql.Date.valueOf(end));

            ResultSet rs = ps.executeQuery();

            int totalMinutes = 0;
            int totalCalories = 0;
            int sessionCount = 0;

            Map<String, Integer> activityMinutes = new HashMap<>();

            while (rs.next()) {
                sessionCount++;
                int duration = rs.getInt("duration");
                int calories = rs.getInt("calories");
                String activity = rs.getString("activity");

                totalMinutes += duration;
                totalCalories += calories;

                activityMinutes.merge(activity, duration, Integer::sum);
            }

            System.out.println("\n=== Weekly Report ===");
            System.out.println("From: " + start + " To: " + end);

            if (sessionCount == 0) {
                System.out.println("No workouts this week.");
                return;
            }

            System.out.println("Total Sessions: " + sessionCount);
            System.out.println("Total Minutes: " + totalMinutes);
            System.out.println("Total Calories: " + totalCalories);

            System.out.printf("Avg Minutes / Session: %.2f\n", totalMinutes / (double) sessionCount);
            System.out.printf("Avg Calories / Day: %.2f\n", totalCalories / 7.0);

            String topActivity = activityMinutes.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("None");

            System.out.println("Top Activity: " + topActivity);

        } catch (Exception e) {
            System.out.println("Error generating report: " + e.getMessage());
        }
    }
}
