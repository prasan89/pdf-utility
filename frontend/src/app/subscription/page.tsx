'use client';
import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { useQuery } from '@tanstack/react-query';
import { api } from '@/lib/api';
import { useAuthStore } from '@/store/authStore';
import { Navigation } from '@/components/Navigation';
import { Check, Loader2, Zap } from 'lucide-react';
import toast from 'react-hot-toast';

interface Plan {
  name: string;
  displayName: string;
  priceMonthly: number;
  priceYearly: number;
  maxFileSizeBytes: number;
  maxJobsPerDay: number;
  maxStorageBytes: number;
  ocrEnabled: boolean;
  apiAccess: boolean;
}

interface Subscription {
  plan: string;
  status: string;
  currentPeriodEnd?: string;
  cancelAtPeriodEnd: boolean;
}

interface UsageData {
  storageUsedBytes: number;
  jobsToday: number;
  totalFiles: number;
}

function formatBytes(bytes: number) {
  if (bytes < 1024 * 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(0)} MB`;
  return `${(bytes / (1024 * 1024 * 1024)).toFixed(1)} GB`;
}

const PLAN_FEATURES: Record<string, string[]> = {
  FREE: ['20 MB file size limit', '10 jobs/day', '1 GB storage', 'Basic tools'],
  PRO: ['500 MB file size limit', '100 jobs/day', '10 GB storage', 'OCR included', 'Priority processing'],
  BUSINESS: ['2 GB file size limit', '500 jobs/day', '100 GB storage', 'OCR included', 'API access', 'Priority support'],
};

export default function SubscriptionPage() {
  const router = useRouter();
  const { isAuthenticated } = useAuthStore();

  useEffect(() => {
    if (!isAuthenticated) router.replace('/login');
  }, [isAuthenticated, router]);

  const { data: plans } = useQuery({
    queryKey: ['plans'],
    queryFn: async () => {
      const { data } = await api.get<Plan[]>('/billing/plans');
      return data;
    },
  });

  const { data: subscription, isLoading } = useQuery({
    queryKey: ['subscription'],
    queryFn: async () => {
      const { data } = await api.get<Subscription>('/billing/subscription');
      return data;
    },
    enabled: isAuthenticated,
  });

  const { data: usage } = useQuery({
    queryKey: ['usage'],
    queryFn: async () => {
      const { data } = await api.get<UsageData>('/users/me/usage');
      return data;
    },
    enabled: isAuthenticated,
  });

  const handleUpgrade = async (planName: string) => {
    try {
      const { data } = await api.post<{ checkoutUrl: string }>('/billing/subscribe', { plan: planName });
      window.location.href = data.checkoutUrl;
    } catch {
      toast.error('Failed to start checkout. Please try again.');
    }
  };

  const handleManageBilling = async () => {
    try {
      const { data } = await api.post<{ portalUrl: string }>('/billing/portal');
      window.open(data.portalUrl, '_blank');
    } catch {
      toast.error('Failed to open billing portal.');
    }
  };

  if (!isAuthenticated) return null;

  const currentPlan = subscription?.plan ?? 'FREE';

  return (
    <div className="min-h-screen bg-gray-50">
      <Navigation />
      <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <h1 className="text-3xl font-bold text-gray-900 mb-2">Subscription</h1>
        <p className="text-gray-600 mb-8">Manage your plan and billing</p>

        {isLoading ? (
          <div className="flex justify-center py-12">
            <Loader2 className="h-8 w-8 text-gray-400 animate-spin" />
          </div>
        ) : (
          <>
            {/* Current Plan + Usage */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mb-8">
              <div className="bg-white rounded-2xl shadow-sm border p-6">
                <h2 className="text-sm font-medium text-gray-500 mb-1">Current Plan</h2>
                <div className="flex items-center gap-2 mb-4">
                  <span className="text-2xl font-bold text-gray-900">{currentPlan}</span>
                  {currentPlan !== 'FREE' && (
                    <span className="text-xs bg-primary/10 text-primary px-2 py-0.5 rounded-full font-medium">
                      {subscription?.status}
                    </span>
                  )}
                </div>
                {subscription?.currentPeriodEnd && (
                  <p className="text-sm text-gray-500 mb-4">
                    {subscription.cancelAtPeriodEnd ? 'Cancels' : 'Renews'} on{' '}
                    {new Date(subscription.currentPeriodEnd).toLocaleDateString()}
                  </p>
                )}
                {currentPlan !== 'FREE' && (
                  <button
                    onClick={handleManageBilling}
                    className="text-sm text-primary hover:underline"
                  >
                    Manage billing →
                  </button>
                )}
              </div>

              {usage && (
                <div className="bg-white rounded-2xl shadow-sm border p-6">
                  <h2 className="text-sm font-medium text-gray-500 mb-4">Usage This Period</h2>
                  <div className="space-y-3">
                    <div>
                      <div className="flex justify-between text-sm mb-1">
                        <span className="text-gray-600">Jobs today</span>
                        <span className="font-medium">{usage.jobsToday}</span>
                      </div>
                    </div>
                    <div>
                      <div className="flex justify-between text-sm mb-1">
                        <span className="text-gray-600">Storage used</span>
                        <span className="font-medium">{formatBytes(usage.storageUsedBytes)}</span>
                      </div>
                      <div className="bg-gray-100 rounded-full h-1.5">
                        <div
                          className="bg-primary h-1.5 rounded-full"
                          style={{ width: `${Math.min(100, (usage.storageUsedBytes / (10 * 1024 * 1024 * 1024)) * 100)}%` }}
                        />
                      </div>
                    </div>
                  </div>
                </div>
              )}
            </div>

            {/* Plan comparison */}
            <h2 className="text-xl font-semibold text-gray-900 mb-4">Available Plans</h2>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {(plans ?? [{ name: 'FREE', displayName: 'Free', priceMonthly: 0, priceYearly: 0, maxFileSizeBytes: 20971520, maxJobsPerDay: 10, maxStorageBytes: 1073741824, ocrEnabled: false, apiAccess: false },
                { name: 'PRO', displayName: 'Pro', priceMonthly: 999, priceYearly: 9990, maxFileSizeBytes: 524288000, maxJobsPerDay: 100, maxStorageBytes: 10737418240, ocrEnabled: true, apiAccess: false },
                { name: 'BUSINESS', displayName: 'Business', priceMonthly: 2999, priceYearly: 29990, maxFileSizeBytes: 2147483648, maxJobsPerDay: 500, maxStorageBytes: 107374182400, ocrEnabled: true, apiAccess: true }
              ]).map(plan => {
                const isCurrent = plan.name === currentPlan;
                const isPopular = plan.name === 'PRO';
                const features = PLAN_FEATURES[plan.name] ?? [];

                return (
                  <div
                    key={plan.name}
                    className={`bg-white rounded-2xl shadow-sm border p-6 relative ${isPopular ? 'border-primary ring-2 ring-primary/20' : ''}`}
                  >
                    {isPopular && (
                      <div className="absolute -top-3 left-1/2 -translate-x-1/2">
                        <span className="bg-primary text-white text-xs font-semibold px-3 py-1 rounded-full flex items-center gap-1">
                          <Zap className="h-3 w-3" /> Most Popular
                        </span>
                      </div>
                    )}

                    <h3 className="text-lg font-bold text-gray-900 mb-1">{plan.displayName}</h3>
                    <div className="mb-4">
                      {plan.priceMonthly === 0 ? (
                        <span className="text-3xl font-bold text-gray-900">Free</span>
                      ) : (
                        <>
                          <span className="text-3xl font-bold text-gray-900">${(plan.priceMonthly / 100).toFixed(2)}</span>
                          <span className="text-gray-500 text-sm">/month</span>
                        </>
                      )}
                    </div>

                    <ul className="space-y-2 mb-6">
                      {features.map(f => (
                        <li key={f} className="flex items-center gap-2 text-sm text-gray-600">
                          <Check className="h-4 w-4 text-green-500 flex-shrink-0" />
                          {f}
                        </li>
                      ))}
                    </ul>

                    {isCurrent ? (
                      <div className="w-full text-center py-2 rounded-xl border border-gray-200 text-sm font-medium text-gray-500">
                        Current Plan
                      </div>
                    ) : plan.priceMonthly === 0 ? null : (
                      <button
                        onClick={() => handleUpgrade(plan.name)}
                        className={`w-full py-2 rounded-xl text-sm font-semibold transition-colors ${
                          isPopular
                            ? 'bg-primary text-white hover:bg-primary/90'
                            : 'border border-primary text-primary hover:bg-primary/5'
                        }`}
                      >
                        Upgrade to {plan.displayName}
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          </>
        )}
      </div>
    </div>
  );
}
