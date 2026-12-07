import React from 'react';
import { Link, NavLink } from 'react-router-dom';
import {
  FileSpreadsheet,
  Sun,
  Moon,
  LayoutDashboard,
  Sliders,
  FileCheck2,
  History,
  Home,
} from 'lucide-react';
import { useAppContext } from '../context/AppContext';

const navItems = [
  { to: '/', label: 'Home', icon: Home },
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/customize', label: 'Customize', icon: Sliders },
  { to: '/results', label: 'Results', icon: FileCheck2 },
  { to: '/history', label: 'History', icon: History },
];

export default function Navbar() {
  const { theme, toggleTheme, backendHealth } = useAppContext();

  const libreOk = backendHealth?.libreOfficeAvailable;
  const apiUp = backendHealth?.status === 'UP';

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200/80 dark:border-slate-800 bg-white/85 dark:bg-slate-950/85 backdrop-blur-md">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
        <Link to="/" className="flex items-center gap-2.5 group shrink-0">
          <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-indigo-600 to-emerald-500 flex items-center justify-center text-white shadow-sm shadow-indigo-500/20 group-hover:scale-105 transition-transform">
            <FileSpreadsheet className="w-5 h-5" />
          </div>
          <div className="flex flex-col leading-tight">
            <span className="font-bold text-base tracking-tight text-slate-900 dark:text-white">
              SheetFlow<span className="text-indigo-600 dark:text-indigo-400">PDF</span>
            </span>
            <span className="text-[11px] font-medium text-slate-500 dark:text-slate-400 hidden sm:block">
              Enterprise Excel Converter
            </span>
          </div>
        </Link>

        <nav className="hidden md:flex items-center gap-1 bg-slate-100/80 dark:bg-slate-900 p-1 rounded-xl border border-slate-200/60 dark:border-slate-800">
          {navItems.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to === '/'}
              className={({ isActive }) =>
                `flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-all duration-150 ${
                  isActive
                    ? 'bg-white dark:bg-slate-800 text-indigo-600 dark:text-indigo-400 shadow-sm'
                    : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
                }`
              }
            >
              <Icon className="w-4 h-4" />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="flex items-center gap-2.5">
          <div
            title={
              apiUp
                ? libreOk
                  ? `Engine Ready (${backendHealth?.libreOfficeVersion || 'LibreOffice'})`
                  : 'Backend UP — LibreOffice not detected'
                : 'Backend API offline'
            }
            className={`hidden sm:inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium border ${
              apiUp && libreOk
                ? 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-950/40 dark:text-emerald-400 dark:border-emerald-800/60'
                : apiUp
                ? 'bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-950/40 dark:text-amber-400 dark:border-amber-800/60'
                : 'bg-slate-100 text-slate-600 border-slate-200 dark:bg-slate-900 dark:text-slate-400 dark:border-slate-800'
            }`}
          >
            <span
              className={`w-1.5 h-1.5 rounded-full ${
                apiUp && libreOk
                  ? 'bg-emerald-500 animate-pulse'
                  : apiUp
                  ? 'bg-amber-500'
                  : 'bg-slate-400'
              }`}
            />
            <span>{apiUp && libreOk ? 'Engine Ready' : apiUp ? 'No LibreOffice' : 'Offline'}</span>
          </div>

          <button
            type="button"
            onClick={toggleTheme}
            aria-label="Toggle theme"
            className="p-2 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            {theme === 'dark' ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4" />}
          </button>
        </div>
      </div>

      {/* Mobile Nav */}
      <div className="md:hidden border-t border-slate-200/70 dark:border-slate-800 px-2 py-1.5 flex items-center justify-around overflow-x-auto">
        {navItems.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            end={to === '/'}
            className={({ isActive }) =>
              `flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-medium whitespace-nowrap ${
                isActive
                  ? 'bg-indigo-50 dark:bg-indigo-950/50 text-indigo-600 dark:text-indigo-400'
                  : 'text-slate-600 dark:text-slate-400'
              }`
            }
          >
            <Icon className="w-3.5 h-3.5" />
            <span>{label}</span>
          </NavLink>
        ))}
      </div>
    </header>
  );
}
