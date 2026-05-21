import type { Metadata } from 'next'
import Link from 'next/link'
import './globals.css'

export const metadata: Metadata = {
  title: 'Fusion IMS Admin Portal',
}

const navLinks = [
  { href: '/dashboard', label: 'Dashboard' },
  { href: '/orgs', label: 'Orgs' },
  { href: '/admins/tenant', label: 'Tenant Admins' },
  { href: '/role-map', label: 'Role Map' },
  { href: '/audit', label: 'Audit Log' },
  { href: '/settings/webhooks', label: 'Settings' },
]

export default function RootLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <html lang="en">
      <body className="font-open-sans">
        <div className="flex min-h-screen bg-gray-100">
          {/* Sidebar */}
          <aside className="w-64 bg-foxit-eclipse flex flex-col">
            {/* Logo area */}
            <div className="px-6 py-5 border-b border-foxit-eclipse-light">
              <div className="flex items-center gap-2">
                {/* Foxit wordmark — orange on dark */}
                <span
                  className="text-foxit-orange font-barlow font-bold text-xl tracking-wide"
                  aria-label="Foxit"
                >
                  foxit
                </span>
                <span className="text-white font-barlow font-semibold text-base">
                  IMS Admin
                </span>
              </div>
            </div>

            <nav className="flex-1 px-4 py-4 space-y-1">
              {navLinks.map(({ href, label }) => (
                <Link key={href} href={href} className="nav-link">
                  {label}
                </Link>
              ))}
            </nav>

            {/* Footer branding */}
            <div className="px-6 py-4 border-t border-foxit-eclipse-light">
              <p className="text-xs text-gray-500 font-open-sans">
                © {new Date().getFullYear()} Foxit Software
              </p>
            </div>
          </aside>

          {/* Main content */}
          <main className="flex-1 p-8 overflow-auto">
            {children}
          </main>
        </div>
      </body>
    </html>
  )
}
