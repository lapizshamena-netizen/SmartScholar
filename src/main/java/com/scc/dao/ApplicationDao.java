package com.scc.dao;

import com.scc.model.Application;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ApplicationDao {

    // Check whether the student already applied.
    public boolean hasApplied(int studentId, int scholarshipId) {

        String sql = """
            SELECT COUNT(*)
            FROM Application
            WHERE student_id = ?
              AND scholarship_id = ?
            """;

        try (
                Connection conn = DatabaseConnection.connect();
                PreparedStatement pstmt = conn.prepareStatement(sql)
        ) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, scholarshipId);

            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.err.println("Application check failed: " + e.getMessage());
            return true;
        }
    }

    // Submit a new scholarship application.
    public boolean submitApplication(
            int scholarshipId,
            int studentId,
            double gpa
    ) {

        String sql = """
            INSERT INTO Application
                (scholarship_id, student_id, evaluator_id,
                 status, gpa_submitted, submission_date)
            VALUES (?, ?, NULL, 'PENDING', ?, CURRENT_TIMESTAMP)
            """;

        try (
                Connection conn = DatabaseConnection.connect();
                PreparedStatement pstmt = conn.prepareStatement(sql)
        ) {
            pstmt.setInt(1, scholarshipId);
            pstmt.setInt(2, studentId);
            pstmt.setDouble(3, gpa);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Application submission failed: " + e.getMessage());
            return false;
        }
    }

    // Retrieve applications belonging to one student.
    public List<Application> getApplicationsByStudent(int studentId) {

        List<Application> applications = new ArrayList<>();

        String sql = """
            SELECT * FROM Application
            WHERE student_id = ?
            ORDER BY application_id DESC
            """;

        try (
                Connection conn = DatabaseConnection.connect();
                PreparedStatement pstmt = conn.prepareStatement(sql)
        ) {
            pstmt.setInt(1, studentId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    applications.add(mapApplication(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("Could not retrieve applications: " + e.getMessage());
        }

        return applications;
    }

    // Retrieve all applications for administrator review.
    public List<Application> getAllApplications() {

        List<Application> applications = new ArrayList<>();

        String sql = """
            SELECT * FROM Application
            ORDER BY application_id DESC
            """;

        try (
                Connection conn = DatabaseConnection.connect();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)
        ) {
            while (rs.next()) {
                applications.add(mapApplication(rs));
            }

        } catch (SQLException e) {
            System.err.println("Could not retrieve applications: " + e.getMessage());
        }

        return applications;
    }

    // Approve or reject an application.
    public boolean updateApplicationStatus(int applicationId, String status) {

        if (!status.equals("APPROVED") && !status.equals("REJECTED")) {
            return false;
        }

        String sql = """
            UPDATE Application
            SET status = ?
            WHERE application_id = ?
              AND status = 'PENDING'
            """;

        try (
                Connection conn = DatabaseConnection.connect();
                PreparedStatement pstmt = conn.prepareStatement(sql)
        ) {
            pstmt.setString(1, status);
            pstmt.setInt(2, applicationId);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Application update failed: " + e.getMessage());
            return false;
        }
    }

    // Convert database row into Application object.
    private Application mapApplication(ResultSet rs)
            throws SQLException {

        int evaluator = rs.getInt("evaluator_id");

        Integer evaluatorId = rs.wasNull() ? null : evaluator;

        return new Application(
                rs.getInt("application_id"),
                rs.getInt("scholarship_id"),
                rs.getInt("student_id"),
                evaluatorId,
                rs.getString("status"),
                rs.getDouble("gpa_submitted"),
                rs.getString("submission_date")
        );
    }
}