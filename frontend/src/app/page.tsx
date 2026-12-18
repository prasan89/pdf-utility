import Link from 'next/link';
import { Navigation } from '@/components/Navigation';
import { TOOLS } from '@/lib/tools';
import { ArrowRight, Shield, Zap, Globe } from 'lucide-react';

export default function HomePage() {
  const featuredTools = TOOLS.slice(0, 8);

  return (
    <div className="min-h-screen bg-gradient-to-b from-blue-50 to-white">
      <Navigation />

      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20 text-center">
        <h1 className="text-5xl font-extrabold text-gray-900 mb-6 leading-tight">
          Every PDF tool you need,<br />
          <span className="text-primary">all in one place</span>
        </h1>
        <p className="text-xl text-gray-600 mb-10 max-w-2xl mx-auto">
          Merge, split, compress, convert, and edit PDFs — fast, secure, and completely free.
          No installation required.
        </p>
        <div className="flex gap-4 justify-center flex-wrap">
          <Link href="/tools" className="bg-primary text-white px-8 py-4 rounded-xl font-semibold text-lg hover:bg-primary/90 transition-all flex items-center gap-2 shadow-lg hover:shadow-xl">
            Get Started Free <ArrowRight className="h-5 w-5" />
          </Link>
          <Link href="/register" className="bg-white text-primary border-2 border-primary px-8 py-4 rounded-xl font-semibold text-lg hover:bg-blue-50 transition-all">
            Create Account
          </Link>
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
        <h2 className="text-3xl font-bold text-gray-900 text-center mb-12">Popular Tools</h2>
        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4">
          {featuredTools.map(tool => (
            <Link
              key={tool.id}
              href={`/tools/${tool.id.toLowerCase().replace(/_/g, '-')}`}
              className="group bg-white rounded-2xl p-6 shadow-sm hover:shadow-md border border-gray-100 hover:border-primary/20 transition-all"
            >
              <div className={`w-12 h-12 ${tool.color} rounded-xl flex items-center justify-center mb-4 group-hover:scale-110 transition-transform`}>
                <div className="w-6 h-6 bg-white/30 rounded" />
              </div>
              <h3 className="font-semibold text-gray-900 mb-1">{tool.title}</h3>
              <p className="text-sm text-gray-500">{tool.description}</p>
            </Link>
          ))}
        </div>
        <div className="text-center mt-10">
          <Link href="/tools" className="inline-flex items-center gap-2 text-primary font-semibold hover:underline">
            View all {TOOLS.length} tools <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      </section>

      <section className="bg-gray-50 py-16">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <h2 className="text-3xl font-bold text-gray-900 text-center mb-12">Why PDF Utility?</h2>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
            {[
              { icon: <Shield className="h-8 w-8 text-primary" />, title: 'Secure & Private', desc: 'Files are automatically deleted after processing. Your documents stay private.' },
              { icon: <Zap className="h-8 w-8 text-primary" />, title: 'Lightning Fast', desc: 'Powered by cloud infrastructure that scales to handle any workload instantly.' },
              { icon: <Globe className="h-8 w-8 text-primary" />, title: 'Works Everywhere', desc: 'Web, Android — use PDF Utility on any device, anywhere.' },
            ].map(feature => (
              <div key={feature.title} className="bg-white rounded-2xl p-8 shadow-sm">
                <div className="mb-4">{feature.icon}</div>
                <h3 className="text-xl font-semibold text-gray-900 mb-2">{feature.title}</h3>
                <p className="text-gray-600">{feature.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <footer className="border-t py-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 text-center text-gray-500 text-sm">
          <p>© 2025 PDF Utility. All rights reserved.</p>
        </div>
      </footer>
    </div>
  );
}
