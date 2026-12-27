package com.softcode.backend.submission;

import java.util.List;

import com.softcode.backend.rules.Finding;

public record FindingsListResponse(int total, List<Finding> items) {
}
