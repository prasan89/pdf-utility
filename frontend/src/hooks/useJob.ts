import { useState, useEffect, useRef } from 'react';
import { api } from '@/lib/api';
import { Job, UploadedFile, PdfOperation } from '@/types';

export function useJob() {
  const [job, setJob] = useState<Job | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const eventSourceRef = useRef<EventSource | null>(null);

  const createJob = async (
    operation: PdfOperation,
    files: UploadedFile[],
    parameters: Record<string, unknown> = {}
  ): Promise<Job> => {
    setLoading(true);
    setError(null);
    try {
      const { data } = await api.post('/jobs', {
        operation,
        inputFileIds: files.map(f => f.fileId),
        parameters,
        idempotencyKey: crypto.randomUUID(),
      });
      setJob(data);
      subscribeToJobUpdates(data.jobId);
      return data;
    } catch (err: unknown) {
      const message = (err as { response?: { data?: { error?: { message?: string } } } })?.response?.data?.error?.message || 'Failed to create job';
      setError(message);
      throw err;
    } finally {
      setLoading(false);
    }
  };

  const subscribeToJobUpdates = (jobId: string) => {
    const apiUrl = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';
    const es = new EventSource(
      `${apiUrl}/api/v1/sse/jobs/${jobId}`,
      { withCredentials: false }
    );

    es.addEventListener('job.state', (event) => {
      const data = JSON.parse(event.data);
      setJob(prev => prev ? { ...prev, ...data } : null);
    });

    es.addEventListener('job.complete', (event) => {
      const data = JSON.parse(event.data);
      setJob(prev => prev ? { ...prev, ...data } : null);
      es.close();
    });

    es.addEventListener('job.failed', (event) => {
      const data = JSON.parse(event.data);
      setJob(prev => prev ? { ...prev, ...data } : null);
      setError(data.errorMessage || 'Processing failed');
      es.close();
    });

    eventSourceRef.current = es;
  };

  useEffect(() => {
    return () => {
      eventSourceRef.current?.close();
    };
  }, []);

  const reset = () => {
    eventSourceRef.current?.close();
    setJob(null);
    setError(null);
    setLoading(false);
  };

  return { job, loading, error, createJob, reset };
}
