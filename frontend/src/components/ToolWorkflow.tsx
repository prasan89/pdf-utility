'use client';
import { useState, useCallback } from 'react';
import { useDropzone } from 'react-dropzone';
import { useFileUpload } from '@/hooks/useFileUpload';
import { useJob } from '@/hooks/useJob';
import { PdfOperation, UploadedFile } from '@/types';
import { Upload, X, CheckCircle2, AlertCircle, Download, RotateCcw, FileText, Loader2 } from 'lucide-react';
import toast from 'react-hot-toast';

interface ToolWorkflowProps {
  operation: PdfOperation;
  title: string;
  description: string;
  acceptedFormats: string[];
  maxFiles?: number;
  renderParameters?: (params: Record<string, unknown>, onChange: (key: string, value: unknown) => void) => React.ReactNode;
  defaultParameters?: Record<string, unknown>;
}

type WorkflowStep = 'select' | 'configure' | 'processing' | 'result' | 'error';

const STEPS: WorkflowStep[] = ['select', 'configure', 'processing', 'result'];

export function ToolWorkflow({
  operation,
  title,
  description,
  acceptedFormats,
  maxFiles = 10,
  renderParameters,
  defaultParameters = {},
}: ToolWorkflowProps) {
  const [step, setStep] = useState<WorkflowStep>('select');
  const [selectedFiles, setSelectedFiles] = useState<File[]>([]);
  const [parameters, setParameters] = useState<Record<string, unknown>>(defaultParameters);

  const { uploadFile } = useFileUpload();
  const { job, error: jobError, createJob, reset: resetJob } = useJob();

  const acceptObj = acceptedFormats.reduce<Record<string, string[]>>((acc, fmt) => {
    const mime = fmt === '.pdf' ? 'application/pdf'
      : fmt === '.jpg' || fmt === '.jpeg' ? 'image/jpeg'
      : fmt === '.png' ? 'image/png'
      : fmt === '.docx' || fmt === '.doc' ? 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
      : fmt === '.xlsx' || fmt === '.xls' ? 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      : fmt === '.pptx' || fmt === '.ppt' ? 'application/vnd.openxmlformats-officedocument.presentationml.presentation'
      : 'application/octet-stream';
    acc[mime] = [...(acc[mime] || []), fmt];
    return acc;
  }, {});

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    accept: acceptObj,
    maxFiles,
    onDrop: (files) => setSelectedFiles(prev => [...prev, ...files].slice(0, maxFiles)),
  });

  const removeFile = useCallback((index: number) => {
    setSelectedFiles(prev => prev.filter((_, i) => i !== index));
  }, []);

  const handleProcess = async () => {
    setStep('processing');
    try {
      const uploaded: UploadedFile[] = [];
      for (const file of selectedFiles) {
        const result = await uploadFile(file);
        uploaded.push(result);
      }
      await createJob(operation, uploaded, parameters);
    } catch (err: unknown) {
      const message = (err as Error)?.message || 'Processing failed';
      toast.error(message);
      setStep('error');
    }
  };

  if (job?.state === 'COMPLETED' && step === 'processing') {
    setStep('result');
  }
  if (job?.state === 'FAILED' && step === 'processing') {
    setStep('error');
  }

  const handleReset = () => {
    setSelectedFiles([]);
    setParameters(defaultParameters);
    setStep('select');
    resetJob();
  };

  const formatFileSize = (bytes: number) => {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  };

  const currentStepIndex = STEPS.indexOf(step === 'error' ? 'processing' : step);

  return (
    <div className="max-w-3xl mx-auto">
      <div className="text-center mb-8">
        <h1 className="text-3xl font-bold text-gray-900 mb-2">{title}</h1>
        <p className="text-gray-600">{description}</p>
      </div>

      <div className="flex items-center justify-center gap-2 mb-8">
        {STEPS.map((s, i) => (
          <div key={s} className="flex items-center gap-2">
            <div className={`w-8 h-8 rounded-full flex items-center justify-center text-sm font-medium
              ${step === s ? 'bg-primary text-white' :
                currentStepIndex > i ? 'bg-green-500 text-white' : 'bg-gray-200 text-gray-500'}`}>
              {currentStepIndex > i ? '✓' : i + 1}
            </div>
            {i < STEPS.length - 1 && (
              <div className={`w-12 h-0.5 ${currentStepIndex > i ? 'bg-green-500' : 'bg-gray-200'}`} />
            )}
          </div>
        ))}
      </div>

      {step === 'select' && (
        <div>
          <div
            {...getRootProps()}
            className={`border-2 border-dashed rounded-2xl p-12 text-center cursor-pointer transition-colors
              ${isDragActive ? 'border-primary bg-primary/5' : 'border-gray-300 hover:border-primary hover:bg-gray-50'}`}
          >
            <input {...getInputProps()} />
            <Upload className="h-12 w-12 text-gray-400 mx-auto mb-4" />
            <p className="text-lg font-medium text-gray-700 mb-2">
              {isDragActive ? 'Drop your files here' : 'Drag & drop files here'}
            </p>
            <p className="text-sm text-gray-500 mb-4">or click to select files</p>
            <p className="text-xs text-gray-400">
              Accepted: {acceptedFormats.join(', ')} • Max {maxFiles} files
            </p>
          </div>

          {selectedFiles.length > 0 && (
            <div className="mt-4 space-y-2">
              {selectedFiles.map((file, i) => (
                <div key={i} className="flex items-center gap-3 p-3 bg-gray-50 rounded-lg">
                  <FileText className="h-5 w-5 text-gray-400 flex-shrink-0" />
                  <div className="flex-1 min-w-0">
                    <p className="text-sm font-medium text-gray-900 truncate">{file.name}</p>
                    <p className="text-xs text-gray-500">{formatFileSize(file.size)}</p>
                  </div>
                  <button onClick={() => removeFile(i)} className="p-1 text-gray-400 hover:text-red-500">
                    <X className="h-4 w-4" />
                  </button>
                </div>
              ))}
            </div>
          )}

          <div className="mt-6 flex justify-center">
            <button
              onClick={() => renderParameters ? setStep('configure') : handleProcess()}
              disabled={selectedFiles.length === 0}
              className="bg-primary text-white px-8 py-3 rounded-xl font-semibold disabled:opacity-50 disabled:cursor-not-allowed hover:bg-primary/90 transition-colors"
            >
              {renderParameters ? 'Next: Configure' : `Process ${selectedFiles.length} file${selectedFiles.length !== 1 ? 's' : ''}`}
            </button>
          </div>
        </div>
      )}

      {step === 'configure' && renderParameters && (
        <div>
          <div className="bg-white rounded-2xl border p-6 mb-6">
            {renderParameters(parameters, (key, value) => setParameters(prev => ({ ...prev, [key]: value })))}
          </div>
          <div className="flex gap-3 justify-center">
            <button onClick={() => setStep('select')} className="px-6 py-3 rounded-xl border font-medium hover:bg-gray-50">
              Back
            </button>
            <button onClick={handleProcess} className="bg-primary text-white px-8 py-3 rounded-xl font-semibold hover:bg-primary/90">
              Start Processing
            </button>
          </div>
        </div>
      )}

      {step === 'processing' && (
        <div className="text-center py-12">
          <Loader2 className="h-16 w-16 text-primary animate-spin mx-auto mb-6" />
          <h2 className="text-xl font-semibold text-gray-900 mb-2">
            Processing your file{selectedFiles.length > 1 ? 's' : ''}...
          </h2>
          <p className="text-gray-600 mb-4">
            {job?.state === 'QUEUED' ? 'Queued — will start shortly' :
             job?.state === 'PROCESSING' ? `Processing... ${job.progress ?? 0}%` :
             job?.state === 'VALIDATING' ? 'Validating output...' :
             'Uploading files...'}
          </p>
          {job?.progress != null && (
            <div className="max-w-xs mx-auto bg-gray-100 rounded-full h-2">
              <div
                className="bg-primary h-2 rounded-full transition-all"
                style={{ width: `${job.progress}%` }}
              />
            </div>
          )}
        </div>
      )}

      {step === 'result' && job?.downloadUrl && (
        <div className="text-center py-12">
          <CheckCircle2 className="h-16 w-16 text-green-500 mx-auto mb-6" />
          <h2 className="text-xl font-semibold text-gray-900 mb-2">Done!</h2>
          <p className="text-gray-600 mb-8">
            Your file is ready. It will be available for download for a limited time.
          </p>
          <div className="flex gap-3 justify-center flex-wrap">
            <a
              href={job.downloadUrl}
              download
              className="bg-green-500 text-white px-8 py-3 rounded-xl font-semibold hover:bg-green-600 transition-colors flex items-center gap-2"
            >
              <Download className="h-5 w-5" /> Download Result
            </a>
            <button
              onClick={handleReset}
              className="border px-6 py-3 rounded-xl font-medium hover:bg-gray-50 flex items-center gap-2"
            >
              <RotateCcw className="h-4 w-4" /> Process Another
            </button>
          </div>
          {job.processingMs && (
            <p className="text-xs text-gray-400 mt-4">Processed in {(job.processingMs / 1000).toFixed(1)}s</p>
          )}
        </div>
      )}

      {step === 'error' && (
        <div className="text-center py-12">
          <AlertCircle className="h-16 w-16 text-red-500 mx-auto mb-6" />
          <h2 className="text-xl font-semibold text-gray-900 mb-2">Processing failed</h2>
          <p className="text-gray-600 mb-8">{job?.errorMessage || jobError || 'An unexpected error occurred'}</p>
          <button
            onClick={handleReset}
            className="bg-primary text-white px-8 py-3 rounded-xl font-semibold hover:bg-primary/90 flex items-center gap-2 mx-auto"
          >
            <RotateCcw className="h-5 w-5" /> Try Again
          </button>
        </div>
      )}
    </div>
  );
}
