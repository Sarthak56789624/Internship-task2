import React, { useRef, useState } from 'react';
import { UploadCloud, FileSpreadsheet, AlertCircle, Loader2 } from 'lucide-react';
import { SUPPORTED_EXTENSIONS } from '../services/formatters';

export default function DropzoneUpload({
  onFileSelected,
  isUploading = false,
  uploadProgress = 0,
  error = '',
  compact = false,
  buttonLabel = 'Upload Excel File',
}) {
  const inputRef = useRef(null);
  const [isDragging, setIsDragging] = useState(false);

  const handleFiles = (files) => {
    if (files && files.length > 0 && !isUploading) {
      onFileSelected(files[0]);
    }
  };

  const handleDrop = (e) => {
    e.preventDefault();
    e.stopPropagation();
    setIsDragging(false);
    handleFiles(e.dataTransfer.files);
  };

  const handleDragOver = (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (!isDragging) setIsDragging(true);
  };

  const handleDragLeave = (e) => {
    e.preventDefault();
    e.stopPropagation();
    setIsDragging(false);
  };

  return (
    <div className="w-full">
      <div
        onDrop={handleDrop}
        onDragOver={handleDragOver}
        onDragLeave={handleDragLeave}
        onClick={() => !isUploading && inputRef.current?.click()}
        role="button"
        tabIndex={0}
        onKeyDown={(e) => {
          if ((e.key === 'Enter' || e.key === ' ') && !isUploading) {
            e.preventDefault();
            inputRef.current?.click();
          }
        }}
        className={`relative group cursor-pointer rounded-2xl border-2 border-dashed transition-all duration-200 ${
          compact ? 'p-6' : 'p-8 sm:p-10'
        } ${
          isDragging
            ? 'border-indigo-500 bg-indigo-50/70 dark:bg-indigo-950/30 scale-[1.01]'
            : 'border-slate-300 dark:border-slate-700 bg-white/80 dark:bg-slate-900/70 hover:border-indigo-400 dark:hover:border-indigo-500 hover:bg-slate-50/80 dark:hover:bg-slate-900'
        } ${isUploading ? 'pointer-events-none opacity-90' : ''}`}
      >
        <input
          ref={inputRef}
          type="file"
          accept={SUPPORTED_EXTENSIONS.join(',')}
          className="hidden"
          onChange={(e) => {
            handleFiles(e.target.files);
            e.target.value = '';
          }}
        />

        <div className="flex flex-col items-center text-center gap-3">
          <div
            className={`rounded-2xl flex items-center justify-center transition-transform duration-200 group-hover:scale-105 ${
              compact ? 'w-12 h-12' : 'w-14 h-14'
            } ${
              isDragging
                ? 'bg-indigo-600 text-white'
                : 'bg-indigo-50 dark:bg-indigo-950/60 text-indigo-600 dark:text-indigo-400'
            }`}
          >
            {isUploading ? (
              <Loader2 className="w-7 h-7 animate-spin" />
            ) : (
              <UploadCloud className="w-7 h-7" />
            )}
          </div>

          <div className="space-y-1">
            <p className="text-base font-semibold text-slate-900 dark:text-white">
              {isUploading
                ? `Uploading spreadsheet... ${uploadProgress}%`
                : 'Drag & drop your Excel spreadsheet here'}
            </p>
            <p className="text-sm text-slate-500 dark:text-slate-400">
              or click to browse files &bull; Supports{' '}
              <span className="font-medium text-slate-700 dark:text-slate-300">
                .xlsx, .xls, .xlsm, .csv
              </span>
            </p>
          </div>

          {!isUploading && (
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                inputRef.current?.click();
              }}
              className="btn-primary mt-1"
            >
              <FileSpreadsheet className="w-4 h-4" />
              {buttonLabel}
            </button>
          )}

          {isUploading && (
            <div className="w-full max-w-xs mt-2">
              <div className="h-2 w-full rounded-full bg-slate-200 dark:bg-slate-800 overflow-hidden">
                <div
                  className="h-full bg-indigo-600 transition-all duration-200 rounded-full"
                  style={{ width: `${Math.max(uploadProgress, 8)}%` }}
                />
              </div>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1.5">
                Inspecting workbook metadata with Apache POI...
              </p>
            </div>
          )}
        </div>
      </div>

      {error && (
        <div className="mt-3 flex items-start gap-2.5 p-3.5 rounded-xl bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-800/60 text-rose-700 dark:text-rose-300 text-sm animate-fade-in">
          <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}
    </div>
  );
}
