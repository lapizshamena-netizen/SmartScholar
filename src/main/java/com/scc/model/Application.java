package com.scc.model;

public record Application(
        int applicationId,
        int scholarshipId,
        int studentId,
        Integer evaluatorId,
        String status,
        double gpaSubmitted,
        String submissionDate
) {}