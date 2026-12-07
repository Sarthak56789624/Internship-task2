import React from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowLeft,
  Sparkles,
  Loader2,
  AlertCircle,
  CheckSquare,
  Square,
  FileText,
  Files,
  Sliders,
} from 'lucide-react';
import { useAppContext, DEFAULT_PDF_SETTINGS } from '../context/AppContext';
import { useConversion } from '../hooks/useConversion';

const PAGE_SIZES = [
  { id: 'A4', label: 'A4', dims: '210 × 297 mm' },
  { id: 'A3', label: 'A3', dims: '297 × 420 mm' },
  { id: 'A5', label: 'A5', dims: '148 × 210 mm' },
  { id: 'LETTER', label: 'Letter', dims: '8.5 × 11 in' },
  { id: 'LEGAL', label: 'Legal', dims: '8.5 × 14 in' },
];

const MARGIN_PRESETS = [
  { id: 'NORMAL', label: 'Normal', desc: '0.75" top/bottom, 0.70" sides' },
  { id: 'NARROW', label: 'Narrow', desc: '0.25" all sides' },
  { id: 'WIDE', label: 'Wide', desc: '1.00" all sides' },
  { id: 'CUSTOM', label: 'Custom', desc: 'Specify exact inches' },
];

const SCALING_OPTIONS = [
  {
    id: 'FIT_ALL_COLUMNS',
    label: 'Fit all columns on one page',
    desc: 'Prevents horizontal column splitting across pages',
  },
  {
    id: 'FIT_ONE_PAGE',
    label: 'Fit entire worksheet on one page',
    desc: 'Scales both width and height to fit 1 page per sheet',
  },
  {
    id: 'ACTUAL_SIZE',
    label: 'Actual size (100%)',
    desc: 'Renders spreadsheet at native scale without shrinking',
  },
  {
    id: 'CUSTOM',
    label: 'Custom scaling',
    desc: 'Set a custom percentage scale (10% – 400%)',
  },
];

