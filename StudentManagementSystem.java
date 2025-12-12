import java.sql.*;
import java.util.Scanner;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class StudentManagementSystem {
    
    // Database connection details
    private static final String URL = "jdbc:mysql://localhost:3306/student_management_system";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "Jatinsql@123";
    
    private static Connection connection = null;
    private static Scanner scanner = new Scanner(System.in);
    
    public static void main(String[] args) {
        try {
            // Load MySQL JDBC Driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // Establish connection
            connection = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            System.out.println("Database connected successfully!");
            
            // Create table if not exists
            createTable();
            
            boolean running = true;
            
            while (running) {
                displayMenu();
                System.out.print("Enter your choice: ");
                int choice = Integer.parseInt(scanner.nextLine());
                
                switch (choice) {
                    case 1 -> addStudent();
                    case 2 -> viewAllStudents();
                    case 3 -> viewStudentById();
                    case 4 -> updateStudent();
                    case 5 -> deleteStudent();
                    case 6 -> searchStudent();
                    case 7 -> viewActiveStudents();
                    case 0 -> {
                        running = false;
                        System.out.println("Exiting program...");
                    }
                    default -> System.out.println("Invalid choice! Please try again.");
                }
                
                if (running) {
                    System.out.println("\nPress Enter to continue...");
                    scanner.nextLine();
                }
            }
            
        } catch (ClassNotFoundException e) {
            System.out.println("MySQL JDBC Driver not found!");
            e.printStackTrace();
        } catch (SQLException e) {
            System.out.println("Database connection error!");
            e.printStackTrace();
        } finally {
            closeResources();
        }
    }
    
    private static void displayMenu() {
        System.out.println("\n===================================");
        System.out.println("   STUDENT MANAGEMENT SYSTEM");
        System.out.println("===================================");
        System.out.println("1. Add New Student");
        System.out.println("2. View All Students");
        System.out.println("3. View Student by ID");
        System.out.println("4. Update Student");
        System.out.println("5. Delete Student");
        System.out.println("6. Search Student by Name");
        System.out.println("7. View Active Students");
        System.out.println("0. Exit");
        System.out.println("===================================");
    }
    
    private static void createTable() throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS students (
                student_id INT PRIMARY KEY AUTO_INCREMENT,
                first_name VARCHAR(50) NOT NULL,
                last_name VARCHAR(50) NOT NULL,
                email VARCHAR(100) UNIQUE NOT NULL,
                date_of_birth DATE NOT NULL,
                gender VARCHAR(10) NOT NULL,
                phone VARCHAR(20),
                address TEXT,
                enrollment_date DATE DEFAULT (CURRENT_DATE),
                status VARCHAR(20) DEFAULT 'Active',
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
            )
            """;
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
            System.out.println("Table created/verified successfully!");
        }
    }
    
    private static void addStudent() {
        System.out.println("\n--- ADD NEW STUDENT ---");
        
        try {
            System.out.print("Enter First Name: ");
            String firstName = scanner.nextLine();
            
            System.out.print("Enter Last Name: ");
            String lastName = scanner.nextLine();
            
            System.out.print("Enter Email: ");
            String email = scanner.nextLine();
            
            // Check if email already exists
            if (isEmailExists(email)) {
                System.out.println("Email already exists! Please use a different email.");
                return;
            }
            
            System.out.print("Enter Date of Birth (YYYY-MM-DD): ");
            String dobStr = scanner.nextLine();
            LocalDate dob = LocalDate.parse(dobStr);
            
            System.out.print("Enter Gender (Male/Female/Other): ");
            String gender = scanner.nextLine();
            
            System.out.print("Enter Phone: ");
            String phone = scanner.nextLine();
            
            System.out.print("Enter Address: ");
            String address = scanner.nextLine();
            
            String sql = """
                INSERT INTO students (first_name, last_name, email, date_of_birth, gender, phone, address)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
            
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, firstName);
                pstmt.setString(2, lastName);
                pstmt.setString(3, email);
                pstmt.setDate(4, Date.valueOf(dob));
                pstmt.setString(5, gender);
                pstmt.setString(6, phone);
                pstmt.setString(7, address);
                
                int rowsAffected = pstmt.executeUpdate();
                
                if (rowsAffected > 0) {
                    System.out.println("Student added successfully!");
                    // Get the auto-generated ID
                    try (Statement stmt = connection.createStatement();
                         ResultSet rs = stmt.executeQuery("SELECT LAST_INSERT_ID()")) {
                        if (rs.next()) {
                            System.out.println("Student ID: " + rs.getInt(1));
                        }
                    }
                } else {
                    System.out.println("Failed to add student.");
                }
            }
            
        } catch (Exception e) {
            System.out.println("Error adding student: " + e.getMessage());
        }
    }
    
    private static void viewAllStudents() {
        System.out.println("\n--- ALL STUDENTS ---");
        
        try {
            String sql = "SELECT * FROM students ORDER BY student_id";
            
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                
                if (!rs.isBeforeFirst()) {
                    System.out.println("No students found in the database.");
                    return;
                }
                
                System.out.println("------------------------------------------------------------------------------------------------------------------");
                System.out.printf("%-5s %-20s %-25s %-12s %-10s %-15s %-10s\n", 
                    "ID", "Name", "Email", "Phone", "Gender", "Enrollment", "Status");
                System.out.println("------------------------------------------------------------------------------------------------------------------");
                
                while (rs.next()) {
                    int id = rs.getInt("student_id");
                    String firstName = rs.getString("first_name");
                    String lastName = rs.getString("last_name");
                    String email = rs.getString("email");
                    String phone = rs.getString("phone");
                    String gender = rs.getString("gender");
                    Date enrollmentDate = rs.getDate("enrollment_date");
                    String status = rs.getString("status");
                    
                    System.out.printf("%-5d %-20s %-25s %-12s %-10s %-15s %-10s\n", 
                        id, firstName + " " + lastName, email, 
                        phone != null ? phone : "N/A", gender, 
                        enrollmentDate.toString(), status);
                }
                System.out.println("------------------------------------------------------------------------------------------------------------------");
                
                // Count total students
                try (Statement countStmt = connection.createStatement();
                     ResultSet countRs = countStmt.executeQuery("SELECT COUNT(*) FROM students")) {
                    if (countRs.next()) {
                        System.out.println("Total Students: " + countRs.getInt(1));
                    }
                }
            }
            
        } catch (SQLException e) {
            System.out.println("Error retrieving students: " + e.getMessage());
        }
    }
    
    private static void viewStudentById() {
        System.out.println("\n--- VIEW STUDENT BY ID ---");
        
        try {
            System.out.print("Enter Student ID: ");
            int studentId = Integer.parseInt(scanner.nextLine());
            
            String sql = "SELECT * FROM students WHERE student_id = ?";
            
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setInt(1, studentId);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        displayStudentDetails(rs);
                    } else {
                        System.out.println("Student not found with ID: " + studentId);
                    }
                }
            }
            
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
    
    private static void updateStudent() {
        System.out.println("\n--- UPDATE STUDENT ---");
        
        try {
            System.out.print("Enter Student ID to update: ");
            int studentId = Integer.parseInt(scanner.nextLine());
            
            // First, check if student exists
            String checkSql = "SELECT * FROM students WHERE student_id = ?";
            try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
                checkStmt.setInt(1, studentId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("Student not found with ID: " + studentId);
                        return;
                    }
                }
            }
            
            System.out.println("\nEnter new details (leave blank to keep current):");
            
            System.out.print("First Name: ");
            String firstName = scanner.nextLine();
            
            System.out.print("Last Name: ");
            String lastName = scanner.nextLine();
            
            System.out.print("Email: ");
            String email = scanner.nextLine();
            
            System.out.print("Phone: ");
            String phone = scanner.nextLine();
            
            System.out.print("Address: ");
            String address = scanner.nextLine();
            
            System.out.print("Status (Active/Inactive/Graduated/Suspended): ");
            String status = scanner.nextLine();
            
            StringBuilder sqlBuilder = new StringBuilder("UPDATE students SET ");
            List<Object> params = new ArrayList<>();
            List<String> updates = new ArrayList<>();
            
            if (!firstName.isEmpty()) {
                updates.add("first_name = ?");
                params.add(firstName);
            }
            if (!lastName.isEmpty()) {
                updates.add("last_name = ?");
                params.add(lastName);
            }
            if (!email.isEmpty()) {
                if (isEmailExists(email, studentId)) {
                    System.out.println("Email already exists for another student!");
                    return;
                }
                updates.add("email = ?");
                params.add(email);
            }
            if (!phone.isEmpty()) {
                updates.add("phone = ?");
                params.add(phone);
            }
            if (!address.isEmpty()) {
                updates.add("address = ?");
                params.add(address);
            }
            if (!status.isEmpty()) {
                updates.add("status = ?");
                params.add(status);
            }
            
            if (updates.isEmpty()) {
                System.out.println("No changes made.");
                return;
            }
            
            sqlBuilder.append(String.join(", ", updates));
            sqlBuilder.append(" WHERE student_id = ?");
            params.add(studentId);
            
            try (PreparedStatement pstmt = connection.prepareStatement(sqlBuilder.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    pstmt.setObject(i + 1, params.get(i));
                }
                
                int rowsAffected = pstmt.executeUpdate();
                
                if (rowsAffected > 0) {
                    System.out.println("Student updated successfully!");
                } else {
                    System.out.println("Failed to update student.");
                }
            }
            
        } catch (Exception e) {
            System.out.println("Error updating student: " + e.getMessage());
        }
    }
    
    private static void deleteStudent() {
        System.out.println("\n--- DELETE STUDENT ---");
        
        try {
            System.out.print("Enter Student ID to delete: ");
            int studentId = Integer.parseInt(scanner.nextLine());
            
            System.out.print("Are you sure you want to delete student " + studentId + "? (yes/no): ");
            String confirmation = scanner.nextLine();
            
            if (!confirmation.equalsIgnoreCase("yes")) {
                System.out.println("Deletion cancelled.");
                return;
            }
            
            String sql = "DELETE FROM students WHERE student_id = ?";
            
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setInt(1, studentId);
                
                int rowsAffected = pstmt.executeUpdate();
                
                if (rowsAffected > 0) {
                    System.out.println("Student deleted successfully!");
                } else {
                    System.out.println("Student not found or could not be deleted.");
                }
            }
            
        } catch (Exception e) {
            System.out.println("Error deleting student: " + e.getMessage());
        }
    }
    
    private static void searchStudent() {
        System.out.println("\n--- SEARCH STUDENT ---");
        
        try {
            System.out.print("Enter name to search: ");
            String searchTerm = scanner.nextLine();
            
            String sql = """
                SELECT * FROM students 
                WHERE first_name LIKE ? OR last_name LIKE ? OR email LIKE ?
                ORDER BY first_name, last_name
                """;
            
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                String searchPattern = "%" + searchTerm + "%";
                pstmt.setString(1, searchPattern);
                pstmt.setString(2, searchPattern);
                pstmt.setString(3, searchPattern);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (!rs.isBeforeFirst()) {
                        System.out.println("No students found matching: " + searchTerm);
                        return;
                    }
                    
                    System.out.println("\nSearch Results:");
                    System.out.println("------------------------------------------------------------------------------------------------------------------");
                    System.out.printf("%-5s %-20s %-25s %-12s %-10s %-15s\n", 
                        "ID", "Name", "Email", "Phone", "Gender", "Status");
                    System.out.println("------------------------------------------------------------------------------------------------------------------");
                    
                    int count = 0;
                    while (rs.next()) {
                        int id = rs.getInt("student_id");
                        String firstName = rs.getString("first_name");
                        String lastName = rs.getString("last_name");
                        String email = rs.getString("email");
                        String phone = rs.getString("phone");
                        String gender = rs.getString("gender");
                        String status = rs.getString("status");
                        
                        System.out.printf("%-5d %-20s %-25s %-12s %-10s %-15s\n", 
                            id, firstName + " " + lastName, email, 
                            phone != null ? phone : "N/A", gender, status);
                        count++;
                    }
                    System.out.println("------------------------------------------------------------------------------------------------------------------");
                    System.out.println("Found " + count + " student(s)");
                }
            }
            
        } catch (Exception e) {
            System.out.println("Error searching students: " + e.getMessage());
        }
    }
    
    private static void viewActiveStudents() {
        System.out.println("\n--- ACTIVE STUDENTS ---");
        
        try {
            String sql = "SELECT * FROM students WHERE status = 'Active' ORDER BY first_name, last_name";
            
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                
                if (!rs.isBeforeFirst()) {
                    System.out.println("No active students found.");
                    return;
                }
                
                System.out.println("------------------------------------------------------------------------------------------------");
                System.out.printf("%-5s %-20s %-25s %-12s %-10s %-15s\n", 
                    "ID", "Name", "Email", "Phone", "Gender", "Enrollment Date");
                System.out.println("------------------------------------------------------------------------------------------------");
                
                int count = 0;
                while (rs.next()) {
                    int id = rs.getInt("student_id");
                    String firstName = rs.getString("first_name");
                    String lastName = rs.getString("last_name");
                    String email = rs.getString("email");
                    String phone = rs.getString("phone");
                    String gender = rs.getString("gender");
                    Date enrollmentDate = rs.getDate("enrollment_date");
                    
                    System.out.printf("%-5d %-20s %-25s %-12s %-10s %-15s\n", 
                        id, firstName + " " + lastName, email, 
                        phone != null ? phone : "N/A", gender, enrollmentDate.toString());
                    count++;
                }
                System.out.println("------------------------------------------------------------------------------------------------");
                System.out.println("Total Active Students: " + count);
            }
            
        } catch (SQLException e) {
            System.out.println("Error retrieving active students: " + e.getMessage());
        }
    }
    
   
    
    private static boolean isEmailExists(String email) throws SQLException {
        return isEmailExists(email, -1);
    }
    
    private static boolean isEmailExists(String email, int excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM students WHERE email = ? AND student_id != ?";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, email);
            pstmt.setInt(2, excludeId);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }
    
    private static void displayStudentDetails(ResultSet rs) throws SQLException {
        System.out.println("\n=== STUDENT DETAILS ===");
        System.out.println("ID: " + rs.getInt("student_id"));
        System.out.println("Name: " + rs.getString("first_name") + " " + rs.getString("last_name"));
        System.out.println("Email: " + rs.getString("email"));
        System.out.println("Date of Birth: " + rs.getDate("date_of_birth"));
        System.out.println("Gender: " + rs.getString("gender"));
        System.out.println("Phone: " + (rs.getString("phone") != null ? rs.getString("phone") : "N/A"));
        System.out.println("Address: " + (rs.getString("address") != null ? rs.getString("address") : "N/A"));
        System.out.println("Enrollment Date: " + rs.getDate("enrollment_date"));
        System.out.println("Status: " + rs.getString("status"));
        System.out.println("Created At: " + rs.getTimestamp("created_at"));
        System.out.println("Updated At: " + rs.getTimestamp("updated_at"));
        System.out.println("=======================");
    }
    
    private static void closeResources() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("Database connection closed.");
            }
            if (scanner != null) {
                scanner.close();
            }
        } catch (SQLException e) {
            System.out.println("Error closing resources: " + e.getMessage());
        }
    }
}