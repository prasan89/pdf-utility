'use client';
import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import { useQuery } from '@tanstack/react-query';
import { api } from '@/lib/api';
import { useAuthStore } from '@/store/authStore';
import { Navigation } from '@/components/Navigation';
import { Job, FileRecord, PaginatedResponse } from '@/types';
import { TOOLS } from '@/lib/tools';
import { FileText, Clock, HardDrive, CheckCircle2, XCircle, Loader2, ArrowRight } from 'lucide-react';
import { formatDistanceToNow } from 'date-fns';

const STATE_STYLES: Record<string, string> = {
  COMPLETED: 'bg-green-100 text-green-700',
  FAILED: 'bg-red-100 text-red-700',
  PROCESSING: 'bg-blue-100 text-blue-700',
  QUEUED: 'bg-yellow-100 text-yellow-700',
  CANCELLED: 'bg-gray-100 text-gray-700',
  CREATED: 'bg-gray-100 text-gray-600',
  UPLOADING: 'bg-blue-100 text-blue-600',
  VALIDATING: 'bg-blue-100 text-blue-700',
  EXPIRED: 'bg-gray-100 text-gray-500',
};

function formatBytes(bytes: number) {
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  if (bytes < 1024 * 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  return `${(bytes / (1024 * 1024 * 1024)).toFixed(2)} GB`;
}

export default function DashboardPage() {
  const router = useRouter();
  const { isAuthenticated, user } = useAuthStore();

  useEffect(() => {
    if (!isAuthenticated) {
      router.replace('/login');
    }
  }, [isAuthenticated, router]);

  const { data: jobsData, isLoading: jobsLoading } = useQuery({
    queryKey: ['recent-jobs'],
    queryFn: async () => {
      const { data } = await api.get<PaginatedResponse<Job>>('/jobs?size=5&sort=createdAt,desc');
      return data;
    },
    enabled: isAuthenticated,
  });

  const { data: filesData } = useQuery({
    queryKey: ['recent-files'],
    queryFn: async () => {
      const { data } = await api.get<PaginatedResponse<FileRecord>>('/files?size=5&sort=createdAt,desc');
      return data;
    },
    enabled: isAuthenticated,
  });

  const { data: usageData } = useQuery({
    queryKey: ['usage'],
    queryFn: async () => {
      const { data } = await api.get('/users/me/usage');
      return data as { storageUsedBytes: number; jobsToday: number; totalFiles: number };
    },
    enabled: isAuthenticated,
  });

  if (!isAuthenticated) return null;

  const recentJobs = jobsData?.content ?? [];
  const totalFiles = usageData?.totalFiles ?? filesData?.totalElements ?? 0;
  const activeJobs = recentJobs.filter(j => ['QUEUED', 'PROCESSING', 'UPLOADING', 'VALIDATING'].includes(j.state)).length;
  const storageUsed = usageData?.storageUsedBytes ?? 0;

  const popularTools = TOOLS.slice(0, 6);

  return (
    <div className="min-h-screen bg-gray-50">
      <Navigation />
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <div className="mb-8">
          <h1 className="text-3xl font-bold text-gray-900">
            Welcome back{user?.displayName ? `, ${user.displayName}` : ''}!
          </h1>
          <p className="text-gray-600 mt-1">Here&apos;s an overview of your activity</p>
        </div>

        {/* Stats */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-8">
          <div className="bg-white rounded-2xl p-6 shadow-sm border">
            <div className="flex items-center gap-3 mb-2">
              <div className="w-10 h-10 bg-blue-100 rounded-xl flex items-center justify-center">
                <FileText className="h-5 w-5 text-blue-600" />
              </div>
              <span className="text-sm font-medium text-gray-600">Total Files</span>
            </div>
            <p className="text-3xl font-bold text-gray-900">{totalFiles}</p>
          </div>
          <div className="bg-white rounded-2xl p-6 shadow-sm border">
            <div className="flex items-center gap-3 mb-2">
              <div className="w-10 h-10 bg-yellow-100 rounded-xl flex items-center justify-center">
                <Clock className="h-5 w-5 text-yellow-600" />
              </div>
              <span className="text-sm font-medium text-gray-600">Active Jobs</span>
            </div>
            <p className="text-3xl font-bold text-gray-900">{activeJobs}</p>
          </div>
          <div className="bg-white rounded-2xl p-6 shadow-sm border">
            <div className="flex items-center gap-3 mb-2">
              <div className="w-10 h-10 bg-purple-100 rounded-xl flex items-center justify-center">
                <HardDrive className="h-5 w-5 text-purple-600" />
              </div>
              <span className="text-sm font-medium text-gray-600">Storage Used</span>
            </div>
            <p className="text-3xl font-bold text-gray-900">{formatBytes(storageUsed)}</p>
          </div>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-8">
          {/* Recent Jobs */}
          <div className="bg-white rounded-2xl shadow-sm border">
            <div className="p-6 border-b flex items-center justify-between">
              <h2 className="text-lg font-semibold text-gray-900">Recent Jobs</h2>
              <Link href="/files" className="text-sm text-primary hover:underline flex items-center gap-1">
                View all <ArrowRight className="h-3 w-3" />
              </Link>
            </div>
            <div className="divide-y">
              {jobsLoading ? (
                <div className="p-6 flex justify-center">
                  <Loader2 className="h-6 w-6 text-gray-400 animate-spin" />
                </div>
              ) : recentJobs.length === 0 ? (
                <div className="p-6 text-center text-gray-500 text-sm">
                  No jobs yet. <Link href="/tools" className="text-primary hover:underline">Try a tool!</Link>
                </div>
              ) : (
                recentJobs.map(job => (
                  <div key={job.jobId} className="p-4 flex items-center gap-3">
                    <div className="flex-shrink-0">
                      {job.state === 'COMPLETED' ? (
                        <CheckCircle2 className="h-5 w-5 text-green-500" />
                      ) : job.state === 'FAILED' ? (
                        <XCircle className="h-5 w-5 text-red-500" />
                      ) : (
                        <Loader2 className="h-5 w-5 text-blue-500 animate-spin" />
                      )}
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-medium text-gray-900 truncate">
                        {job.operation.replace(/_/g, ' ')}
                      </p>
                      <p className="text-xs text-gray-500">
                        {formatDistanceToNow(new Date(job.createdAt), { addSuffix: true })}
                      </p>
                    </div>
                    <span className={`text-xs font-medium px-2 py-0.5 rounded-full ${STATE_STYLES[job.state] ?? 'bg-gray-100 text-gray-600'}`}>
                      {job.state}
                    </span>
                    {job.state === 'COMPLETED' && job.downloadUrl && (
                      <a
                        href={job.downloadUrl}
                        download
                        className="text-xs text-primary hover:underline ml-2 flex-shrink-0"
                      >
                        Download
                      </a>
                    )}
                  </div>
                ))
              )}
            </div>
          </div>

          {/* Quick Tools */}
          <div className="bg-white rounded-2xl shadow-sm border">
            <div className="p-6 border-b flex items-center justify-between">
              <h2 className="text-lg font-semibold text-gray-900">Quick Access</h2>
              <Link href="/tools" className="text-sm text-primary hover:underline flex items-center gap-1">
                All tools <ArrowRight className="h-3 w-3" />
              </Link>
            </div>
            <div className="p-4 grid grid-cols-2 sm:grid-cols-3 gap-3">
              {popularTools.map(tool => (
                <Link
                  key={tool.id}
                  href={`/tools/${tool.id.toLowerCase().replace(/_/g, '-')}`}
                  className="flex flex-col items-center gap-2 p-3 rounded-xl hover:bg-gray-50 transition-colors text-center group"
                >
                  <div className={`w-10 h-10 ${tool.color} rounded-lg flex items-center justify-center group-hover:scale-105 transition-transform`}>
                    <div className="w-5 h-5 bg-white/40 rounded" />
                  </div>
                  <span className="text-xs font-medium text-gray-700">{tool.title}</span>
                </Link>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
