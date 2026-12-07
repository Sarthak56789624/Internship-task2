import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import {
  CheckCircle2,
  Download,
  RefreshCw,
  ExternalLink,
  FileText,
  Clock,
  Layers,
  History,
  AlertCircle,
  Loader2,
} from 'lucide-react';
import { useAppContext } from '../context/AppContext';
import {
  getConversion,
  getDownloadUrl,
  getPreviewUrl,
  extractErrorMessage,
} from '../services/api';
import { formatBytes, formatDuration } from '../services/formatters';

export default function ResultsPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const conversionIdParam = searchParams.get('conversionId');

  const { conversionResult, setConversionResult, resetWorkflow } = useAppContext();
  const [activeSheetIndex, setActiveSheetIndex] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (conversionIdParam && (!conversionResult || String(conversionResult.conversionId) !== conversionIdParam)) {
      setLoading(true);
      setError('');
      getConversion(conversionIdParam)
        .then((data) => {
          setConversionResult(data);
          setActiveSheetIndex(0);
        })
        .catch((err) => setError(extractErrorMessage(err)))
        .finally(() => setLoading(false));
    }
  }, [conversionIdParam, conversionResult, setConversionResult]);

  if (loading) {
    return (
      <div className="max-w-5xl mx-auto px-4 py-16 flex flex-col items-center justify-center gap-3">
        <Loader2 className="w-8 h-8 animate-spin text-indigo-600" />
        <p className="text-sm text-slate-600 dark:text-slate-400">Loading conversion result...</p>
      </div>
    );
  }

  if (error || !conversionResult) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-16 animate-fade-in">
        <div className="saas-card p-8 text-center space-y-4">
          <div className="w-12 h-12 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-500 flex items-center justify-center mx-auto">
            {error ? <AlertCircle className="w-6 h-6 text-rose-500" /> : <FileText className="w-6 h-6" />}
          </div>
          <h1 className="text-xl font-bold text-slate-900 dark:text-white">
            {error ? 'Unable to load conversion' : 'No converted PDF selected'}
          </h1>
          <p className="text-sm text-slate-600 dark:text-slate-400 max-w-md mx-auto">
            {error || 'Upload and convert an Excel file from the Dashboard or pick a past conversion from History.'}
          </p>
          <div className="flex items-center justify-center gap-3 pt-2">
            <Link to="/dashboard" className="btn-primary">
              Go to Dashboard
            </Link>
            <Link to="/history" className="btn-secondary">
              View History
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const isIndividual =
    conversionResult.outputMode === 'INDIVIDUAL' &&
    Array.isArray(conversionResult.generatedFiles) &&
    conversionResult.generatedFiles.length > 0;

  const previewSrc = isIndividual
    ? getPreviewUrl(conversionResult.conversionId, activeSheetIndex)
    : getPreviewUrl(conversionResult.conversionId);

  const mainDownloadHref = getDownloadUrl(conversionResult.conversionId);
  const activeSheetMeta = isIndividual
    ? conversionResult.generatedFiles[activeSheetIndex] || conversionResult.generatedFiles[0]
    : null;

  const handleConvertAnother = () => {
    resetWorkflow();
    navigate('/dashboard');
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-10 space-y-6 animate-fade-in">
      {/* Success Banner */}
      <div className="saas-card p-5 sm:p-6 border-emerald-200 dark:border-emerald-800/60 bg-emerald-50/70 dark:bg-emerald-950/25 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-10 h-10 rounded-xl bg-emerald-500 text-white flex items-center justify-center shrink-0">
            <CheckCircle2 className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-lg sm:text-xl font-bold text-slate-900 dark:text-white">
              PDF Conversion Completed Successfully
            </h1>
            <p className="text-sm text-slate-600 dark:text-slate-300 mt-0.5">
              Verified with Apache PDFBox &bull; Original formatting, fonts, and layout preserved.
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5 shrink-0">
          <a href={mainDownloadHref} download className="btn-primary">
            <Download className="w-4 h-4" />
            {isIndividual ? 'Download All (ZIP)' : 'Download PDF'}
          </a>
          <button type="button" onClick={handleConvertAnother} className="btn-secondary">
            <RefreshCw className="w-4 h-4" />
            Convert Another File
          </button>
        </div>
      </div>

      {/* Summary Metadata Cards */}
      <div className="grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <div className="saas-card p-4">
          <p className="text-xs text-slate-500 dark:text-slate-400">Original Excel File</p>
          <p
            className="mt-1 font-semibold text-sm text-slate-900 dark:text-white truncate"
            title={conversionResult.originalFilename}
          >
            {conversionResult.originalFilename}
          </p>
        </div>

        <div className="saas-card p-4">
          <p className="text-xs text-slate-500 dark:text-slate-400">Generated Output File</p>
          <p
            className="mt-1 font-semibold text-sm text-indigo-600 dark:text-indigo-400 truncate"
            title={conversionResult.outputFilename}
          >
            {conversionResult.outputFilename}
          </p>
        </div>

        <div className="saas-card p-4">
          <p className="text-xs text-slate-500 dark:text-slate-400">PDF File Size</p>
          <p className="mt-1 font-semibold text-sm text-slate-900 dark:text-white">
            {formatBytes(conversionResult.outputFileSize)}
          </p>
        </div>

        <div className="saas-card p-4">
          <p className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1">
            <Layers className="w-3.5 h-3.5" /> Total Pages
          </p>
          <p className="mt-1 font-semibold text-sm text-slate-900 dark:text-white">
            {conversionResult.pageCount ?? '—'} {conversionResult.pageCount === 1 ? 'page' : 'pages'}
          </p>
        </div>

        <div className="saas-card p-4">
          <p className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1">
            <Clock className="w-3.5 h-3.5" /> Conversion Duration
          </p>
          <p className="mt-1 font-semibold text-sm text-slate-900 dark:text-white">
            {formatDuration(conversionResult.conversionDurationMs)}
          </p>
        </div>
      </div>

      {/* Individual Sheet Tabs if INDIVIDUAL output mode */}
      {isIndividual && (
        <div className="saas-card p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400 mr-1">
              Sheet PDFs:
            </span>
            {conversionResult.generatedFiles.map((fileMeta, idx) => (
              <button
                key={`${fileMeta.sheetName}-${idx}`}
                type="button"
                onClick={() => setActiveSheetIndex(idx)}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-all ${
                  activeSheetIndex === idx
                    ? 'bg-indigo-600 text-white shadow-sm'
                    : 'bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700'
                }`}
              >
                {fileMeta.sheetName} ({fileMeta.pageCount}p)
              </button>
            ))}
          </div>

          {activeSheetMeta && (
            <a
              href={getDownloadUrl(conversionResult.conversionId, activeSheetIndex)}
              download
              className="btn-secondary py-1.5 px-3 text-xs shrink-0"
            >
              <Download className="w-3.5 h-3.5" />
              Download {activeSheetMeta.sheetName}.pdf ({formatBytes(activeSheetMeta.fileSize)})
            </a>
          )}
        </div>
      )}

      {/* Embedded PDF Preview Viewer */}
      <div className="saas-card overflow-hidden">
        <div className="px-5 py-3.5 border-b border-slate-200/80 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3 bg-slate-50/70 dark:bg-slate-900">
          <div className="flex items-center gap-2">
            <FileText className="w-4 h-4 text-indigo-600 dark:text-indigo-400" />
            <span className="font-semibold text-sm text-slate-900 dark:text-white">
              PDF Preview{' '}
              {activeSheetMeta ? `— ${activeSheetMeta.sheetName}` : `— ${conversionResult.outputFilename}`}
            </span>
          </div>

          <div className="flex items-center gap-2">
            <a
              href={previewSrc}
              target="_blank"
              rel="noopener noreferrer"
              className="btn-secondary py-1.5 px-3 text-xs"
            >
              <ExternalLink className="w-3.5 h-3.5" />
              Open in New Tab
            </a>
            <Link to="/history" className="btn-secondary py-1.5 px-3 text-xs">
              <History className="w-3.5 h-3.5" />
              History
            </Link>
          </div>
        </div>

        <div className="bg-slate-200/60 dark:bg-slate-950 p-2 sm:p-4">
          <iframe
            key={previewSrc}
            src={previewSrc}
            title="Generated PDF Preview"
            className="w-full h-[680px] rounded-xl border border-slate-300 dark:border-slate-800 bg-white"
          />
        </div>
      </div>
    </div>
  );
}
