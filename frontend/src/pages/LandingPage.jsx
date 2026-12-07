import React from 'react';
import { Link } from 'react-router-dom';
import {
  FileSpreadsheet,
  Layers,
  Sliders,
  Eye,
  ShieldCheck,
  Zap,
  ArrowRight,
  Upload,
  CheckCircle2,
  FileText,
  Sparkles,
} from 'lucide-react';
import DropzoneUpload from '../components/DropzoneUpload';
import { useConversion } from '../hooks/useConversion';

const supportedFormats = [
  {
    ext: '.XLSX',
    name: 'Modern Excel',
    desc: 'Office Open XML workbooks with rich styling, charts & merged cells',
    badgeClass: 'bg-indigo-50 text-indigo-700 dark:bg-indigo-950/60 dark:text-indigo-300',
  },
  {
    ext: '.XLS',
    name: 'Legacy Excel 97-2003',
    desc: 'Binary HSSF spreadsheets with formulas, borders & column widths',
    badgeClass: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300',
  },
  {
    ext: '.XLSM',
    name: 'Macro-Enabled Excel',
    desc: 'Macro-safe workbook parsing without executing embedded VBA macros',
    badgeClass: 'bg-amber-50 text-amber-700 dark:bg-amber-950/60 dark:text-amber-300',
  },
  {
    ext: '.CSV',
    name: 'Comma-Separated',
    desc: 'Auto-formatted tabular CSV conversion with custom page layouts',
    badgeClass: 'bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-sky-300',
  },
];

const features = [
  {
    icon: Sparkles,
    title: 'Pixel-Accurate LibreOffice Engine',
    desc: 'Preserves cell borders, fonts, background fills, merged cells, charts, print areas, and column widths.',
  },
  {
    icon: Layers,
    title: 'Flexible Worksheet Selection',
    desc: 'Convert a single sheet, pick specific worksheets, or export the entire workbook as combined or individual PDFs.',
  },
  {
    icon: Sliders,
    title: 'Granular Page Customization',
    desc: 'Configure Portrait/Landscape orientation, A3–Legal paper sizes, custom margins, scaling, gridlines, and page ranges.',
  },
  {
    icon: Eye,
    title: 'Instant PDF Preview & Inspection',
    desc: 'Verified by Apache PDFBox for page counts and structural integrity with built-in browser PDF preview.',
  },
  {
    icon: ShieldCheck,
    title: 'Enterprise Security & Isolation',
    desc: 'Unique UUID storage names, path traversal protection, process timeouts, and zero macro execution.',
  },
  {
    icon: Zap,
    title: 'Persistent Conversion History',
    desc: 'Every conversion is tracked in MySQL so you can re-preview, re-download, or clean up past outputs anytime.',
  },
];

const steps = [
  {
    step: '01',
    icon: Upload,
    title: 'Upload Spreadsheet',
    desc: 'Drag and drop your .xlsx, .xls, .xlsm, or .csv file. Apache POI inspects worksheets and detects empty tabs.',
  },
  {
    step: '02',
    icon: Sliders,
    title: 'Select Sheets & Layout',
    desc: 'Choose specific sheets, orientation, page size, margins, scaling mode, gridlines, and combined or split output.',
  },
  {
    step: '03',
    icon: FileText,
    title: 'Preview & Download PDF',
    desc: 'LibreOffice headless renders your PDF accurately while PDFBox verifies pages for immediate preview and download.',
  },
];

