import { BrowserRouter, Route, Routes } from "react-router";
import { AdminLayout, CandidateLayout, PublicLayout } from "./components/layout";

import AboutPage from "./pages/AboutPage";
import AccountOnHoldPage from "./pages/AccountOnHoldPage";
import AdminDashboardPage from "./pages/AdminDashboardPage";
import AnalysisProgressPage from "./pages/AnalysisProgressPage";
import AnalyticsPage from "./pages/AnalyticsPage";
import ArchitectureAnalysisPage from "./pages/ArchitectureAnalysisPage";
import CandidateDashboardPage from "./pages/CandidateDashboardPage";
import CodeChangesPage from "./pages/CodeChangesPage";
import KnowledgeBasePage from "./pages/KnowledgeBasePage";
import KnowledgeEditorPage from "./pages/KnowledgeEditorPage";
import LandingPage from "./pages/LandingPage";
import LearnPage from "./pages/LearnPage";
import LoginPage from "./pages/LoginPage";
import NotFoundPage from "./pages/NotFoundPage";
import NotificationsPage from "./pages/NotificationsPage";
import PracticePage from "./pages/PracticePage";
import ProfilePage from "./pages/ProfilePage";
import ProjectAnalyzerPage from "./pages/ProjectAnalyzerPage";
import QuestionCataloguePage from "./pages/QuestionCataloguePage";
import QuestionDetailsPage from "./pages/QuestionDetailsPage";
import QuestionEditorPage from "./pages/QuestionEditorPage";
import QuestionManagementPage from "./pages/QuestionManagementPage";
import QuestionPreviewPage from "./pages/QuestionPreviewPage";
import RecommendationsPage from "./pages/RecommendationsPage";
import RegisterPage from "./pages/RegisterPage";
import RequirementExtractionPage from "./pages/RequirementExtractionPage";
import ResultsOverviewPage from "./pages/ResultsOverviewPage";
import RuleEvaluationPage from "./pages/RuleEvaluationPage";
import RuleManagementPage from "./pages/RuleManagementPage";
import RuleTestingPage from "./pages/RuleTestingPage";
import SettingsPage from "./pages/SettingsPage";
import SubmissionConfirmationPage from "./pages/SubmissionConfirmationPage";
import SubmissionHistoryPage from "./pages/SubmissionHistoryPage";
import SubmissionManagementPage from "./pages/SubmissionManagementPage";
import SubmissionWorkspacePage from "./pages/SubmissionWorkspacePage";
import UserManagementPage from "./pages/UserManagementPage";

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Public / Visitor pages */}
        <Route element={<PublicLayout />}>
          <Route path="/" element={<LandingPage />} />
          <Route path="/about" element={<AboutPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/on-hold" element={<AccountOnHoldPage />} />
          <Route path="/learn" element={<LearnPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>

        {/* Candidate pages (auth guard will wrap this on Day 6) */}
        <Route element={<CandidateLayout />}>
          <Route path="/dashboard" element={<CandidateDashboardPage />} />
          <Route path="/questions" element={<QuestionCataloguePage />} />
          <Route path="/questions/:id" element={<QuestionDetailsPage />} />
          <Route path="/questions/:id/workspace" element={<SubmissionWorkspacePage />} />
          <Route path="/submissions/:id" element={<SubmissionConfirmationPage />} />
          <Route path="/submissions/:id/progress" element={<AnalysisProgressPage />} />
          <Route path="/results/:id" element={<ResultsOverviewPage />} />
          <Route path="/results/:id/architecture" element={<ArchitectureAnalysisPage />} />
          <Route path="/results/:id/rules" element={<RuleEvaluationPage />} />
          <Route path="/results/:id/recommendations" element={<RecommendationsPage />} />
          <Route path="/results/:id/changes" element={<CodeChangesPage />} />
          <Route path="/history" element={<SubmissionHistoryPage />} />
          <Route path="/practice" element={<PracticePage />} />
          <Route path="/analyzer" element={<ProjectAnalyzerPage />} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/settings" element={<SettingsPage />} />
          <Route path="/notifications" element={<NotificationsPage />} />
        </Route>

        {/* Admin pages (admin role guard will wrap this on Day 6) */}
        <Route element={<AdminLayout />}>
          <Route path="/admin" element={<AdminDashboardPage />} />
          <Route path="/admin/questions" element={<QuestionManagementPage />} />
          <Route path="/admin/questions/edit" element={<QuestionEditorPage />} />
          <Route path="/admin/questions/extract" element={<RequirementExtractionPage />} />
          <Route path="/admin/questions/preview" element={<QuestionPreviewPage />} />
          <Route path="/admin/knowledge" element={<KnowledgeBasePage />} />
          <Route path="/admin/knowledge/edit" element={<KnowledgeEditorPage />} />
          <Route path="/admin/rules" element={<RuleManagementPage />} />
          <Route path="/admin/rules/edit" element={<RuleTestingPage />} />
          <Route path="/admin/users" element={<UserManagementPage />} />
          <Route path="/admin/submissions" element={<SubmissionManagementPage />} />
          <Route path="/admin/analytics" element={<AnalyticsPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}