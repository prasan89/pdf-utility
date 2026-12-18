import { notFound } from 'next/navigation';
import { Navigation } from '@/components/Navigation';
import { ToolWorkflow } from '@/components/ToolWorkflow';
import { getToolById, TOOLS } from '@/lib/tools';
import { PdfOperation } from '@/types';

interface Props {
  params: { tool: string };
}

export function generateStaticParams() {
  return TOOLS.map(t => ({ tool: t.id.toLowerCase().replace(/_/g, '-') }));
}

export default function ToolPage({ params }: Props) {
  const toolId = params.tool.toUpperCase().replace(/-/g, '_') as PdfOperation;
  const tool = getToolById(toolId);
  if (!tool) return notFound();

  return (
    <div className="min-h-screen bg-gray-50">
      <Navigation />
      <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <ToolWorkflow
          operation={tool.id}
          title={tool.title}
          description={tool.description}
          acceptedFormats={tool.acceptedFormats}
          maxFiles={tool.id === 'MERGE' ? 20 : tool.id === 'COMPARE' ? 2 : 1}
          defaultParameters={{}}
        />
      </div>
    </div>
  );
}
