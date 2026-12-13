package com.scc.ui;

import com.scc.dao.ScholarshipDao;
import com.scc.dao.ApplicationDao;
import com.scc.dao.ActivityLogDao;

import com.scc.model.User;
import com.scc.model.Scholarship;
import com.scc.model.Application;

import java.util.List;
import java.util.Scanner;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public class RoleMenu {

    private final Scanner scanner;
    private final ScholarshipDao scholarshipDao;
    private final ApplicationDao applicationDao;
    private final ActivityLogDao activityLogDao;

    public RoleMenu(
            Scanner scanner,
            ScholarshipDao scholarshipDao,
            ApplicationDao applicationDao,
            ActivityLogDao activityLogDao
    ) {
        this.scanner = scanner;
        this.scholarshipDao = scholarshipDao;
        this.applicationDao = applicationDao;
        this.activityLogDao = activityLogDao;
    }

    // STUDENT DASHBOARD
    public void display(User user) {

        boolean running = true;

        while (running) {

            System.out.println("\n==================================");
            System.out.println("       STUDENT DASHBOARD");
            System.out.println("==================================");
            System.out.println("Welcome, " + user.fullName());
            System.out.println("1. View Available Scholarships");
            System.out.println("2. Apply for a Scholarship");
            System.out.println("3. View My Applications");
            System.out.println("4. Logout");
            System.out.print("Choose an option (1-4): ");

            switch (scanner.nextLine().trim()) {

                case "1" -> viewScholarships();

                case "2" -> applyForScholarship(user);

                case "3" -> viewMyApplications(user);

                case "4" -> {
                    running = false;
                    System.out.println("Student logged out.");
                }

                default -> System.out.println("Invalid option.");
            }
        }
    }

    // VIEW AVAILABLE SCHOLARSHIPS
    private void viewScholarships() {

        List<Scholarship> scholarships =
                scholarshipDao.getAllScholarships();

        System.out.println("\n========== AVAILABLE SCHOLARSHIPS ==========");

        if (scholarships.isEmpty()) {
            System.out.println("No scholarships available.");
            return;
        }

        System.out.printf(
                "%-5s %-25s %-12s %-10s %-10s %-15s%n",
                "ID", "TITLE", "GRANT", "MIN GPA",
                "SLOTS", "DEADLINE"
        );

        System.out.println(
                "----------------------------------------------------------------------------"
        );

        for (Scholarship s : scholarships) {

            System.out.printf(
                    "%-5d %-25s %-12.2f %-10.2f %-10d %-15s%n",
                    s.scholarshipId(),
                    shorten(s.title(), 25),
                    s.grantAmount(),
                    s.minGpa(),
                    s.availableSlots(),
                    s.deadline()
            );
        }
    }

    // APPLY FOR SCHOLARSHIP
    private void applyForScholarship(User user) {

        List<Scholarship> scholarships =
                scholarshipDao.getAllScholarships();

        System.out.println("\n========== SCHOLARSHIP APPLICATION ==========");

        if (scholarships.isEmpty()) {
            System.out.println("No scholarships available.");
            return;
        }

        viewScholarships();

        System.out.print("\nEnter Scholarship ID: ");

        int scholarshipId;

        try {
            scholarshipId = Integer.parseInt(
                    scanner.nextLine().trim()
            );

            if (scholarshipId <= 0) {
                System.out.println("Invalid scholarship ID.");
                return;
            }

        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
            return;
        }

        Scholarship selected = null;

        for (Scholarship s : scholarships) {

            if (s.scholarshipId() == scholarshipId) {
                selected = s;
                break;
            }
        }

        if (selected == null) {
            System.out.println("Scholarship not found.");
            return;
        }

        if (selected.availableSlots() <= 0) {
            System.out.println("No available slots for this scholarship.");
            return;
        }

        try {

            LocalDate deadline =
                    LocalDate.parse(selected.deadline());

            if (LocalDate.now().isAfter(deadline)) {
                System.out.println("Application deadline has passed.");
                return;
            }

        } catch (DateTimeParseException e) {
            System.out.println("Invalid scholarship deadline format.");
            return;
        }

        if (applicationDao.hasApplied(
                user.userId(),
                scholarshipId
        )) {
            System.out.println(
                    "You have already applied for this scholarship."
            );
            return;
        }

        System.out.print("Enter your GPA: ");

        double gpa;

        try {

            gpa = Double.parseDouble(
                    scanner.nextLine().trim()
            );

            if (!Double.isFinite(gpa) || gpa < 0) {
                System.out.println("Please enter a valid GPA.");
                return;
            }

        } catch (NumberFormatException e) {
            System.out.println("Invalid GPA. Please enter a number.");
            return;
        }

        System.out.print("Submit application? (Y/N): ");

        String confirmation = scanner.nextLine().trim();

        if (!confirmation.equalsIgnoreCase("Y")) {
            System.out.println("Application cancelled.");
            return;
        }

        boolean submitted = applicationDao.submitApplication(
                scholarshipId,
                user.userId(),
                gpa
        );

        if (submitted) {

            System.out.println("\nApplication submitted successfully!");
            System.out.println("Application Status: PENDING");

            // Find the newly saved application
            List<Application> applications =
                    applicationDao.getApplicationsByStudent(
                            user.userId()
                    );

            Application receiptApplication = null;

            for (Application a : applications) {

                if (a.scholarshipId() == scholarshipId
                        && Math.abs(a.gpaSubmitted() - gpa) < 0.0001) {

                    if (receiptApplication == null
                            || a.applicationId() > receiptApplication.applicationId()) {

                        receiptApplication = a;
                    }
                }
            }

            // Display transaction receipt
            printApplicationReceipt(
                    user,
                    selected,
                    gpa,
                    receiptApplication
            );

            // Record activity in audit logs
            activityLogDao.logAction(
                    user.userId(),
                    "APPLICATION_SUBMITTED",
                    "Student " + user.fullName()
                            + " applied for Scholarship ID "
                            + scholarshipId
            );

        } else {

            System.out.println("Application submission failed.");
        }
    }

    // PRINT APPLICATION TRANSACTION RECEIPT
    private void printApplicationReceipt(
            User user,
            Scholarship scholarship,
            double gpa,
            Application application
    ) {

        System.out.println("\n");
        System.out.println("==================================================");
        System.out.println("             SMARTSCHOLAR CLI");
        System.out.println("          APPLICATION RECEIPT");
        System.out.println("==================================================");

        System.out.println("Application ID     : "
                + (application != null
                ? application.applicationId()
                : "Check My Applications"));

        System.out.println("Student Name       : " + user.fullName());
        System.out.println("Student Email      : " + user.email());

        System.out.println("--------------------------------------------------");

        System.out.println("Scholarship ID     : " + scholarship.scholarshipId());
        System.out.println("Scholarship Title  : " + scholarship.title());
        System.out.printf("Grant Amount       : PHP %.2f%n",
                scholarship.grantAmount());

        System.out.printf("Submitted GPA      : %.2f%n", gpa);

        System.out.println("Application Status : PENDING");

        System.out.println("Submission Date    : "
                + (application != null
                ? application.submissionDate()
                : LocalDateTime.now().toString()));

        System.out.println("--------------------------------------------------");
        System.out.println("Your application has been recorded successfully.");
        System.out.println("Please wait for administrator evaluation.");
        System.out.println("==================================================");
        System.out.println("       THANK YOU FOR USING SMARTSCHOLAR!");
        System.out.println("==================================================");
    }

    // VIEW STUDENT APPLICATIONS
    private void viewMyApplications(User user) {

        List<Application> applications =
                applicationDao.getApplicationsByStudent(
                        user.userId()
                );

        System.out.println("\n========== MY APPLICATIONS ==========");

        if (applications.isEmpty()) {
            System.out.println("You have not submitted any applications.");
            return;
        }

        System.out.printf(
                "%-8s %-15s %-12s %-15s %-15s%n",
                "APP ID",
                "SCHOLARSHIP ID",
                "GPA",
                "STATUS",
                "DATE"
        );

        System.out.println(
                "---------------------------------------------------------------------"
        );

        for (Application a : applications) {

            System.out.printf(
                    "%-8d %-15d %-12.2f %-15s %-15s%n",
                    a.applicationId(),
                    a.scholarshipId(),
                    a.gpaSubmitted(),
                    a.status(),
                    a.submissionDate()
            );
        }
    }

    // SHORTEN LONG TEXT
    private String shorten(String value, int maxLength) {

        if (value == null) {
            return "";
        }

        if (value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength - 3) + "...";
    }
}