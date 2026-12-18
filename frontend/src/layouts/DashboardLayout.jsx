import { useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { LogOut, Menu, ShieldCheck, X } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import BrandLogo from '../components/BrandLogo';
import FarmerAvatar from '../components/FarmerAvatar';
import LanguageSelector from '../components/LanguageSelector';
import { WheatStalkIllustration } from '../components/AgriDecorations';
import { PageTransition } from '../components/MotionPrimitives';
import { useAuth } from '../hooks/useAuth';

export default function DashboardLayout({ navItems, roleLabel, roleLabelKey }) {
  const { t } = useTranslation();
  const { user, profilePhotoSrc, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const isAdmin = user?.role === 'ADMIN';
  const sidebarBg = isAdmin ? 'bg-[#373B32]' : 'bg-[#164E4A]';
  const workspaceBg = isAdmin ? 'bg-[#E5D7BC]' : 'bg-[#E8DCC4]';

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const renderNav = (onNavigate, layoutGroup) => (
    <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
      {navItems.map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            onClick={onNavigate}
            className={({ isActive }) =>
              `relative flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-semibold transition-colors ${
                isActive
                  ? 'text-[#FAF4E8]'
                  : 'text-[#E8DCC4]/90 hover:bg-[#657C52]/35 hover:text-[#FAF4E8]'
              }`
            }
          >
            {({ isActive }) => (
              <>
                {isActive && (
                  <motion.span
                    layoutId={layoutGroup}
                    transition={{ type: 'spring', stiffness: 360, damping: 32 }}
                    className="absolute inset-0 rounded-xl bg-[#C47752] shadow-sm"
                  />
                )}
                <Icon className="relative z-10 h-4 w-4 shrink-0" />
                <span className="relative z-10 truncate">{item.labelKey ? t(item.labelKey) : item.label}</span>
              </>
            )}
          </NavLink>
        );
      })}
    </nav>
  );

  return (
    <div className={`min-h-screen ${workspaceBg} kn-grain-pattern flex`}>
      {/* Desktop Deep Teal / Charcoal Soil Sidebar */}
      <aside className={`hidden lg:flex lg:w-68 lg:flex-col lg:fixed lg:inset-y-0 border-r border-[#657C52]/40 ${sidebarBg} shadow-xl`}>
        <div className="flex items-center justify-between border-b border-[#657C52]/40 px-5 py-4">
          <BrandLogo to={isAdmin ? '/admin/dashboard' : '/farmer/dashboard'} light />
        </div>

        <div className="relative flex-1 flex flex-col overflow-hidden">
          {renderNav(undefined, 'kn-sidebar-active-desktop')}
          <div className="pointer-events-none absolute -right-4 bottom-12 opacity-10">
            <WheatStalkIllustration className="h-32 w-32 text-[#D8C39A]" />
          </div>
        </div>

        <div className="border-t border-[#657C52]/40 p-3">
          <button
            type="button"
            onClick={handleLogout}
            className="flex w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-semibold text-[#E8DCC4] hover:bg-[#C47752]/30 hover:text-[#FAF4E8] transition-colors cursor-pointer"
          >
            <LogOut className="h-4 w-4" />
            <span>{t('nav.logout')}</span>
          </button>
        </div>
      </aside>

      {/* Animated Mobile Sidebar Drawer */}
      <AnimatePresence>
        {sidebarOpen && (
          <div className="fixed inset-0 z-50 lg:hidden flex">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.2 }}
              className="fixed inset-0 bg-[#373B32]/65 backdrop-blur-xs"
              onClick={() => setSidebarOpen(false)}
            />
            <motion.aside
              initial={{ x: -290 }}
              animate={{ x: 0 }}
              exit={{ x: -290 }}
              transition={{ type: 'spring', stiffness: 320, damping: 32 }}
              className={`relative z-10 flex w-72 max-w-[85vw] flex-col ${sidebarBg} border-r border-[#657C52]/40 h-full shadow-2xl`}
            >
              <div className="flex items-center justify-between border-b border-[#657C52]/40 px-5 py-4">
                <BrandLogo to={isAdmin ? '/admin/dashboard' : '/farmer/dashboard'} light />
                <button
                  type="button"
                  onClick={() => setSidebarOpen(false)}
                  className="rounded-lg p-1.5 text-[#E8DCC4] hover:bg-[#657C52]/40 cursor-pointer"
                  aria-label={t('nav.closeSidebar')}
                >
                  <X className="h-5 w-5" />
                </button>
              </div>
              {isAdmin && (
                <div className="px-3 pt-3">
                  <Link
                    to="/admin/dashboard"
                    onClick={() => setSidebarOpen(false)}
                    className="flex items-center gap-2.5 rounded-xl border border-[#C47752]/65 bg-[#C47752]/25 px-3.5 py-2.5 text-sm font-bold text-[#FAF4E8] hover:bg-[#C47752] transition-colors"
                  >
                    <ShieldCheck className="h-4 w-4 text-[#E8DCC4] shrink-0" />
                    <span>{t('nav.adminPanel')}</span>
                  </Link>
                </div>
              )}
              {renderNav(() => setSidebarOpen(false), 'kn-sidebar-active-mobile')}
              <div className="border-t border-[#657C52]/40 p-3">
                <button
                  type="button"
                  onClick={handleLogout}
                  className="flex w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-semibold text-[#E8DCC4] hover:bg-[#C47752]/30 hover:text-[#FAF4E8] transition-colors cursor-pointer"
                >
                  <LogOut className="h-4 w-4" />
                  <span>{t('nav.logout')}</span>
                </button>
              </div>
            </motion.aside>
          </div>
        )}
      </AnimatePresence>

      {/* Warm Wheat Cream Workspace Content */}
      <div className="flex-1 lg:pl-68 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 border-b border-[#D8C39A] bg-[#D8C39A]/75 backdrop-blur-md px-4 py-3 sm:px-6 lg:px-8 flex items-center justify-between gap-2 sm:gap-4">
          <div className="flex items-center gap-2 sm:gap-3 min-w-0">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden rounded-lg p-2 text-[#164E4A] hover:bg-[#E8DCC4] cursor-pointer"
              aria-label={t('nav.openMenu')}
            >
              <Menu className="h-5 w-5" />
            </button>
            <span
              className={`inline-flex items-center rounded-full px-3 sm:px-3.5 py-1 text-xs font-bold tracking-wide truncate ${
                isAdmin
                  ? 'bg-[#373B32] text-[#E8DCC4] border border-[#C47752]/60'
                  : 'bg-[#164E4A] text-[#E8DCC4]'
              }`}
            >
              {roleLabelKey ? t(roleLabelKey) : roleLabel}
            </span>
          </div>

          <div className="flex items-center gap-2 sm:gap-3 min-w-0">
            {isAdmin && (
              <Link
                to="/admin/dashboard"
                className={`hidden sm:inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-bold shadow-xs transition-colors ${
                  location.pathname === '/admin/dashboard'
                    ? 'border-[#C47752] bg-[#C47752] text-[#FAF4E8]'
                    : 'border-[#164E4A]/35 bg-[#164E4A] text-[#E8DCC4] hover:bg-[#12403D] hover:text-[#FAF4E8]'
                }`}
              >
                <ShieldCheck className="h-3.5 w-3.5 shrink-0" />
                <span>{t('nav.adminPanel')}</span>
              </Link>
            )}

            <LanguageSelector variant="surface" />

            <Link
              to={isAdmin ? '/admin/dashboard' : '/farmer/profile'}
              className="flex items-center gap-2.5 sm:gap-3 min-w-0 rounded-xl px-1.5 sm:px-2 py-1 hover:bg-[#E8DCC4]/55 transition-colors"
              title={isAdmin ? t('nav.adminConsoleTooltip') : t('nav.viewProfileTooltip')}
            >
              <div className="hidden sm:block text-right min-w-0">
                <p className="text-sm font-bold text-[#164E4A] truncate">{user?.fullName || t('enums.FARMER')}</p>
                <p className="text-xs text-[#373B32]/80 truncate">{user?.email}</p>
              </div>
              <FarmerAvatar src={isAdmin ? '' : profilePhotoSrc} name={user?.fullName || t('enums.FARMER')} size="sm" />
            </Link>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          <PageTransition key={location.pathname}>
            <Outlet />
          </PageTransition>
        </main>
      </div>
    </div>
  );
}
