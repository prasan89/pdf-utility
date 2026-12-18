import { useState, useCallback } from 'react';
import { api } from '@/lib/api';
import { UploadedFile } from '@/types';
import axios from 'axios';

export function useFileUpload() {
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [error, setError] = useState<string | null>(null);

  const uploadFile = useCallback(async (file: File): Promise<UploadedFile> => {
    setUploading(true);
    setProgress(0);
    setError(null);

    try {
      const { data: { uploadUrl, objectKey } } = await api.post('/files/upload-url', {
        filename: file.name,
        contentType: file.type,
        sizeBytes: file.size,
      });

      await axios.put(uploadUrl, file, {
        headers: { 'Content-Type': file.type },
        onUploadProgress: (event) => {
          if (event.total) {
            setProgress(Math.round((event.loaded * 100) / event.total));
          }
        },
      });

      const { data: fileRecord } = await api.post('/files', {
        objectKey,
        originalName: file.name,
        contentType: file.type,
        sizeBytes: file.size,
      });

      return {
        fileId: fileRecord.id,
        originalName: file.name,
        sizeBytes: file.size,
        contentType: file.type,
      };
    } catch (err: unknown) {
      const message = (err as { response?: { data?: { error?: { message?: string } } } })?.response?.data?.error?.message || 'Upload failed';
      setError(message);
      throw err;
    } finally {
      setUploading(false);
    }
  }, []);

  return { uploadFile, uploading, progress, error };
}
