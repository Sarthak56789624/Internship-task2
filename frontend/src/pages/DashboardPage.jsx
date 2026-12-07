import React from 'react';
import { Link } from 'react-router-dom';
import {
  FileSpreadsheet,
  CheckSquare,
  Square,
  Sliders,
  ArrowRight,
  Loader2,
  AlertCircle,
  CheckCircle2,
  Files,
  FileText,
  Sparkles,
  RefreshCw,
} from 'lucide-react';
import DropzoneUpload from '../components/DropzoneUpload';
import StatusBadge from '../components/StatusBadge';
import { useAppContext } from '../context/AppContext';
import { useConversion } from '../hooks/useConversion';
import { formatBytes, formatDate } from '../services/formatters';

export default function DashboardPage() {
  const {
    uploadedFile,
    workbookInfo,
    selectedSheets,
    toggleSheet,
    selectAllSheets,
    deselectAllSheets,
    pdfSettings,
    updatePdfSettings,
    resetWorkflow,
  } = useAppContext();

  const {
    isUploading,
    uploadProgress,
    isConverting,
    conversionStage,
    error,
    handleFileUpload,
    handleConvert,
  } = useConversion();

  const sheets = workbookInfo?.sheets || [];
  const allSelected = sheets.length > 0 && selectedSheets.length === sheets.length;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-10 space-y-8 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
            Conversion Dashboard
          </h1>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            Upload a workbook, inspect worksheets, choose export sheets, and convert to PDF.
          </p>
        </div>

        {uploadedFile && (
          <div className="flex items-center gap-2.5">
            <button type="button" onClick={resetWorkflow} className="btn-secondary">
              <RefreshCw className="w-4 h-4" />
              New Upload
            </button>
            <Link to="/customize" className="btn-secondary">
              <Sliders className="w-4 h-4" />
              Customize PDF
            </Link>
          </div>
        )}
      </div>

      {/* Upload Section */}
      <div className="saas-card p-6">
        <DropzoneUpload
          compact={Boolean(uploadedFile)}
          onFileSelected={(file) => handleFileUpload(file)}
          isUploading={isUploading}
          uploadProgress={uploadProgress}
          error={error}
          buttonLabel={uploadedFile ? 'Replace Spreadsheet' : 'Upload Excel File'}
        />
      </div>

      {uploadedFile && workbookInfo && (
        <div className="grid lg:grid-cols-12 gap-6 animate-slide-up">
          {/* Left: File & Workbook Metadata */}
          <div className="lg:col-span-5 space-y-6">
            <div className="saas-card p-6 space-y-5">
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0">
                  <div className="w-11 h-11 rounded-xl bg-indigo-50 dark:bg-indigo-950/60 text-indigo-600 dark:text-indigo-400 flex items-center justify-center shrink-0">
                    <FileSpreadsheet className="w-6 h-6" />
                  </div>
                  <div className="min-w-0">
                    <h2 className="font-semibold text-base text-slate-900 dark:text-white truncate">
                      {uploadedFile.originalFilename}
                    </h2>
                    <p className="text-xs text-slate-500 dark:text-slate-400">
                      Uploaded {formatDate(uploadedFile.uploadDate)}
                    </p>
                  </div>
                </div>
                <span className="px-2.5 py-1 rounded-lg text-xs font-bold uppercase bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 shrink-0">
                  {uploadedFile.fileType}
                </span>
              </div>

              <div className="grid grid-cols-2 gap-3 pt-2 border-t border-slate-100 dark:border-slate-800">
                <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-950/60 border border-slate-200/60 dark:border-slate-800">
                  <p className="text-xs text-slate-500 dark:text-slate-400">File Size</p>
                  <p className="mt-1 font-semibold text-sm text-slate-900 dark:text-white">
                    {formatBytes(uploadedFile.fileSize)}
                  </p>
                </div>
                <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-950/60 border border-slate-200/60 dark:border-slate-800">
                  <p className="text-xs text-slate-500 dark:text-slate-400">Worksheets</p>
                  <p className="mt-1 font-semibold text-sm text-slate-900 dark:text-white">
                    {workbookInfo.sheetCount} {workbookInfo.sheetCount === 1 ? 'sheet' : 'sheets'}
                  </p>
                </div>
                <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-950/60 border border-slate-200/60 dark:border-slate-800">
                  <p className="text-xs text-slate-500 dark:text-slate-400">Non-Empty Sheets</p>
                  <p className="mt-1 font-semibold text-sm text-slate-900 dark:text-white">
                    {workbookInfo.nonEmptySheetCount}
                  </p>
                </div>
                <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-950/60 border border-slate-200/60 dark:border-slate-800">
                  <p className="text-xs text-slate-500 dark:text-slate-400">Selected</p>
                  <p className="mt-1 font-semibold text-sm text-indigo-600 dark:text-indigo-400">
                    {selectedSheets.length} of {sheets.length}
                  </p>
                </div>
              </div>

              {/* Quick Output Mode & Active PDF Settings Summary */}
              <div className="pt-2 border-t border-slate-100 dark:border-slate-800 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                    Output Mode
                  </span>
                  <Link
                    to="/customize"
                    className="text-xs font-medium text-indigo-600 dark:text-indigo-400 hover:underline"
                  >
                    Full Settings &rarr;
                  </Link>
                </div>

                <div className="grid grid-cols-2 gap-2.5">
                  <button
                    type="button"
                    onClick={() => updatePdfSettings({ outputMode: 'COMBINED' })}
                    className={`p-3 rounded-xl border text-left transition-all ${
                      pdfSettings.outputMode === 'COMBINED'
                        ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/40 text-indigo-700 dark:text-indigo-300'
                        : 'border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <div className="flex items-center gap-2 font-semibold text-xs">
                      <FileText className="w-4 h-4" />
                      Combined PDF
                    </div>
                    <p className="text-[11px] opacity-80 mt-1">Single merged PDF file</p>
                  </button>

                  <button
                    type="button"
                    onClick={() => updatePdfSettings({ outputMode: 'INDIVIDUAL' })}
                    className={`p-3 rounded-xl border text-left transition-all ${
                      pdfSettings.outputMode === 'INDIVIDUAL'
                        ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/40 text-indigo-700 dark:text-indigo-300'
                        : 'border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <div className="flex items-center gap-2 font-semibold text-xs">
                      <Files className="w-4 h-4" />
                      Individual PDFs
                    </div>
                    <p className="text-[11px] opacity-80 mt-1">Separate PDF per sheet</p>
                  </button>
                </div>

                <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-950/60 text-xs text-slate-600 dark:text-slate-400 flex flex-wrap gap-x-4 gap-y-1">
                  <span>
                    Page: <strong className="text-slate-800 dark:text-slate-200">{pdfSettings.pageSize}</strong>
                  </span>
                  <span>
                    Orientation:{' '}
                    <strong className="text-slate-800 dark:text-slate-200">{pdfSettings.orientation}</strong>
                  </span>
                  <span>
                    Gridlines:{' '}
                    <strong className="text-slate-800 dark:text-slate-200">
                      {pdfSettings.showGridlines ? 'On' : 'Off'}
                    </strong>
                  </span>
                </div>
              </div>
            </div>

            {/* Conversion Status & Progress Indicator */}
            <div className="saas-card p-6 space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                  Conversion Status
                </h3>
                <StatusBadge
                  status={
                    isConverting ? 'PROCESSING' : error ? 'FAILED' : 'READY'
                  }
                />
              </div>

              {isConverting ? (
                <div className="space-y-2.5">
                  <div className="flex items-center gap-2 text-sm text-indigo-600 dark:text-indigo-400 font-medium">
                    <Loader2 className="w-4 h-4 animate-spin shrink-0" />
                    <span>{conversionStage || 'Converting workbook via LibreOffice Headless...'}</span>
                  </div>
                  <div className="h-2 w-full rounded-full bg-slate-200 dark:bg-slate-800 overflow-hidden">
                    <div className="h-full w-2/3 bg-indigo-600 rounded-full animate-pulse" />
                  </div>
                </div>
              ) : error ? (
                <div className="flex items-start gap-2 text-xs text-rose-600 dark:text-rose-400">
                  <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                  <span>{error}</span>
                </div>
              ) : (
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Ready to convert {selectedSheets.length} selected worksheet
                  {selectedSheets.length === 1 ? '' : 's'} using LibreOffice Headless.
                </p>
              )}

              <button
                type="button"
                disabled={isConverting || selectedSheets.length === 0}
                onClick={() => handleConvert({ navigateOnSuccess: true })}
                className="btn-primary w-full py-3 text-base"
              >
                {isConverting ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" />
                    Converting to PDF...
                  </>
                ) : (
                  <>
                    <Sparkles className="w-4 h-4" />
                    Convert to PDF
                    <ArrowRight className="w-4 h-4" />
                  </>
                )}
              </button>
            </div>
          </div>

          {/* Right: Worksheet Selection */}
          <div className="lg:col-span-7">
            <div className="saas-card p-6 space-y-5">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-slate-100 dark:border-slate-800">
                <div>
                  <h2 className="font-semibold text-lg text-slate-900 dark:text-white">
                    Worksheet Selection
                  </h2>
                  <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                    Select one, multiple, or all worksheets to include in the generated PDF.
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={selectAllSheets}
                    disabled={allSelected}
                    className="btn-secondary py-1.5 px-3 text-xs"
                  >
                    <CheckSquare className="w-3.5 h-3.5" />
                    Select All
                  </button>
                  <button
                    type="button"
                    onClick={deselectAllSheets}
                    disabled={selectedSheets.length === 0}
                    className="btn-secondary py-1.5 px-3 text-xs"
                  >
                    <Square className="w-3.5 h-3.5" />
                    Deselect All
                  </button>
                </div>
              </div>

              {workbookInfo.emptyWorkbook && (
                <div className="p-4 rounded-xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800/60 text-amber-800 dark:text-amber-300 text-sm flex items-start gap-2.5">
                  <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                  <span>
                    This workbook appears to contain only empty worksheets. You can still convert
                    selected sheets, or upload a populated spreadsheet.
                  </span>
                </div>
              )}

              <div className="space-y-2.5 max-h-[480px] overflow-y-auto pr-1">
                {sheets.map((sheet) => {
                  const isChecked = selectedSheets.includes(sheet.name);
                  return (
                    <label
                      key={sheet.index}
                      className={`flex items-center justify-between gap-4 p-4 rounded-xl border cursor-pointer transition-all ${
                        isChecked
                          ? 'border-indigo-500/80 bg-indigo-50/50 dark:bg-indigo-950/30'
                          : 'border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                      }`}
                    >
                      <div className="flex items-center gap-3.5 min-w-0">
                        <input
                          type="checkbox"
                          checked={isChecked}
                          onChange={() => toggleSheet(sheet.name)}
                          className="w-4 h-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                        />
                        <div className="min-w-0">
                          <div className="flex items-center gap-2 flex-wrap">
                            <span className="font-semibold text-sm text-slate-900 dark:text-white truncate">
                              {sheet.name}
                            </span>
                            {sheet.empty && (
                              <span className="px-2 py-0.5 rounded-full text-[11px] font-medium bg-amber-100 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300">
                                Empty
                              </span>
                            )}
                            {sheet.hidden && (
                              <span className="px-2 py-0.5 rounded-full text-[11px] font-medium bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-400">
                                Hidden in Excel
                              </span>
                            )}
                            {sheet.hasMergedCells && (
                              <span className="px-2 py-0.5 rounded-full text-[11px] font-medium bg-indigo-100 text-indigo-700 dark:bg-indigo-950/60 dark:text-indigo-300">
                                Merged Cells
                              </span>
                            )}
                            {sheet.hasCharts && (
                              <span className="px-2 py-0.5 rounded-full text-[11px] font-medium bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300">
                                Charts
                              </span>
                            )}
                          </div>
                          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                            Sheet #{sheet.index + 1} &bull; {sheet.rowCount} rows &times;{' '}
                            {sheet.columnCount} columns
                          </p>
                        </div>
                      </div>

                      {isChecked && (
                        <CheckCircle2 className="w-5 h-5 text-indigo-600 dark:text-indigo-400 shrink-0" />
                      )}
                    </label>
                  );
                })}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
