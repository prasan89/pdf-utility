import { Navigation } from '@/components/Navigation';
import { TOOLS, TOOL_CATEGORIES } from '@/lib/tools';
import Link from 'next/link';

export default function ToolsPage() {
  return (
    <div className="min-h-screen bg-gray-50">
      <Navigation />
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <h1 className="text-4xl font-bold text-gray-900 mb-4">All PDF Tools</h1>
        <p className="text-gray-600 mb-12">Choose the tool you need from our complete collection</p>

        {TOOL_CATEGORIES.map(category => (
          <div key={category} className="mb-12">
            <h2 className="text-xl font-semibold text-gray-800 mb-4 pb-2 border-b">{category}</h2>
            <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4">
              {TOOLS.filter(t => t.category === category).map(tool => (
                <Link
                  key={tool.id}
                  href={`/tools/${tool.id.toLowerCase().replace(/_/g, '-')}`}
                  className="group bg-white rounded-xl p-5 shadow-sm hover:shadow-md border border-transparent hover:border-primary/20 transition-all"
                >
                  <div className={`w-10 h-10 ${tool.color} rounded-lg flex items-center justify-center mb-3 group-hover:scale-110 transition-transform`}>
                    <div className="w-5 h-5 bg-white/40 rounded" />
                  </div>
                  <h3 className="font-medium text-gray-900 text-sm mb-1">{tool.title}</h3>
                  <p className="text-xs text-gray-500">{tool.description}</p>
                </Link>
              ))}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
