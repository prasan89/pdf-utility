import { ToolDefinition } from '@/types';

export const TOOLS: ToolDefinition[] = [
  { id: 'MERGE', title: 'Merge PDF', description: 'Combine multiple PDFs into one', icon: 'layers', color: 'bg-red-500', acceptedFormats: ['.pdf'], category: 'Organize' },
  { id: 'SPLIT', title: 'Split PDF', description: 'Separate PDF into multiple files', icon: 'scissors', color: 'bg-orange-500', acceptedFormats: ['.pdf'], category: 'Organize' },
  { id: 'COMPRESS', title: 'Compress PDF', description: 'Reduce PDF file size', icon: 'minimize-2', color: 'bg-yellow-500', acceptedFormats: ['.pdf'], category: 'Optimize' },
  { id: 'ROTATE', title: 'Rotate PDF', description: 'Rotate PDF pages', icon: 'rotate-cw', color: 'bg-green-500', acceptedFormats: ['.pdf'], category: 'Organize' },
  { id: 'ORGANIZE', title: 'Organize PDF', description: 'Reorder PDF pages', icon: 'grid', color: 'bg-blue-500', acceptedFormats: ['.pdf'], category: 'Organize' },
  { id: 'DELETE_PAGES', title: 'Delete Pages', description: 'Remove pages from PDF', icon: 'trash-2', color: 'bg-red-600', acceptedFormats: ['.pdf'], category: 'Organize' },
  { id: 'EXTRACT_PAGES', title: 'Extract Pages', description: 'Extract page range to new PDF', icon: 'file-output', color: 'bg-purple-500', acceptedFormats: ['.pdf'], category: 'Organize' },
  { id: 'JPG_TO_PDF', title: 'JPG to PDF', description: 'Convert images to PDF', icon: 'image', color: 'bg-pink-500', acceptedFormats: ['.jpg', '.jpeg', '.png'], category: 'Convert from PDF' },
  { id: 'PDF_TO_JPG', title: 'PDF to JPG', description: 'Convert PDF pages to images', icon: 'image', color: 'bg-pink-600', acceptedFormats: ['.pdf'], category: 'Convert to PDF' },
  { id: 'PDF_TO_PNG', title: 'PDF to PNG', description: 'Convert PDF pages to PNG', icon: 'image', color: 'bg-pink-700', acceptedFormats: ['.pdf'], category: 'Convert to PDF' },
  { id: 'WATERMARK', title: 'Watermark PDF', description: 'Add text or image watermark', icon: 'stamp', color: 'bg-indigo-500', acceptedFormats: ['.pdf'], category: 'Edit' },
  { id: 'PROTECT', title: 'Protect PDF', description: 'Add password protection', icon: 'lock', color: 'bg-gray-700', acceptedFormats: ['.pdf'], category: 'Security' },
  { id: 'UNLOCK', title: 'Unlock PDF', description: 'Remove PDF password', icon: 'unlock', color: 'bg-gray-500', acceptedFormats: ['.pdf'], category: 'Security' },
  { id: 'OCR', title: 'OCR PDF', description: 'Make scanned PDFs searchable', icon: 'scan-text', color: 'bg-teal-500', acceptedFormats: ['.pdf'], category: 'Edit' },
  { id: 'PDF_TO_WORD', title: 'PDF to Word', description: 'Convert PDF to DOCX', icon: 'file-text', color: 'bg-blue-600', acceptedFormats: ['.pdf'], category: 'Convert from PDF' },
  { id: 'PDF_TO_EXCEL', title: 'PDF to Excel', description: 'Convert PDF to XLSX', icon: 'table', color: 'bg-green-600', acceptedFormats: ['.pdf'], category: 'Convert from PDF' },
  { id: 'PDF_TO_POWERPOINT', title: 'PDF to PPT', description: 'Convert PDF to PPTX', icon: 'presentation', color: 'bg-orange-600', acceptedFormats: ['.pdf'], category: 'Convert from PDF' },
  { id: 'WORD_TO_PDF', title: 'Word to PDF', description: 'Convert DOCX to PDF', icon: 'file-text', color: 'bg-blue-700', acceptedFormats: ['.docx', '.doc'], category: 'Convert to PDF' },
  { id: 'EXCEL_TO_PDF', title: 'Excel to PDF', description: 'Convert XLSX to PDF', icon: 'table', color: 'bg-green-700', acceptedFormats: ['.xlsx', '.xls'], category: 'Convert to PDF' },
  { id: 'POWERPOINT_TO_PDF', title: 'PPT to PDF', description: 'Convert PPTX to PDF', icon: 'presentation', color: 'bg-orange-700', acceptedFormats: ['.pptx', '.ppt'], category: 'Convert to PDF' },
  { id: 'SIGN', title: 'Sign PDF', description: 'Add digital signature', icon: 'pen-tool', color: 'bg-violet-500', acceptedFormats: ['.pdf'], category: 'Security' },
  { id: 'REPAIR', title: 'Repair PDF', description: 'Fix corrupted PDF files', icon: 'wrench', color: 'bg-amber-500', acceptedFormats: ['.pdf'], category: 'Edit' },
  { id: 'COMPARE', title: 'Compare PDF', description: 'Compare two PDF documents', icon: 'diff', color: 'bg-cyan-500', acceptedFormats: ['.pdf'], category: 'Edit' },
  { id: 'REDACT', title: 'Redact PDF', description: 'Remove sensitive content', icon: 'eye-off', color: 'bg-red-700', acceptedFormats: ['.pdf'], category: 'Security' },
];

export const TOOL_CATEGORIES = [...new Set(TOOLS.map(t => t.category))];

export function getToolById(id: string): ToolDefinition | undefined {
  return TOOLS.find(t => t.id === id);
}
