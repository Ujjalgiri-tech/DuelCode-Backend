import { createBrowserRouter, RouterProvider, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import LandingPage from "../pages/Landing/Landing";
import LoginPage from "../pages/Auth/Login";
import RegisterPage from "../pages/Auth/Register";
import OAuthCallbackPage from "../pages/Auth/OAuthCallback";
import DashboardPage from "../pages/Dashboard/Dashboard";
import QuestionsPage from "../pages/Questions/QuestionList";
import QuestionDetailPage from "../pages/Questions/QuestionDetail";
import SolvedPage from "../pages/Solved/Solved";
import ChallengesPage from "../pages/Challenges/Challenges";
import ChallengeRoomPage from "../pages/ChallengeRoom/ChallengeRoom";
import SettingsPage from "../pages/Settings/Settings";
import AdminDashboardPage from "../pages/Admin/AdminDashboard";
import AdminQuestionsPage from "../pages/Admin/AdminQuestions";
import AdminUsersPage from "../pages/Admin/AdminUsers";
import AdminChallengesPage from "../pages/Admin/AdminChallenges";
import AdminAdvertisementPage from "../pages/Admin/AdminAdvertisement";
import AdminRevenuePage from "../pages/Admin/AdminRevenue";
import AdminSettingsPage from "../pages/Admin/AdminSettings";
import { ProtectedRoute } from "../components/layout/ProtectedRoute";
import { AdminLayout } from "../components/admin/AdminLayout";
import Layout from "../components/layout/Layout";

export function AppRoutes() {
  return (
    <RouterProvider router={router} />
  );
}

function RequireAdmin({ children, activeKey }) {
  const { isAdmin, loading, user } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  if (!isAdmin) return <Navigate to="/dashboard" replace />;
  return <AdminLayout activeKey={activeKey}>{children}</AdminLayout>;
}

const router = createBrowserRouter([
  { path: "/", element: <LandingPage /> },
  { path: "/login", element: <LoginPage /> },
  { path: "/register", element: <RegisterPage /> },
  { path: "/auth/callback", element: <OAuthCallbackPage /> },
  { path: "/auth/error", element: <OAuthCallbackPage /> },
  {
    path: "/dashboard",
    element: (
      <ProtectedRoute>
        <Layout>
          <DashboardPage />
        </Layout>
      </ProtectedRoute>
    ),
  },
  {
    path: "/questions",
    element: (
      <ProtectedRoute>
        <Layout>
          <QuestionsPage />
        </Layout>
      </ProtectedRoute>
    ),
  },
  {
    path: "/questions/:id",
    element: (
      <ProtectedRoute>
        <Layout>
          <QuestionDetailPage />
        </Layout>
      </ProtectedRoute>
    ),
  },
  {
    path: "/solved",
    element: (
      <ProtectedRoute>
        <Layout>
          <SolvedPage />
        </Layout>
      </ProtectedRoute>
    ),
  },
  {
    path: "/challenges",
    element: (
      <ProtectedRoute>
        <Layout>
          <ChallengesPage />
        </Layout>
      </ProtectedRoute>
    ),
  },
  {
    path: "/challenges/:id",
    element: (
      <ProtectedRoute>
        <Layout>
          <ChallengeRoomPage />
        </Layout>
      </ProtectedRoute>
    ),
  },
  {
    path: "/settings",
    element: (
      <ProtectedRoute>
        <Layout>
          <SettingsPage />
        </Layout>
      </ProtectedRoute>
    ),
  },
  {
    path: "/admin",
    element: (
      <RequireAdmin activeKey="dashboard">
        <AdminDashboardPage />
      </RequireAdmin>
    ),
  },
  {
    path: "/admin/questions",
    element: (
      <RequireAdmin activeKey="questions">
        <AdminQuestionsPage />
      </RequireAdmin>
    ),
  },
  {
    path: "/admin/advertisement",
    element: (
      <RequireAdmin activeKey="advertisement">
        <AdminAdvertisementPage />
      </RequireAdmin>
    ),
  },
  {
    path: "/admin/revenue",
    element: (
      <RequireAdmin activeKey="revenue">
        <AdminRevenuePage />
      </RequireAdmin>
    ),
  },
  {
    path: "/admin/users",
    element: (
      <RequireAdmin activeKey="users">
        <AdminUsersPage />
      </RequireAdmin>
    ),
  },
  {
    path: "/admin/challenges",
    element: (
      <RequireAdmin activeKey="challenges">
        <AdminChallengesPage />
      </RequireAdmin>
    ),
  },
  {
    path: "/admin/settings",
    element: (
      <RequireAdmin activeKey="settings">
        <AdminSettingsPage />
      </RequireAdmin>
    ),
  },
]);

