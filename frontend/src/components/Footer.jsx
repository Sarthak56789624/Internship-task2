import React from 'react';
import { Link } from 'react-router-dom';
import { FileSpreadsheet, ShieldCheck } from 'lucide-react';

export default function Footer() {
  return (
    <footer className="border-t border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-950 mt-auto">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-6">
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-indigo-600 to-emerald-500 flex items-center justify-center text-white">
              <FileSpreadsheet className="w-4 h-4" />
            </div>
            <div>
              <p className="font-semibold text-sm text-slate-900 dark:text-white">
                SheetFlow PDF Converter
              </p>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Powered by Java 21, Spring Boot, Apache POI, LibreOffice Headless &amp; PDFBox
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-5 text-xs font-medium text-slate-600 dark:text-slate-400">
            <Link to="/dashboard" className="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
              Dashboard
            </Link>
            <Link to="/customize" className="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
              PDF Settings
            </Link>
            <Link to="/history" className="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
              Conversion History
            </Link>
            <span className="inline-flex items-center gap-1 text-emerald-600 dark:text-emerald-400">
              <ShieldCheck className="w-3.5 h-3.5" />
              Macro-Safe Processing
            </span>
          </div>
        </div>
        <div className="mt-6 pt-5 border-t border-slate-100 dark:border-slate-900 flex flex-col sm:flex-row items-center justify-between gap-2 text-xs text-slate-400">
          <span>Supports .xlsx, .xls, .xlsm, and .csv spreadsheets up to 50 MB</span>
          <span>&copy; {new Date().getFullYear()} SheetFlow PDF. All rights reserved.</span>
        </div>
      </div>
    </footer>
  );
}
