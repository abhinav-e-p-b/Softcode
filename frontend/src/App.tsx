import { BrowserRouter, Link, Routes, Route } from "react-router";
import LandingPage from "./pages/LandingPage";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import CandidateDashboardPage from "./pages/CandidateDashboardPage";
import QuestionCataloguePage from "./pages/QuestionCataloguePage";
import QuestionDetailsPage from "./pages/QuestionDetailsPage";
import SubmissionWorkspacePage from "./pages/SubmissionWorkspacePage";
import ResultsOverviewPage from "./pages/ResultsOverviewPage";
import RuleEvaluationPage from "./pages/RuleEvaluationPage";
import AboutPage from "./pages/AboutPage";
import AccountOnHoldPage from "./pages/AccountOnHoldPage";
import SubmissionConfirmationPage from "./pages/SubmissionConfirmationPage";
import AnalysisProgressPage from "./pages/AnalysisProgressPage";
import ArchitectureAnalysisPage from "./pages/ArchitectureAnalysisPage";
import RecommendationsPage from "./pages/RecommendationsPage";
import SubmissionHistoryPage from "./pages/SubmissionHistoryPage";
import CodeChangesPage from "./pages/CodeChangesPage";
import AdminDashboardPage from "./pages/AdminDashboardPage";
import QuestionManagementPage from "./pages/QuestionManagementPage";
import QuestionEditorPage from "./pages/QuestionEditorPage";
import RequirementExtractionPage from "./pages/RequirementExtractionPage";
import QuestionPreviewPage from "./pages/QuestionPreviewPage";
import KnowledgeBasePage from "./pages/KnowledgeBasePage";
import KnowledgeEditorPage from "./pages/KnowledgeEditorPage";
import RuleManagementPage from "./pages/RuleManagementPage";
import RuleTestingPage from "./pages/RuleTestingPage";
import UserManagementPage from "./pages/UserManagementPage";
import SubmissionManagementPage from "./pages/SubmissionManagementPage";
import AnalyticsPage from "./pages/AnalyticsPage";
import LearnPage from "./pages/LearnPage";
import PracticePage from "./pages/PracticePage";
import ProjectAnalyzerPage from "./pages/ProjectAnalyzerPage";
import ProfilePage from "./pages/ProfilePage";
import SettingsPage from "./pages/SettingsPage";
import NotificationsPage from "./pages/NotificationsPage";
import NotFoundPage from "./pages/NotFoundPage";

export default function App() {
  return (
    <BrowserRouter>
      <nav style={{ display: "flex", flexWrap: "wrap", gap: 12 }}>
        <Link to="/">Landing</Link>
        <Link to="/login">Login</Link>
        <Link to="/register">Register</Link>
        <Link to="/dashboard">Candidate Dashboard</Link>
        <Link to="/questions">Question Catalogue</Link>
        <Link to="/questions/1">Question Details</Link>
        <Link to="/questions/1/workspace">Submission Workspace</Link>
        <Link to="/results/1">Results Overview</Link>
        <Link to="/results/1/rules">Rule Evaluation</Link>
        <Link to="/about">About</Link>
        <Link to="/on-hold">Account On Hold</Link>
        <Link to="/submissions/1">Submission Confirmation</Link>
        <Link to="/submissions/1/progress">Analysis Progress</Link>
        <Link to="/results/1/architecture">Architecture Analysis</Link>
        <Link to="/results/1/recommendations">Recommendations</Link>
        <Link to="/history">Submission History</Link>
        <Link to="/results/1/changes">Code Changes</Link>
        <Link to="/admin">Admin Dashboard</Link>
        <Link to="/admin/questions">Question Management</Link>
        <Link to="/admin/questions/edit">Question Editor</Link>
        <Link to="/admin/questions/extract">Requirement Extraction</Link>
        <Link to="/admin/questions/preview">Question Preview</Link>
        <Link to="/admin/knowledge">Knowledge Base</Link>
        <Link to="/admin/knowledge/edit">Knowledge Editor</Link>
        <Link to="/admin/rules">Rule Management</Link>
        <Link to="/admin/rules/edit">Rule Testing</Link>
        <Link to="/admin/users">User Management</Link>
        <Link to="/admin/submissions">Submission Management</Link>
        <Link to="/admin/analytics">Analytics</Link>
        <Link to="/learn">Learn</Link>
        <Link to="/practice">Practice</Link>
        <Link to="/analyzer">Project Analyzer</Link>
        <Link to="/profile">Profile</Link>
        <Link to="/settings">Settings</Link>
        <Link to="/notifications">Notifications</Link>
      </nav>
      <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/dashboard" element={<CandidateDashboardPage />} />
      <Route path="/questions" element={<QuestionCataloguePage />} />
      <Route path="/questions/:id" element={<QuestionDetailsPage />} />
      <Route path="/questions/:id/workspace" element={<SubmissionWorkspacePage />} />
      <Route path="/results/:id" element={<ResultsOverviewPage />} />
      <Route path="/results/:id/rules" element={<RuleEvaluationPage />} />
      <Route path="/about" element={<AboutPage />} />
      <Route path="/on-hold" element={<AccountOnHoldPage />} />
      <Route path="/submissions/:id" element={<SubmissionConfirmationPage />} />
      <Route path="/submissions/:id/progress" element={<AnalysisProgressPage />} />
      <Route path="/results/:id/architecture" element={<ArchitectureAnalysisPage />} />
      <Route path="/results/:id/recommendations" element={<RecommendationsPage />} />
      <Route path="/history" element={<SubmissionHistoryPage />} />
      <Route path="/results/:id/changes" element={<CodeChangesPage />} />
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
      <Route path="/learn" element={<LearnPage />} />
      <Route path="/practice" element={<PracticePage />} />
      <Route path="/analyzer" element={<ProjectAnalyzerPage />} />
      <Route path="/profile" element={<ProfilePage />} />
      <Route path="/settings" element={<SettingsPage />} />
      <Route path="/notifications" element={<NotificationsPage />} />
      <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </BrowserRouter>
  );
}
