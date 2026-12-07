import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { getHealth } from '../services/api';

const AppContext = createContext(null);

export const DEFAULT_PDF_SETTINGS = {
  orientation: 'PORTRAIT',
  pageSize: 'A4',
  marginPreset: 'NORMAL',
  customMargins: {
    top: 0.75,
    bottom: 0.75,
    left: 0.7,
    right: 0.7,
  },
  scalingOption: 'FIT_ALL_COLUMNS',
  customScalePercent: 100,
  showGridlines: true,
  showRowColHeadings: false,
  repeatHeaderRows: false,
  headerRowsRange: '1:1',
  pageRange: '',
  outputMode: 'COMBINED',
};

export function AppProvider({ children }) {
  const [theme, setTheme] = useState(() => {
    const saved = localStorage.getItem('sheetflow-theme');
    if (saved === 'dark' || saved === 'light') return saved;
    return window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  });

  const [uploadedFile, setUploadedFile] = useState(null);
  const [workbookInfo, setWorkbookInfo] = useState(null);
  const [selectedSheets, setSelectedSheets] = useState([]);
  const [pdfSettings, setPdfSettings] = useState(DEFAULT_PDF_SETTINGS);
  const [conversionResult, setConversionResult] = useState(null);
  const [backendHealth, setBackendHealth] = useState(null);

  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    localStorage.setItem('sheetflow-theme', theme);
  }, [theme]);

  const refreshHealth = useCallback(async () => {
    try {
      const data = await getHealth();
      setBackendHealth(data);
    } catch {
      setBackendHealth({ status: 'DOWN', libreOfficeAvailable: false });
    }
  }, []);

  useEffect(() => {
    refreshHealth();
  }, [refreshHealth]);

  const toggleTheme = useCallback(() => {
    setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'));
  }, []);

  const applyUploadedWorkbook = useCallback((uploadData, wbData) => {
    setUploadedFile(uploadData);
    setWorkbookInfo(wbData);
    setConversionResult(null);
    if (wbData?.sheets?.length) {
      const nonEmpty = wbData.sheets.filter((s) => !s.empty).map((s) => s.name);
      setSelectedSheets(nonEmpty.length > 0 ? nonEmpty : wbData.sheets.map((s) => s.name));
    } else {
      setSelectedSheets([]);
    }
  }, []);

  const toggleSheet = useCallback((sheetName) => {
    setSelectedSheets((prev) =>
      prev.includes(sheetName)
        ? prev.filter((name) => name !== sheetName)
        : [...prev, sheetName]
    );
  }, []);

  const selectAllSheets = useCallback(() => {
    if (!workbookInfo?.sheets) return;
    setSelectedSheets(workbookInfo.sheets.map((s) => s.name));
  }, [workbookInfo]);

  const deselectAllSheets = useCallback(() => {
    setSelectedSheets([]);
  }, []);

  const updatePdfSettings = useCallback((patch) => {
    setPdfSettings((prev) => ({ ...prev, ...patch }));
  }, []);

  const resetWorkflow = useCallback(() => {
    setUploadedFile(null);
    setWorkbookInfo(null);
    setSelectedSheets([]);
    setConversionResult(null);
    setPdfSettings(DEFAULT_PDF_SETTINGS);
  }, []);

  return (
    <AppContext.Provider
      value={{
        theme,
        toggleTheme,
        uploadedFile,
        setUploadedFile,
        workbookInfo,
        setWorkbookInfo,
        selectedSheets,
        setSelectedSheets,
        toggleSheet,
        selectAllSheets,
        deselectAllSheets,
        pdfSettings,
        updatePdfSettings,
        conversionResult,
        setConversionResult,
        applyUploadedWorkbook,
        resetWorkflow,
        backendHealth,
        refreshHealth,
      }}
    >
      {children}
    </AppContext.Provider>
  );
}

export function useAppContext() {
  const ctx = useContext(AppContext);
  if (!ctx) {
    throw new Error('useAppContext must be used inside AppProvider');
  }
  return ctx;
}
