import { useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppContext } from '../context/AppContext';
import {
  uploadExcelFile,
  getWorkbookInfo,
  convertToPdf,
  extractErrorMessage,
} from '../services/api';
import { isSupportedSpreadsheet } from '../services/formatters';

export function useConversion() {
  const navigate = useNavigate();
  const {
    uploadedFile,
    selectedSheets,
    pdfSettings,
    applyUploadedWorkbook,
    setConversionResult,
  } = useAppContext();

  const [isUploading, setIsUploading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [isConverting, setIsConverting] = useState(false);
  const [conversionStage, setConversionStage] = useState('');
  const [error, setError] = useState('');

  const handleFileUpload = useCallback(
    async (file, { redirectToDashboard = false } = {}) => {
      setError('');
      if (!file) return null;

      if (!isSupportedSpreadsheet(file.name)) {
        const msg = 'Unsupported file format. Please upload a .xlsx, .xls, .xlsm, or .csv file.';
        setError(msg);
        return null;
      }

      setIsUploading(true);
      setUploadProgress(0);
      try {
        const uploadData = await uploadExcelFile(file, (pct) => setUploadProgress(pct));
        const wbData = await getWorkbookInfo(uploadData.fileId);
        applyUploadedWorkbook(uploadData, wbData);
        if (redirectToDashboard) {
          navigate('/dashboard');
        }
        return { uploadData, wbData };
      } catch (err) {
        setError(extractErrorMessage(err));
        return null;
      } finally {
        setIsUploading(false);
      }
    },
    [applyUploadedWorkbook, navigate]
  );

  const handleConvert = useCallback(
    async ({ navigateOnSuccess = true } = {}) => {
      setError('');
      if (!uploadedFile?.fileId) {
        setError('Please upload an Excel or CSV file before converting.');
        return null;
      }
      if (!selectedSheets || selectedSheets.length === 0) {
        setError('Please select at least one worksheet to convert.');
        return null;
      }

      setIsConverting(true);
      setConversionStage('Preparing workbook & applying page settings...');

      try {
        const payload = {
          selectedSheets,
          pageSize: pdfSettings.pageSize,
          orientation: pdfSettings.orientation,
          marginPreset: pdfSettings.marginPreset,
          customTopMargin: pdfSettings.customMargins.top,
          customBottomMargin: pdfSettings.customMargins.bottom,
          customLeftMargin: pdfSettings.customMargins.left,
          customRightMargin: pdfSettings.customMargins.right,
          scalingOption: pdfSettings.scalingOption,
          customScalePercent: Number(pdfSettings.customScalePercent) || 100,
          showGridlines: Boolean(pdfSettings.showGridlines),
          showRowColHeadings: Boolean(pdfSettings.showRowColHeadings),
          repeatHeaderRows: Boolean(pdfSettings.repeatHeaderRows),
          headerRowsRange: pdfSettings.headerRowsRange?.trim() || '1:1',
          pageRange: pdfSettings.pageRange?.trim() || '',
          outputMode: pdfSettings.outputMode || 'COMBINED',
        };

        setConversionStage('Rendering PDF via LibreOffice Headless & verifying with PDFBox...');
        const result = await convertToPdf(uploadedFile.fileId, payload);
        setConversionResult(result);
        setConversionStage('Conversion completed.');

        if (navigateOnSuccess) {
          navigate('/results');
        }
        return result;
      } catch (err) {
        setError(extractErrorMessage(err));
        setConversionStage('Conversion failed.');
        return null;
      } finally {
        setIsConverting(false);
      }
    },
    [uploadedFile, selectedSheets, pdfSettings, setConversionResult, navigate]
  );

  return {
    isUploading,
    uploadProgress,
    isConverting,
    conversionStage,
    error,
    setError,
    handleFileUpload,
    handleConvert,
  };
}
