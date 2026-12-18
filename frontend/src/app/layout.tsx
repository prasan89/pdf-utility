import type { Metadata } from 'next';
import { Inter } from 'next/font/google';
import './globals.css';
import { Providers } from '@/components/Providers';
import { Toaster } from 'react-hot-toast';

const inter = Inter({ subsets: ['latin'] });

export const metadata: Metadata = {
  title: 'PDF Utility - All-in-one PDF tools',
  description: 'Merge, split, compress, convert, and edit PDF files for free.',
  keywords: ['PDF', 'merge PDF', 'split PDF', 'compress PDF', 'PDF tools'],
  openGraph: {
    title: 'PDF Utility - All-in-one PDF tools',
    description: 'Merge, split, compress, convert, and edit PDF files for free.',
    type: 'website',
  },
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body className={inter.className}>
        <Providers>
          {children}
          <Toaster position="bottom-right" />
        </Providers>
      </body>
    </html>
  );
}