export default function CustomizePage() {
  const {
    uploadedFile,
    workbookInfo,
    selectedSheets,
    toggleSheet,
    selectAllSheets,
    deselectAllSheets,
    pdfSettings,
    updatePdfSettings,
  } = useAppContext();

  const { isConverting, error, handleConvert } = useConversion();
  const sheets = workbookInfo?.sheets || [];

  const updateCustomMargin = (side, value) => {
    const parsed = parseFloat(value);
    updatePdfSettings({
      customMargins: {
        ...pdfSettings.customMargins,
        [side]: Number.isNaN(parsed) ? 0 : Math.max(0, Math.min(5, parsed)),
      },
    });
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-10 space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
            PDF Customization
          </h1>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            Fine-tune page setup, margins, scaling, print options, and worksheet output.
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <Link to="/dashboard" className="btn-secondary">
            <ArrowLeft className="w-4 h-4" />
            Back to Dashboard
          </Link>
          <button
            type="button"
            onClick={() => updatePdfSettings(DEFAULT_PDF_SETTINGS)}
            className="btn-secondary"
          >
            Reset Defaults
          </button>
        </div>
      </div>

      {!uploadedFile && (
        <div className="saas-card p-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 border-amber-200 dark:border-amber-800/60 bg-amber-50/50 dark:bg-amber-950/20">
          <div className="flex items-start gap-3">
            <AlertCircle className="w-5 h-5 text-amber-600 dark:text-amber-400 shrink-0 mt-0.5" />
            <div>
              <p className="font-semibold text-sm text-slate-900 dark:text-white">
                No spreadsheet uploaded yet
              </p>
              <p className="text-xs text-slate-600 dark:text-slate-400 mt-0.5">
                You can pre-configure your PDF settings here, then upload a file on the Dashboard.
              </p>
            </div>
          </div>
          <Link to="/dashboard" className="btn-primary shrink-0">
            Upload File
          </Link>
        </div>
      )}

      <div className="grid lg:grid-cols-12 gap-6">
        {/* Main Settings */}
        <div className="lg:col-span-8 space-y-6">
          {/* 1. Page Orientation & 2. Page Size */}
          <div className="saas-card p-6 space-y-6">
            <div>
              <h2 className="font-semibold text-base text-slate-900 dark:text-white mb-3">
                1. Page Orientation
              </h2>
              <div className="grid grid-cols-2 gap-3">
                {[
                  { id: 'PORTRAIT', label: 'Portrait', desc: 'Vertical layout (tall)' },
                  { id: 'LANDSCAPE', label: 'Landscape', desc: 'Horizontal layout (wide)' },
                ].map((opt) => (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => updatePdfSettings({ orientation: opt.id })}
                    className={`p-4 rounded-xl border text-left flex items-center gap-3.5 transition-all ${
                      pdfSettings.orientation === opt.id
                        ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/40'
                        : 'border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <div
                      className={`border-2 rounded ${
                        opt.id === 'PORTRAIT' ? 'w-6 h-8' : 'w-8 h-6'
                      } ${
                        pdfSettings.orientation === opt.id
                          ? 'border-indigo-600 bg-indigo-100 dark:bg-indigo-900/50'
                          : 'border-slate-400 dark:border-slate-600'
                      }`}
                    />
                    <div>
                      <p className="font-semibold text-sm text-slate-900 dark:text-white">
                        {opt.label}
                      </p>
                      <p className="text-xs text-slate-500 dark:text-slate-400">{opt.desc}</p>
                    </div>
                  </button>
                ))}
              </div>
            </div>

            <div className="pt-4 border-t border-slate-100 dark:border-slate-800">
              <h2 className="font-semibold text-base text-slate-900 dark:text-white mb-3">
                2. Page Size
              </h2>
              <div className="grid grid-cols-2 sm:grid-cols-5 gap-2.5">
                {PAGE_SIZES.map((size) => (
                  <button
                    key={size.id}
                    type="button"
                    onClick={() => updatePdfSettings({ pageSize: size.id })}
                    className={`p-3 rounded-xl border text-center transition-all ${
                      pdfSettings.pageSize === size.id
                        ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/40 text-indigo-700 dark:text-indigo-300'
                        : 'border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <p className="font-semibold text-sm">{size.label}</p>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
                      {size.dims}
                    </p>
                  </button>
                ))}
              </div>
            </div>
          </div>

          {/* 3. Margins */}
          <div className="saas-card p-6 space-y-4">
            <h2 className="font-semibold text-base text-slate-900 dark:text-white">3. Margins</h2>
            <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-3">
              {MARGIN_PRESETS.map((preset) => (
                <button
                  key={preset.id}
                  type="button"
                  onClick={() => updatePdfSettings({ marginPreset: preset.id })}
                  className={`p-3.5 rounded-xl border text-left transition-all ${
                    pdfSettings.marginPreset === preset.id
                      ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/40'
                      : 'border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                  }`}
                >
                  <p className="font-semibold text-sm text-slate-900 dark:text-white">
                    {preset.label}
                  </p>
                  <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">{preset.desc}</p>
                </button>
              ))}
            </div>

            {pdfSettings.marginPreset === 'CUSTOM' && (
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-3 border-t border-slate-100 dark:border-slate-800 animate-fade-in">
                {['top', 'bottom', 'left', 'right'].map((side) => (
                  <div key={side}>
                    <label className="block text-xs font-medium text-slate-600 dark:text-slate-400 capitalize mb-1">
                      {side} (in)
                    </label>
                    <input
                      type="number"
                      step="0.05"
                      min="0"
                      max="5"
                      value={pdfSettings.customMargins[side]}
                      onChange={(e) => updateCustomMargin(side, e.target.value)}
                      className="w-full px-3 py-2 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                    />
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* 4. Scaling */}
          <div className="saas-card p-6 space-y-4">
            <h2 className="font-semibold text-base text-slate-900 dark:text-white">4. Scaling</h2>
            <div className="grid sm:grid-cols-2 gap-3">
              {SCALING_OPTIONS.map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => updatePdfSettings({ scalingOption: opt.id })}
                  className={`p-4 rounded-xl border text-left transition-all ${
                    pdfSettings.scalingOption === opt.id
                      ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/40'
                      : 'border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                  }`}
                >
                  <p className="font-semibold text-sm text-slate-900 dark:text-white">{opt.label}</p>
                  <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">{opt.desc}</p>
                </button>
              ))}
            </div>

            {pdfSettings.scalingOption === 'CUSTOM' && (
              <div className="pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center gap-4 animate-fade-in">
                <label className="text-sm font-medium text-slate-700 dark:text-slate-300">
                  Scale Percentage:
                </label>
                <input
                  type="range"
                  min="10"
                  max="400"
                  step="5"
                  value={pdfSettings.customScalePercent}
                  onChange={(e) =>
                    updatePdfSettings({ customScalePercent: Number(e.target.value) })
                  }
                  className="flex-1 accent-indigo-600"
                />
                <input
                  type="number"
                  min="10"
                  max="400"
                  value={pdfSettings.customScalePercent}
                  onChange={(e) =>
                    updatePdfSettings({
                      customScalePercent: Math.max(10, Math.min(400, Number(e.target.value) || 100)),
                    })
                  }
                  className="w-20 px-2.5 py-1.5 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm text-center"
                />
                <span className="text-sm text-slate-500">%</span>
              </div>
            )}
          </div>

          {/* 5. Additional Options */}
          <div className="saas-card p-6 space-y-5">
            <h2 className="font-semibold text-base text-slate-900 dark:text-white">
              5. Additional Print &amp; Output Options
            </h2>

            <div className="grid sm:grid-cols-2 gap-3">
              <label className="flex items-start gap-3 p-3.5 rounded-xl border border-slate-200 dark:border-slate-800 cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800/40">
                <input
                  type="checkbox"
                  checked={pdfSettings.showGridlines}
                  onChange={(e) => updatePdfSettings({ showGridlines: e.target.checked })}
                  className="mt-0.5 w-4 h-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                />
                <div>
                  <span className="font-medium text-sm text-slate-900 dark:text-white block">
                    Show gridlines
                  </span>
                  <span className="text-xs text-slate-500 dark:text-slate-400">
                    Print cell border gridlines across the spreadsheet
                  </span>
                </div>
              </label>

              <label className="flex items-start gap-3 p-3.5 rounded-xl border border-slate-200 dark:border-slate-800 cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800/40">
                <input
                  type="checkbox"
                  checked={pdfSettings.showRowColHeadings}
                  onChange={(e) => updatePdfSettings({ showRowColHeadings: e.target.checked })}
                  className="mt-0.5 w-4 h-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                />
                <div>
                  <span className="font-medium text-sm text-slate-900 dark:text-white block">
                    Show row &amp; column headings
                  </span>
                  <span className="text-xs text-slate-500 dark:text-slate-400">
                    Include A, B, C column letters and 1, 2, 3 row numbers
                  </span>
                </div>
              </label>
            </div>

            <div className="grid sm:grid-cols-2 gap-4 pt-2 border-t border-slate-100 dark:border-slate-800">
              <div className="space-y-2">
                <label className="flex items-center gap-2.5 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={pdfSettings.repeatHeaderRows}
                    onChange={(e) => updatePdfSettings({ repeatHeaderRows: e.target.checked })}
                    className="w-4 h-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                  />
                  <span className="font-medium text-sm text-slate-900 dark:text-white">
                    Repeat header rows on each page
                  </span>
                </label>
                {pdfSettings.repeatHeaderRows && (
                  <input
                    type="text"
                    placeholder="e.g. 1:1 or 1:2"
                    value={pdfSettings.headerRowsRange}
                    onChange={(e) => updatePdfSettings({ headerRowsRange: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm font-mono focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  />
                )}
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Repeats specified top rows (e.g., 1:1) across multi-page tables.
                </p>
              </div>

              <div className="space-y-2">
                <label className="block font-medium text-sm text-slate-900 dark:text-white">
                  Page ranges (optional)
                </label>
                <input
                  type="text"
                  placeholder="All pages (or e.g. 1-3, 5)"
                  value={pdfSettings.pageRange}
                  onChange={(e) => updatePdfSettings({ pageRange: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm font-mono focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                />
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Leave blank to keep all pages, or specify ranges like 1-2, 4.
                </p>
              </div>
            </div>

            <div className="pt-3 border-t border-slate-100 dark:border-slate-800 space-y-2">
              <span className="block font-medium text-sm text-slate-900 dark:text-white">
                PDF Output Grouping
              </span>
              <div className="grid sm:grid-cols-2 gap-3">
                <button
                  type="button"
                  onClick={() => updatePdfSettings({ outputMode: 'COMBINED' })}
                  className={`p-3 rounded-xl border text-left flex items-center gap-3 ${
                    pdfSettings.outputMode === 'COMBINED'
                      ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/40 text-indigo-700 dark:text-indigo-300'
                      : 'border-slate-200 dark:border-slate-800'
                  }`}
                >
                  <FileText className="w-4 h-4 shrink-0" />
                  <div>
                    <p className="text-sm font-semibold">Combined PDF</p>
                    <p className="text-xs opacity-80">All selected sheets in one PDF</p>
                  </div>
                </button>
                <button
                  type="button"
                  onClick={() => updatePdfSettings({ outputMode: 'INDIVIDUAL' })}
                  className={`p-3 rounded-xl border text-left flex items-center gap-3 ${
                    pdfSettings.outputMode === 'INDIVIDUAL'
                      ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/40 text-indigo-700 dark:text-indigo-300'
                      : 'border-slate-200 dark:border-slate-800'
                  }`}
                >
                  <Files className="w-4 h-4 shrink-0" />
                  <div>
                    <p className="text-sm font-semibold">Individual Sheet PDFs</p>
                    <p className="text-xs opacity-80">One separate PDF per selected sheet</p>
                  </div>
                </button>
              </div>
            </div>
          </div>
        </div>

        {/* Sidebar: Live Layout Schematic, Sheet Selection & Convert */}
        <div className="lg:col-span-4 space-y-6">
          {/* Page Schematic */}
          <div className="saas-card p-6 space-y-4">
            <div className="flex items-center gap-2">
              <Sliders className="w-4 h-4 text-indigo-600 dark:text-indigo-400" />
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                Page Layout Preview
              </h3>
            </div>

            <div className="flex items-center justify-center py-6 bg-slate-100 dark:bg-slate-950 rounded-xl border border-slate-200/70 dark:border-slate-800">
              <div
                className={`bg-white dark:bg-slate-900 border border-slate-300 dark:border-slate-700 shadow-md rounded transition-all duration-200 flex flex-col justify-between ${
                  pdfSettings.orientation === 'LANDSCAPE' ? 'w-44 h-32' : 'w-32 h-44'
                } ${
                  pdfSettings.marginPreset === 'NARROW'
                    ? 'p-1.5'
                    : pdfSettings.marginPreset === 'WIDE'
                    ? 'p-4'
                    : 'p-2.5'
                }`}
              >
                <div
                  className={`w-full h-full rounded-sm overflow-hidden grid grid-cols-4 grid-rows-5 ${
                    pdfSettings.showGridlines
                      ? 'border border-slate-300 dark:border-slate-700 divide-x divide-y divide-slate-200 dark:divide-slate-800'
                      : ''
                  }`}
                >
                  {Array.from({ length: 20 }).map((_, idx) => (
                    <div
                      key={idx}
                      className={`${
                        idx < 4
                          ? 'bg-indigo-100/80 dark:bg-indigo-900/40'
                          : 'bg-slate-50/40 dark:bg-slate-950/30'
                      }`}
                    />
                  ))}
                </div>
              </div>
            </div>

            <div className="text-xs text-slate-600 dark:text-slate-400 space-y-1.5">
              <div className="flex justify-between">
                <span>Paper &amp; Orientation:</span>
                <strong className="text-slate-900 dark:text-white">
                  {pdfSettings.pageSize} &bull; {pdfSettings.orientation}
                </strong>
              </div>
              <div className="flex justify-between">
                <span>Scaling:</span>
                <strong className="text-slate-900 dark:text-white">
                  {pdfSettings.scalingOption === 'CUSTOM'
                    ? `${pdfSettings.customScalePercent}%`
                    : pdfSettings.scalingOption.replaceAll('_', ' ')}
                </strong>
              </div>
              <div className="flex justify-between">
                <span>Margins:</span>
                <strong className="text-slate-900 dark:text-white">
                  {pdfSettings.marginPreset}
                </strong>
              </div>
            </div>
          </div>

          {/* Worksheet Selector */}
          {sheets.length > 0 && (
            <div className="saas-card p-6 space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                  Selected Worksheets ({selectedSheets.length}/{sheets.length})
                </h3>
                <div className="flex gap-1.5">
                  <button
                    type="button"
                    onClick={selectAllSheets}
                    title="Select all"
                    className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-600 dark:text-slate-400"
                  >
                    <CheckSquare className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={deselectAllSheets}
                    title="Deselect all"
                    className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-600 dark:text-slate-400"
                  >
                    <Square className="w-4 h-4" />
                  </button>
                </div>
              </div>

              <div className="space-y-1.5 max-h-48 overflow-y-auto">
                {sheets.map((s) => (
                  <label
                    key={s.index}
                    className="flex items-center gap-2.5 p-2 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800/50 cursor-pointer text-sm"
                  >
                    <input
                      type="checkbox"
                      checked={selectedSheets.includes(s.name)}
                      onChange={() => toggleSheet(s.name)}
                      className="w-4 h-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                    />
                    <span className="truncate text-slate-800 dark:text-slate-200">{s.name}</span>
                  </label>
                ))}
              </div>
            </div>
          )}

          {error && (
            <div className="p-3.5 rounded-xl bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-800/60 text-rose-700 dark:text-rose-300 text-xs flex items-start gap-2">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          <button
            type="button"
            disabled={!uploadedFile || isConverting || selectedSheets.length === 0}
            onClick={() => handleConvert({ navigateOnSuccess: true })}
            className="btn-primary w-full py-3.5 text-base"
          >
            {isConverting ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" />
                Converting to PDF...
              </>
            ) : (
              <>
                <Sparkles className="w-4 h-4" />
                Convert with These Settings
              </>
            )}
          </button>
        </div>
      </div>
    </div>
  );
}
