package com.softcode.backend.dashboard;

import java.util.List;

public record AnalysisHistoryResponse(int total, List<AnalysisRunSummaryResponse> items) {
}