export default function LandingPage() {
  const { handleFileUpload, isUploading, uploadProgress, error } = useConversion();

  return (
    <div className="animate-fade-in">
      {/* Hero Section */}
      <section className="relative overflow-hidden border-b border-slate-200/70 dark:border-slate-800/80 bg-gradient-to-b from-indigo-50/60 via-white to-slate-50 dark:from-indigo-950/25 dark:via-slate-950 dark:to-slate-950">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14 lg:py-20">
          <div className="grid lg:grid-cols-12 gap-10 lg:gap-12 items-center">
            <div className="lg:col-span-6 space-y-6">
              <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-indigo-100/80 dark:bg-indigo-950/70 border border-indigo-200/80 dark:border-indigo-800/60 text-indigo-700 dark:text-indigo-300 text-xs font-semibold">
                <FileSpreadsheet className="w-3.5 h-3.5" />
                <span>SheetFlow PDF &bull; Java 21 + LibreOffice Headless</span>
              </div>

              <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight text-slate-900 dark:text-white leading-[1.12]">
                Convert Excel to PDF in Seconds.
              </h1>

              <p className="text-base sm:text-lg text-slate-600 dark:text-slate-300 leading-relaxed max-w-xl">
                Transform complex spreadsheets into publication-ready PDF documents without losing
                borders, formulas, charts, merged cells, or print layouts. Built for precision,
                speed, and complete page control.
              </p>

              <div className="flex flex-wrap items-center gap-3 pt-1">
                <Link to="/dashboard" className="btn-primary py-3 px-6 text-base">
                  Open Converter Dashboard
                  <ArrowRight className="w-4 h-4" />
                </Link>
                <Link to="/history" className="btn-secondary py-3 px-5 text-base">
                  View History
                </Link>
              </div>

              <div className="flex flex-wrap items-center gap-x-6 gap-y-2 pt-2 text-xs font-medium text-slate-500 dark:text-slate-400">
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="w-4 h-4 text-emerald-500" />
                  Single &amp; Multi-Sheet Selection
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="w-4 h-4 text-emerald-500" />
                  Custom Page &amp; Scaling Controls
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="w-4 h-4 text-emerald-500" />
                  Combined or Individual PDFs
                </span>
              </div>
            </div>

            <div className="lg:col-span-6">
              <div className="saas-card p-4 sm:p-6 shadow-xl shadow-indigo-500/5">
                <DropzoneUpload
                  onFileSelected={(file) => handleFileUpload(file, { redirectToDashboard: true })}
                  isUploading={isUploading}
                  uploadProgress={uploadProgress}
                  error={error}
                  buttonLabel="Upload Excel File"
                />
                <div className="mt-4 flex items-center justify-between text-xs text-slate-500 dark:text-slate-400 px-1">
                  <span>Max file size: 50 MB</span>
                  <span>Macros disabled &bull; Auto-cleaned temp workspace</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Supported Formats */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14">
        <div className="text-center max-w-2xl mx-auto mb-10">
          <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
            Supported Spreadsheet Formats
          </h2>
          <p className="mt-2 text-sm sm:text-base text-slate-600 dark:text-slate-400">
            Full support for modern, legacy, macro-enabled, and delimited spreadsheet files.
          </p>
        </div>

        <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {supportedFormats.map((fmt) => (
            <div key={fmt.ext} className="saas-card p-5 hover:shadow-md hover:-translate-y-0.5">
              <span
                className={`inline-block px-2.5 py-1 rounded-lg text-xs font-bold tracking-wide ${fmt.badgeClass}`}
              >
                {fmt.ext}
              </span>
              <h3 className="mt-3 font-semibold text-base text-slate-900 dark:text-white">
                {fmt.name}
              </h3>
              <p className="mt-1.5 text-sm text-slate-600 dark:text-slate-400 leading-relaxed">
                {fmt.desc}
              </p>
            </div>
          ))}
        </div>
      </section>

      {/* Features Section */}
      <section className="bg-white dark:bg-slate-900/50 border-y border-slate-200/70 dark:border-slate-800/80 py-16">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center max-w-2xl mx-auto mb-12">
            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
              Built for Accurate Document Output
            </h2>
            <p className="mt-2 text-sm sm:text-base text-slate-600 dark:text-slate-400">
              Real spreadsheet rendering powered by Apache POI, LibreOffice Headless, and Apache PDFBox.
            </p>
          </div>

          <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-6">
            {features.map(({ icon: Icon, title, desc }) => (
              <div key={title} className="saas-card p-6 hover:border-indigo-300 dark:hover:border-indigo-700/70">
                <div className="w-10 h-10 rounded-xl bg-indigo-50 dark:bg-indigo-950/60 text-indigo-600 dark:text-indigo-400 flex items-center justify-center mb-4">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="font-semibold text-base text-slate-900 dark:text-white">{title}</h3>
                <p className="mt-2 text-sm text-slate-600 dark:text-slate-400 leading-relaxed">
                  {desc}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* How It Works */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
        <div className="text-center max-w-2xl mx-auto mb-12">
          <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
            How It Works
          </h2>
          <p className="mt-2 text-sm sm:text-base text-slate-600 dark:text-slate-400">
            Three streamlined steps from raw spreadsheet to verified PDF.
          </p>
        </div>

        <div className="grid md:grid-cols-3 gap-6">
          {steps.map(({ step, icon: Icon, title, desc }) => (
            <div key={step} className="saas-card p-6 relative">
              <div className="flex items-center justify-between mb-4">
                <div className="w-10 h-10 rounded-xl bg-emerald-50 dark:bg-emerald-950/50 text-emerald-600 dark:text-emerald-400 flex items-center justify-center">
                  <Icon className="w-5 h-5" />
                </div>
                <span className="font-mono text-2xl font-bold text-slate-200 dark:text-slate-800">
                  {step}
                </span>
              </div>
              <h3 className="font-semibold text-lg text-slate-900 dark:text-white">{title}</h3>
              <p className="mt-2 text-sm text-slate-600 dark:text-slate-400 leading-relaxed">
                {desc}
              </p>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
