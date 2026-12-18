'use client';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useAuthStore } from '@/store/authStore';
import { FileText, ChevronDown, Menu, X, User, LayoutDashboard, LogOut } from 'lucide-react';
import { useState } from 'react';

export function Navigation() {
  const { isAuthenticated, user, clearAuth } = useAuthStore();
  const pathname = usePathname();
  const [mobileOpen, setMobileOpen] = useState(false);

  const handleLogout = () => {
    clearAuth();
    window.location.href = '/';
  };

  return (
    <nav className="border-b bg-white sticky top-0 z-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex justify-between h-16">
          <div className="flex items-center">
            <Link href="/" className="flex items-center gap-2 font-bold text-xl text-primary">
              <FileText className="h-6 w-6" />
              PDF Utility
            </Link>
            <div className="hidden md:flex ml-10 gap-6">
              <Link
                href="/tools"
                className={`text-sm font-medium transition-colors hover:text-primary ${pathname === '/tools' ? 'text-primary' : 'text-gray-600'}`}
              >
                All Tools
              </Link>
              <div className="relative group">
                <button className="flex items-center gap-1 text-sm font-medium text-gray-600 hover:text-primary">
                  Convert <ChevronDown className="h-4 w-4" />
                </button>
                <div className="absolute top-full left-0 mt-1 w-48 bg-white border rounded-lg shadow-lg opacity-0 invisible group-hover:opacity-100 group-hover:visible transition-all">
                  <div className="py-1">
                    {['PDF to Word', 'PDF to Excel', 'PDF to PPT', 'Word to PDF'].map(item => (
                      <Link
                        key={item}
                        href={`/tools/${item.toLowerCase().replace(/ /g, '-')}`}
                        className="block px-4 py-2 text-sm text-gray-700 hover:bg-gray-50"
                      >
                        {item}
                      </Link>
                    ))}
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div className="flex items-center gap-4">
            {isAuthenticated ? (
              <>
                <Link href="/dashboard" className="hidden md:flex items-center gap-1 text-sm font-medium text-gray-600 hover:text-primary">
                  <LayoutDashboard className="h-4 w-4" /> Dashboard
                </Link>
                <div className="relative group">
                  <button className="flex items-center gap-2 text-sm font-medium text-gray-600 hover:text-primary">
                    <User className="h-4 w-4" />
                    <span className="hidden md:block">{user?.displayName || user?.email}</span>
                  </button>
                  <div className="absolute right-0 top-full mt-1 w-48 bg-white border rounded-lg shadow-lg opacity-0 invisible group-hover:opacity-100 group-hover:visible transition-all">
                    <div className="py-1">
                      <Link href="/account" className="block px-4 py-2 text-sm text-gray-700 hover:bg-gray-50">Account</Link>
                      <Link href="/subscription" className="block px-4 py-2 text-sm text-gray-700 hover:bg-gray-50">Subscription</Link>
                      {user?.roles.includes('ADMIN') && (
                        <Link href="/admin" className="block px-4 py-2 text-sm text-gray-700 hover:bg-gray-50">Admin</Link>
                      )}
                      <hr className="my-1" />
                      <button
                        onClick={handleLogout}
                        className="w-full text-left px-4 py-2 text-sm text-red-600 hover:bg-red-50 flex items-center gap-2"
                      >
                        <LogOut className="h-4 w-4" /> Logout
                      </button>
                    </div>
                  </div>
                </div>
              </>
            ) : (
              <>
                <Link href="/login" className="text-sm font-medium text-gray-600 hover:text-primary">Login</Link>
                <Link href="/register" className="text-sm font-medium bg-primary text-white px-4 py-2 rounded-lg hover:bg-primary/90 transition-colors">
                  Get Started
                </Link>
              </>
            )}
            <button className="md:hidden" onClick={() => setMobileOpen(!mobileOpen)}>
              {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
          </div>
        </div>
      </div>

      {mobileOpen && (
        <div className="md:hidden border-t py-4 px-4 bg-white">
          <div className="flex flex-col gap-3">
            <Link href="/tools" className="text-sm font-medium text-gray-700">All Tools</Link>
            <Link href="/dashboard" className="text-sm font-medium text-gray-700">Dashboard</Link>
            {!isAuthenticated && (
              <>
                <Link href="/login" className="text-sm font-medium text-gray-700">Login</Link>
                <Link href="/register" className="text-sm font-medium bg-primary text-white px-4 py-2 rounded-lg text-center">Get Started</Link>
              </>
            )}
          </div>
        </div>
      )}
    </nav>
  );
}
