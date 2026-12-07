import React, { useEffect, useState, useCallback } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  History,
  Download,
  Trash2,
  Eye,
  Search,
  RefreshCw,
  FileSpreadsheet,
  Loader2,
  AlertCircle,
  Plus,
} from 'lucide-react';
import StatusBadge from '../components/StatusBadge';
import {
  getConversionHistory,
  deleteConversionHistory,
  getDownloadUrl,
  extractErrorMessage,
} from '../services/api';
import { formatBytes, formatDate, formatDuration } from '../services/formatters';

export default function HistoryPage() {
  const navigate = useNavigate();
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [deletingId, setDeletingId] = useState(null);

  const loadHistory = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await getConversionHistory();
      setRecords(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  const handleDelete = async (conversionId) => {
    setDeletingId(conversionId);
    setError('');
    try {
      await deleteConversionHistory(conversionId);
      setRecords((prev) => prev.filter((item) => item.conversionId !== conversionId));
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setDeletingId(null);
    }
  };

  const filtered = records.filter((item) => {
    if (!searchQuery.trim()) return true;
    const q = searchQuery.toLowerCase();
    return (
      item.originalFilename?.toLowerCase().includes(q) ||
      item.outputFilename?.toLowerCase().includes(q) ||
      item.conversionStatus?.toLowerCase().includes(q)
    );
  });

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-10 space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white flex items-center gap-2.5">
            <History className="w-7 h-7 text-indigo-600 dark:text-indigo-400" />
            Conversion History
          </h1>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            Browse previous spreadsheet conversions, preview outputs, download PDFs, or remove old entries.
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <button type="button" onClick={loadHistory} className="btn-secondary">
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
            Refresh
          </button>
          <Link to="/dashboard" className="btn-primary">
            <Plus className="w-4 h-4" />
            New Conversion
          </Link>
        </div>
      </div>

      {/* Search Bar */}
      <div className="saas-card p-4 flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Filter by filename or status..."
            className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 text-sm focus:ring-2 focus:ring-indigo-500 focus:outline-none"
          />
        </div>
        <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
          Showing {filtered.length} of {records.length} conversions
        </span>
      </div>

      {error && (
        <div className="p-4 rounded-xl bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-800/60 text-rose-700 dark:text-rose-300 text-sm flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* History Table */}
      <div className="saas-card overflow-hidden">
        {loading ? (
          <div className="py-16 flex flex-col items-center justify-center gap-3">
            <Loader2 className="w-7 h-7 animate-spin text-indigo-600" />
            <p className="text-sm text-slate-500 dark:text-slate-400">Loading conversion records...</p>
          </div>
        ) : filtered.length === 0 ? (
          <div className="py-16 px-4 text-center space-y-3">
            <div className="w-12 h-12 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-400 flex items-center justify-center mx-auto">
              <FileSpreadsheet className="w-6 h-6" />
            </div>
            <h2 className="font-semibold text-base text-slate-900 dark:text-white">
              {records.length === 0 ? 'No conversions yet' : 'No matching conversions found'}
            </h2>
            <p className="text-sm text-slate-500 dark:text-slate-400 max-w-sm mx-auto">
              {records.length === 0
                ? 'Upload an Excel or CSV file on the Dashboard to create your first PDF conversion.'
                : 'Try adjusting your search filter.'}
            </p>
            {records.length === 0 && (
              <Link to="/dashboard" className="btn-primary mt-2">
                Convert First File
              </Link>
            )}
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/80 dark:bg-slate-900/80 text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                  <th className="py-3.5 px-5">Original Filename</th>
                  <th className="py-3.5 px-4">Date</th>
                  <th className="py-3.5 px-4">Layout &amp; Sheets</th>
                  <th className="py-3.5 px-4">Status</th>
                  <th className="py-3.5 px-4">PDF Size</th>
                  <th className="py-3.5 px-4">Duration</th>
                  <th className="py-3.5 px-5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80 text-sm">
                {filtered.map((item) => {
                  const isCompleted = item.conversionStatus === 'COMPLETED';
                  return (
                    <tr
                      key={item.conversionId}
                      className="hover:bg-slate-50/80 dark:hover:bg-slate-900/50 transition-colors"
                    >
                      <td className="py-4 px-5">
                        <div className="font-semibold text-slate-900 dark:text-white max-w-[230px] truncate" title={item.originalFilename}>
                          {item.originalFilename}
                        </div>
                        <div className="text-xs text-slate-500 dark:text-slate-400 max-w-[230px] truncate" title={item.outputFilename}>
                          {item.outputFilename || '—'}
                        </div>
                      </td>
                      <td className="py-4 px-4 text-xs text-slate-600 dark:text-slate-400 whitespace-nowrap">
                        {formatDate(item.conversionDate)}
                      </td>
                      <td className="py-4 px-4 text-xs text-slate-600 dark:text-slate-400">
                        <div className="font-medium text-slate-800 dark:text-slate-200">
                          {item.pageSize} &bull; {item.orientation}
                        </div>
                        <div className="truncate max-w-[180px]" title={item.selectedSheets}>
                          {item.selectedSheets || 'All sheets'}
                        </div>
                      </td>
                      <td className="py-4 px-4 whitespace-nowrap">
                        <StatusBadge status={item.conversionStatus} />
                      </td>
                      <td className="py-4 px-4 text-xs font-medium text-slate-700 dark:text-slate-300 whitespace-nowrap">
                        {formatBytes(item.outputFileSize)}
                        {item.pageCount ? (
                          <span className="text-slate-400 ml-1">({item.pageCount}p)</span>
                        ) : null}
                      </td>
                      <td className="py-4 px-4 text-xs text-slate-500 dark:text-slate-400 whitespace-nowrap">
                        {formatDuration(item.conversionDurationMs)}
                      </td>
                      <td className="py-4 px-5 text-right whitespace-nowrap">
                        <div className="inline-flex items-center gap-1.5">
                          {isCompleted && (
                            <>
                              <button
                                type="button"
                                onClick={() => navigate(`/results?conversionId=${item.conversionId}`)}
                                title="Preview PDF"
                                className="p-2 rounded-lg text-slate-600 dark:text-slate-300 hover:bg-indigo-50 hover:text-indigo-600 dark:hover:bg-indigo-950/50 dark:hover:text-indigo-400 transition-colors"
                              >
                                <Eye className="w-4 h-4" />
                              </button>
                              <a
                                href={getDownloadUrl(item.conversionId)}
                                download
                                title="Download PDF"
                                className="p-2 rounded-lg text-slate-600 dark:text-slate-300 hover:bg-emerald-50 hover:text-emerald-600 dark:hover:bg-emerald-950/50 dark:hover:text-emerald-400 transition-colors"
                              >
                                <Download className="w-4 h-4" />
                              </a>
                            </>
                          )}
                          <button
                            type="button"
                            disabled={deletingId === item.conversionId}
                            onClick={() => handleDelete(item.conversionId)}
                            title="Delete history record"
                            className="p-2 rounded-lg text-slate-500 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/50 dark:hover:text-rose-400 transition-colors disabled:opacity-50"
                          >
                            {deletingId === item.conversionId ? (
                              <Loader2 className="w-4 h-4 animate-spin" />
                            ) : (
                              <Trash2 className="w-4 h-4" />
                            )}
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
