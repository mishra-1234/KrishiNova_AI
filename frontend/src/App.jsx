import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { MotionConfig } from 'framer-motion';
import {
  BarChart3,
  Bell,
  Bot,
  CalendarCheck2,
  CloudSun,
  Droplets,
  FlaskConical,
  Landmark,
  Layers,
  LayoutDashboard,
  LineChart,
  Map,
  ScanLine,
  ShieldCheck,
  Sparkles,
  Sprout,
  Store,
  UserCircle,
  Users,
  Wallet,
} from 'lucide-react';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './routes/ProtectedRoute';
import PublicOnlyRoute from './routes/PublicOnlyRoute';
import DashboardLayout from './layouts/DashboardLayout';

// Public & Auth Pages
import LandingPage from './pages/public/LandingPage';
import LoginPage from './pages/auth/LoginPage';
import RegisterPage from './pages/auth/RegisterPage';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage';

// Farmer Pages
import FarmerDashboardPage from './pages/farmer/FarmerDashboardPage';
import FarmerProfilePage from './pages/farmer/FarmerProfilePage';
import FarmsPage from './pages/farmer/FarmsPage';
import SoilHealthPage from './pages/farmer/SoilHealthPage';
import CropManagementPage from './pages/farmer/CropManagementPage';
import CropRecommendationPage from './pages/farmer/CropRecommendationPage';
import YieldPredictionPage from './pages/farmer/YieldPredictionPage';
import DiseaseDetectionPage from './pages/farmer/DiseaseDetectionPage';
import FertilizerAdvisorPage from './pages/farmer/FertilizerAdvisorPage';
import IrrigationAdvisorPage from './pages/farmer/IrrigationAdvisorPage';
import WeatherPage from './pages/farmer/WeatherPage';
import MandiPricesPage from './pages/farmer/MandiPricesPage';
import FarmPlannerPage from './pages/farmer/FarmPlannerPage';
import FinancePage from './pages/farmer/FinancePage';
import SchemesPage from './pages/farmer/SchemesPage';
import NotificationsPage from './pages/farmer/NotificationsPage';
import ReportsPage from './pages/farmer/ReportsPage';
import AiAssistantPage from './pages/farmer/AiAssistantPage';

// Admin Pages
import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import AdminUsersPage from './pages/admin/AdminUsersPage';
import AdminFarmersPage from './pages/admin/AdminFarmersPage';
import AdminFarmsPage from './pages/admin/AdminFarmsPage';
import AdminAnalyticsPage from './pages/admin/AdminAnalyticsPage';

const FARMER_NAV_ITEMS = [
  { to: '/farmer/dashboard', labelKey: 'nav.overview', icon: LayoutDashboard, end: true },
  { to: '/farmer/profile', labelKey: 'nav.myProfile', icon: UserCircle },
  { to: '/farmer/farms', labelKey: 'nav.myFarms', icon: Map },
  { to: '/farmer/soil', labelKey: 'nav.soilHealth', icon: Layers },
  { to: '/farmer/crops', labelKey: 'nav.cropManagement', icon: Sprout },
  { to: '/farmer/recommendations', labelKey: 'nav.cropRecommendation', icon: Sparkles },
  { to: '/farmer/yield', labelKey: 'nav.yieldPrediction', icon: LineChart },
  { to: '/farmer/disease', labelKey: 'nav.diseaseDetection', icon: ScanLine },
  { to: '/farmer/fertilizer', labelKey: 'nav.fertilizerAdvisor', icon: FlaskConical },
  { to: '/farmer/weather', labelKey: 'nav.weather', icon: CloudSun },
  { to: '/farmer/mandi-prices', labelKey: 'nav.mandiPrices', icon: Store },
  { to: '/farmer/irrigation', labelKey: 'nav.irrigation', icon: Droplets },
  { to: '/farmer/planner', labelKey: 'nav.farmPlanner', icon: CalendarCheck2 },
  { to: '/farmer/finance', labelKey: 'nav.finance', icon: Wallet },
  { to: '/farmer/schemes', labelKey: 'nav.governmentSchemes', icon: Landmark },
  { to: '/farmer/notifications', labelKey: 'nav.notifications', icon: Bell },
  { to: '/farmer/reports', labelKey: 'nav.reports', icon: BarChart3 },
  { to: '/farmer/assistant', labelKey: 'nav.aiAssistant', icon: Bot },
];

const ADMIN_NAV_ITEMS = [
  { to: '/admin/dashboard', labelKey: 'nav.overview', icon: ShieldCheck, end: true },
  { to: '/admin/users', labelKey: 'nav.userManagement', icon: Users },
  { to: '/admin/farmers', labelKey: 'nav.farmerManagement', icon: Sprout },
  { to: '/admin/farms', labelKey: 'nav.farmManagement', icon: Map },
  { to: '/admin/analytics', labelKey: 'nav.analytics', icon: BarChart3 },
];

export default function App() {
  return (
    <MotionConfig reducedMotion="user">
      <BrowserRouter>
        <AuthProvider>
          <Routes>
          {/* Public Landing Page */}
          <Route path="/" element={<LandingPage />} />

          {/* Public Auth Routes */}
          <Route element={<PublicOnlyRoute />}>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          </Route>

          {/* Farmer Workspace Routes */}
          <Route element={<ProtectedRoute allowedRoles={['FARMER']} />}>
            <Route element={<DashboardLayout navItems={FARMER_NAV_ITEMS} roleLabelKey="nav.farmerWorkspace" />}>
              <Route path="/farmer" element={<Navigate to="/farmer/dashboard" replace />} />
              <Route path="/farmer/dashboard" element={<FarmerDashboardPage />} />
              <Route path="/farmer/profile" element={<FarmerProfilePage />} />
              <Route path="/farmer/farms" element={<FarmsPage />} />
              <Route path="/farmer/soil" element={<SoilHealthPage />} />
              <Route path="/farmer/crops" element={<CropManagementPage />} />
              <Route path="/farmer/recommendations" element={<CropRecommendationPage />} />
              <Route path="/farmer/yield" element={<YieldPredictionPage />} />
              <Route path="/farmer/disease" element={<DiseaseDetectionPage />} />
              <Route path="/farmer/fertilizer" element={<FertilizerAdvisorPage />} />
              <Route path="/farmer/weather" element={<WeatherPage />} />
              <Route path="/farmer/mandi-prices" element={<MandiPricesPage />} />
              <Route path="/farmer/mandi" element={<Navigate to="/farmer/mandi-prices" replace />} />
              <Route path="/farmer/irrigation" element={<IrrigationAdvisorPage />} />
              <Route path="/farmer/planner" element={<FarmPlannerPage />} />
              <Route path="/farmer/finance" element={<FinancePage />} />
              <Route path="/farmer/schemes" element={<SchemesPage />} />
              <Route path="/farmer/notifications" element={<NotificationsPage />} />
              <Route path="/farmer/reports" element={<ReportsPage />} />
              <Route path="/farmer/assistant" element={<AiAssistantPage />} />
            </Route>
          </Route>

          {/* Admin Console Routes */}
          <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
            <Route element={<DashboardLayout navItems={ADMIN_NAV_ITEMS} roleLabelKey="nav.adminControlCenter" />}>
              <Route path="/admin" element={<Navigate to="/admin/dashboard" replace />} />
              <Route path="/admin/dashboard" element={<AdminDashboardPage />} />
              <Route path="/admin/users" element={<AdminUsersPage />} />
              <Route path="/admin/farmers" element={<AdminFarmersPage />} />
              <Route path="/admin/farms" element={<AdminFarmsPage />} />
              <Route path="/admin/analytics" element={<AdminAnalyticsPage />} />
            </Route>
          </Route>

          {/* Fallback Redirect */}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
    </MotionConfig>
  );
}
